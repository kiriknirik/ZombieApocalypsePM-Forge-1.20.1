package com.kiriknirik.zombieapocalypsepm.registry;

import com.kiriknirik.zombieapocalypsepm.ZombieApocalypsePM;
import com.kiriknirik.zombieapocalypsepm.menu.RepairWorkbenchMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModMenus {
    private ModMenus() {}

    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, ZombieApocalypsePM.MOD_ID);

    public static final RegistryObject<MenuType<RepairWorkbenchMenu>> REPAIR_WORKBENCH =
            MENUS.register("repair_workbench", () -> IForgeMenuType.create(RepairWorkbenchMenu::new));

    public static void register(IEventBus bus) {
        MENUS.register(bus);
    }
}
