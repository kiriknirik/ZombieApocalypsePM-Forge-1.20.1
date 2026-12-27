package com.kiriknirik.zombieapocalypsepm.item;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.RandomSource;

import java.util.List;

public final class WeaponDurability {
    private static final String REPAIR_COUNT_TAG = "ZombieApocalypseWeaponRepairCount";
    private static final String DURABILITY_VERSION_TAG = "ZombieApocalypseWeaponDurabilityVersion";
    private static final int DURABILITY_VERSION = 3;
    public static final int MAX_REPAIRS = 6;
    private static final float DURABILITY_LOSS_PER_REPAIR = 0.15F;
    private static final int LOOT_MAX_WEAR_STEPS = 5;

    private WeaponDurability() {}

    public static boolean isWeapon(ItemStack stack) {
        return !stack.isEmpty() && (stack.getItem() instanceof PMItem
                || stack.getItem() instanceof AK47Item
                || stack.getItem() instanceof DoubleBarrelItem
                || stack.getItem() instanceof AdditionalGunItem);
    }

    /**
     * Version 2 stored randomized loot wear only in Damage and left the repair counter at zero.
     * Migrate those exact old loot tiers into the shared durability progression so they cannot
     * be repaired back to a higher tier. A weapon already carrying real repairs keeps that count.
     */
    public static int getRepairCount(ItemStack stack) {
        if (!isWeapon(stack)) return 0;

        var tag = stack.getOrCreateTag();
        int version = tag.getInt(DURABILITY_VERSION_TAG);
        int repairCount = tag.getInt(REPAIR_COUNT_TAG);
        if (version < DURABILITY_VERSION) {
            if (version == 2 && repairCount == 0) {
                repairCount = inferLegacyLootWearSteps(stack);
                tag.putInt(REPAIR_COUNT_TAG, repairCount);
            }
            tag.putInt(DURABILITY_VERSION_TAG, DURABILITY_VERSION);
        }
        return Math.max(0, Math.min(MAX_REPAIRS, tag.getInt(REPAIR_COUNT_TAG)));
    }

    private static int inferLegacyLootWearSteps(ItemStack stack) {
        if (!hasWeaponDurability(stack)) return 0;
        int damage = stack.getDamageValue();
        int lossPerTier = Math.max(1, Math.round(stack.getMaxDamage() * DURABILITY_LOSS_PER_REPAIR));
        for (int tier = 1; tier <= LOOT_MAX_WEAR_STEPS; tier++) {
            if (damage == lossPerTier * tier) return tier;
        }
        return 0;
    }

    /** True for mod firearms with a registered durability value, even if an old stack has Unbreakable NBT. */
    private static boolean hasWeaponDurability(ItemStack stack) {
        return isWeapon(stack) && stack.getMaxDamage() > 0;
    }

    /** Remove vanilla's Unbreakable override: mod firearms must always use their repair/durability system. */
    private static void clearUnbreakable(ItemStack stack) {
        if (stack.hasTag() && stack.getTag().getBoolean("Unbreakable")) {
            stack.getTag().remove("Unbreakable");
        }
    }

    /** The durability removed from the weapon's future capacity by one repair. */
    public static int getDurabilityLossPerRepair(ItemStack stack) {
        if (!hasWeaponDurability(stack)) return 0;
        return Math.max(1, Math.round(stack.getMaxDamage() * DURABILITY_LOSS_PER_REPAIR));
    }

    public static int getEffectiveMaxDurability(ItemStack stack) {
        if (!hasWeaponDurability(stack)) return 0;
        return getEffectiveMaxDurability(stack.getMaxDamage(), getRepairCount(stack));
    }

    private static int getEffectiveMaxDurability(int baseMax, int repairCount) {
        int lossPerRepair = Math.max(1, Math.round(baseMax * DURABILITY_LOSS_PER_REPAIR));
        int count = Math.max(0, Math.min(MAX_REPAIRS, repairCount));
        return Math.max(1, baseMax - lossPerRepair * count);
    }

    public static int getRepairsRemaining(ItemStack stack) {
        return Math.max(0, MAX_REPAIRS - getRepairCount(stack));
    }

    /**
     * Loot weapons spawn on the same durability progression as repaired weapons.
     * Their initial wear therefore advances the tier and reduces the remaining repair count.
     */
    public static void initializeLootCondition(ItemStack stack, RandomSource random) {
        if (!hasWeaponDurability(stack)) return;
        clearUnbreakable(stack);

        int wearRoll = random.nextInt(100);
        int priorWearSteps;
        if (wearRoll < 5) priorWearSteps = 0;       // 5%: pristine
        else if (wearRoll < 20) priorWearSteps = 1; // 15%
        else if (wearRoll < 40) priorWearSteps = 2; // 20%
        else if (wearRoll < 65) priorWearSteps = 3; // 25%
        else if (wearRoll < 85) priorWearSteps = 4; // 20%
        else priorWearSteps = 5;                    // 15%
        int baseMax = stack.getMaxDamage();
        int lossPerRepair = Math.max(1, Math.round(baseMax * DURABILITY_LOSS_PER_REPAIR));
        int remainingDurability = Math.max(1, baseMax - lossPerRepair * priorWearSteps);

        var tag = stack.getOrCreateTag();
        tag.putInt(REPAIR_COUNT_TAG, priorWearSteps);
        tag.putInt(DURABILITY_VERSION_TAG, DURABILITY_VERSION);
        // Loot wear is a starting tier, so subsequent repairs continue from the next lower tier.
        stack.setDamageValue(baseMax - remainingDurability);
    }

    public static boolean canAcceptForRepair(ItemStack stack) {
        return hasWeaponDurability(stack) && getRepairCount(stack) < MAX_REPAIRS;
    }

    /**
     * A repair restores the weapon to its next durability tier, regardless of its
     * current condition. Each repair permanently lowers the maximum capacity by 15%.
     */
    public static ItemStack createRepairResult(ItemStack weapon) {
        if (!canAcceptForRepair(weapon)) return ItemStack.EMPTY;

        int baseMax = weapon.getMaxDamage();
        int nextRepairCount = getRepairCount(weapon) + 1;
        int nextEffectiveMax = getEffectiveMaxDurability(baseMax, nextRepairCount);

        ItemStack repaired = weapon.copy();
        repaired.setDamageValue(baseMax - nextEffectiveMax);
        repaired.getOrCreateTag().putInt(REPAIR_COUNT_TAG, nextRepairCount);
        repaired.getOrCreateTag().putInt(DURABILITY_VERSION_TAG, DURABILITY_VERSION);
        return repaired;
    }

    public static boolean isBroken(ItemStack stack) {
        return hasWeaponDurability(stack)
                && stack.getDamageValue() >= stack.getMaxDamage();
    }

    public static boolean canFire(ItemStack stack, Player player) {
        if (!isBroken(stack)) return true;

        // A depleted weapon with repairs left stays in the inventory for the repair workbench.
        // Only a weapon that has used all six repairs is permanently discarded.
        if (!player.level().isClientSide && shouldDestroyBrokenWeapon(stack)) {
            destroyBrokenWeapon(stack, player);
        }
        return false;
    }

    /**
     * Applies one cartridge of wear.
     *
     * @return true only when this shot exhausts a weapon that has already used all six repairs.
     *         A depleted weapon with repairs remaining stays intact and can be repaired.
     */
    public static boolean applyShotWear(ItemStack stack) {
        if (!hasWeaponDurability(stack)) return false;
        clearUnbreakable(stack);

        int nextDamage = Math.min(stack.getMaxDamage(), stack.getDamageValue() + 1);
        stack.setDamageValue(nextDamage);
        return shouldDestroyBrokenWeapon(stack);
    }

    /** True when a zero-durability weapon has exhausted its full repair allowance. */
    public static boolean shouldDestroyBrokenWeapon(ItemStack stack) {
        return isBroken(stack) && getRepairCount(stack) >= MAX_REPAIRS;
    }

    /** One unit of wear per fired cartridge in every game mode. */
    public static void damageShot(ItemStack stack, Player player) {
        if (!hasWeaponDurability(stack)) return;

        // Creative-mode stacks can carry the vanilla Unbreakable flag. It suppresses
        // isDamageableItem(), so clear it before applying our own durability system.
        clearUnbreakable(stack);
        boolean permanentlyBroken = applyShotWear(stack);
        player.getInventory().setChanged();
        if (permanentlyBroken) {
            destroyBrokenWeapon(stack, player);
        }
        // Force the changed Damage NBT to the client, including in creative inventory.
        if (player.containerMenu != null) player.containerMenu.broadcastChanges();
    }

    private static void destroyBrokenWeapon(ItemStack stack, Player player) {
        if (player.getMainHandItem() == stack) {
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        } else if (player.getOffhandItem() == stack) {
            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        } else {
            stack.shrink(1);
        }
        player.getInventory().setChanged();
        player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_BREAK,
                net.minecraft.sounds.SoundSource.PLAYERS, 0.85F,
                0.9F + player.getRandom().nextFloat() * 0.2F);
        player.displayClientMessage(Component.translatable(
                "message.zombieapocalypsepm.weapon_broken"), true);
    }

    public static void appendTooltip(ItemStack stack, List<Component> tooltip) {
        if (!hasWeaponDurability(stack)) return;
        int remaining = Math.max(0, stack.getMaxDamage() - stack.getDamageValue());
        tooltip.add(Component.translatable("tooltip.zombieapocalypsepm.weapon_durability",
                remaining, getEffectiveMaxDurability(stack)));
        tooltip.add(Component.translatable("tooltip.zombieapocalypsepm.weapon_repairs_left",
                getRepairsRemaining(stack)));
    }
}
