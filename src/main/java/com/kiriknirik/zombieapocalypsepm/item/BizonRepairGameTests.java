package com.kiriknirik.zombieapocalypsepm.item;

import com.kiriknirik.zombieapocalypsepm.ZombieApocalypsePM;
import com.kiriknirik.zombieapocalypsepm.block.entity.RepairWorkbenchBlockEntity;
import com.kiriknirik.zombieapocalypsepm.menu.RepairWorkbenchMenu;
import com.kiriknirik.zombieapocalypsepm.registry.ModBlocks;
import com.kiriknirik.zombieapocalypsepm.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;

@GameTestHolder(ZombieApocalypsePM.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BizonRepairGameTests {
    private BizonRepairGameTests() {}

    @GameTest(template = "empty3x3x3", templateNamespace = "forge")
    public static void bizonCanBeRepairedThroughWorkbenchUntilSixRepairs(GameTestHelper helper) {
        BlockPos workbenchPos = new BlockPos(1, 1, 1);
        helper.setBlock(workbenchPos, ModBlocks.REPAIR_WORKBENCH.get());

        if (!(helper.getBlockEntity(helper.absolutePos(workbenchPos))
                instanceof RepairWorkbenchBlockEntity workbench)) {
            helper.fail("Repair workbench block entity was not created in the test world.");
            return;
        }

        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.getAbilities().instabuild = false;

        ItemStack bizon = new ItemStack(ModItems.PP19_BIZON.get());
        helper.assertTrue(WeaponDurability.isWeapon(bizon),
                "PP-19 Bizon is not recognized by the weapon durability system.");
        helper.assertTrue(bizon.getMaxDamage() == 1000,
                "PP-19 Bizon base durability changed unexpectedly.");

        player.setItemInHand(InteractionHand.MAIN_HAND, bizon);
        RepairWorkbenchMenu menu = new RepairWorkbenchMenu(1, player.getInventory(), workbench);

        for (int completedRepairs = 0; completedRepairs < WeaponDurability.MAX_REPAIRS;
             completedRepairs++) {
            int shots = 0;
            while (!WeaponDurability.isBroken(bizon) && shots < bizon.getMaxDamage() + 1) {
                WeaponDurability.damageShot(bizon, player);
                shots++;
            }

            helper.assertTrue(WeaponDurability.isBroken(bizon),
                    "Bizon did not reach zero durability before repair " + (completedRepairs + 1) + ".");
            helper.assertTrue(player.getMainHandItem().getItem() == ModItems.PP19_BIZON.get(),
                    "Bizon disappeared before all six repairs were used.");
            helper.assertTrue(WeaponDurability.getRepairCount(bizon) == completedRepairs,
                    "Bizon repair counter changed while firing.");
            helper.assertTrue(!WeaponDurability.canFire(bizon, player),
                    "A depleted Bizon must refuse to fire until repaired.");
            helper.assertTrue(player.getMainHandItem().getItem() == ModItems.PP19_BIZON.get(),
                    "Checking a depleted Bizon for firing destroyed it instead of preserving it.");

            // Move the depleted Bizon into the real workbench input slot and add one repair part.
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            workbench.setItem(0, bizon.copy());
            workbench.setItem(1, new ItemStack(ModItems.WEAPON_PARTS.get()));

            ItemStack output = menu.slots.get(2).getItem();
            helper.assertTrue(!output.isEmpty(),
                    "Workbench did not produce a repaired Bizon after break " + (completedRepairs + 1) + ".");
            helper.assertTrue(output.getItem() == ModItems.PP19_BIZON.get(),
                    "Workbench output was not a PP-19 Bizon.");
            helper.assertTrue(WeaponDurability.getRepairCount(output) == completedRepairs + 1,
                    "Workbench output did not increment the repair counter exactly once.");
            helper.assertTrue(!WeaponDurability.isBroken(output),
                    "Repaired Bizon was still broken.");
            helper.assertTrue(output.getDamageValue() < output.getMaxDamage(),
                    "Repair did not restore any Bizon durability.");

            // Exercise the output slot's real onTake callback: it must consume both input slots.
            bizon = output.copy();
            menu.slots.get(2).onTake(player, bizon.copy());
            helper.assertTrue(workbench.getItem(0).isEmpty(),
                    "Taking the repaired Bizon did not consume the weapon input.");
            helper.assertTrue(workbench.getItem(1).isEmpty(),
                    "Taking the repaired Bizon did not consume one weapon part.");

            player.setItemInHand(InteractionHand.MAIN_HAND, bizon);
        }

        // After the sixth repair, the Bizon must survive until its restored durability is exhausted.
        int finalShots = 0;
        while (!WeaponDurability.isBroken(bizon) && finalShots < bizon.getMaxDamage() + 1) {
            WeaponDurability.damageShot(bizon, player);
            finalShots++;
        }
        helper.assertTrue(WeaponDurability.isBroken(bizon),
                "Bizon did not break after its sixth repair.");
        helper.assertTrue(finalShots > 0,
                "Bizon received no usable durability after its sixth repair.");
        helper.assertTrue(player.getMainHandItem().isEmpty(),
                "Bizon was not permanently removed after exhausting durability following repair six.");
        helper.assertTrue(!WeaponDurability.canAcceptForRepair(bizon),
                "A seventh Bizon repair was incorrectly allowed.");

        // Verify the workbench also refuses the exhausted weapon and does not create another output.
        workbench.setItem(0, bizon.copy());
        workbench.setItem(1, new ItemStack(ModItems.WEAPON_PARTS.get()));
        helper.assertTrue(workbench.getItem(0).isEmpty(),
                "Workbench accepted a Bizon after all six repairs were used.");
        helper.assertTrue(menu.slots.get(2).getItem().isEmpty(),
                "Workbench created a seventh repair result.");

        helper.succeed();
    }
}
