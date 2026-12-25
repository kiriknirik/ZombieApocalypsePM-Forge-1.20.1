package com.kiriknirik.zombieapocalypsepm.item;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** A single-use card that permanently unlocks one military room. */
public final class MilitaryKeycardItem extends Item {
    public static final int MAX_USES = 1;
    /** Keeps already-generated five-charge cards from becoming unusable after the update. */
    public static final int LEGACY_MAX_DAMAGE = 5;

    public MilitaryKeycardItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        int remaining = MAX_USES;
        tooltip.add(Component.translatable(
                "tooltip.zombieapocalypsepm.military_keycard_charges", remaining, stack.getMaxDamage()));
        tooltip.add(Component.translatable("tooltip.zombieapocalypsepm.military_keycard_description"));
    }
}
