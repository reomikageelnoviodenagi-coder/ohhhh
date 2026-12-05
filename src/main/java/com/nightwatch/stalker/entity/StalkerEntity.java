package com.nightwatch.stalker.entity;

import com.nightwatch.stalker.config.StalkerConfig;
import com.nightwatch.stalker.network.ModNetwork;
import com.nightwatch.stalker.network.ScareType;
import com.nightwatch.stalker.registry.ModItems;
import com.nightwatch.stalker.registry.ModSounds;
import com.nightwatch.stalker.server.StalkerDirector;
import com.nightwatch.stalker.server.StalkerSpawner;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreakDoorGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.util.GoalUtils;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;
import java.util.UUID;

/**
 * The Stalker.
 *
 *  STALK   - keeps its distance, stares, only creeps closer while you are NOT looking at it,
 *            freezes when watched, vanishes if you stare too long, lunges into a hunt if you get close.
 *  HUNT    - relentless sprint chase, breaks doors, teleports back onto your trail if it loses you.
 *  RETREAT - after taking damage / a Banishing Charm it vanishes, then returns to stalk again (faster).
 *
 * Each stalker belongs to exactly one player (targetPlayer), so multiplayer works naturally.
 */
public class StalkerEntity extends Monster {

    public enum Phase { STALK, HUNT, RETREAT }

    private UUID targetPlayer;
    private Phase phase = Phase.STALK;
    private int phaseTicks;
    private int stalkTotalTicks = 20 * 75;
    private int retreatTicks;
    private int watchedTicks;
    private int attackCooldown;
    private int teleportCooldown;
    private int pathFailTries;
    private int heartTimer;
    private int chaseSoundTimer;
    private int tremorTimer;
    private int lungeCooldown;
    private int sleepCooldown;
    private boolean sighted;
    private boolean claimed;
    private boolean loadedFromSave;
    private long lastFullScareTick = -1_000_000L;

    public StalkerEntity(EntityType<? extends StalkerEntity> type, Level level) {
        super(type, level);
        this.xpReward = 40;
        this.setPersistenceRequired();
        if (GoalUtils.hasGroundPathNavigation(this)) {
            ((GroundPathNavigation) this.getNavigation()).setCanOpenDoors(true);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 120.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.27D)
                .add(Attributes.ATTACK_DAMAGE, 8.0D)
                .add(Attributes.FOLLOW_RANGE, 72.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8D)
                .add(Attributes.ARMOR, 6.0D);
    }

    @Override
    protected void registerGoals() {
        // Movement/targeting is driven by the phase machine below; goals only handle terrain + doors.
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new OpenDoorGoal(this, false));
        this.goalSelector.addGoal(1, new BreakDoorGoal(this, difficulty -> StalkerConfig.BREAK_DOORS.get()));
    }

    // ------------------------------------------------------------ public API
    public UUID getTargetPlayerUUID() { return targetPlayer; }
    public void setTargetPlayer(UUID id) { this.targetPlayer = id; }
    public void setStalkTicks(int ticks) { this.stalkTotalTicks = Math.max(20, ticks); }
    public Phase getPhase() { return phase; }

    public void forceHunt(ServerPlayer p) { beginHunt(p); }

    // ---------------------------------------------------------- server logic
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();

        if (targetPlayer == null) {                       // spawned via egg: adopt nearest player
            Player nearest = level().getNearestPlayer(this, 128.0D);
            if (nearest == null) { discard(); return; }
            targetPlayer = nearest.getUUID();
        }
        if (!claimed) {
            claimed = true;
            if (!StalkerDirector.claim(this)) { discard(); return; }
            applyConfig();
        }

        ServerPlayer p = resolveTarget();
        if (p == null) { discard(); return; }

        double dist = distanceTo(p);
        switch (phase) {
            case STALK -> tickStalk(p, dist);
            case HUNT -> tickHunt(p, dist);
            case RETREAT -> tickRetreat(p);
        }
        if (phase != Phase.RETREAT) ambient(p, dist);
        if (teleportCooldown > 0) teleportCooldown--;
        if (sleepCooldown > 0) sleepCooldown--;
    }

    private void applyConfig() {
        double hp = StalkerConfig.MAX_HEALTH.get();
        this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(hp);
        this.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(StalkerConfig.ATTACK_DAMAGE.get());
        if (!loadedFromSave) this.setHealth((float) hp);
        else if (this.getHealth() > hp) this.setHealth((float) hp);
    }

    private ServerPlayer resolveTarget() {
        MinecraftServer server = this.getServer();
        if (server == null || targetPlayer == null) return null;
        ServerPlayer p = server.getPlayerList().getPlayer(targetPlayer);
        if (p == null || p.level() != this.level() || !p.isAlive() || p.isSpectator()) return null;
        if (p.isCreative() && !StalkerConfig.TARGET_CREATIVE.get()) return null;
        return p;
    }

    // ------------------------------------------------------------- STALK
    private void tickStalk(ServerPlayer p, double dist) {
        phaseTicks++;
        getLookControl().setLookAt(p, 40.0F, 40.0F);
        boolean watched = isWatchedBy(p);
        float progress = Mth.clamp(phaseTicks / (float) stalkTotalTicks, 0.0F, 1.0F);

        if (watched) {
            getNavigation().stop();                       // weeping-angel style freeze
            watchedTicks++;
            if (!sighted && dist < 56.0) {                // first time the player actually sees it
                sighted = true;
                ModNetwork.sendScare(p, ScareType.STATIC, -1, 14, 0.7F);
            }
            if (dist < 8.5) { beginHunt(p); return; }     // got too close while being stared at
            if (watchedTicks > 90 + random.nextInt(60)) { // stared too long: it blinks out of sight
                watchedTicks = 0;
                if (relocate(p, 24, 40)) {
                    p.playNotifySound(ModSounds.WHISPER.get(), SoundSource.HOSTILE, 0.9F, 0.9F);
                }
            }
        } else {
            watchedTicks = Math.max(0, watchedTicks - 3);
            double ideal = Mth.lerp(progress, 36.0F, 10.0F);   // creeps closer as time passes
            if (dist > ideal + 1.0) {
                if (tickCount % 5 == 0) getNavigation().moveTo(p, 0.9D);
            } else {
                getNavigation().stop();
            }
            if (dist < 5.5) { beginHunt(p); return; }
        }
        if (phaseTicks >= stalkTotalTicks) beginHunt(p);
    }

    /** Is the player looking roughly at us with a clear line of sight? */
    public boolean isWatchedBy(ServerPlayer p) {
        Vec3 look = p.getViewVector(1.0F).normalize();
        Vec3 to = new Vec3(getX() - p.getX(), getEyeY() - p.getEyeY(), getZ() - p.getZ());
        if (to.lengthSqr() < 1.0E-4) return true;
        return look.dot(to.normalize()) > 0.80D && p.hasLineOfSight(this);
    }

    private void beginHunt(ServerPlayer p) {
        if (phase == Phase.HUNT) return;
        phase = Phase.HUNT;
        phaseTicks = 0;
        pathFailTries = 0;
        attackCooldown = 20;
        getNavigation().stop();
        ModNetwork.sendScare(p, ScareType.STING, -1, 16, 1.0F);
        if (StalkerConfig.DARKNESS_PULSES.get()) {
            p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0, false, false, false));
        }
        level().playSound(null, blockPosition(), ModSounds.GROWL.get(), SoundSource.HOSTILE, 1.6F, 0.7F);
    }

    // -------------------------------------------------------------- HUNT
    private void tickHunt(ServerPlayer p, double dist) {
        phaseTicks++;
        getLookControl().setLookAt(p, 60.0F, 60.0F);
        if (attackCooldown > 0) attackCooldown--;

        if (tickCount % 4 == 0) {
            boolean ok = getNavigation().moveTo(p, StalkerConfig.HUNT_SPEED.get());
            pathFailTries = ok ? 0 : pathFailTries + 1;
        }

        if (attackCooldown <= 0 && getBoundingBox().inflate(0.9D, 0.3D, 0.9D).intersects(p.getBoundingBox())) {
            swing(InteractionHand.MAIN_HAND);
            doHurtTarget(p);
            attackCooldown = 25;
        }

        // Lunge: a sudden leap when it is almost on top of you
        if (lungeCooldown > 0) {
            lungeCooldown--;
        } else if (StalkerConfig.LUNGE.get() && dist > 2.5 && dist < 6.0 && this.onGround() && hasLineOfSight(p)) {
            Vec3 dir = new Vec3(p.getX() - getX(), 0.0D, p.getZ() - getZ()).normalize();
            setDeltaMovement(dir.x * 0.75D, 0.38D, dir.z * 0.75D);
            this.hasImpulse = true;
            lungeCooldown = 60;
            level().playSound(null, blockPosition(), ModSounds.GROWL.get(), SoundSource.HOSTILE, 1.2F, 1.3F);
        }

        // Relentless: if it can't reach you or you out-ran it, it reappears on your trail.
        if (StalkerConfig.RELENTLESS.get() && teleportCooldown <= 0) {
            if (dist > 52.0 || (pathFailTries > 10 && dist > 30.0)) {
                if (relocate(p, 20, 28)) {
                    teleportCooldown = 120;
                    pathFailTries = 0;
                }
            }
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (target instanceof ServerPlayer sp) {
            long now = level().getGameTime();
            float dmg = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
            boolean lethal = sp.getHealth() + sp.getAbsorptionAmount() <= dmg;
            long cooldown = StalkerConfig.JUMPSCARE_COOLDOWN.get() * 20L;
            if (lethal || now - lastFullScareTick >= cooldown) {
                lastFullScareTick = now;
                ModNetwork.sendScare(sp, ScareType.FULL, -1, 50, 1.0F);
            } else {
                ModNetwork.sendScare(sp, ScareType.TREMOR, -1, 12, 0.9F);
            }
        }
        return super.doHurtTarget(target);
    }

    // ----------------------------------------------------------- RETREAT
    public void retreat(int ticks, ServerPlayer p) {
        phase = Phase.RETREAT;
        retreatTicks = ticks;
        setInvisible(true);
        getNavigation().stop();
        relocate(p, 50, 62);
        level().playSound(null, blockPosition(), ModSounds.GROWL.get(), SoundSource.HOSTILE, 1.0F, 0.5F);
    }

    private void tickRetreat(ServerPlayer p) {
        getNavigation().stop();
        if (--retreatTicks <= 0) {                        // comes back smarter: shorter stalk phase
            phase = Phase.STALK;
            setInvisible(false);
            phaseTicks = 0;
            watchedTicks = 0;
            stalkTotalTicks = Math.max(20 * 12, stalkTotalTicks / 2);
            relocate(p, 34, 46);
        }
    }

    // ---------------------------------------------------------- movement
    /** Teleports to an unseen spot min..max blocks from the player (preferably behind them). */
    public boolean relocate(ServerPlayer p, double min, double max) {
        Optional<Vec3> spot = StalkerSpawner.findSpot((ServerLevel) level(), p, min, max, true);
        spot.ifPresent(v -> {
            moveTo(v.x, v.y, v.z, random.nextFloat() * 360.0F, 0.0F);
            getNavigation().stop();
            setDeltaMovement(Vec3.ZERO);
        });
        return spot.isPresent();
    }

    // ----------------------------------------------------------- ambience
    private void ambient(ServerPlayer p, double dist) {
        if (StalkerConfig.DISTURB_SLEEP.get() && p.isSleeping() && dist < 48.0 && sleepCooldown <= 0) {
            p.stopSleeping();                              // you are not safe in bed
            p.playNotifySound(ModSounds.WHISPER.get(), SoundSource.HOSTILE, 1.0F, 0.7F);
            ModNetwork.sendScare(p, ScareType.STATIC, -1, 20, 0.9F);
            sleepCooldown = 20 * 120;
        }
        if (dist < 48.0) {                                // heartbeat speeds up as it gets closer
            if (--heartTimer <= 0) {
                float closeness = 1.0F - (float) (dist / 48.0);
                p.playNotifySound(ModSounds.HEARTBEAT.get(), SoundSource.HOSTILE,
                        0.35F + 0.65F * closeness, 0.9F + 0.3F * closeness);
                heartTimer = (int) Mth.lerp(closeness, 70.0F, 15.0F);
            }
        }
        if (phase == Phase.STALK && dist < 30.0 && random.nextInt(300) == 0) {
            p.playNotifySound(ModSounds.WHISPER.get(), SoundSource.HOSTILE, 0.8F, 0.8F + random.nextFloat() * 0.4F);
        }
        if (phase == Phase.HUNT) {
            if (dist < 45.0 && --chaseSoundTimer <= 0) {
                p.playNotifySound(ModSounds.CHASE.get(), SoundSource.HOSTILE, 0.8F, 1.0F);
                chaseSoundTimer = 20 * 6;
            }
            if (dist < 12.0 && --tremorTimer <= 0) {
                ModNetwork.sendScare(p, ScareType.TREMOR, -1, 24, 0.35F + 0.65F * (1.0F - (float) (dist / 12.0)));
                tremorTimer = 18;
            }
            if (StalkerConfig.DARKNESS_PULSES.get() && dist < 16.0 && random.nextInt(400) == 0) {
                p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, false, false));
            }
        }
    }

    // ------------------------------------------------------------ damage
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (phase == Phase.RETREAT && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        boolean result = super.hurt(source, amount);
        if (result && !level().isClientSide && isAlive() && source.getEntity() instanceof ServerPlayer sp) {
            if (phase == Phase.STALK) {
                beginHunt(sp);
            } else if (phase == Phase.HUNT && random.nextFloat() < StalkerConfig.RETREAT_CHANCE.get()) {
                retreat(StalkerConfig.RETREAT_SECONDS.get() * 20, sp);
            }
        }
        return result;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide) StalkerDirector.onStalkerKilled(this);
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        this.spawnAtLocation(new ItemStack(ModItems.BANISHING_CHARM.get(), 1 + random.nextInt(2)));
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        super.remove(reason);
        if (reason.shouldDestroy() && !level().isClientSide) StalkerDirector.release(this);
    }

    // ------------------------------------------------------------ misc
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public boolean canBeLeashed(Player player) { return false; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return ModSounds.GROWL.get(); }
    @Override protected SoundEvent getDeathSound() { return ModSounds.GROWL.get(); }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(ModSounds.STEP.get(), 0.7F, 0.85F + random.nextFloat() * 0.3F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (targetPlayer != null) tag.putUUID("TargetPlayer", targetPlayer);
        tag.putInt("Phase", phase.ordinal());
        tag.putInt("PhaseTicks", phaseTicks);
        tag.putInt("StalkTotal", stalkTotalTicks);
        tag.putInt("RetreatTicks", retreatTicks);
        tag.putBoolean("Sighted", sighted);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("TargetPlayer")) targetPlayer = tag.getUUID("TargetPlayer");
        phase = Phase.values()[Mth.clamp(tag.getInt("Phase"), 0, Phase.values().length - 1)];
        phaseTicks = tag.getInt("PhaseTicks");
        stalkTotalTicks = Math.max(20, tag.getInt("StalkTotal"));
        retreatTicks = tag.getInt("RetreatTicks");
        sighted = tag.getBoolean("Sighted");
        loadedFromSave = true;
    }
}
