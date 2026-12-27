package com.kiriknirik.zombieapocalypsepm.item;

import com.kiriknirik.zombieapocalypsepm.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class CannedFoodItem extends Item {
    private static final FoodProperties FOOD = new FoodProperties.Builder()
            .nutrition(4)
            .saturationMod(0.3F)
            .build();

    public CannedFoodItem(Properties properties) {
        super(properties.food(FOOD));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!player.getInventory().contains(new ItemStack(ModItems.CAN_OPENER.get()))) {
            if (!level.isClientSide) {
                player.displayClientMessage(
                        Component.translatable("message.zombieapocalypsepm.need_can_opener"), true);
            }
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }
        return super.use(level, player, hand);
    }
}
