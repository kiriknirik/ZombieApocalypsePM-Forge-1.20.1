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
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.TooltipFlag;
import java.util.List;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public final class DoubleBarrelItem extends Item {
    @Override
    public boolean shouldCauseReequipAnimation(net.minecraft.world.item.ItemStack oldStack,
            net.minecraft.world.item.ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    public static final int CAPACITY = 2;
    private static final String AMMO_TAG = "DoubleBarrelShells";
    private static final int COOLDOWN_TICKS = 18;
    private static final int RELOAD_DELAY_TICKS = 12;
    private static final int PELLET_COUNT = 12;
    private static final float PELLET_DAMAGE = 2.5F;
    private static final double RANGE = 18.0D;
    private static final double SPREAD = 0.055D;
    private static final double POINT_BLANK_RANGE = 6.0D;
    private static final double CLOSE_FALLOFF_RANGE = 7.0D;
    private static final double MID_FALLOFF_RANGE = 10.0D;
    private static final float CLOSE_FALLOFF_DAMAGE = 8.0F;
    private static final float MID_FALLOFF_DAMAGE = 4.0F;
    private static final float LONG_FALLOFF_DAMAGE = 2.0F;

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
        if (player.getCooldowns().isOnCooldown(weapon.getItem())) return;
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
        player.getCooldowns().addCooldown(weapon.getItem(), RELOAD_DELAY_TICKS);
        player.getInventory().setChanged();
        player.level().playSound(null, player.blockPosition(), SoundEvents.IRON_DOOR_CLOSE,
                SoundSource.PLAYERS, 0.65F, 0.75F);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!WeaponDurability.canFire(held, player)) return InteractionResultHolder.fail(held);
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(held);
        if (getAmmo(held) <= 0) return InteractionResultHolder.fail(held);

        if (!level.isClientSide) {
            if (!player.getAbilities().instabuild) setAmmo(held, getAmmo(held) - 1);
            if (level instanceof ServerLevel serverLevel) {
                fire(serverLevel, player);
                WeaponDurability.damageShot(held, player);
            }
        }

        player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        return InteractionResultHolder.sidedSuccess(held, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        WeaponDurability.appendTooltip(stack, tooltip);
    }

    private static void fire(ServerLevel level, Player shooter) {
        Vec3 start = shooter.getEyePosition();
        Vec3 direction = WeaponAccuracy.apply(level, shooter, shooter.getLookAngle().normalize(), 75);
        Vec3 centerEnd = clipToBlocks(level, shooter, start, start.add(direction.scale(RANGE)));
        RayHit centerHit = findNearestLiving(level, shooter, start, centerEnd);
        LivingEntity speciallyHandledCenterTarget = null;

        // Range is measured horizontally from the player to the target's center.
        // Every zombie beyond six blocks is protected from a one-shot by a strict damage cap.
        if (centerHit != null && centerHit.entity instanceof Zombie zombie) {
            double distance = horizontalDistance(shooter, zombie);
            boolean headshot = WeaponDamage.isHeadshot(zombie, centerHit.point);
            applyZombieDistanceDamage(level, shooter, zombie, distance, headshot);
            if (headshot) WeaponDamage.showHeadshot(level, shooter, centerHit.point);
            speciallyHandledCenterTarget = zombie;
        }

        Vec3 right = direction.cross(new Vec3(0.0D, 1.0D, 0.0D));
        if (right.lengthSqr() < 1.0E-6D) right = new Vec3(1.0D, 0.0D, 0.0D);
        right = right.normalize();
        Vec3 up = right.cross(direction).normalize();
        Map<LivingEntity, PelletHits> pelletHits = new HashMap<>();

        for (int i = 0; i < PELLET_COUNT; i++) {
            double horizontal = (level.random.nextDouble() - 0.5D) * SPREAD;
            double vertical = (level.random.nextDouble() - 0.5D) * SPREAD;
            Vec3 pelletDirection = direction.add(right.scale(horizontal))
                    .add(up.scale(vertical)).normalize();
            Vec3 pelletEnd = clipToBlocks(level, shooter, start, start.add(pelletDirection.scale(RANGE)));
            RayHit hit = findNearestLiving(level, shooter, start, pelletEnd);
            Vec3 tracerEnd = hit == null ? pelletEnd : hit.point;
            spawnLightTracer(level, start, tracerEnd);

            if (hit != null && hit.entity != speciallyHandledCenterTarget) {
                boolean headshot = WeaponDamage.isHeadshot(hit.entity, hit.point);
                pelletHits.computeIfAbsent(hit.entity, ignored -> new PelletHits())
                        .add(hit.distance, headshot, hit.point);
            }
        }

        for (Map.Entry<LivingEntity, PelletHits> entry : pelletHits.entrySet()) {
            LivingEntity target = entry.getKey();
            PelletHits hits = entry.getValue();

            if (target instanceof Zombie zombie) {
                applyZombieDistanceDamage(level, shooter, zombie,
                        horizontalDistance(shooter, zombie), hits.headshotCount > 0);
            } else {
                float damage = (hits.count + hits.headshotCount) * PELLET_DAMAGE;
                if (damage > 0.0F) {
                    target.hurt(WeaponDamage.firearmDamageSource(level, shooter), damage);
                }
            }
            if (hits.headshotCount > 0 && hits.firstHeadshotPoint != null) {
                WeaponDamage.showHeadshot(level, shooter, hits.firstHeadshotPoint);
            }

            level.sendParticles(ParticleTypes.CRIT,
                    target.getX(), target.getY() + target.getBbHeight() * 0.55D, target.getZ(),
                    Math.min(hits.count, 8), 0.12D, 0.16D, 0.12D, 0.03D);
        }

        Vec3 muzzle = start.add(direction.scale(0.65D));
        level.sendParticles(ParticleTypes.SMOKE, muzzle.x, muzzle.y, muzzle.z,
                8, 0.08D, 0.08D, 0.08D, 0.015D);
        level.sendParticles(ParticleTypes.FLAME, muzzle.x, muzzle.y, muzzle.z,
                3, 0.04D, 0.04D, 0.04D, 0.01D);
        level.playSound(null, shooter.blockPosition(), SoundEvents.FIRECHARGE_USE,
                SoundSource.PLAYERS, 0.9F, 0.72F + level.random.nextFloat() * 0.08F);
        com.kiriknirik.zombieapocalypsepm.ZombieWorldEvents.reportGunshot(level, shooter, 64.0D);
    }

    private static void applyZombieDistanceDamage(ServerLevel level, Player shooter, Zombie zombie,
                                                  double distance, boolean headshot) {
        if (!zombie.isAlive()) return;

        if (distance <= POINT_BLANK_RANGE) {
            zombie.hurt(WeaponDamage.firearmDamageSource(level, shooter), headshot ? 200.0F : 100.0F);
            return;
        }

        float cap;
        if (distance <= CLOSE_FALLOFF_RANGE) {
            cap = CLOSE_FALLOFF_DAMAGE;
        } else if (distance <= MID_FALLOFF_RANGE) {
            cap = MID_FALLOFF_DAMAGE;
        } else {
            cap = LONG_FALLOFF_DAMAGE;
        }

        // Never let a single shotgun blast kill a zombie beyond the six-block one-shot zone.
        float criticalCap = headshot ? cap * 2.0F : cap;
        float nonLethalDamage = Math.min(criticalCap, Math.max(0.0F, zombie.getHealth() - 1.0F));
        if (nonLethalDamage > 0.0F) {
            zombie.hurt(WeaponDamage.firearmDamageSource(level, shooter), nonLethalDamage);
        }
    }

    private static double horizontalDistance(Player shooter, LivingEntity target) {
        double dx = shooter.getX() - target.getX();
        double dz = shooter.getZ() - target.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    private static void spawnLightTracer(ServerLevel level, Vec3 start, Vec3 end) {
        Vec3 path = end.subtract(start);
        if (path.lengthSqr() < 0.25D) return;

        // Two very small smoke flecks along each pellet path; they fade quickly and stay subtle.
        for (double fraction : new double[]{0.32D, 0.68D}) {
            Vec3 point = start.add(path.scale(fraction));
            level.sendParticles(ParticleTypes.SMOKE,
                    point.x, point.y, point.z,
                    1, 0.003D, 0.003D, 0.003D, 0.001D);
        }
    }

    private static Vec3 clipToBlocks(ServerLevel level, Player shooter, Vec3 start, Vec3 end) {
        var hit = level.clip(new ClipContext(start, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter));
        return hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();
    }

    private static RayHit findNearestLiving(ServerLevel level, Player shooter, Vec3 start, Vec3 end) {
        AABB searchBox = shooter.getBoundingBox().expandTowards(end.subtract(start)).inflate(1.0D);
        RayHit nearest = null;
        double nearestDistance = start.distanceToSqr(end);

        for (Entity candidate : level.getEntities(shooter, searchBox,
                entity -> entity instanceof LivingEntity && entity.isPickable())) {
            Optional<Vec3> intersection = candidate.getBoundingBox().inflate(0.10D).clip(start, end);
            if (intersection.isPresent()) {
                double distanceSquared = start.distanceToSqr(intersection.get());
                if (distanceSquared < nearestDistance) {
                    nearestDistance = distanceSquared;
                    nearest = new RayHit((LivingEntity) candidate,
                            Math.sqrt(distanceSquared), intersection.get());
                }
            }
        }
        return nearest;
    }

    private static final class RayHit {
        private final LivingEntity entity;
        private final double distance;
        private final Vec3 point;

        private RayHit(LivingEntity entity, double distance, Vec3 point) {
            this.entity = entity;
            this.distance = distance;
            this.point = point;
        }
    }

    private static final class PelletHits {
        private int count;
        private int headshotCount;
        private Vec3 firstHeadshotPoint;

        private void add(double distance, boolean headshot, Vec3 point) {
            count++;
            if (headshot) {
                headshotCount++;
                if (firstHeadshotPoint == null) firstHeadshotPoint = point;
            }
        }
    }
}