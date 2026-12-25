package com.kiriknirik.zombieapocalypsepm.block;

import com.kiriknirik.zombieapocalypsepm.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;

/**
 * One card charge permanently unlocks one military room.
 * The unlocked flag is saved as part of the block state.
 */
public final class MilitaryAccessDoorBlock extends DoorBlock {
    public static final BooleanProperty UNLOCKED = BooleanProperty.create("unlocked");

    public MilitaryAccessDoorBlock(Properties properties) {
        super(properties, BlockSetType.IRON);
        registerDefaultState(defaultBlockState().setValue(UNLOCKED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(UNLOCKED);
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

        boolean unlocked = lowerState.getValue(UNLOCKED);
        boolean opening = !lowerState.getValue(OPEN);
        ItemStack held = player.getItemInHand(hand);
        boolean hasChargedCard = held.is(ModItems.MILITARY_KEYCARD.get())
                && held.getDamageValue() < held.getMaxDamage();

        if (opening && !unlocked && !hasChargedCard) {
            if (!level.isClientSide) {
                player.displayClientMessage(
                        Component.translatable("message.zombieapocalypsepm.military_access_denied"), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (level.isClientSide) return InteractionResult.SUCCESS;

        BlockState newLower = lowerState.setValue(OPEN, opening);
        BlockState newUpper = upperState.setValue(OPEN, opening);
        if (opening && !unlocked) {
            newLower = newLower.setValue(UNLOCKED, true);
            newUpper = newUpper.setValue(UNLOCKED, true);
            if (!player.getAbilities().instabuild) {
                EquipmentSlot slot = hand == InteractionHand.MAIN_HAND
                        ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
                held.hurtAndBreak(1, player, broken -> broken.broadcastBreakEvent(slot));
            }
        }

        level.setBlock(lowerPos, newLower, 10);
        level.setBlock(lowerPos.above(), newUpper, 10);
        level.playSound(null, lowerPos,
                opening ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE,
                SoundSource.BLOCKS, 1.0F, 1.0F);
        level.gameEvent(player, opening ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, lowerPos);
        return InteractionResult.CONSUME;
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock,
                                BlockPos neighborPos, boolean movedByPiston) {
        if (level.isClientSide) return;
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            if (!level.getBlockState(pos.below()).is(this)) level.removeBlock(pos, false);
        } else if (!level.getBlockState(pos.above()).is(this)) {
            level.removeBlock(pos, false);
        }
    }
}
