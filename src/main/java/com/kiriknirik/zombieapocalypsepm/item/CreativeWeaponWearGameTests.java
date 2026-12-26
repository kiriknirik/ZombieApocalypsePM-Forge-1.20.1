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

    private static Item[] firearms() {
        return new Item[] {
                ModItems.PM.get(), ModItems.DOUBLE_BARREL.get(), ModItems.AK47.get(),
                ModItems.AKSU_74U.get(), ModItems.P90.get(), ModItems.VSS.get(),
                ModItems.M1_CARBINE.get(), ModItems.SKS.get(), ModItems.WINCHESTER_1894.get(),
                ModItems.MP5.get(), ModItems.PP19_BIZON.get(), ModItems.SAIGA_12.get(),
                ModItems.MOSBERG_500.get(), ModItems.GLOCK_17.get(), ModItems.NAGANT_M1895.get(),
                ModItems.COLT_PYTHON.get(), ModItems.BERETTA_92FS.get(), ModItems.APS.get()
        };
    }

    @GameTest(template = "empty3x3x3", templateNamespace = "zombieapocalypsepm")
    public static void everyFirearmKeepsLoadedAmmoAndLosesDurabilityInCreative(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.getAbilities().instabuild = true;

        for (Item firearm : firearms()) {
            ItemStack weapon = new ItemStack(firearm);
            setTestAmmo(weapon, 1);
            prepareWeapon(weapon);
            player.setItemInHand(InteractionHand.MAIN_HAND, weapon);

            int beforeDamage = weapon.getDamageValue();
            int beforeAmmo = getTestAmmo(weapon);
            firearm.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);

            helper.assertTrue(weapon.getDamageValue() == beforeDamage + 1,
                    "Actual creative shot did not damage the weapon: " + firearm);
            helper.assertTrue(getTestAmmo(weapon) == beforeAmmo && beforeAmmo == 1,
                    "Creative shot consumed the last loaded cartridge: " + firearm);
            helper.assertTrue(player.getAbilities().instabuild,
                    "Test player unexpectedly left creative mode.");
        }

        helper.succeed();
    }

    @GameTest(template = "empty3x3x3", templateNamespace = "zombieapocalypsepm")
    public static void creativeWeaponsIgnoreAndClearVanillaUnbreakableFlag(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.getAbilities().instabuild = true;

        for (Item firearm : firearms()) {
            ItemStack weapon = new ItemStack(firearm);
            setTestAmmo(weapon, 2);
            prepareWeapon(weapon);
            weapon.getOrCreateTag().putBoolean("Unbreakable", true);
            player.setItemInHand(InteractionHand.MAIN_HAND, weapon);

            int beforeDamage = weapon.getDamageValue();
            firearm.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);

            helper.assertTrue(weapon.getDamageValue() == beforeDamage + 1,
                    "Creative shot did not wear weapon carrying Unbreakable NBT: " + firearm);
            helper.assertTrue(!weapon.getOrCreateTag().getBoolean("Unbreakable"),
                    "Weapon retained conflicting Unbreakable NBT after a shot: " + firearm);
            helper.assertTrue(getTestAmmo(weapon) == 2,
                    "Creative shot consumed ammunition while clearing Unbreakable NBT: " + firearm);
        }

        helper.succeed();
    }

    @GameTest(template = "empty3x3x3", templateNamespace = "zombieapocalypsepm")
    public static void everyFirearmIsBlockedWithAnEmptyMagazineInCreative(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.getAbilities().instabuild = true;

        for (Item firearm : firearms()) {
            ItemStack weapon = new ItemStack(firearm);
            setTestAmmo(weapon, 0);
            prepareWeapon(weapon);
            player.setItemInHand(InteractionHand.MAIN_HAND, weapon);

            int beforeDamage = weapon.getDamageValue();
            firearm.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);

            helper.assertTrue(weapon.getDamageValue() == beforeDamage,
                    "Empty-magazine creative weapon fired or lost durability: " + firearm);
            helper.assertTrue(getTestAmmo(weapon) == 0,
                    "Empty-magazine creative weapon changed its ammunition count: " + firearm);
        }

        helper.succeed();
    }

    private static void prepareWeapon(ItemStack weapon) {
        if (weapon.getItem() instanceof AdditionalGunItem gun
                && gun.getKind() == AdditionalGunItem.Kind.MOSBERG) {
            weapon.getOrCreateTag().putBoolean("MosbergPumped", true);
        }
    }

    private static void setTestAmmo(ItemStack weapon, int amount) {
        String tag;
        if (weapon.getItem() instanceof PMItem) tag = "MagazineAmmo";
        else if (weapon.getItem() instanceof AK47Item) tag = "AK47MagazineAmmo";
        else if (weapon.getItem() instanceof DoubleBarrelItem) tag = "DoubleBarrelShells";
        else tag = "AdditionalGunAmmo";
        weapon.getOrCreateTag().putInt(tag, amount);
    }

    private static int getTestAmmo(ItemStack weapon) {
        if (weapon.getItem() instanceof PMItem) return PMItem.getAmmo(weapon);
        if (weapon.getItem() instanceof AK47Item) return AK47Item.getAmmo(weapon);
        if (weapon.getItem() instanceof DoubleBarrelItem) return DoubleBarrelItem.getAmmo(weapon);
        return AdditionalGunItem.getAmmo(weapon);
    }
}
