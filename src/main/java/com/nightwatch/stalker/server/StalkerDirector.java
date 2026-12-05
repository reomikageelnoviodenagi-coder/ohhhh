package com.nightwatch.stalker.server;

import com.nightwatch.stalker.StalkerMod;
import com.nightwatch.stalker.config.StalkerConfig;
import com.nightwatch.stalker.entity.StalkerEntity;
import com.nightwatch.stalker.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Multiplayer brain: every player gets their OWN stalker, tracked per UUID.
 * Handles timers, spawning behind players, escalation across encounters and cleanup.
 */
@Mod.EventBusSubscriber(modid = StalkerMod.MODID)
public class StalkerDirector {
    private static final String ENCOUNTER_KEY = "stalkermod_encounters";
    private static final Map<UUID, StalkerEntity> ACTIVE = new HashMap<>();
    private static final Map<UUID, Long> NEXT_SPAWN = new HashMap<>();

    // ------------------------------------------------------------ entity hooks
    /** Called by a stalker on its first tick. Returns false if another stalker already owns that player. */
    public static boolean claim(StalkerEntity e) {
        UUID target = e.getTargetPlayerUUID();
        if (target == null) return false;
        StalkerEntity cur = ACTIVE.get(target);
        if (cur != null && cur != e && !cur.isRemoved() && cur.isAlive()) return false;
        ACTIVE.put(target, e);
        return true;
    }

    public static void release(StalkerEntity e) {
        UUID target = e.getTargetPlayerUUID();
        if (target != null) ACTIVE.remove(target, e);
    }

    public static void onStalkerKilled(StalkerEntity e) {
        UUID target = e.getTargetPlayerUUID();
        if (target != null) {
            NEXT_SPAWN.put(target, e.level().getGameTime() + StalkerConfig.RESPAWN_DELAY.get() * 20L);
        }
    }

    public static StalkerEntity getActive(UUID player) {
        StalkerEntity s = ACTIVE.get(player);
        return (s != null && !s.isRemoved()) ? s : null;
    }

    // ---------------------------------------------------------------- spawning
    public static boolean spawnFor(ServerPlayer p) {
        ServerLevel level = (ServerLevel) p.level();
        StalkerEntity existing = ACTIVE.get(p.getUUID());
        if (existing != null && !existing.isRemoved() && existing.level() == level) return false;

        Optional<Vec3> spot = StalkerSpawner.findSpot(level, p,
                StalkerConfig.SPAWN_MIN_DIST.get(), StalkerConfig.SPAWN_MAX_DIST.get(), true);
        if (spot.isEmpty()) return false;

        StalkerEntity s = ModEntities.STALKER.get().create(level);
        if (s == null) return false;

        CompoundTag data = p.getPersistentData();
        int encounters = data.getInt(ENCOUNTER_KEY);
        int stalkSeconds = Math.max(StalkerConfig.MIN_STALK_SECONDS.get(),
                StalkerConfig.STALK_SECONDS.get() - encounters * StalkerConfig.ESCALATION.get());

        Vec3 v = spot.get();
        s.moveTo(v.x, v.y, v.z, level.random.nextFloat() * 360F, 0F);
        s.setTargetPlayer(p.getUUID());
        s.setStalkTicks(stalkSeconds * 20);
        if (!level.addFreshEntity(s)) return false;

        data.putInt(ENCOUNTER_KEY, encounters + 1);
        ACTIVE.put(p.getUUID(), s);
        NEXT_SPAWN.put(p.getUUID(), level.getGameTime() + 600);
        return true;
    }

    public static void discardFor(UUID player) {
        StalkerEntity s = ACTIVE.remove(player);
        if (s != null && !s.isRemoved()) s.discard();
    }

    public static void resetEncounters(ServerPlayer p) {
        p.getPersistentData().putInt(ENCOUNTER_KEY, 0);
    }

    public static int getEncounters(ServerPlayer p) {
        return p.getPersistentData().getInt(ENCOUNTER_KEY);
    }

    private static boolean eligible(ServerPlayer p) {
        if (p.isSpectator() || !p.isAlive()) return false;
        if (p.isCreative() && !StalkerConfig.TARGET_CREATIVE.get()) return false;
        ServerLevel level = (ServerLevel) p.level();
        if (level.getDifficulty() == Difficulty.PEACEFUL) return false;
        return !StalkerConfig.OVERWORLD_ONLY.get() || level.dimension() == Level.OVERWORLD;
    }

    private static boolean isNight(ServerLevel level) {
        long t = level.getDayTime() % 24000L;
        return t >= 13000L && t <= 23000L;
    }

    private static long initialDelay() {
        return StalkerConfig.INITIAL_DELAY.get() * 20L + (long) (Math.random() * 600);
    }

    // ------------------------------------------------------------------ events
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null || server.getTickCount() % 20 != 0) return;

        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!eligible(p)) continue;
            ServerLevel level = (ServerLevel) p.level();
            long now = level.getGameTime();
            UUID id = p.getUUID();

            StalkerEntity cur = ACTIVE.get(id);
            boolean has = cur != null && !cur.isRemoved() && cur.level() == level;
            if (cur != null && !has) ACTIVE.remove(id);
            if (has) continue;

            long next = NEXT_SPAWN.computeIfAbsent(id, k -> now + initialDelay());
            if (now < next) continue;
            if (StalkerConfig.NIGHT_ONLY.get() && !isNight(level)) continue;
            if (!spawnFor(p)) NEXT_SPAWN.put(id, now + 100);   // retry in 5 s
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            NEXT_SPAWN.put(p.getUUID(), p.level().getGameTime() + initialDelay());
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            discardFor(p.getUUID());
            NEXT_SPAWN.remove(p.getUUID());
        }
    }

    @SubscribeEvent
    public static void onPlayerDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            discardFor(p.getUUID());
            NEXT_SPAWN.put(p.getUUID(), p.level().getGameTime() + StalkerConfig.RESPAWN_DELAY.get() * 20L);
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone e) {
        int enc = e.getOriginal().getPersistentData().getInt(ENCOUNTER_KEY);
        e.getEntity().getPersistentData().putInt(ENCOUNTER_KEY, enc);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent e) {
        ACTIVE.clear();
        NEXT_SPAWN.clear();
    }

    private StalkerDirector() {}
}
