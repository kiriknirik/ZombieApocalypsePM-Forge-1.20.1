package com.kiriknirik.zombieapocalypsepm.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class WeaponDurability {
    private WeaponDurability() {}

    public static boolean isWeapon(ItemStack stack) {
        return !stack.isEmpty() && (stack.getItem() instanceof PMItem
                || stack.getItem() instanceof AK47Item
                || stack.getItem() instanceof DoubleBarrelItem
                || stack.getItem() instanceof AdditionalGunItem);
    }

    public static boolean isBroken(ItemStack stack) {
        return isWeapon(stack) && stack.isDamageableItem()
                && stack.getDamageValue() >= stack.getMaxDamage();
    }

    public static boolean canFire(ItemStack stack, Player player) {
        if (!isBroken(stack)) return true;
        if (!player.level().isClientSide) {
            player.displayClientMessage(Component.translatable(
                    "message.zombieapocalypsepm.weapon_broken"), true);
        }
        return false;
    }

    /** One unit of wear per fired cartridge. A broken weapon remains in the inventory. */
    public static void damageShot(ItemStack stack, Player player) {
        if (player.getAbilities().instabuild || !isWeapon(stack) || !stack.isDamageableItem()) return;
        int nextDamage = Math.min(stack.getMaxDamage(), stack.getDamageValue() + 1);
        stack.setDamageValue(nextDamage);
        player.getInventory().setChanged();
        if (nextDamage >= stack.getMaxDamage()) {
            player.displayClientMessage(Component.translatable(
                    "message.zombieapocalypsepm.weapon_broken"), true);
        }
    }

    public static void appendTooltip(ItemStack stack, List<Component> tooltip) {
        if (!isWeapon(stack) || !stack.isDamageableItem()) return;
        int remaining = Math.max(0, stack.getMaxDamage() - stack.getDamageValue());
        tooltip.add(Component.translatable("tooltip.zombieapocalypsepm.weapon_durability",
                remaining, stack.getMaxDamage()));
    }
}
