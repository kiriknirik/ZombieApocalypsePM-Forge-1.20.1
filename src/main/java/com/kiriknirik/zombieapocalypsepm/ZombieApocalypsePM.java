package com.kiriknirik.zombieapocalypsepm;

import com.kiriknirik.zombieapocalypsepm.network.ModNetwork;
import com.kiriknirik.zombieapocalypsepm.registry.ModCreativeTabs;
import com.kiriknirik.zombieapocalypsepm.registry.ModItems;
import com.kiriknirik.zombieapocalypsepm.registry.ModBlocks;
import com.kiriknirik.zombieapocalypsepm.registry.ModEntities;
import com.kiriknirik.zombieapocalypsepm.registry.ModRecipeSerializers;
import com.kiriknirik.zombieapocalypsepm.registry.ModBlockEntities;
import com.kiriknirik.zombieapocalypsepm.registry.ModMenus;
import com.kiriknirik.zombieapocalypsepm.recipe.AK47CraftingHandler;
import com.kiriknirik.zombieapocalypsepm.item.WeaponCrateItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(ZombieApocalypsePM.MOD_ID)
public final class ZombieApocalypsePM {
    public static final String MOD_ID = "zombieapocalypsepm";

    public ZombieApocalypsePM() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModBlocks.register(bus);
        ModBlockEntities.register(bus);
        ModMenus.register(bus);
        ModItems.register(bus);
        ModEntities.register(bus);
        ModRecipeSerializers.register(bus);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(AK47CraftingHandler.class);
        ModCreativeTabs.register(bus);
        ModNetwork.register();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(WeaponCrateItem.RouletteHandler.class);
        bus.addListener(this::addCreative);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        // Medical supplies are also available in the vanilla Food & Drinks tab.
        if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) {
            event.accept(ModItems.CANNED_FOOD);
            event.accept(ModItems.CAN_OPENER);
            event.accept(ModItems.BANDAGE);
            event.accept(ModItems.MEDKIT);
        } else if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(ModItems.PISTOL_SILENCER);
            event.accept(ModItems.AUTOMATIC_SILENCER);
            event.accept(ModItems.RIFLE_SILENCER);
            event.accept(ModItems.SIGNAL_FLARE);
            event.accept(ModItems.NOISE_LURE);
            event.accept(ModItems.CROWBAR);
            event.accept(ModItems.MACHETE);
            event.accept(ModItems.TACTICAL_VEST);
            event.accept(ModItems.MILITARY_HELMET);
            event.accept(ModItems.PM);
            event.accept(ModItems.PM_AMMO);
            event.accept(ModItems.DOUBLE_BARREL);
            event.accept(ModItems.SHOTGUN_SHELL);
            event.accept(ModItems.AK47);
            event.accept(ModItems.AK47_AMMO);
            event.accept(ModItems.MP5);
            event.accept(ModItems.MP5_AMMO);
            event.accept(ModItems.MP5_ARMOR_PIERCING_AMMO);
            event.accept(ModItems.PP19_BIZON);
            event.accept(ModItems.SAIGA_12);
            event.accept(ModItems.AKSU_74U);
            event.accept(ModItems.AKSU_AMMO);
            event.accept(ModItems.MOSBERG_500);
            event.accept(ModItems.GLOCK_17);
            event.accept(ModItems.GLOCK_AMMO);
            event.accept(ModItems.NAGANT_M1895);
            event.accept(ModItems.NAGANT_M1895_AMMO);
            event.accept(ModItems.COLT_PYTHON);
            event.accept(ModItems.COLT_PYTHON_AMMO);
            event.accept(ModItems.BERETTA_92FS);
            event.accept(ModItems.BERETTA_92FS_AMMO);
            event.accept(ModItems.P90);
            event.accept(ModItems.P90_AMMO);
            event.accept(ModItems.VSS);
            event.accept(ModItems.VSS_AMMO);
            event.accept(ModItems.M1_CARBINE);
            event.accept(ModItems.M1_CARBINE_AMMO);
            event.accept(ModItems.SKS);
            event.accept(ModItems.SKS_AMMO);
            event.accept(ModItems.WINCHESTER_1894);
            event.accept(ModItems.WINCHESTER_AMMO);
        } else if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(ModItems.REPAIR_WORKBENCH);
        } else if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(ModItems.RUNNER_ZOMBIE_SPAWN_EGG);
            event.accept(ModItems.ARMORED_ZOMBIE_SPAWN_EGG);
            event.accept(ModItems.HEAVY_ZOMBIE_SPAWN_EGG);
        }
    }
}
