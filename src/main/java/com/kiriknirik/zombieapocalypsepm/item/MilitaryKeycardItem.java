package com.kiriknirik.zombieapocalypsepm.item;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** A five-charge card used to permanently unlock five military rooms. */
public final class MilitaryKeycardItem extends Item {
    public static final int MAX_USES = 5;

    public MilitaryKeycardItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        int remaining = Math.max(0, stack.getMaxDamage() - stack.getDamageValue());
        tooltip.add(Component.translatable(
                "tooltip.zombieapocalypsepm.military_keycard_charges", remaining, stack.getMaxDamage()));
        tooltip.add(Component.translatable("tooltip.zombieapocalypsepm.military_keycard_description"));
    }
}
