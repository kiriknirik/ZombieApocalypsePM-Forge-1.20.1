package com.kiriknirik.zombieapocalypsepm.item;

import com.kiriknirik.zombieapocalypsepm.ZombieApocalypsePM;
import com.kiriknirik.zombieapocalypsepm.registry.ModItems;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ZombieApocalypsePM.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AmmoRecipeGameTests {
    private AmmoRecipeGameTests() {}

    @GameTest(template = "empty3x3x3", templateNamespace = "zombieapocalypsepm")
    public static void everyAmmoRecipeReturnsItsOwnAmmoType(GameTestHelper helper) {
        String[] recipeIds = {
                "zombieapocalypsepm:pm_ammo",
                "zombieapocalypsepm:aks_74u_ammo",
                "zombieapocalypsepm:mp5_ammo",
                "zombieapocalypsepm:sks_ammo",
                "zombieapocalypsepm:m1_carbine_ammo",
                "zombieapocalypsepm:winchester_ammo",
                "zombieapocalypsepm:beretta_92fs_ammo",
                "zombieapocalypsepm:glock_ammo",
                "zombieapocalypsepm:nagant_m1895_ammo",
                "zombieapocalypsepm:colt_python_ammo",
                "zombieapocalypsepm:p90_ammo",
                "zombieapocalypsepm:ak47_ammo",
                "zombieapocalypsepm:vss_ammo",
                "zombieapocalypsepm:shotgun_shell"
        };
        Item[] expectedItems = {
                ModItems.PM_AMMO.get(),
                ModItems.AKSU_AMMO.get(),
                ModItems.MP5_AMMO.get(),
                ModItems.SKS_AMMO.get(),
                ModItems.M1_CARBINE_AMMO.get(),
                ModItems.WINCHESTER_AMMO.get(),
                ModItems.BERETTA_92FS_AMMO.get(),
                ModItems.GLOCK_AMMO.get(),
                ModItems.NAGANT_M1895_AMMO.get(),
                ModItems.COLT_PYTHON_AMMO.get(),
                ModItems.P90_AMMO.get(),
                ModItems.AK47_AMMO.get(),
                ModItems.VSS_AMMO.get(),
                ModItems.SHOTGUN_SHELL.get()
        };
        int[] expectedCounts = {10, 10, 10, 10, 10, 8, 8, 8, 8, 8, 8, 6, 6, 4};
        Set<String> foundRecipes = new HashSet<>();

        for (var recipe : helper.getLevel().getRecipeManager()
                .getAllRecipesFor(RecipeType.CRAFTING)) {
            String recipeId = recipe.getId().toString();
            for (int i = 0; i < recipeIds.length; i++) {
                if (!recipeIds[i].equals(recipeId)) continue;

                ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());
                helper.assertTrue(result.getItem() == expectedItems[i],
                        "Recipe " + recipeId + " returns the wrong ammunition item: " + result);
                helper.assertTrue(result.getCount() == expectedCounts[i],
                        "Recipe " + recipeId + " returns " + result.getCount()
                                + " items instead of " + expectedCounts[i] + ".");
                foundRecipes.add(recipeId);
                break;
            }
        }

        for (String recipeId : recipeIds) {
            helper.assertTrue(foundRecipes.contains(recipeId),
                    "Missing ammunition crafting recipe: " + recipeId);
        }
        helper.succeed();
    }
}
