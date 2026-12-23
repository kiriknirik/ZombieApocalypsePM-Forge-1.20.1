package com.kiriknirik.zombieapocalypsepm.item;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Shared hit-location logic for firearms. A hit in the target's head zone deals double damage. */
public final class WeaponDamage {
    private static final float RIFLE_ARMOR_PENETRATION = 0.30F;
    private static final String PARTIAL_RIFLE_PENETRATION_TAG = "ZombieApocalypsePartialRiflePenetration";
    private static final String PARTIAL_RIFLE_ARMOR_MULTIPLIER_TAG = "ZombieApocalypsePartialRifleArmorMultiplier";

    private WeaponDamage() {}

    /** Applies player-attributed damage while partially bypassing the target's vanilla armor. */
    public static void hurtWithPartialArmorPenetration(LivingEntity target, Player shooter, float damage) {
        float armor = target.getArmorValue();
        var toughnessAttribute = target.getAttribute(Attributes.ARMOR_TOUGHNESS);
        float toughness = toughnessAttribute == null ? 0.0F : (float) toughnessAttribute.getValue();
        float effectiveArmor = Math.max(armor / 5.0F,
                armor - damage / (2.0F + toughness / 4.0F));
        effectiveArmor = Math.min(20.0F, effectiveArmor);
        float normalDamageMultiplier = Math.max(0.2F, 1.0F - effectiveArmor / 25.0F);

        target.getPersistentData().putBoolean(PARTIAL_RIFLE_PENETRATION_TAG, true);
        target.getPersistentData().putFloat(PARTIAL_RIFLE_ARMOR_MULTIPLIER_TAG, normalDamageMultiplier);
        try {
            target.hurt(target.level().damageSources().playerAttack(shooter), damage);
        } finally {
            target.getPersistentData().remove(PARTIAL_RIFLE_PENETRATION_TAG);
            target.getPersistentData().remove(PARTIAL_RIFLE_ARMOR_MULTIPLIER_TAG);
        }
    }

    /** LivingDamageEvent fires after armor reduction; restore 30% of the damage blocked by armor. */
    public static float applyPartialArmorPenetration(LivingEntity target, float finalDamage) {
        if (!target.getPersistentData().getBoolean(PARTIAL_RIFLE_PENETRATION_TAG)) return finalDamage;
        float normalMultiplier = target.getPersistentData().getFloat(PARTIAL_RIFLE_ARMOR_MULTIPLIER_TAG);
        if (normalMultiplier <= 0.0F) return finalDamage;
        float partialPenetrationMultiplier = normalMultiplier
                + (1.0F - normalMultiplier) * RIFLE_ARMOR_PENETRATION;
        return finalDamage * (partialPenetrationMultiplier / normalMultiplier);
    }

    public static boolean isHeadshot(LivingEntity target, Vec3 hitPoint) {
        double height = Math.max(0.001D, target.getBbHeight());
        double headBase = target.getEyeY() - height * 0.12D;
        double upperBodyLimit = target.getBoundingBox().minY + height * 0.74D;
        return hitPoint.y >= Math.max(headBase, upperBodyLimit);
    }

    public static void showHeadshot(ServerLevel level, Player shooter, Vec3 hitPoint) {
        level.sendParticles(ParticleTypes.CRIT, hitPoint.x, hitPoint.y, hitPoint.z,
                10, 0.12D, 0.16D, 0.12D, 0.08D);
    }
}
