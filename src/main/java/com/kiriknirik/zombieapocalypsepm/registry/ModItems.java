package com.kiriknirik.zombieapocalypsepm.registry;
import com.kiriknirik.zombieapocalypsepm.ZombieApocalypsePM;
import com.kiriknirik.zombieapocalypsepm.item.PMAmmoItem;
import com.kiriknirik.zombieapocalypsepm.item.PMItem;
import com.kiriknirik.zombieapocalypsepm.item.DoubleBarrelItem;
import com.kiriknirik.zombieapocalypsepm.item.ShotgunShellItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    private ModItems() {}
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(
            ForgeRegistries.ITEMS, ZombieApocalypsePM.MOD_ID);
    public static final RegistryObject<Item> PM = ITEMS.register("pm",
            () -> new PMItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> PM_AMMO = ITEMS.register("pm_ammo",
            () -> new PMAmmoItem(new Item.Properties()));
    public static final RegistryObject<Item> DOUBLE_BARREL = ITEMS.register("double_barrel",
            () -> new DoubleBarrelItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> SHOTGUN_SHELL = ITEMS.register("shotgun_shell",
            () -> new ShotgunShellItem(new Item.Properties()));
    public static void register(IEventBus modBus) { ITEMS.register(modBus); }
}