package com.kiriknirik.zombieapocalypsepm;

import com.kiriknirik.zombieapocalypsepm.network.ModNetwork;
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
        ModNetwork.register();
        modBus.addListener(this::addCreative);
    }
    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(ModItems.PM);
            event.accept(ModItems.PM_AMMO);
            event.accept(ModItems.DOUBLE_BARREL);
            event.accept(ModItems.SHOTGUN_SHELL);
            event.accept(ModItems.AK47);
            event.accept(ModItems.AK47_AMMO);
        }
    }
}
