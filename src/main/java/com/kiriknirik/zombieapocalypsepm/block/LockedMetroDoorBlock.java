package com.kiriknirik.zombieapocalypsepm.block;

import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.phys.BlockHitResult;

public class LockedMetroDoorBlock extends DoorBlock {
    private final Supplier<Item> requiredKeycard;

    public LockedMetroDoorBlock(Properties properties, Supplier<Item> requiredKeycard) {
        super(properties, BlockSetType.IRON);
        this.requiredKeycard = requiredKeycard;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (player.getAbilities().instabuild || player.getItemInHand(hand).is(requiredKeycard.get())) {
            return super.use(state, level, pos, player, hand, hit);
        }

        if (!level.isClientSide) {
            player.displayClientMessage(Component.translatable("message.zombieapocalypsepm.keycard_denied"), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
