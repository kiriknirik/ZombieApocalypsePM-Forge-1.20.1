package com.kiriknirik.zombieapocalypsepm.item;

import com.kiriknirik.zombieapocalypsepm.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public final class DoubleBarrelItem extends Item {
    public static final int CAPACITY = 2;
    private static final String AMMO_TAG = "DoubleBarrelShells";
    private static final int COOLDOWN_TICKS = 18;
    private static final int PELLET_COUNT = 12;
    private static final float PELLET_DAMAGE = 2.5F;
    private static final float MEDIUM_RANGE_DAMAGE = 10.0F;
    private static final double RANGE = 18.0D;
    private static final double SPREAD = 0.055D;
    private static final double POINT_BLANK_RANGE = 4.0D;
    private static final double MEDIUM_RANGE = 6.0D;

    public DoubleBarrelItem(Properties properties) { super(properties); }

    public static int getAmmo(ItemStack stack) {
        return Math.max(0, Math.min(CAPACITY, stack.getOrCreateTag().getInt(AMMO_TAG)));
    }

    private static void setAmmo(ItemStack stack, int amount) {
        stack.getOrCreateTag().putInt(AMMO_TAG, Math.max(0, Math.min(CAPACITY, amount)));
    }

    public static void reload(Player player) {
        ItemStack weapon = player.getMainHandItem();
        if (!(weapon.getItem() instanceof DoubleBarrelItem)) return;
        int current = getAmmo(weapon);
        int needed = CAPACITY - current;
        if (needed <= 0) return;

        int available = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(ModItems.SHOTGUN_SHELL.get())) available += stack.getCount();
        }

        int loaded = Math.min(needed, available);
        if (loaded <= 0) return;

        int remaining = loaded;
        for (int slot = 0; slot < player.getInventory().getContainerSize() && remaining > 0; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(ModItems.SHOTGUN_SHELL.get())) {
                int take = Math.min(remaining, stack.getCount());
                stack.shrink(take);
                remaining -= take;
            }
        }

        setAmmo(weapon, current + loaded);
        player.getInventory().setChanged();
        player.level().playSound(null, player.blockPosition(), SoundEvents.IRON_DOOR_CLOSE,
                SoundSource.PLAYERS, 0.65F, 0.75F);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(held);
        if (getAmmo(held) <= 0) return InteractionResultHolder.fail(held);

        if (!level.isClientSide) {
            if (!player.getAbilities().instabuild) setAmmo(held, getAmmo(held) - 1);
            if (level instanceof ServerLevel serverLevel) fire(serverLevel, player);
        }

        player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        return InteractionResultHolder.sidedSuccess(held, level.isClientSide());
    }

    private static void fire(ServerLevel level, Player shooter) {
        Vec3 start = shooter.getEyePosition();
        Vec3 direction = shooter.getLookAngle().normalize();
        Vec3 centerEnd = clipToBlocks(level, shooter, start, start.add(direction.scale(RANGE)));
        LivingEntity centerTarget = findNearestLiving(level, shooter, start, centerEnd);
        LivingEntity speciallyHandledCenterTarget = null;

        // The center ray gives predictable close-range damage even when it hits an arm or head.
        if (centerTarget instanceof Zombie zombie) {
            double distance = shooter.distanceTo(zombie);
            if (distance <= POINT_BLANK_RANGE) {
                zombie.hurt(level.damageSources().playerAttack(shooter), 100.0F);
                speciallyHandledCenterTarget = zombie;
            } else if (distance <= MEDIUM_RANGE) {
                // Deal about half a zombie's base health, but always leave at least one HP.
                float safeDamage = Math.min(MEDIUM_RANGE_DAMAGE, Math.max(0.0F, zombie.getHealth() - 1.0F));
                if (safeDamage > 0.0F) {
                    zombie.hurt(level.damageSources().playerAttack(shooter), safeDamage);
                }
                speciallyHandledCenterTarget = zombie;
            }
        }

        Vec3 right = direction.cross(new Vec3(0.0D, 1.0D, 0.0D));
        if (right.lengthSqr() < 1.0E-6D) right = new Vec3(1.0D, 0.0D, 0.0D);
        right = right.normalize();
        Vec3 up = right.cross(direction).normalize();
        Map<LivingEntity, Integer> pelletHits = new HashMap<>();

        for (int i = 0; i < PELLET_COUNT; i++) {
            double horizontal = (level.random.nextDouble() - 0.5D) * SPREAD;
            double vertical = (level.random.nextDouble() - 0.5D) * SPREAD;
            Vec3 pelletDirection = direction.add(right.scale(horizontal))
                    .add(up.scale(vertical)).normalize();
            Vec3 pelletEnd = clipToBlocks(level, shooter, start, start.add(pelletDirection.scale(RANGE)));
            LivingEntity target = findNearestLiving(level, shooter, start, pelletEnd);
            if (target != null && target != speciallyHandledCenterTarget) {
                pelletHits.merge(target, 1, Integer::sum);
            }
        }

        for (Map.Entry<LivingEntity, Integer> entry : pelletHits.entrySet()) {
            LivingEntity target = entry.getKey();
            double distance = shooter.distanceTo(target);
            float damage;

            if (target instanceof Zombie && distance <= POINT_BLANK_RANGE) {
                damage = 100.0F;
            } else if (target instanceof Zombie && distance <= MEDIUM_RANGE) {
                // Cap all pellet hits together so a 5-6 block shot cannot become lethal.
                damage = Math.min(MEDIUM_RANGE_DAMAGE, Math.max(0.0F, target.getHealth() - 1.0F));
            } else {
                damage = entry.getValue() * PELLET_DAMAGE;
            }

            if (damage > 0.0F) {
                target.hurt(level.damageSources().playerAttack(shooter), damage);
                level.sendParticles(ParticleTypes.CRIT,
                        target.getX(), target.getY() + target.getBbHeight() * 0.55D, target.getZ(),
                        Math.min(entry.getValue(), 8), 0.12D, 0.16D, 0.12D, 0.03D);
            }
        }

        Vec3 muzzle = start.add(direction.scale(0.65D));
        level.sendParticles(ParticleTypes.SMOKE, muzzle.x, muzzle.y, muzzle.z,
                8, 0.08D, 0.08D, 0.08D, 0.015D);
        level.sendParticles(ParticleTypes.FLAME, muzzle.x, muzzle.y, muzzle.z,
                3, 0.04D, 0.04D, 0.04D, 0.01D);
        level.playSound(null, shooter.blockPosition(), SoundEvents.FIRECHARGE_USE,
                SoundSource.PLAYERS, 0.9F, 0.72F + level.random.nextFloat() * 0.08F);
    }

    private static Vec3 clipToBlocks(ServerLevel level, Player shooter, Vec3 start, Vec3 end) {
        var hit = level.clip(new ClipContext(start, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter));
        return hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();
    }

    private static LivingEntity findNearestLiving(ServerLevel level, Player shooter, Vec3 start, Vec3 end) {
        AABB searchBox = shooter.getBoundingBox().expandTowards(end.subtract(start)).inflate(1.0D);
        LivingEntity nearest = null;
        double nearestDistance = start.distanceToSqr(end);
        for (Entity candidate : level.getEntities(shooter, searchBox,
                entity -> entity instanceof LivingEntity && entity.isPickable())) {
            Optional<Vec3> intersection = candidate.getBoundingBox().inflate(0.10D).clip(start, end);
            if (intersection.isPresent()) {
                double distance = start.distanceToSqr(intersection.get());
                if (distance < nearestDistance) {
                    nearestDistance = distance;
                    nearest = (LivingEntity) candidate;
                }
            }
        }
        return nearest;
    }
}