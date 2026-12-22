package com.kiriknirik.zombieapocalypsepm;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import java.util.Comparator;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.Difficulty;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ZombieApocalypsePM.MOD_ID)
public final class ZombieWorldEvents {
    private ZombieWorldEvents() {}

    /**
     * Zombie-apocalypse rule: reject newly-created non-zombie mobs.
     * Entities already stored in existing chunks are left untouched.
     */
    @SubscribeEvent
    public static void allowOnlyZombiesToJoinWorld(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || event.loadedFromDisk()) {
            return;
        }

        if (event.getEntity() instanceof Mob mob && mob.getType() != EntityType.ZOMBIE) {
            event.setCanceled(true);
            return;
        }

        // Newly spawned zombies immediately notice the nearest non-spectator player.
        if (event.getEntity() instanceof Zombie zombie
                && event.getLevel() instanceof ServerLevel serverLevel) {
            makeZombieNoticePlayer(zombie, serverLevel);
        }
    }

    /**
     * Give zombies a soft "scent" for nearby players. Their normal vanilla melee
     * AI then chooses the walking path and attack behavior; no teleporting or speed boost.
     */
    private static void makeZombieNoticePlayer(Zombie zombie, ServerLevel level) {
        if (zombie.getTarget() != null && zombie.getTarget().isAlive()) {
            return;
        }

        Player nearest = level.players().stream()
                .filter(player -> !player.isSpectator())
                .filter(player -> player.distanceToSqr(zombie) <= 64.0D * 64.0D)
                .min(Comparator.comparingDouble(player -> player.distanceToSqr(zombie)))
                .orElse(null);

        if (nearest != null) {
            zombie.setTarget(nearest);
        }
    }

    /** Keep zombies from remaining on fire in daylight. */
    @SubscribeEvent
    public static void extinguishZombies(LivingEvent.LivingTickEvent event) {
        if (event.getEntity() instanceof Zombie zombie) {
            if (zombie.isOnFire()) {
                zombie.clearFire();
            }

            // Reacquire a nearby player periodically if the current target is lost.
            if (zombie.tickCount % 40 == 0 && zombie.level() instanceof ServerLevel serverLevel) {
                makeZombieNoticePlayer(zombie, serverLevel);
            }
        }
    }

    /** Safety net: fire damage is ignored even if a fire tick slips through. */
    @SubscribeEvent
    public static void blockZombieFireDamage(LivingDamageEvent event) {
        if (event.getEntity() instanceof Zombie && event.getSource().is(DamageTypeTags.IS_FIRE)) {
            event.setCanceled(true);
        }
    }

    /** Every zombie always drops exactly one gunpowder, independent of Looting. */
    @SubscribeEvent
    public static void dropGunpowderFromZombies(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof Zombie zombie) || zombie.level().isClientSide) {
            return;
        }

        ItemEntity drop = new ItemEntity(
                zombie.level(),
                zombie.getX(),
                zombie.getY(),
                zombie.getZ(),
                new ItemStack(Items.GUNPOWDER, 1)
        );
        drop.setDefaultPickUpDelay();
        event.getDrops().add(drop);
    }

    /**
     * Additional daytime outbreak spawns. Vanilla monster spawning is normally
     * blocked by daylight, so this creates a group of 1-3 zombies every 6 seconds
     * near each active non-spectator player, up to a local cap.
     */
    @SubscribeEvent
    public static void spawnDaytimeZombies(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % 120 != 0) {
            return;
        }

        for (ServerLevel level : event.getServer().getAllLevels()) {
            if (level.dimension() != Level.OVERWORLD
                    || level.getDifficulty() == Difficulty.PEACEFUL
                    || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)
                    || level.getDayTime() % 24000L >= 12000L) {
                continue;
            }

            for (var player : level.players()) {
                if (player.isSpectator()) {
                    continue;
                }

                // Keep the outbreak noticeable without allowing an unlimited pile-up.
                AABB nearby = player.getBoundingBox().inflate(40.0D);
                if (level.getEntitiesOfClass(Zombie.class, nearby).size() >= 15) {
                    continue;
                }

                int groupSize = 1 + level.random.nextInt(3); // one, two, or three
                int centerX = player.blockPosition().getX()
                        + (level.random.nextBoolean() ? 1 : -1) * (18 + level.random.nextInt(13));
                int centerZ = player.blockPosition().getZ()
                        + (level.random.nextBoolean() ? 1 : -1) * (18 + level.random.nextInt(13));

                for (int i = 0; i < groupSize; i++) {
                    for (int attempt = 0; attempt < 16; attempt++) {
                        int x = centerX + level.random.nextInt(7) - 3;
                        int z = centerZ + level.random.nextInt(7) - 3;
                        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                        BlockPos pos = new BlockPos(x, y, z);

                        if (!level.getBlockState(pos).isAir()
                                || !level.getBlockState(pos.above()).isAir()
                                || !level.getFluidState(pos).isEmpty()
                                || !level.getBlockState(pos.below()).isSolid()) {
                            continue;
                        }

                        Zombie zombie = net.minecraft.world.entity.EntityType.ZOMBIE.create(level);
                        if (zombie == null) {
                            break;
                        }
                        zombie.moveTo(x + 0.5D, y, z + 0.5D, level.random.nextFloat() * 360.0F, 0.0F);
                        if (!level.noCollision(zombie)) {
                            zombie.discard();
                            continue;
                        }
                        zombie.finalizeSpawn(level, level.getCurrentDifficultyAt(pos),
                                MobSpawnType.EVENT, null, null);
                        level.addFreshEntity(zombie);
                        break;
                    }
                }
            }
        }
    }
}
