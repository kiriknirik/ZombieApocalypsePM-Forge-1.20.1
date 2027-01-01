package com.kiriknirik.zombieapocalypsepm.item;

import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;

/**
 * Durable post-apocalyptic melee tools. Both deal 12 total base attack damage.
 * The crowbar is intentionally slow; the machete recovers substantially faster.
 */
public final class MeleeWeaponItem extends SwordItem {
    public enum Kind {
        CROWBAR,
        MACHETE
    }

    private static final Tier CROWBAR_TIER = new ToolTier(480);
    private static final Tier MACHETE_TIER = new ToolTier(360);

    public MeleeWeaponItem(Kind kind, Item.Properties properties) {
        super(kind == Kind.CROWBAR ? CROWBAR_TIER : MACHETE_TIER,
                11,
                kind == Kind.CROWBAR ? -3.2F : -2.3F,
                properties.stacksTo(1));
    }

    private record ToolTier(int uses) implements Tier {
        @Override public int getUses() { return uses; }
        @Override public float getSpeed() { return 6.0F; }
        @Override public float getAttackDamageBonus() { return 0.0F; }
        @Override public int getLevel() { return 2; }
        @Override public int getEnchantmentValue() { return 12; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(Items.IRON_INGOT); }
        @Override public TagKey<Block> getTag() { return TagKey.create(Registries.BLOCK, new ResourceLocation("minecraft", "incorrect_for_iron_tool")); }
    }
}
