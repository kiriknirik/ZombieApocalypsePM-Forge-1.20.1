package com.kiriknirik.zombieapocalypsepm.registry;
import com.kiriknirik.zombieapocalypsepm.ZombieApocalypsePM;
import com.kiriknirik.zombieapocalypsepm.item.*;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;
public final class ModItems {
 private ModItems(){}
 public static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,ZombieApocalypsePM.MOD_ID);
 public static final RegistryObject<Item> RUNNER_ZOMBIE_SPAWN_EGG=ITEMS.register("runner_zombie_spawn_egg",()->new ZombieVariantSpawnEggItem(ZombieVariantSpawnEggItem.Variant.RUNNER,0xD6A52A,0xF2D66D,new Item.Properties()));
 public static final RegistryObject<Item> ARMORED_ZOMBIE_SPAWN_EGG=ITEMS.register("armored_zombie_spawn_egg",()->new ZombieVariantSpawnEggItem(ZombieVariantSpawnEggItem.Variant.ARMORED,0x555B63,0xB9C0C8,new Item.Properties()));
 public static final RegistryObject<Item> HEAVY_ZOMBIE_SPAWN_EGG=ITEMS.register("heavy_zombie_spawn_egg",()->new ZombieVariantSpawnEggItem(ZombieVariantSpawnEggItem.Variant.HEAVY,0x4A1717,0xA52B24,new Item.Properties()));
 public static final RegistryObject<Item> PISTOL_SILENCER=ITEMS.register("pistol_silencer",()->new SilencerItem(new Item.Properties().stacksTo(16),SilencerItem.Type.PISTOL));
 public static final RegistryObject<Item> AUTOMATIC_SILENCER=ITEMS.register("automatic_silencer",()->new SilencerItem(new Item.Properties().stacksTo(16),SilencerItem.Type.AUTOMATIC));
 public static final RegistryObject<Item> RIFLE_SILENCER=ITEMS.register("rifle_silencer",()->new SilencerItem(new Item.Properties().stacksTo(16),SilencerItem.Type.RIFLE));
 public static final RegistryObject<Item> PM=ITEMS.register("pm",()->new PMItem(new Item.Properties().stacksTo(1)));
 public static final RegistryObject<Item> PM_AMMO=ITEMS.register("pm_ammo",()->new PMAmmoItem(new Item.Properties()));
 public static final RegistryObject<Item> DOUBLE_BARREL=ITEMS.register("double_barrel",()->new DoubleBarrelItem(new Item.Properties().stacksTo(1)));
 public static final RegistryObject<Item> SHOTGUN_SHELL=ITEMS.register("shotgun_shell",()->new ShotgunShellItem(new Item.Properties()));
 public static final RegistryObject<Item> AK47=ITEMS.register("ak47",()->new AK47Item(new Item.Properties().stacksTo(1)));
 public static final RegistryObject<Item> AK47_AMMO=ITEMS.register("ak47_ammo",()->new Item(new Item.Properties()));
 public static final RegistryObject<Item> AKSU_74U=ITEMS.register("aks_74u",()->new AdditionalGunItem(new Item.Properties().stacksTo(1),AdditionalGunItem.Kind.AKSU));
 public static final RegistryObject<Item> AKSU_AMMO=ITEMS.register("aks_74u_ammo",()->new Item(new Item.Properties()));
 public static final RegistryObject<Item> P90=ITEMS.register("p90",()->new AdditionalGunItem(new Item.Properties(),AdditionalGunItem.Kind.P90));
 public static final RegistryObject<Item> P90_AMMO=ITEMS.register("p90_ammo",()->new Item(new Item.Properties()));
 public static final RegistryObject<Item> VSS=ITEMS.register("vss",()->new AdditionalGunItem(new Item.Properties().stacksTo(1),AdditionalGunItem.Kind.VSS));
 public static final RegistryObject<Item> VSS_AMMO=ITEMS.register("vss_ammo",()->new Item(new Item.Properties()));
 public static final RegistryObject<Item> M1_CARBINE=ITEMS.register("m1_carbine",()->new AdditionalGunItem(new Item.Properties().stacksTo(1),AdditionalGunItem.Kind.M1_CARBINE));
 public static final RegistryObject<Item> M1_CARBINE_AMMO=ITEMS.register("m1_carbine_ammo",()->new Item(new Item.Properties()));
 public static final RegistryObject<Item> SKS=ITEMS.register("sks",()->new AdditionalGunItem(new Item.Properties().stacksTo(1),AdditionalGunItem.Kind.SKS));
 public static final RegistryObject<Item> SKS_AMMO=ITEMS.register("sks_ammo",()->new Item(new Item.Properties()));
 public static final RegistryObject<Item> WINCHESTER_1894=ITEMS.register("winchester_1894",()->new AdditionalGunItem(new Item.Properties().stacksTo(1),AdditionalGunItem.Kind.WINCHESTER));
 public static final RegistryObject<Item> WINCHESTER_AMMO=ITEMS.register("winchester_ammo",()->new Item(new Item.Properties()));
 public static final RegistryObject<Item> MP5=ITEMS.register("mp5",()->new AdditionalGunItem(new Item.Properties(),AdditionalGunItem.Kind.MP5));
 public static final RegistryObject<Item> MP5_AMMO=ITEMS.register("mp5_ammo",()->new Item(new Item.Properties()));
 public static final RegistryObject<Item> MP5_ARMOR_PIERCING_AMMO=ITEMS.register("mp5_armor_piercing_ammo",()->new Item(new Item.Properties()));
 public static final RegistryObject<Item> MOSBERG_500=ITEMS.register("mosberg_500",()->new AdditionalGunItem(new Item.Properties(),AdditionalGunItem.Kind.MOSBERG));
 public static final RegistryObject<Item> GLOCK_17=ITEMS.register("glock_17",()->new AdditionalGunItem(new Item.Properties(),AdditionalGunItem.Kind.GLOCK));
 public static final RegistryObject<Item> GLOCK_AMMO=ITEMS.register("glock_ammo",()->new Item(new Item.Properties()));
 public static final RegistryObject<Item> SIGNAL_FLARE=ITEMS.register("signal_flare",()->new ThrownUtilityItem(new Item.Properties().stacksTo(8),ThrownUtilityItem.Type.SIGNAL_FLARE));
 public static final RegistryObject<Item> NOISE_LURE=ITEMS.register("noise_lure",()->new ThrownUtilityItem(new Item.Properties().stacksTo(8),ThrownUtilityItem.Type.NOISE_LURE));
 public static final RegistryObject<Item> BANDAGE=ITEMS.register("bandage",()->new MedicalSupplyItem(new Item.Properties().stacksTo(16),MedicalSupplyItem.Type.BANDAGE));
 public static final RegistryObject<Item> MEDKIT=ITEMS.register("medkit",()->new MedicalSupplyItem(new Item.Properties().stacksTo(8),MedicalSupplyItem.Type.MEDKIT));
 public static final RegistryObject<Item> DOSIMETER=ITEMS.register("dosimeter",()->new MetroGearItems.Dosimeter(new Item.Properties()));
 public static final RegistryObject<Item> CHEMICAL_SUIT=ITEMS.register("chemical_suit",()->new MetroGearItems.ChemicalSuit(new Item.Properties()));
 public static final RegistryObject<Item> ANTIRAD=ITEMS.register("antirad",()->new MetroGearItems.Antirad(new Item.Properties()));
 public static void register(IEventBus bus){ITEMS.register(bus);}
}
