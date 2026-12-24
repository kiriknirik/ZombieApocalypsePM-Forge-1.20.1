package com.kiriknirik.zombieapocalypsepm.item;

import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Shared firearm damage, hit-location and partial armor-penetration logic. */
public final class WeaponDamage {
    public static final float SUBMACHINE_GUN_ARMOR_PENETRATION = 0.60F;
    public static final float SKS_ARMOR_PENETRATION = 0.45F;
    public static final float M1_CARBINE_ARMOR_PENETRATION = 0.40F;
    public static final float GLOCK_17_ARMOR_PENETRATION = 0.10F;
    public static final float BERETTA_92FS_ARMOR_PENETRATION = 0.125F;
    public static final float APS_ARMOR_PENETRATION = 0.20F;
    public static final float AKSU_74U_ARMOR_PENETRATION = 0.33F;
    public static final float WINCHESTER_1894_ARMOR_PENETRATION = 0.52F;

    private static final ResourceKey<DamageType> FIREARM_DAMAGE_TYPE = ResourceKey.create(
            Registries.DAMAGE_TYPE, new ResourceLocation("zombieapocalypsepm", "firearm"));
    private static final ResourceKey<DamageType> ARMOR_PIERCING_FIREARM_DAMAGE_TYPE = ResourceKey.create(
            Registries.DAMAGE_TYPE, new ResourceLocation("zombieapocalypsepm", "firearm_armor_piercing"));

    private static final String PARTIAL_ARMOR_PENETRATION_TAG = "ZombieApocalypsePartialRiflePenetration";
    private static final String PARTIAL_ARMOR_MULTIPLIER_TAG = "ZombieApocalypsePartialRifleArmorMultiplier";
    private static final String PARTIAL_ARMOR_PENETRATION_AMOUNT_TAG = "ZombieApocalypsePartialArmorPenetrationAmount";

    private WeaponDamage() {}

    /** Normal firearm damage bypasses Minecraft's generic hurt cooldown, but still respects armor. */
    public static DamageSource firearmDamageSource(Level level, Entity shooter) {
        Holder<DamageType> type = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(FIREARM_DAMAGE_TYPE);
        return new DamageSource(type, shooter);
    }

    /** Armor-piercing firearm damage also bypasses armor, preserving the MP5 AP round behavior. */
    public static DamageSource armorPiercingFirearmDamageSource(Level level, Entity shooter) {
        Holder<DamageType> type = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(ARMOR_PIERCING_FIREARM_DAMAGE_TYPE);
        return new DamageSource(type, shooter);
    }

    /** Applies player-attributed firearm damage while partially bypassing the target's vanilla armor. */
    public static void hurtWithPartialArmorPenetration(LivingEntity target, Player shooter,
                                                       float damage, float armorPenetration) {
        float armor = target.getArmorValue();
        var toughnessAttribute = target.getAttribute(Attributes.ARMOR_TOUGHNESS);
        float toughness = toughnessAttribute == null ? 0.0F : (float) toughnessAttribute.getValue();
        float effectiveArmor = Math.max(armor / 5.0F,
                armor - damage / (2.0F + toughness / 4.0F));
        effectiveArmor = Math.min(20.0F, effectiveArmor);
        float normalDamageMultiplier = Math.max(0.2F, 1.0F - effectiveArmor / 25.0F);
        float penetration = Math.max(0.0F, Math.min(1.0F, armorPenetration));

        target.getPersistentData().putBoolean(PARTIAL_ARMOR_PENETRATION_TAG, true);
        target.getPersistentData().putFloat(PARTIAL_ARMOR_MULTIPLIER_TAG, normalDamageMultiplier);
        target.getPersistentData().putFloat(PARTIAL_ARMOR_PENETRATION_AMOUNT_TAG, penetration);
        try {
            target.hurt(firearmDamageSource(target.level(), shooter), damage);
        } finally {
            target.getPersistentData().remove(PARTIAL_ARMOR_PENETRATION_TAG);
            target.getPersistentData().remove(PARTIAL_ARMOR_MULTIPLIER_TAG);
            target.getPersistentData().remove(PARTIAL_ARMOR_PENETRATION_AMOUNT_TAG);
        }
    }

    /** LivingDamageEvent fires after armor reduction; restore the configured share of blocked damage. */
    public static float applyPartialArmorPenetration(LivingEntity target, float finalDamage) {
        if (!target.getPersistentData().getBoolean(PARTIAL_ARMOR_PENETRATION_TAG)) return finalDamage;
        float normalMultiplier = target.getPersistentData().getFloat(PARTIAL_ARMOR_MULTIPLIER_TAG);
        if (normalMultiplier <= 0.0F) return finalDamage;
        float penetration = target.getPersistentData().getFloat(PARTIAL_ARMOR_PENETRATION_AMOUNT_TAG);
        float partialPenetrationMultiplier = normalMultiplier
                + (1.0F - normalMultiplier) * penetration;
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
