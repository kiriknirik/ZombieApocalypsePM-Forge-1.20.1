package com.kiriknirik.zombieapocalypsepm.registry;

import com.kiriknirik.zombieapocalypsepm.ZombieApocalypsePM;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.minecraft.world.item.Item;

/**
 * Dedicated creative tab containing every item registered by this mod.
 * Items are discovered from the registry so future mod items appear here automatically.
 */
public final class ModCreativeTabs {
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ZombieApocalypsePM.MOD_ID);

    public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.zombieapocalypsepm.main"))
                    .icon(() -> new ItemStack(ModItems.AK47.get()))
                    .displayItems((parameters, output) -> ForgeRegistries.ITEMS.getValues().stream()
                            .filter(ModCreativeTabs::isModItem)
                            .forEach(output::accept))
                    .build());

    private ModCreativeTabs() {}

    private static boolean isModItem(Item item) {
        var key = ForgeRegistries.ITEMS.getKey(item);
        return key != null && ZombieApocalypsePM.MOD_ID.equals(key.getNamespace());
    }

    public static void register(IEventBus bus) {
        TABS.register(bus);
    }
}
