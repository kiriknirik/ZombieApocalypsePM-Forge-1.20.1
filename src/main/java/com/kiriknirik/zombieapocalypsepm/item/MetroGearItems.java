package com.kiriknirik.zombieapocalypsepm.item;

import com.kiriknirik.zombieapocalypsepm.MetroWorldEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import java.util.function.Supplier;

public final class MetroGearItems {
    private MetroGearItems() {}
    public static final class Dosimeter extends Item {
        public Dosimeter(Properties properties) { super(properties.stacksTo(1)); }
        @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand) {
            ItemStack stack=player.getItemInHand(hand);
            if(!level.isClientSide) {
                int dose=MetroWorldEvents.getRadiationDose(player);
                String state=dose<50?"Фон: низкий":dose<150?"Фон: повышенный":dose<300?"ОПАСНО":dose<450?"ОЧЕНЬ ОПАСНО":"КРИТИЧЕСКИЙ УРОВЕНЬ";
                player.displayClientMessage(Component.literal("§e☢ Дозиметр: "+dose+"/600 — "+state),true);
                float pitch=dose<150?1.35F:dose<300?1.0F:dose<450?0.75F:0.5F;
                level.playSound(null,player.blockPosition(),SoundEvents.NOTE_BLOCK_BIT.value(),SoundSource.PLAYERS,0.7F,pitch);
            }
            return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
        }
    }
    public static final class Antirad extends Item {
        public Antirad(Properties properties) { super(properties.stacksTo(8)); }
        @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand) {
            ItemStack stack=player.getItemInHand(hand);
            if(!level.isClientSide) {
                int before=MetroWorldEvents.getRadiationDose(player);
                if(before<=0) {
                    player.displayClientMessage(Component.literal("§7Уровень радиации уже в норме."),true);
                    return InteractionResultHolder.fail(stack);
                }
                MetroWorldEvents.reduceRadiation(player,180);
                player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION,20*45,0));
                if(!player.getAbilities().instabuild) stack.shrink(1);
                level.playSound(null,player.blockPosition(),SoundEvents.GENERIC_DRINK,SoundSource.PLAYERS,0.8F,1.0F);
                player.displayClientMessage(Component.literal("§aАнтирадиационный препарат принят: доза снижена, восстановление ускорено."),true);
            }
            return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
        }
    }
    public static final class ChemicalSuit extends ArmorItem {
        public ChemicalSuit(Properties properties) { super(SuitMaterial.INSTANCE,Type.CHESTPLATE,properties.stacksTo(1)); }
    }
    private enum SuitMaterial implements ArmorMaterial {
        INSTANCE;
        public int getDurabilityForType(ArmorItem.Type type) { return 220; }
        public int getDefenseForType(ArmorItem.Type type) { return type==ArmorItem.Type.CHESTPLATE?3:0; }
        public int getEnchantmentValue() { return 8; }
        public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_LEATHER; }
        public Ingredient getRepairIngredient() { return Ingredient.of(net.minecraft.world.item.Items.LEATHER); }
        public String getName() { return "zombieapocalypsepm:chemical_suit"; }
        public float getToughness() { return 0.0F; }
        public float getKnockbackResistance() { return 0.0F; }
    }
}
