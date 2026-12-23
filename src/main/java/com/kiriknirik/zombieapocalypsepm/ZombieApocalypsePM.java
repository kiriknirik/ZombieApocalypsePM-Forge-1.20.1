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
 public static final String MOD_ID="zombieapocalypsepm";
 public ZombieApocalypsePM(){IEventBus b=FMLJavaModLoadingContext.get().getModEventBus();ModItems.register(b);ModNetwork.register();b.addListener(this::addCreative);}
 private void addCreative(BuildCreativeModeTabContentsEvent e){if(e.getTabKey()==CreativeModeTabs.COMBAT){
  e.accept(ModItems.PISTOL_SILENCER);e.accept(ModItems.AUTOMATIC_SILENCER);e.accept(ModItems.RIFLE_SILENCER);e.accept(ModItems.PM);e.accept(ModItems.PM_AMMO);e.accept(ModItems.DOUBLE_BARREL);e.accept(ModItems.SHOTGUN_SHELL);e.accept(ModItems.AK47);e.accept(ModItems.AK47_AMMO);
  e.accept(ModItems.MP5);e.accept(ModItems.MP5_AMMO);e.accept(ModItems.MP5_ARMOR_PIERCING_AMMO);e.accept(ModItems.AKSU_74U);e.accept(ModItems.AKSU_AMMO);e.accept(ModItems.MOSBERG_500);e.accept(ModItems.GLOCK_17);e.accept(ModItems.GLOCK_AMMO);
  e.accept(ModItems.P90);e.accept(ModItems.P90_AMMO);e.accept(ModItems.VSS);e.accept(ModItems.VSS_AMMO);e.accept(ModItems.M1_CARBINE);e.accept(ModItems.M1_CARBINE_AMMO);e.accept(ModItems.WINCHESTER_1894);e.accept(ModItems.WINCHESTER_AMMO);
 } else if(e.getTabKey()==CreativeModeTabs.SPAWN_EGGS){
  e.accept(ModItems.RUNNER_ZOMBIE_SPAWN_EGG);e.accept(ModItems.ARMORED_ZOMBIE_SPAWN_EGG);e.accept(ModItems.HEAVY_ZOMBIE_SPAWN_EGG);
 }}
}