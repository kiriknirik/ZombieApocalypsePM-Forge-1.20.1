package com.kiriknirik.zombieapocalypsepm.item;

import com.kiriknirik.zombieapocalypsepm.ZombieApocalypsePM;
import com.kiriknirik.zombieapocalypsepm.registry.ModItems;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ZombieApocalypsePM.MOD_ID)
public final class SilencerCraftingEvents {
    private SilencerCraftingEvents() {}

    @SubscribeEvent
    public static void preserveWeaponData(PlayerEvent.ItemCraftedEvent event) {
        ItemStack output = event.getCrafting();
        if (!(output.getItem() instanceof PMItem)
                && !(output.getItem() instanceof AK47Item)
                && !(output.getItem() instanceof AdditionalGunItem)) return;

        ItemStack weapon = ItemStack.EMPTY;
        String type = "";
        var grid = event.getInventory();
        for (int i = 0; i < grid.getContainerSize(); i++) {
            ItemStack ingredient = grid.getItem(i);
            if (ingredient.isEmpty()) continue;
            if (ingredient.is(ModItems.PISTOL_SILENCER.get())) type = "pistol";
            else if (ingredient.is(ModItems.AUTOMATIC_SILENCER.get())) type = "automatic";
            else if (ingredient.is(ModItems.RIFLE_SILENCER.get())) type = "rifle";
            else if (ingredient.getItem() instanceof PMItem || ingredient.getItem() instanceof AK47Item
                    || ingredient.getItem() instanceof AdditionalGunItem) weapon = ingredient;
        }
        if (weapon.isEmpty() || type.isEmpty()) return;
        output.setTag(weapon.hasTag() ? weapon.getTag().copy() : new net.minecraft.nbt.CompoundTag());
        output.getOrCreateTag().putString(SilencerItem.TAG, type);
    }
}