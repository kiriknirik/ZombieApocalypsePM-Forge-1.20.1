package com.kiriknirik.zombieapocalypsepm.item;

import com.kiriknirik.zombieapocalypsepm.ZombieWorldEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Consumable medical supplies used to treat zombie-inflicted bleeding. */
public final class MedicalSupplyItem extends Item {
    private static final int MEDKIT_COOLDOWN_TICKS = 60; // 3 seconds.

    public enum Type {
        BANDAGE,
        MEDKIT
    }

    private final Type type;

    public MedicalSupplyItem(Properties properties, Type type) {
        super(properties);
        this.type = type;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // Prevent rapid repeated medkit use; bandages remain immediate.
        if (type == Type.MEDKIT && player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }

        if (!level.isClientSide) {
            boolean bleeding = ZombieWorldEvents.isBleeding(player);
            boolean injured = player.getHealth() < player.getMaxHealth();

            // A bandage has no effect when there is no bleeding to stop.
            if (type == Type.BANDAGE && !bleeding) {
                return InteractionResultHolder.fail(stack);
            }
            // Do not waste a medkit when the player is healthy and not bleeding.
            if (type == Type.MEDKIT && !bleeding && !injured) {
                return InteractionResultHolder.fail(stack);
            }

            ZombieWorldEvents.stopBleeding(player);
            if (type == Type.MEDKIT) {
                player.heal(10.0F); // Restores up to five hearts.
                player.getCooldowns().addCooldown(this, MEDKIT_COOLDOWN_TICKS);
            }

            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }

            String messageKey = type == Type.BANDAGE
                    ? "message.zombieapocalypsepm.bandage_used"
                    : "message.zombieapocalypsepm.medkit_used";
            player.displayClientMessage(Component.translatable(messageKey), true);

            level.playSound(null, player.blockPosition(), SoundEvents.IRON_DOOR_CLOSE,
                    SoundSource.PLAYERS, 0.65F, type == Type.BANDAGE ? 1.35F : 0.95F);
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
