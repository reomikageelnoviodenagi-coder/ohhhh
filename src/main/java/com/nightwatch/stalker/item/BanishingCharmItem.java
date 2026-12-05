package com.nightwatch.stalker.item;

import com.nightwatch.stalker.config.StalkerConfig;
import com.nightwatch.stalker.entity.StalkerEntity;
import com.nightwatch.stalker.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;

/** Counterplay: sends YOUR stalker away for a while (it returns and re-stalks you). */
public class BanishingCharmItem extends Item {
    public BanishingCharmItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            List<StalkerEntity> near = level.getEntitiesOfClass(StalkerEntity.class, sp.getBoundingBox().inflate(64.0D),
                    s -> sp.getUUID().equals(s.getTargetPlayerUUID()));
            if (near.isEmpty()) {
                sp.displayClientMessage(Component.translatable("item.stalkermod.banishing_charm.nothing"), true);
            } else {
                for (StalkerEntity s : near) s.retreat(StalkerConfig.CHARM_RETREAT_SECONDS.get() * 20, sp);
                level.playSound(null, sp.blockPosition(), ModSounds.BANISH.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
                ((ServerLevel) level).sendParticles(ParticleTypes.SOUL_FIRE_FLAME, sp.getX(), sp.getY() + 1.0, sp.getZ(),
                        40, 0.6, 0.8, 0.6, 0.02);
                sp.displayClientMessage(Component.translatable("item.stalkermod.banishing_charm.used"), true);
                if (!sp.getAbilities().instabuild) stack.shrink(1);
                sp.getCooldowns().addCooldown(this, 60);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
