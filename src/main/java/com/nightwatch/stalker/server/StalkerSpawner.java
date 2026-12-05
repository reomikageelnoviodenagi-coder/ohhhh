package com.nightwatch.stalker.server;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/** Finds spots around a player where the stalker can stand, preferring behind / out of sight. */
public final class StalkerSpawner {

    public static Optional<Vec3> findSpot(ServerLevel level, ServerPlayer player, double min, double max, boolean unseen) {
        RandomSource rand = level.random;
        Vec3 look = player.getLookAngle();
        Vec3 behind = new Vec3(-look.x, 0, -look.z);
        if (behind.lengthSqr() < 1.0E-4) behind = new Vec3(0, 0, -1);
        behind = behind.normalize();

        for (int attempt = 0; attempt < 40; attempt++) {
            double spread = attempt < 24 ? Math.toRadians(75) : Math.PI;   // first try behind, then anywhere
            double a = (rand.nextDouble() * 2 - 1) * spread;
            double cos = Math.cos(a), sin = Math.sin(a);
            double dx = behind.x * cos - behind.z * sin;
            double dz = behind.x * sin + behind.z * cos;
            double dist = min + rand.nextDouble() * Math.max(0.0, max - min);
            int bx = Mth.floor(player.getX() + dx * dist);
            int bz = Mth.floor(player.getZ() + dz * dist);
            BlockPos probe = new BlockPos(bx, player.getBlockY(), bz);
            if (!level.hasChunkAt(probe) || !level.getWorldBorder().isWithinBounds(probe)) continue;

            BlockPos feet = findStandable(level, bx, player.getBlockY(), bz);
            if (feet == null) continue;
            Vec3 spot = new Vec3(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
            if (unseen && isVisibleTo(level, player, spot)) continue;
            return Optional.of(spot);
        }
        return Optional.empty();
    }

    private static BlockPos findStandable(ServerLevel level, int x, int y0, int z) {
        for (int off = 0; off <= 12; off++) {
            for (int sign = 1; sign >= -1; sign -= 2) {
                if (off == 0 && sign == -1) continue;
                int y = y0 + off * sign;
                if (y <= level.getMinBuildHeight() + 1 || y >= level.getMaxBuildHeight() - 4) continue;
                BlockPos feet = new BlockPos(x, y, z);
                if (isStandable(level, feet)) return feet;
            }
        }
        return null;
    }

    private static boolean isStandable(ServerLevel level, BlockPos feet) {
        BlockPos below = feet.below();
        BlockState floor = level.getBlockState(below);
        if (!floor.isFaceSturdy(level, below, Direction.UP)) return false;
        if (!level.getFluidState(feet).isEmpty()) return false;
        for (int i = 0; i < 3; i++) {
            BlockPos p = feet.above(i);
            if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()) return false;
        }
        return true;
    }

    /** True if the spot is inside the player's field of view with a clear line of sight. */
    private static boolean isVisibleTo(ServerLevel level, ServerPlayer p, Vec3 spot) {
        Vec3 eye = p.getEyePosition();
        Vec3 target = spot.add(0, 1.6, 0);
        Vec3 to = target.subtract(eye).normalize();
        if (p.getLookAngle().normalize().dot(to) < 0.30) return false;   // outside FOV
        HitResult hit = level.clip(new ClipContext(eye, target, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        return hit.getType() == HitResult.Type.MISS;
    }

    private StalkerSpawner() {}
}
