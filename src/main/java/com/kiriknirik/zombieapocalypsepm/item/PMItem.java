package com.kiriknirik.zombieapocalypsepm.item;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/** Server-authoritative hitscan Makarov PM pistol. */
public final class PMItem extends Item {
    private static final double RANGE = 20.0D;
    private static final int COOLDOWN_TICKS = 8;
    private static final float BODY_DAMAGE = 10.0F;
    private static final float UPPER_ZONE_DAMAGE = 20.0F;

    public PMItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(held);
        }

        // Consume ammunition only on the logical server, once per accepted shot.
        if (!level.isClientSide && !player.getAbilities().instabuild && !consumeSpectralArrow(player)) {
            return InteractionResultHolder.fail(held);
        }

        player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        if (level instanceof ServerLevel serverLevel) {
            fire(serverLevel, player);
        }
        return InteractionResultHolder.sidedSuccess(held, level.isClientSide());
    }

    private static boolean consumeSpectralArrow(Player player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(Items.SPECTRAL_ARROW)) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }

    private static void fire(ServerLevel level, Player shooter) {
        Vec3 start = shooter.getEyePosition();
        Vec3 direction = shooter.getLookAngle().normalize();
        Vec3 maxEnd = start.add(direction.scale(RANGE));

        // Blocks stop the shot; entities are checked only up to that point.
        var blockHit = level.clip(new ClipContext(start, maxEnd,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter));
        Vec3 end = blockHit.getType() == HitResult.Type.MISS ? maxEnd : blockHit.getLocation();

        Entity nearestEntity = null;
        Vec3 nearestPoint = null;
        double nearestDistance = start.distanceToSqr(end);
        AABB searchBox = shooter.getBoundingBox().expandTowards(direction.scale(RANGE)).inflate(1.0D);

        for (Entity candidate : level.getEntities(shooter, searchBox,
                entity -> entity instanceof LivingEntity && entity.isPickable())) {
            Optional<Vec3> intersection = candidate.getBoundingBox().inflate(0.12D).clip(start, end);
            if (intersection.isPresent()) {
                double distance = start.distanceToSqr(intersection.get());
                if (distance < nearestDistance) {
                    nearestDistance = distance;
                    nearestEntity = candidate;
                    nearestPoint = intersection.get();
                }
            }
        }

        if (nearestEntity instanceof LivingEntity target && nearestPoint != null) {
            double height = (nearestPoint.y - target.getBoundingBox().minY)
                    / Math.max(0.001D, target.getBbHeight());
            // Vanilla has no separate head hitbox: the top quarter is an approximate head zone.
            float damage = height >= 0.75D ? UPPER_ZONE_DAMAGE : BODY_DAMAGE;
            target.hurt(level.damageSources().playerAttack(shooter), damage);
            end = nearestPoint;
            level.sendParticles(ParticleTypes.CRIT, end.x, end.y, end.z,
                    8, 0.12D, 0.12D, 0.12D, 0.04D);
        }

        // Networked server particles make the tracer visible to nearby clients.
        double distance = start.distanceTo(end);
        int steps = Math.max(1, (int) Math.ceil(distance * 2.5D));
        for (int i = 0; i <= steps; i++) {
            Vec3 point = start.lerp(end, (double) i / steps);
            level.sendParticles(ParticleTypes.END_ROD, point.x, point.y, point.z,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }

        level.playSound(null, shooter.blockPosition(), SoundEvents.ENDER_DRAGON_SHOOT,
                SoundSource.PLAYERS, 0.65F, 1.65F);
    }
}
