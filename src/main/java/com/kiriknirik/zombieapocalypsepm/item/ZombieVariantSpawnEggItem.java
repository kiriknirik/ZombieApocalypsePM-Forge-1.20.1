package com.kiriknirik.zombieapocalypsepm.item;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;

/** Spawn egg that marks the zombie before it joins the world, ensuring the requested variant. */
public final class ZombieVariantSpawnEggItem extends SpawnEggItem {
    public enum Variant { RUNNER, ARMORED, HEAVY }

    private final Variant variant;

    public ZombieVariantSpawnEggItem(Variant variant, int backgroundColor, int highlightColor, Properties properties) {
        super(EntityType.ZOMBIE, backgroundColor, highlightColor, properties);
        this.variant = variant;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level instanceof ServerLevel serverLevel)) return InteractionResult.PASS;

        BlockPos spawnPos = context.getClickedPos().relative(context.getClickedFace());
        Zombie zombie = EntityType.ZOMBIE.create(serverLevel);
        if (zombie == null) return InteractionResult.FAIL;
        zombie.moveTo(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D,
                context.getPlayer() == null ? 0.0F : context.getPlayer().getYRot(), 0.0F);
        if (!serverLevel.noCollision(zombie)) return InteractionResult.FAIL;

        zombie.finalizeSpawn(serverLevel, serverLevel.getCurrentDifficultyAt(spawnPos),
                MobSpawnType.SPAWN_EGG, null, null);
        String marker = switch (variant) {
            case RUNNER -> "ZombieApocalypseSpawnEggRunner";
            case ARMORED -> "ZombieApocalypseSpawnEggArmored";
            case HEAVY -> "ZombieApocalypseSpawnEggHeavy";
        };
        zombie.getPersistentData().putBoolean(marker, true);
        if (!serverLevel.addFreshEntity(zombie)) return InteractionResult.FAIL;

        serverLevel.playSound(null, spawnPos, SoundEvents.ZOMBIE_AMBIENT, SoundSource.NEUTRAL,
                0.8F, 0.9F + serverLevel.random.nextFloat() * 0.2F);
        if (context.getPlayer() == null || !context.getPlayer().getAbilities().instabuild) {
            context.getItemInHand().shrink(1);
        }
        return InteractionResult.CONSUME;
    }
}
