package com.kiriknirik.zombieapocalypsepm.item;

import com.kiriknirik.zombieapocalypsepm.ZombieApocalypsePM;
import com.kiriknirik.zombieapocalypsepm.registry.ModItems;
import com.kiriknirik.zombieapocalypsepm.menu.RepairWorkbenchMenu;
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
                helper.assertTrue(repairs == 0,
                        "Random loot wear must not consume any of the six repair uses: " + firearm);
                int loss = WeaponDurability.getDurabilityLossPerRepair(stack);
                int wear = stack.getDamageValue();
                helper.assertTrue(wear >= 0 && wear <= loss * 3 && wear % loss == 0,
                        "Loot wear must use one of the four expected starting conditions: " + firearm);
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


    @GameTest(template = "empty3x3x3", templateNamespace = "forge")
    public static void depletedWeaponsRemainRepairableUntilSixRepairs(GameTestHelper helper) {
        Item[] firearms = {
                ModItems.PM.get(), ModItems.DOUBLE_BARREL.get(), ModItems.AK47.get(),
                ModItems.AKSU_74U.get(), ModItems.P90.get(), ModItems.VSS.get(),
                ModItems.M1_CARBINE.get(), ModItems.SKS.get(), ModItems.WINCHESTER_1894.get(),
                ModItems.MP5.get(), ModItems.PP19_BIZON.get(), ModItems.SAIGA_12.get(),
                ModItems.MOSBERG_500.get(), ModItems.GLOCK_17.get(), ModItems.NAGANT_M1895.get(),
                ModItems.COLT_PYTHON.get(), ModItems.BERETTA_92FS.get(), ModItems.APS.get()
        };

        for (Item firearm : firearms) {
            ItemStack weapon = new ItemStack(firearm);

            for (int completedRepairs = 0; completedRepairs <= WeaponDurability.MAX_REPAIRS;
                 completedRepairs++) {
                boolean permanentBreakOnLastShot = false;
                int shots = 0;

                while (!WeaponDurability.isBroken(weapon) && shots <= weapon.getMaxDamage()) {
                    permanentBreakOnLastShot = WeaponDurability.applyShotWear(weapon);
                    shots++;
                }

                helper.assertTrue(WeaponDurability.isBroken(weapon),
                        "Weapon did not reach zero durability: " + firearm);
                helper.assertTrue(WeaponDurability.getRepairCount(weapon) == completedRepairs,
                        "Repair counter changed during firing: " + firearm);
                helper.assertTrue(permanentBreakOnLastShot == (completedRepairs == WeaponDurability.MAX_REPAIRS),
                        "Weapon was permanently broken at the wrong repair stage: " + firearm);
                helper.assertTrue(WeaponDurability.shouldDestroyBrokenWeapon(weapon)
                                == (completedRepairs == WeaponDurability.MAX_REPAIRS),
                        "Permanent-break rule does not match the six-repair limit: " + firearm);

                ItemStack repairPreview = RepairWorkbenchMenu.createResult(
                        weapon, new ItemStack(ModItems.WEAPON_PARTS.get()));

                if (completedRepairs < WeaponDurability.MAX_REPAIRS) {
                    helper.assertTrue(WeaponDurability.canAcceptForRepair(weapon),
                            "Depleted weapon with repairs left was rejected by the workbench: " + firearm);
                    helper.assertTrue(!repairPreview.isEmpty(),
                            "WorkBench did not offer a repair for a depleted weapon: " + firearm);
                    helper.assertTrue(WeaponDurability.getRepairCount(repairPreview) == completedRepairs + 1,
                            "Repair did not consume exactly one repair allowance: " + firearm);
                    helper.assertTrue(!WeaponDurability.isBroken(repairPreview),
                            "Repaired weapon remained unusable: " + firearm);
                    helper.assertTrue(repairPreview.getDamageValue() < repairPreview.getMaxDamage(),
                            "Repair did not restore any durability: " + firearm);
                    helper.assertTrue(repairPreview.getMaxDamage() - repairPreview.getDamageValue()
                                    == WeaponDurability.getEffectiveMaxDurability(repairPreview),
                            "Repair did not restore the exact next durability tier: " + firearm);
                    weapon = repairPreview;
                } else {
                    helper.assertTrue(!WeaponDurability.canAcceptForRepair(weapon),
                            "Weapon with six completed repairs was still accepted: " + firearm);
                    helper.assertTrue(repairPreview.isEmpty(),
                            "Workbench offered a seventh repair: " + firearm);
                }
            }
        }
        helper.succeed();
    }

    private static void assertCrateRewardHasLootWear(GameTestHelper helper, ItemStack reward) {
        if (!WeaponDurability.isWeapon(reward)) return; // Elite crate may award the AK component.
        int repairs = WeaponDurability.getRepairCount(reward);
        helper.assertTrue(repairs == 0,
                "Random crate wear must not consume any of the six repair uses: " + reward.getItem());
        int loss = WeaponDurability.getDurabilityLossPerRepair(reward);
        int wear = reward.getDamageValue();
        helper.assertTrue(wear >= 0 && wear <= loss * 3 && wear % loss == 0,
                "Crate weapon wear must use one of the four expected starting conditions: " + reward.getItem());
    }
}
