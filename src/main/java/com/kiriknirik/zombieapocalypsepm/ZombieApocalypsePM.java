package com.kiriknirik.zombieapocalypsepm;

import com.kiriknirik.zombieapocalypsepm.registry.ModItems;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(ZombieApocalypsePM.MOD_ID)
public final class ZombieApocalypsePM {
    public static final String MOD_ID = "zombieapocalypsepm";

    public ZombieApocalypsePM() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.register(modBus);
    }
}
