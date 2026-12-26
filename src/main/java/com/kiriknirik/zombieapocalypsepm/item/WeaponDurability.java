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
    public static final int MAX_REPAIRS = 6;
    private static final double DURABILITY_LOSS_PER_REPAIR = 0.15D;
    private static final double REPAIR_AMOUNT = 0.25D;
    private static final int LOOT_MAX_PRIOR_REPAIRS = 3;

    private WeaponDurability() {}

    public static boolean isWeapon(ItemStack stack) {
        return !stack.isEmpty() && (stack.getItem() instanceof PMItem
                || stack.getItem() instanceof AK47Item
                || stack.getItem() instanceof DoubleBarrelItem
                || stack.getItem() instanceof AdditionalGunItem);
    }

    public static int getRepairCount(ItemStack stack) {
        if (!isWeapon(stack)) return 0;
        return Math.max(0, Math.min(MAX_REPAIRS,
                stack.getOrCreateTag().getInt(REPAIR_COUNT_TAG)));
    }

    public static int getEffectiveMaxDurability(ItemStack stack) {
        if (!isWeapon(stack) || !stack.isDamageableItem()) return 0;
        return getEffectiveMaxDurability(stack.getMaxDamage(), getRepairCount(stack));
    }

    private static int getEffectiveMaxDurability(int baseMax, int repairCount) {
        int minimum = Math.max(1, (int) Math.ceil(baseMax * 0.10D));
        int remainingFraction = Math.max(0, MAX_REPAIRS - repairCount);
        double fraction = 1.0D - DURABILITY_LOSS_PER_REPAIR * (MAX_REPAIRS - remainingFraction);
        int afterWear = (int) Math.round(baseMax * fraction);
        return Math.max(minimum, afterWear);
    }

    public static int getRepairsRemaining(ItemStack stack) {
        return Math.max(0, MAX_REPAIRS - getRepairCount(stack));
    }

    /**
     * Loot weapons have already been used/repaired between zero and three times.
     * For a 600-durability pistol this gives 600, 510, 420 or 330 shots remaining.
     * Other weapons scale by their own base durability, preserving the same repair count.
     */
    public static void initializeLootCondition(ItemStack stack, RandomSource random) {
        if (!isWeapon(stack) || !stack.isDamageableItem()) return;

        int priorRepairs = random.nextInt(LOOT_MAX_PRIOR_REPAIRS + 1);
        int baseMax = stack.getMaxDamage();
        int effectiveMax = getEffectiveMaxDurability(baseMax, priorRepairs);
        stack.getOrCreateTag().putInt(REPAIR_COUNT_TAG, priorRepairs);
        // DamageValue maps directly to remaining shots, while also driving the vanilla durability bar.
        stack.setDamageValue(baseMax - effectiveMax);
    }

    public static boolean canAcceptForRepair(ItemStack stack) {
        return isWeapon(stack) && stack.isDamageableItem()
                && getRepairCount(stack) < MAX_REPAIRS;
    }

    /** Returns a repaired copy, or EMPTY when the repair is exhausted or would not help. */
    public static ItemStack createRepairResult(ItemStack weapon) {
        if (!canAcceptForRepair(weapon) || !weapon.isDamaged()) return ItemStack.EMPTY;

        int baseMax = weapon.getMaxDamage();
        int oldDamage = weapon.getDamageValue();
        int nextRepairCount = getRepairCount(weapon) + 1;
        int nextEffectiveMax = getEffectiveMaxDurability(baseMax, nextRepairCount);
        int minimumDamageForNewLimit = baseMax - nextEffectiveMax;
        int restoredDamage = Math.max(0, oldDamage - Math.max(1, (int) Math.ceil(baseMax * REPAIR_AMOUNT)));
        int newDamage = Math.max(minimumDamageForNewLimit, restoredDamage);

        // Do not allow a repair to reduce the weapon's current remaining durability.
        if (newDamage >= oldDamage) return ItemStack.EMPTY;

        ItemStack repaired = weapon.copy();
        repaired.setDamageValue(newDamage);
        repaired.getOrCreateTag().putInt(REPAIR_COUNT_TAG, nextRepairCount);
        return repaired;
    }

    public static boolean isBroken(ItemStack stack) {
        return isWeapon(stack) && stack.isDamageableItem()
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
        if (!isWeapon(stack) || !stack.isDamageableItem()) return false;

        int nextDamage = Math.min(stack.getMaxDamage(), stack.getDamageValue() + 1);
        stack.setDamageValue(nextDamage);
        return shouldDestroyBrokenWeapon(stack);
    }

    /** True when a zero-durability weapon has exhausted its full repair allowance. */
    public static boolean shouldDestroyBrokenWeapon(ItemStack stack) {
        return isBroken(stack) && getRepairCount(stack) >= MAX_REPAIRS;
    }

    // Temporary test switch: creative players keep unlimited ammunition, but weapons wear normally.
    // Set to false to restore the previous creative-mode durability exemption after testing.
    private static final boolean DAMAGE_WEAPONS_IN_CREATIVE_FOR_TESTING = true;

    /** One unit of wear per fired cartridge. The weapon is removed only after its sixth repair. */
    public static void damageShot(ItemStack stack, Player player) {
        if ((!DAMAGE_WEAPONS_IN_CREATIVE_FOR_TESTING && player.getAbilities().instabuild)
                || !isWeapon(stack) || !stack.isDamageableItem()) return;

        boolean permanentlyBroken = applyShotWear(stack);
        player.getInventory().setChanged();
        if (permanentlyBroken) {
            destroyBrokenWeapon(stack, player);
        }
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
                SoundSource.PLAYERS, 0.85F, 0.9F + player.getRandom().nextFloat() * 0.2F);
        player.displayClientMessage(Component.translatable(
                "message.zombieapocalypsepm.weapon_broken"), true);
    }

    public static void appendTooltip(ItemStack stack, List<Component> tooltip) {
        if (!isWeapon(stack) || !stack.isDamageableItem()) return;
        int remaining = Math.max(0, stack.getMaxDamage() - stack.getDamageValue());
        tooltip.add(Component.translatable("tooltip.zombieapocalypsepm.weapon_durability",
                remaining, getEffectiveMaxDurability(stack)));
        tooltip.add(Component.translatable("tooltip.zombieapocalypsepm.weapon_repairs_left",
                getRepairsRemaining(stack)));
    }
}
