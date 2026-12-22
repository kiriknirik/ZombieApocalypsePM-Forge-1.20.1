package com.kiriknirik.zombieapocalypsepm;

import com.kiriknirik.zombieapocalypsepm.registry.ModItems;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.Comparator;

public class SettlementGuard extends Zombie {
    private int shotCooldown;

    public SettlementGuard(EntityType<? extends Zombie> type, Level level) {
        super(type, level);
        this.setCanPickUpLoot(false);
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.MP5.get()));
        this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(32.0D);
        this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.24D);
        this.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(28.0D);
        this.setHealth(32.0F);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(6, new RandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide || !(this.level() instanceof ServerLevel level)) return;
        if (shotCooldown > 0) shotCooldown--;

        if (this.tickCount % 10 == 0) {
            Zombie target = level.getEntitiesOfClass(Zombie.class, this.getBoundingBox().inflate(28.0D),
                    z -> z != this && z.getType() == EntityType.ZOMBIE && z.isAlive() && !z.isNoAi())
                    .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
            if (target != null) {
                this.getLookControl().setLookAt(target, 30.0F, 30.0F);
                if (this.distanceToSqr(target) > 100.0D) {
                    this.getNavigation().moveTo(target, 1.05D);
                } else {
                    this.getNavigation().stop();
                }
                if (shotCooldown == 0 && this.distanceToSqr(target) <= 28.0D * 28.0D
                        && this.hasLineOfSight(target)) {
                    shootAt(target, level);
                    shotCooldown = 12;
                }
            }
        }
    }

    private void shootAt(LivingEntity target, ServerLevel level) {
        Arrow bullet = new Arrow(level, this);
        double dx = target.getX() - this.getX();
        double dy = target.getY(0.55D) - bullet.getY();
        double dz = target.getZ() - this.getZ();
        bullet.setBaseDamage(3.0D);
        bullet.setKnockback(0);
        bullet.shoot(dx, dy, dz, 3.0F, 1.2F);
        level.addFreshEntity(bullet);
    }
}
