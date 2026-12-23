package com.kiriknirik.zombieapocalypsepm.entity;

import com.kiriknirik.zombieapocalypsepm.ZombieWorldEvents;
import com.kiriknirik.zombieapocalypsepm.registry.ModEntities;
import com.kiriknirik.zombieapocalypsepm.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class ThrownUtilityEntity extends ThrowableItemProjectile {
    private static final EntityDataAccessor<Boolean> STUCK =
            SynchedEntityData.defineId(ThrownUtilityEntity.class, EntityDataSerializers.BOOLEAN);

    private long expiresAt;
    private BlockPos lightPos = BlockPos.ZERO;
    private boolean lightPlaced;

    public ThrownUtilityEntity(EntityType<? extends ThrownUtilityEntity> entityType, Level level) {
        super(entityType, level);
    }

    public ThrownUtilityEntity(Level level, LivingEntity owner, ItemStack stack) {
        super(ModEntities.THROWN_UTILITY.get(), owner, level);
        setItem(stack.copyWithCount(1));
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.SIGNAL_FLARE.get();
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(STUCK, false);
    }

    private boolean isStuck() {
        return entityData.get(STUCK);
    }

    private boolean isSignalFlare() {
        return getItem().is(ModItems.SIGNAL_FLARE.get());
    }

    @Override
    protected void onHit(HitResult result) {
        if (level().isClientSide || isStuck()) return;

        Vec3 hit = result.getLocation();
        setPos(hit.x, hit.y, hit.z);
        setDeltaMovement(Vec3.ZERO);
        setNoGravity(true);
        noPhysics = true;
        entityData.set(STUCK, true);
        expiresAt = level().getGameTime() + (isSignalFlare() ? 600L : 400L);

        if (isSignalFlare()) {
            placeTemporaryLight();
        }
    }

    private void placeTemporaryLight() {
        BlockPos candidate = BlockPos.containing(getX(), getY(), getZ());
        if (!level().getBlockState(candidate).isAir()) candidate = candidate.above();

        if (level().getBlockState(candidate).isAir()) {
            lightPlaced = level().setBlock(candidate,
                    Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 15), 3);
            if (lightPlaced) lightPos = candidate.immutable();
        }
    }

    private void removeTemporaryLight() {
        if (!lightPlaced || level().isClientSide) return;
        if (level().getBlockState(lightPos).is(Blocks.LIGHT)) {
            level().setBlock(lightPos, Blocks.AIR.defaultBlockState(), 3);
        }
        lightPlaced = false;
    }

    @Override
    public void tick() {
        if (!isStuck()) {
            super.tick();
            return;
        }

        setDeltaMovement(Vec3.ZERO);
        setNoGravity(true);
        noPhysics = true;
        super.tick();

        if (level().isClientSide) {
            if (isSignalFlare() && tickCount % 3 == 0) {
                level().addParticle(ParticleTypes.FLAME, getX(), getY() + 0.08D, getZ(),
                        0.0D, 0.025D, 0.0D);
                level().addParticle(ParticleTypes.SMOKE, getX(), getY() + 0.12D, getZ(),
                        0.0D, 0.025D, 0.0D);
            } else if (!isSignalFlare() && tickCount % 8 == 0) {
                level().addParticle(ParticleTypes.NOTE, getX(), getY() + 0.18D, getZ(),
                        level().random.nextFloat() * 0.8D, 0.0D, 0.0D);
            }
            return;
        }

        if (!(level() instanceof ServerLevel serverLevel)) return;
        if (expiresAt <= 0L) {
            expiresAt = level().getGameTime() + (isSignalFlare() ? 600L : 400L);
        }
        if (level().getGameTime() >= expiresAt) {
            removeTemporaryLight();
            discard();
            return;
        }

        if (tickCount % 20 == 0) {
            double radius = isSignalFlare() ? 64.0D : 48.0D;
            ZombieWorldEvents.reportDistractionNoise(serverLevel, getX(), getY(), getZ(),
                    radius, 55);
            if (isSignalFlare()) {
                level().playSound(null, blockPosition(), SoundEvents.FIRECHARGE_USE,
                        SoundSource.BLOCKS, 0.24F, 1.35F);
            } else {
                level().playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_PLING.value(),
                        SoundSource.BLOCKS, 0.8F, 0.65F);
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Stuck", isStuck());
        tag.putLong("ExpiresAt", expiresAt);
        tag.putBoolean("LightPlaced", lightPlaced);
        tag.putLong("LightPos", lightPos.asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(STUCK, tag.getBoolean("Stuck"));
        expiresAt = tag.getLong("ExpiresAt");
        lightPlaced = tag.getBoolean("LightPlaced");
        lightPos = BlockPos.of(tag.getLong("LightPos"));
        if (isStuck()) {
            setNoGravity(true);
            noPhysics = true;
        }
    }
}
