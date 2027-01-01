package com.kiriknirik.zombieapocalypsepm.registry;

import com.kiriknirik.zombieapocalypsepm.ZombieApocalypsePM;
import com.kiriknirik.zombieapocalypsepm.item.AdditionalGunItem;
import com.kiriknirik.zombieapocalypsepm.item.AK47Item;
import com.kiriknirik.zombieapocalypsepm.item.DoubleBarrelItem;
import com.kiriknirik.zombieapocalypsepm.item.MeleeWeaponItem;
import com.kiriknirik.zombieapocalypsepm.item.PMItem;
import com.kiriknirik.zombieapocalypsepm.item.ZombieVariantSpawnEggItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.Comparator;
import java.util.List;

/**
 * Dedicated creative tab containing every item registered by this mod.
 * Items are sorted into predictable categories; future items are included automatically.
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
                            .sorted(Comparator
                                    .comparingInt(ModCreativeTabs::getCategoryOrder)
                                    .thenComparing(ModCreativeTabs::getItemPath))
                            .forEach(output::accept))
                    .build());

    private ModCreativeTabs() {}

    private static boolean isModItem(Item item) {
        var key = ForgeRegistries.ITEMS.getKey(item);
        return key != null && ZombieApocalypsePM.MOD_ID.equals(key.getNamespace());
    }

    private static int getCategoryOrder(Item item) {
        String path = getItemPath(item);

        // All firearms first, followed by their ammunition.
        if (item instanceof PMItem || item instanceof AK47Item
                || item instanceof DoubleBarrelItem || item instanceof AdditionalGunItem
                || item instanceof MeleeWeaponItem) {
            return 0;
        }
        if (path.contains("ammo") || path.contains("shell") || path.contains("cartridge")) {
            return 1;
        }
        if (path.contains("silencer") || path.contains("suppressor") || path.contains("attachment")) {
            return 2;
        }
        if (path.equals("tactical_vest") || path.equals("military_helmet") || path.equals("chemical_suit")) {
            return 3;
        }
        if (path.equals("canned_food") || path.equals("can_opener")) {
            return 3;
        }
        if (path.contains("bandage") || path.contains("medkit")
                || path.contains("medical") || path.contains("first_aid")) {
            return 3;
        }
        if (item instanceof ZombieVariantSpawnEggItem || path.endsWith("_spawn_egg")) {
            return 4;
        }
        return 5;
    }

    private static String getItemPath(Item item) {
        var key = ForgeRegistries.ITEMS.getKey(item);
        return key == null ? "" : key.getPath();
    }

    public static void register(IEventBus bus) {
        TABS.register(bus);
    }
}
