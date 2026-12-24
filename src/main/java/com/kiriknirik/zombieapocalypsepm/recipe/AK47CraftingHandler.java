package com.kiriknirik.zombieapocalypsepm.recipe;

import com.kiriknirik.zombieapocalypsepm.registry.ModItems;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class AK47CraftingHandler {
    private AK47CraftingHandler() {}

    @SubscribeEvent
    public static void onItemCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (!event.getCrafting().is(ModItems.AK47.get())) return;

        Container inventory = event.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(ModItems.WEAPON_PARTS.get())) {
                // Vanilla crafting already consumed one item from this stack.
                stack.shrink(49);
                break;
            }
        }
    }
}
