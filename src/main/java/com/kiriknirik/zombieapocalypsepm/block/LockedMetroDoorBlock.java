package com.kiriknirik.zombieapocalypsepm.block;

import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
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
        BlockPos lowerPos = state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
        BlockState lowerState = level.getBlockState(lowerPos);
        BlockState upperState = level.getBlockState(lowerPos.above());

        if (!lowerState.is(this) || !upperState.is(this)
                || lowerState.getValue(HALF) != DoubleBlockHalf.LOWER
                || upperState.getValue(HALF) != DoubleBlockHalf.UPPER) {
            return InteractionResult.PASS;
        }

        boolean opening = !lowerState.getValue(OPEN);
        ItemStack held = player.getItemInHand(hand);

        // A matching card is required only to open a closed door. Once open,
        // the player may close it by hand even though the one-use card is spent.
        if (opening && !held.is(requiredKeycard.get())) {
            if (!level.isClientSide) {
                player.displayClientMessage(
                        Component.translatable("message.zombieapocalypsepm.keycard_denied"), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        level.setBlock(lowerPos, lowerState.setValue(OPEN, opening), 10);
        level.setBlock(lowerPos.above(), upperState.setValue(OPEN, opening), 10);

        // Cards are single-use: consume exactly one only after a successful unlock/open.
        if (opening) {
            held.shrink(1);
        }

        level.playSound(null, lowerPos,
                opening ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE,
                SoundSource.BLOCKS, 1.0F, 1.0F);
        level.gameEvent(player, opening ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, lowerPos);
        return InteractionResult.CONSUME;
    }
    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock,
                                BlockPos neighborPos, boolean movedByPiston) {
        if (level.isClientSide) {
            return;
        }

        // These access doors are keycard-operated only; redstone cannot open them.
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            if (!level.getBlockState(pos.below()).is(this)) {
                level.removeBlock(pos, false);
            }
        } else if (!level.getBlockState(pos.above()).is(this)) {
            level.removeBlock(pos, false);
        }
    }

}
