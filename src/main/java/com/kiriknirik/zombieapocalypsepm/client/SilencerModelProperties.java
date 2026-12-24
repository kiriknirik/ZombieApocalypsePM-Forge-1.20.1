package com.kiriknirik.zombieapocalypsepm.client;

import com.kiriknirik.zombieapocalypsepm.ZombieApocalypsePM;
import com.kiriknirik.zombieapocalypsepm.item.SilencerItem;
import com.kiriknirik.zombieapocalypsepm.registry.ModItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = ZombieApocalypsePM.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SilencerModelProperties {
    private SilencerModelProperties() {}

    @SubscribeEvent
    public static void register(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ResourceLocation property = new ResourceLocation(ZombieApocalypsePM.MOD_ID, "silenced");
            register(ModItems.PM.get(), property);
            register(ModItems.GLOCK_17.get(), property);
            register(ModItems.AK47.get(), property);
            register(ModItems.AKSU_74U.get(), property);
            register(ModItems.MP5.get(), property);
            register(ModItems.P90.get(), property);
            register(ModItems.VSS.get(), property);
            register(ModItems.M1_CARBINE.get(), property);
            register(ModItems.SKS.get(), property);
            register(ModItems.WINCHESTER_1894.get(), property);
            register(ModItems.NAGANT_M1895.get(), property);
            register(ModItems.COLT_PYTHON.get(), property);
            register(ModItems.BERETTA_92FS.get(), property);
            register(ModItems.APS.get(), property);
        });
    }

    private static void register(Item item, ResourceLocation property) {
        ItemProperties.register(item, property,
                (stack, level, entity, seed) -> SilencerItem.isInstalled(stack) ? 1.0F : 0.0F);
    }
}
