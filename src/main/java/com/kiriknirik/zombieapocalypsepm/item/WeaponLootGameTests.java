package com.kiriknirik.zombieapocalypsepm.item;

import com.kiriknirik.zombieapocalypsepm.ZombieApocalypsePM;
import com.kiriknirik.zombieapocalypsepm.registry.ModItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

@GameTestHolder(ZombieApocalypsePM.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WeaponLootGameTests {
    private WeaponLootGameTests() {}

    @GameTest(template = "empty3x3x3", templateNamespace = "forge")
    public static void everyFirearmSupportsLootWear(GameTestHelper helper) {
        Item[] firearms = {
                ModItems.PM.get(), ModItems.DOUBLE_BARREL.get(), ModItems.AK47.get(),
                ModItems.AKSU_74U.get(), ModItems.P90.get(), ModItems.VSS.get(),
                ModItems.M1_CARBINE.get(), ModItems.SKS.get(), ModItems.WINCHESTER_1894.get(),
                ModItems.MP5.get(), ModItems.PP19_BIZON.get(), ModItems.SAIGA_12.get(),
                ModItems.MOSBERG_500.get(), ModItems.GLOCK_17.get(), ModItems.NAGANT_M1895.get(),
                ModItems.COLT_PYTHON.get(), ModItems.BERETTA_92FS.get(), ModItems.APS.get()
        };

        for (Item firearm : firearms) {
            ItemStack probe = new ItemStack(firearm);
            helper.assertTrue(WeaponDurability.isWeapon(probe),
                    "Firearm is missing from WeaponDurability: " + firearm);

            for (int seed = 0; seed < 64; seed++) {
                ItemStack stack = new ItemStack(firearm);
                WeaponDurability.initializeLootCondition(stack, RandomSource.create(seed));
                int repairs = WeaponDurability.getRepairCount(stack);
                helper.assertTrue(repairs >= 0 && repairs <= 3,
                        "Loot wear must represent zero to three prior repairs: " + firearm);
                int expectedMax = (int) Math.round(stack.getMaxDamage() * (1.0D - 0.15D * repairs));
                helper.assertTrue(stack.getMaxDamage() - stack.getDamageValue() == expectedMax,
                        "Loot durability does not match its repair history: " + firearm);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty3x3x3", templateNamespace = "forge")
    public static void ordinaryAndEliteCratesInitializeEveryWeaponReward(GameTestHelper helper) {
        for (int roll = 0; roll < 100; roll++) {
            assertCrateRewardHasLootWear(helper,
                    WeaponCrateItem.rollReward(roll, false, RandomSource.create(roll)));
            assertCrateRewardHasLootWear(helper,
                    WeaponCrateItem.rollReward(roll, true, RandomSource.create(1000L + roll)));
        }
        helper.succeed();
    }

    private static void assertCrateRewardHasLootWear(GameTestHelper helper, ItemStack reward) {
        if (!WeaponDurability.isWeapon(reward)) return; // Elite crate may award the AK component.
        int repairs = WeaponDurability.getRepairCount(reward);
        helper.assertTrue(repairs >= 0 && repairs <= 3,
                "Crate weapon must spawn with at most three prior repairs: " + reward.getItem());
        int expectedMax = (int) Math.round(reward.getMaxDamage() * (1.0D - 0.15D * repairs));
        helper.assertTrue(reward.getMaxDamage() - reward.getDamageValue() == expectedMax,
                "Crate reward durability does not match its repair count: " + reward.getItem());
    }
}
