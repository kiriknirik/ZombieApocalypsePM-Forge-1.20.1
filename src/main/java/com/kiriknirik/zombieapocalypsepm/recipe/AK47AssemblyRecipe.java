package com.kiriknirik.zombieapocalypsepm.recipe;

import com.google.gson.JsonObject;
import com.kiriknirik.zombieapocalypsepm.registry.ModItems;
import com.kiriknirik.zombieapocalypsepm.registry.ModRecipeSerializers;
import net.minecraft.core.NonNullList;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;

public class AK47AssemblyRecipe extends ShapelessRecipe {
    public AK47AssemblyRecipe(ResourceLocation id) {
        super(id, "", CraftingBookCategory.MISC, ModItems.AK47.get().getDefaultInstance(),
                NonNullList.of(Ingredient.EMPTY,
                        Ingredient.of(ModItems.WEAPON_PARTS.get()),
                        Ingredient.of(ModItems.AK_PART.get())));
    }

    @Override
    public boolean matches(CraftingContainer inventory, Level level) {
        int partsSlot = -1;
        int akPartCount = 0;

        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty()) continue;

            if (stack.is(ModItems.WEAPON_PARTS.get())) {
                if (partsSlot != -1 || stack.getCount() < 50) return false;
                partsSlot = i;
            } else if (stack.is(ModItems.AK_PART.get())) {
                akPartCount += stack.getCount();
                if (akPartCount > 1) return false;
            } else {
                return false;
            }
        }

        return partsSlot != -1 && akPartCount == 1;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.AK47_ASSEMBLY.get();
    }

    public static class Serializer implements RecipeSerializer<AK47AssemblyRecipe> {
        @Override
        public AK47AssemblyRecipe fromJson(ResourceLocation id, JsonObject json) {
            return new AK47AssemblyRecipe(id);
        }

        @Override
        public AK47AssemblyRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            return new AK47AssemblyRecipe(id);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buffer, AK47AssemblyRecipe recipe) {
            // Fixed ingredients and output; no extra data is required.
        }
    }
}
