package com.kiriknirik.zombieapocalypsepm.item;

import com.kiriknirik.zombieapocalypsepm.entity.ThrownUtilityEntity;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class ThrownUtilityItem extends Item {
    public enum Type {
        SIGNAL_FLARE,
        NOISE_LURE
    }

    private final Type type;

    public ThrownUtilityItem(Properties properties, Type type) {
        super(properties);
        this.type = type;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide) {
            ThrownUtilityEntity projectile = new ThrownUtilityEntity(level, player, stack);
            projectile.shootFromRotation(player, player.getXRot(), player.getYRot(),
                    -20.0F, type == Type.SIGNAL_FLARE ? 0.82F : 0.76F, 1.0F);
            if (level.addFreshEntity(projectile) && !player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }

        player.getCooldowns().addCooldown(this, 8);
        player.playSound(SoundEvents.SNOWBALL_THROW, 0.55F,
                type == Type.SIGNAL_FLARE ? 0.85F : 1.15F);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
