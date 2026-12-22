package com.kiriknirik.zombieapocalypsepm.item;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Shared hit-location logic for firearms. A hit in the target's head zone deals double damage. */
public final class WeaponDamage {
    private WeaponDamage() {}

    public static boolean isHeadshot(LivingEntity target, Vec3 hitPoint) {
        double height = Math.max(0.001D, target.getBbHeight());
        double headBase = target.getEyeY() - height * 0.12D;
        double upperBodyLimit = target.getBoundingBox().minY + height * 0.74D;
        return hitPoint.y >= Math.max(headBase, upperBodyLimit);
    }

    public static void showHeadshot(ServerLevel level, Player shooter, Vec3 hitPoint) {
        level.sendParticles(ParticleTypes.CRIT, hitPoint.x, hitPoint.y, hitPoint.z,
                10, 0.12D, 0.16D, 0.12D, 0.08D);
        shooter.displayClientMessage(
                Component.literal("§6КРИТИЧЕСКОЕ ПОПАДАНИЕ ×2"), true);
    }
}
