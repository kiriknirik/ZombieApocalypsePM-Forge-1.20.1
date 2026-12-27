package com.kiriknirik.zombieapocalypsepm.item;

import com.kiriknirik.zombieapocalypsepm.ZombieApocalypsePM;
import com.kiriknirik.zombieapocalypsepm.block.entity.RepairWorkbenchBlockEntity;
import com.kiriknirik.zombieapocalypsepm.menu.RepairWorkbenchMenu;
import com.kiriknirik.zombieapocalypsepm.registry.ModBlocks;
import com.kiriknirik.zombieapocalypsepm.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.RandomSource;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;

@GameTestHolder(ZombieApocalypsePM.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BizonRepairGameTests {
    private BizonRepairGameTests() {}

    @GameTest(template = "empty3x3x3", templateNamespace = "zombieapocalypsepm")
    public static void everyFirearmCanBeRepairedThroughWorkbenchUntilSixRepairs(GameTestHelper helper) {
        BlockPos workbenchPos = new BlockPos(1, 1, 1);
        helper.setBlock(workbenchPos, ModBlocks.REPAIR_WORKBENCH.get());

        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(workbenchPos))
                instanceof RepairWorkbenchBlockEntity workbench)) {
            helper.fail("Repair workbench block entity was not created in the test world.");
            return;
        }

        Player player = helper.makeMockPlayer();
        player.getAbilities().instabuild = false;
        RepairWorkbenchMenu menu = new RepairWorkbenchMenu(1, player.getInventory(), workbench);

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
            int baseDurability = weapon.getMaxDamage();

            helper.assertTrue(WeaponDurability.isWeapon(weapon),
                    "Firearm is not recognized by the durability system: " + firearm);
            helper.assertTrue(baseDurability > 0,
                    "Firearm has no durability configured: " + firearm);

            player.setItemInHand(InteractionHand.MAIN_HAND, weapon);

            // Exercise the real block entity, menu slots, result preview and output-slot take callback.
            for (int repairsCompleted = 0; repairsCompleted < WeaponDurability.MAX_REPAIRS;
                 repairsCompleted++) {
                int expectedShots = WeaponDurability.getEffectiveMaxDurability(weapon);
                int shots = 0;

                // Fire one cartridge at a time from a full tier until the weapon is depleted.
                while (!WeaponDurability.isBroken(weapon) && shots <= expectedShots) {
                    WeaponDurability.damageShot(weapon, player);
                    shots++;
                }

                helper.assertTrue(WeaponDurability.isBroken(weapon),
                        "Weapon did not reach zero durability: " + firearm);
                helper.assertTrue(shots == expectedShots,
                        "Unexpected shots before break for " + firearm + " after "
                                + repairsCompleted + " repairs. Expected " + expectedShots + ", got " + shots + ".");
                helper.assertTrue(player.getMainHandItem().getItem() == firearm,
                        "Weapon disappeared before the sixth repair: " + firearm);
                helper.assertTrue(WeaponDurability.getRepairCount(weapon) == repairsCompleted,
                        "Repair counter changed while firing: " + firearm);
                helper.assertTrue(!WeaponDurability.canFire(weapon, player),
                        "A depleted weapon must not fire before repair: " + firearm);
                helper.assertTrue(player.getMainHandItem().getItem() == firearm,
                        "Checking a repairable broken weapon destroyed it: " + firearm);

                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                workbench.setItem(0, weapon.copy());
                workbench.setItem(1, new ItemStack(ModItems.WEAPON_PARTS.get()));

                ItemStack output = menu.slots.get(2).getItem().copy();
                helper.assertTrue(!output.isEmpty(),
                        "Workbench produced no repair result for " + firearm
                                + " at repair " + (repairsCompleted + 1) + ".");
                helper.assertTrue(output.getItem() == firearm,
                        "Workbench returned the wrong item for " + firearm);
                helper.assertTrue(WeaponDurability.getRepairCount(output) == repairsCompleted + 1,
                        "Repair counter did not increase exactly once: " + firearm);
                helper.assertTrue(!WeaponDurability.isBroken(output),
                        "Repaired weapon remained broken: " + firearm);

                int expectedRestoredShots = WeaponDurability.getEffectiveMaxDurability(output);
                int actualRestoredShots = output.getMaxDamage() - output.getDamageValue();
                helper.assertTrue(actualRestoredShots == expectedRestoredShots,
                        "Wrong restored durability for " + firearm + " after repair "
                                + (repairsCompleted + 1) + ". Expected " + expectedRestoredShots
                                + ", got " + actualRestoredShots + ".");

                // Taking the preview must consume exactly one weapon and one repair part.
                menu.slots.get(2).onTake(player, output.copy());
                helper.assertTrue(workbench.getItem(0).isEmpty(),
                        "Taking repaired output did not consume weapon input: " + firearm);
                helper.assertTrue(workbench.getItem(1).isEmpty(),
                        "Taking repaired output did not consume one repair part: " + firearm);

                weapon = output;
                player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
            }

            // After repair six, only 10% of base durability remains; then it is permanently destroyed.
            int finalExpectedShots = WeaponDurability.getEffectiveMaxDurability(weapon);
            int finalShots = 0;
            while (!WeaponDurability.isBroken(weapon) && finalShots <= baseDurability) {
                WeaponDurability.damageShot(weapon, player);
                finalShots++;
            }
            helper.assertTrue(WeaponDurability.isBroken(weapon),
                    "Weapon did not reach zero after its sixth repair: " + firearm);
            helper.assertTrue(finalShots == finalExpectedShots,
                    "Wrong final durability after sixth repair for " + firearm
                            + ". Expected " + finalExpectedShots + ", got " + finalShots + ".");
            helper.assertTrue(player.getMainHandItem().isEmpty(),
                    "Weapon was not destroyed after exhausting durability following repair six: " + firearm);
            helper.assertTrue(!WeaponDurability.canAcceptForRepair(weapon),
                    "A seventh repair was allowed: " + firearm);

            // The real workbench must reject a weapon whose six repairs have been consumed.
            workbench.setItem(0, weapon.copy());
            workbench.setItem(1, new ItemStack(ModItems.WEAPON_PARTS.get()));
            helper.assertTrue(workbench.getItem(0).isEmpty(),
                    "Workbench accepted a weapon after all six repairs: " + firearm);
            helper.assertTrue(menu.slots.get(2).getItem().isEmpty(),
                    "Workbench created a seventh repair result: " + firearm);
            workbench.clearContent();
        }

        helper.succeed();
    }

    @GameTest(template = "empty3x3x3", templateNamespace = "zombieapocalypsepm")
    public static void fullAndPartiallyUsedWeaponsCanBothBeRepaired(GameTestHelper helper) {
        BlockPos workbenchPos = new BlockPos(1, 1, 1);
        helper.setBlock(workbenchPos, ModBlocks.REPAIR_WORKBENCH.get());
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(workbenchPos))
                instanceof RepairWorkbenchBlockEntity workbench)) {
            helper.fail("Repair workbench block entity was not created in the test world.");
            return;
        }

        Player player = helper.makeMockPlayer();
        RepairWorkbenchMenu menu = new RepairWorkbenchMenu(2, player.getInventory(), workbench);
        Item[] firearms = {
                ModItems.PM.get(), ModItems.DOUBLE_BARREL.get(), ModItems.AK47.get(),
                ModItems.AKSU_74U.get(), ModItems.P90.get(), ModItems.VSS.get(),
                ModItems.M1_CARBINE.get(), ModItems.SKS.get(), ModItems.WINCHESTER_1894.get(),
                ModItems.MP5.get(), ModItems.PP19_BIZON.get(), ModItems.SAIGA_12.get(),
                ModItems.MOSBERG_500.get(), ModItems.GLOCK_17.get(), ModItems.NAGANT_M1895.get(),
                ModItems.COLT_PYTHON.get(), ModItems.BERETTA_92FS.get(), ModItems.APS.get()
        };

        for (Item firearm : firearms) {
            ItemStack pristine = new ItemStack(firearm);
            helper.assertTrue(!pristine.isDamaged(),
                    "Test weapon should begin fully intact: " + firearm);
            workbench.setItem(0, pristine);
            workbench.setItem(1, new ItemStack(ModItems.WEAPON_PARTS.get()));

            ItemStack firstRepair = menu.slots.get(2).getItem().copy();
            helper.assertTrue(!firstRepair.isEmpty(),
                    "Workbench refused to repair a fully intact weapon: " + firearm);
            helper.assertTrue(WeaponDurability.getRepairCount(firstRepair) == 1,
                    "Repairing an intact weapon did not consume exactly one repair: " + firearm);
            helper.assertTrue(firstRepair.getMaxDamage() - firstRepair.getDamageValue()
                            == WeaponDurability.getEffectiveMaxDurability(firstRepair),
                    "Intact weapon did not receive the first durability tier: " + firearm);
            menu.slots.get(2).onTake(player, firstRepair.copy());
            helper.assertTrue(workbench.getItem(0).isEmpty() && workbench.getItem(1).isEmpty(),
                    "Intact weapon repair did not consume its two inputs: " + firearm);

            ItemStack partiallyUsed = firstRepair.copy();
            partiallyUsed.setDamageValue(partiallyUsed.getDamageValue()
                    + Math.max(1, partiallyUsed.getMaxDamage() / 3));
            helper.assertTrue(!WeaponDurability.isBroken(partiallyUsed),
                    "Partial-wear test accidentally broke the weapon: " + firearm);
            workbench.setItem(0, partiallyUsed);
            workbench.setItem(1, new ItemStack(ModItems.WEAPON_PARTS.get()));

            ItemStack secondRepair = menu.slots.get(2).getItem().copy();
            helper.assertTrue(!secondRepair.isEmpty(),
                    "Workbench refused to repair a partially used weapon: " + firearm);
            helper.assertTrue(WeaponDurability.getRepairCount(secondRepair) == 2,
                    "Repairing a partially used weapon did not consume one repair: " + firearm);
            helper.assertTrue(secondRepair.getMaxDamage() - secondRepair.getDamageValue()
                            == WeaponDurability.getEffectiveMaxDurability(secondRepair),
                    "Partially used weapon did not receive the second durability tier: " + firearm);
            menu.slots.get(2).onTake(player, secondRepair.copy());
            helper.assertTrue(workbench.getItem(0).isEmpty() && workbench.getItem(1).isEmpty(),
                    "Partial-wear repair did not consume its two inputs: " + firearm);
            workbench.clearContent();
        }

        helper.succeed();
    }
    @GameTest(template = "empty3x3x3", templateNamespace = "zombieapocalypsepm")
    public static void lootWearContinuesAtTheNextLowerRepairTierForEveryFirearm(GameTestHelper helper) {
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
            int base = weapon.getMaxDamage();
            int loss = WeaponDurability.getDurabilityLossPerRepair(weapon);

            // Simulate a version-2 loot weapon that spawned three tiers worn (e.g. Bizon: 550/1000).
            weapon.setDamageValue(loss * 3);
            weapon.getOrCreateTag().putInt("ZombieApocalypseWeaponRepairCount", 0);
            weapon.getOrCreateTag().putInt("ZombieApocalypseWeaponDurabilityVersion", 2);

            helper.assertTrue(WeaponDurability.getRepairCount(weapon) == 3,
                    "Legacy loot wear was not migrated into tier 3 for " + firearm);
            ItemStack repaired = WeaponDurability.createRepairResult(weapon);
            helper.assertTrue(!repaired.isEmpty(),
                    "Workbench could not repair legacy worn loot for " + firearm);
            helper.assertTrue(WeaponDurability.getRepairCount(repaired) == 4,
                    "Repair did not advance legacy tier 3 to tier 4 for " + firearm);
            helper.assertTrue(repaired.getMaxDamage() - repaired.getDamageValue() == base - loss * 4,
                    "Legacy worn weapon repaired to the wrong higher/lower tier for " + firearm
                            + ". Expected " + (base - loss * 4) + ".");
        }

        helper.succeed();
    }

    @GameTest(template = "empty3x3x3", templateNamespace = "zombieapocalypsepm")
    public static void newlyGeneratedLootStoresItsInitialWearTier(GameTestHelper helper) {
        Item[] firearms = {
                ModItems.PM.get(), ModItems.DOUBLE_BARREL.get(), ModItems.AK47.get(),
                ModItems.AKSU_74U.get(), ModItems.P90.get(), ModItems.VSS.get(),
                ModItems.M1_CARBINE.get(), ModItems.SKS.get(), ModItems.WINCHESTER_1894.get(),
                ModItems.MP5.get(), ModItems.PP19_BIZON.get(), ModItems.SAIGA_12.get(),
                ModItems.MOSBERG_500.get(), ModItems.GLOCK_17.get(), ModItems.NAGANT_M1895.get(),
                ModItems.COLT_PYTHON.get(), ModItems.BERETTA_92FS.get(), ModItems.APS.get()
        };
        RandomSource random = RandomSource.create(12345L);

        for (Item firearm : firearms) {
            ItemStack weapon = new ItemStack(firearm);
            WeaponDurability.initializeLootCondition(weapon, random);
            int tier = WeaponDurability.getRepairCount(weapon);
            int remaining = weapon.getMaxDamage() - weapon.getDamageValue();

            helper.assertTrue(tier >= 0 && tier <= 5,
                    "New loot weapon received an invalid starting tier: " + firearm);
            helper.assertTrue(remaining == WeaponDurability.getEffectiveMaxDurability(weapon),
                    "New loot weapon's damage does not match its starting tier: " + firearm);
            if (tier < WeaponDurability.MAX_REPAIRS) {
                ItemStack repaired = WeaponDurability.createRepairResult(weapon);
                helper.assertTrue(!repaired.isEmpty()
                                && WeaponDurability.getRepairCount(repaired) == tier + 1
                                && repaired.getMaxDamage() - repaired.getDamageValue()
                                == WeaponDurability.getEffectiveMaxDurability(repaired),
                        "Repair did not continue to the next lower tier for " + firearm);
            }
        }

        helper.succeed();
    }

    @GameTest(template = "empty3x3x3", templateNamespace = "zombieapocalypsepm")
    public static void lootWearDistributionMatchesFiveFifteenTwentyTwentyFiveTwentyTwentyFifteen(GameTestHelper helper) {
        final int sampleSize = 100_000;
        final int[] counts = new int[6];
        RandomSource random = RandomSource.create(0x5EEDL);

        for (int i = 0; i < sampleSize; i++) {
            ItemStack weapon = new ItemStack(ModItems.PM.get());
            WeaponDurability.initializeLootCondition(weapon, random);
            int tier = WeaponDurability.getRepairCount(weapon);
            helper.assertTrue(tier >= 0 && tier < counts.length,
                    "Loot generator produced an invalid wear tier: " + tier);
            counts[tier]++;
            helper.assertTrue(weapon.getMaxDamage() - weapon.getDamageValue()
                            == WeaponDurability.getEffectiveMaxDurability(weapon),
                    "Loot weapon durability does not match its generated wear tier.");
        }

        double[] expectedPercent = {5.0, 15.0, 20.0, 25.0, 20.0, 15.0};
        for (int tier = 0; tier < counts.length; tier++) {
            double actualPercent = counts[tier] * 100.0 / sampleSize;
            double tolerance = expectedPercent[tier] * 0.04;
            helper.assertTrue(Math.abs(actualPercent - expectedPercent[tier]) <= tolerance,
                    "Loot wear probability for tier " + tier + " was " + actualPercent
                            + "%; expected " + expectedPercent[tier] + "% +/- " + tolerance + "%.");
        }

        helper.succeed();
    }

}
