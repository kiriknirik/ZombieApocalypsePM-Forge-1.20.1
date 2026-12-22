package com.kiriknirik.zombieapocalypsepm;

import com.kiriknirik.zombieapocalypsepm.registry.ModItems;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(ZombieApocalypsePM.MOD_ID)
public final class ZombieApocalypsePM {
    public static final String MOD_ID = "zombieapocalypsepm";

    public ZombieApocalypsePM() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.register(modBus);
        // Put the pistol in the Combat tab. Items in creative tabs are also
        // indexed by the Search tab, so typing "ПМ" or "pm" finds it.
        modBus.addListener(this::addCreative);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(ModItems.PM);
        }
    }
}
