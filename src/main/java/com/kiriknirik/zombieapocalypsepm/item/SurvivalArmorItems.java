package com.kiriknirik.zombieapocalypsepm.item;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

/** Craftable mid-tier armor with repair materials shared with ordinary iron equipment. */
public final class SurvivalArmorItems {
    private SurvivalArmorItems() {}

    private static final ArmorMaterial VEST_MATERIAL =
            new GearMaterial("tactical_vest", 26, 7, 14, 1.0F, 0.04F);
    private static final ArmorMaterial HELMET_MATERIAL =
            new GearMaterial("military_helmet", 32, 3, 14, 0.5F, 0.02F);

    public static final class TacticalVest extends ArmorItem {
        public TacticalVest(Item.Properties properties) {
            super(VEST_MATERIAL, Type.CHESTPLATE, properties.stacksTo(1));
        }
    }

    public static final class MilitaryHelmet extends ArmorItem {
        public MilitaryHelmet(Item.Properties properties) {
            super(HELMET_MATERIAL, Type.HELMET, properties.stacksTo(1));
        }
    }

    private record GearMaterial(
            String name,
            int durabilityMultiplier,
            int defense,
            int enchantmentValue,
            float toughness,
            float knockbackResistance) implements ArmorMaterial {

        @Override
        public int getDurabilityForType(ArmorItem.Type type) {
            if (name.equals("tactical_vest")) {
                return type == ArmorItem.Type.CHESTPLATE ? 416 : 0;
            }
            return type == ArmorItem.Type.HELMET ? 352 : 0;
        }

        @Override
        public int getDefenseForType(ArmorItem.Type type) {
            if (name.equals("tactical_vest")) {
                return type == ArmorItem.Type.CHESTPLATE ? defense : 0;
            }
            return type == ArmorItem.Type.HELMET ? defense : 0;
        }

        @Override public int getEnchantmentValue() { return enchantmentValue; }
        @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_IRON; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(Items.IRON_INGOT); }
        @Override public String getName() { return "zombieapocalypsepm:" + name; }
        @Override public float getToughness() { return toughness; }
        @Override public float getKnockbackResistance() { return knockbackResistance; }
    }
}
