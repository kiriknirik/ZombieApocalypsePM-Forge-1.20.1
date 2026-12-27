package com.kiriknirik.zombieapocalypsepm.item;

import com.kiriknirik.zombieapocalypsepm.ZombieApocalypsePM;
import java.util.ArrayList;
import java.util.Set;
import net.minecraft.advancements.Advancement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid = ZombieApocalypsePM.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AmmoRecipeUnlockMigration {
    private static final String MIGRATION_TAG = "ZombieApocalypseAmmoRecipeUnlockMigrationV1";
    private static final Set<String> AMMUNITION_RECIPE_IDS = Set.of(
            "pm_ammo", "aks_74u_ammo", "mp5_ammo", "sks_ammo", "m1_carbine_ammo",
            "winchester_ammo", "beretta_92fs_ammo", "glock_ammo", "nagant_m1895_ammo",
            "colt_python_ammo", "p90_ammo", "ak47_ammo", "vss_ammo", "shotgun_shell"
    );

    private AmmoRecipeUnlockMigration() {}

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || player.getPersistentData().getBoolean(MIGRATION_TAG)) {
            return;
        }

        var recipeManager = player.serverLevel().getRecipeManager();
        ArrayList<Recipe<?>> ammunitionRecipes = new ArrayList<>();
        for (var recipe : recipeManager.getAllRecipesFor(RecipeType.CRAFTING)) {
            if (ZombieApocalypsePM.MOD_ID.equals(recipe.getId().getNamespace())
                    && AMMUNITION_RECIPE_IDS.contains(recipe.getId().getPath())) {
                ammunitionRecipes.add(recipe);
            }
        }

        // Do not mark the migration complete if the full recipe set did not load.
        if (ammunitionRecipes.size() != AMMUNITION_RECIPE_IDS.size()) {
            return;
        }

        // The old shared advancement unlocked every ammo recipe at once.
        // Clear those stored discoveries, then restore only recipes supported
        // by the materials currently present in this player's inventory.
        player.resetRecipes(ammunitionRecipes);

        for (Recipe<?> recipe : ammunitionRecipes) {
            ResourceLocation advancementId = new ResourceLocation(
                    ZombieApocalypsePM.MOD_ID,
                    "recipes/ammunition/" + recipe.getId().getPath()
            );
            Advancement advancement = player.serverLevel().getServer()
                    .getAdvancements().getAdvancement(advancementId);
            if (advancement == null) continue;

            for (Ingredient ingredient : recipe.getIngredients()) {
                for (ItemStack option : ingredient.getItems()) {
                    if (option.isEmpty() || !hasItem(player, option.getItem())) continue;

                    ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(option.getItem());
                    if (itemId != null && "minecraft".equals(itemId.getNamespace())) {
                        player.getAdvancements().award(advancement, "has_" + itemId.getPath());
                    }
                    break;
                }
            }
        }

        player.getPersistentData().putBoolean(MIGRATION_TAG, true);
    }

    private static boolean hasItem(ServerPlayer player, Item item) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (player.getInventory().getItem(slot).is(item)) return true;
        }
        return player.getOffhandItem().is(item);
    }
}
