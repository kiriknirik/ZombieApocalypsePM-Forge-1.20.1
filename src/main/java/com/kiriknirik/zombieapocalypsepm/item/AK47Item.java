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

import java.util.Optional;

public final class AK47Item extends Item {
    @Override
    public boolean shouldCauseReequipAnimation(net.minecraft.world.item.ItemStack oldStack,
            net.minecraft.world.item.ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    public static final int MAGAZINE_SIZE = 30;
    private static final String AMMO_TAG = "AK47MagazineAmmo";
    private static final double RANGE = 40.0D;
    private static final int COOLDOWN_TICKS = 3;
    private static final int RELOAD_DELAY_TICKS = 16;
    private static final float BODY_DAMAGE = 14.0F;

    public AK47Item(Properties properties) { super(properties); }

    public static int getAmmo(ItemStack stack) {
        return Math.max(0, Math.min(MAGAZINE_SIZE, stack.getOrCreateTag().getInt(AMMO_TAG)));
    }

    private static void setAmmo(ItemStack stack, int amount) {
        stack.getOrCreateTag().putInt(AMMO_TAG, Math.max(0, Math.min(MAGAZINE_SIZE, amount)));
    }

    public static void reload(Player player) {
        ItemStack weapon = player.getMainHandItem();
        if (!(weapon.getItem() instanceof AK47Item)) return;
        if (player.getCooldowns().isOnCooldown(weapon.getItem())) return;
        int current = getAmmo(weapon);
        int needed = MAGAZINE_SIZE - current;
        if (needed <= 0) return;

        int available = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(ModItems.AK47_AMMO.get())) available += stack.getCount();
        }
        int loaded = Math.min(needed, available);
        if (loaded <= 0) return;

        int remaining = loaded;
        for (int slot = 0; slot < player.getInventory().getContainerSize() && remaining > 0; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(ModItems.AK47_AMMO.get())) {
                int take = Math.min(remaining, stack.getCount());
                stack.shrink(take);
                remaining -= take;
            }
        }
        setAmmo(weapon, current + loaded);
        player.getCooldowns().addCooldown(weapon.getItem(), RELOAD_DELAY_TICKS);
        player.getInventory().setChanged();
        player.level().playSound(null, player.blockPosition(), SoundEvents.IRON_DOOR_CLOSE,
                SoundSource.PLAYERS, 0.55F, 0.9F);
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
        Vec3 direction = WeaponAccuracy.apply(level, shooter, shooter.getLookAngle().normalize(), 79);
        Vec3 maxEnd = start.add(direction.scale(RANGE));
        var blockHit = level.clip(new ClipContext(start, maxEnd,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter));
        Vec3 end = blockHit.getType() == HitResult.Type.MISS ? maxEnd : blockHit.getLocation();

        Entity nearestEntity = null;
        Vec3 nearestPoint = null;
        double nearestDistance = start.distanceToSqr(end);
        AABB searchBox = shooter.getBoundingBox().expandTowards(direction.scale(RANGE)).inflate(1.25D);
        for (Entity candidate : level.getEntities(shooter, searchBox,
                entity -> entity instanceof LivingEntity && entity.isPickable())) {
            Optional<Vec3> intersection = candidate.getBoundingBox().inflate(0.08D).clip(start, end);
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
            boolean headshot = WeaponDamage.isHeadshot(target, nearestPoint);
            float damage = headshot ? BODY_DAMAGE * 2.0F : BODY_DAMAGE;
            if (headshot) WeaponDamage.showHeadshot(level, shooter, nearestPoint);
            target.hurt(WeaponDamage.firearmDamageSource(level, shooter), damage);
            end = nearestPoint;
            level.sendParticles(ParticleTypes.CRIT, end.x, end.y, end.z,
                    6, 0.09D, 0.09D, 0.09D, 0.03D);
        }

        double distance = start.distanceTo(end);
        int steps = Math.max(1, (int) Math.ceil(distance * 0.55D));
        for (int i = 1; i < steps; i += 2) {
            Vec3 point = start.lerp(end, (double) i / steps);
            level.sendParticles(ParticleTypes.SMOKE, point.x, point.y, point.z,
                    1, 0.012D, 0.012D, 0.012D, 0.0D);
        }
        Vec3 muzzle = start.add(direction.scale(0.65D));
        level.sendParticles(ParticleTypes.SMOKE, muzzle.x, muzzle.y, muzzle.z,
                5, 0.06D, 0.06D, 0.06D, 0.012D);
        level.playSound(null, shooter.blockPosition(), SoundEvents.FIRECHARGE_USE,
                SoundSource.PLAYERS, SilencerItem.adjustVolume(shooter.getMainHandItem(), 0.75F), 1.15F + level.random.nextFloat() * 0.08F);
        com.kiriknirik.zombieapocalypsepm.ZombieWorldEvents.reportGunshot(level, shooter,
                SilencerItem.adjustRadius(shooter.getMainHandItem(), 72.0D));
    }
}
