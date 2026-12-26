package com.kiriknirik.zombieapocalypsepm.item;

import com.kiriknirik.zombieapocalypsepm.ZombieApocalypsePM;
import com.kiriknirik.zombieapocalypsepm.registry.ModItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ZombieApocalypsePM.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CreativeWeaponWearGameTests {
    private CreativeWeaponWearGameTests() {}

    @GameTest(template = "empty3x3x3", templateNamespace = "forge")
    public static void everyFirearmLosesDurabilityInCreativeMode(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.getAbilities().instabuild = true;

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
            int before = weapon.getDamageValue();
            player.setItemInHand(InteractionHand.MAIN_HAND, weapon);

            WeaponDurability.damageShot(weapon, player);

            helper.assertTrue(weapon.getDamageValue() == before + 1,
                    "Creative-mode shot did not add exactly one durability damage: " + firearm);
            helper.assertTrue(player.getMainHandItem() == weapon,
                    "Weapon was unexpectedly removed after one creative-mode shot: " + firearm);
            helper.assertTrue(player.getAbilities().instabuild,
                    "Test player unexpectedly left creative mode.");
        }

        helper.succeed();
    }
}
