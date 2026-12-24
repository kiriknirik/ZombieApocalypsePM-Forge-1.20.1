package com.kiriknirik.zombieapocalypsepm;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/**
 * A recurring siege that targets each player's registered Overworld bed.
 *
 * The raid is stored on the player, while spawned zombies carry the owner's UUID
 * and the captured home coordinates. This keeps an active siege tied to the old
 * home even if its bed is moved or destroyed.
 */
@Mod.EventBusSubscriber(modid = ZombieApocalypsePM.MOD_ID)
public final class BedSiegeEvents {
    private static final String ACTIVE_TAG = "ZombieApocalypseBedSiegeActive";
    private static final String NEXT_DAY_TAG = "ZombieApocalypseBedSiegeNextDay";
    private static final String SCHEDULE_VERSION_TAG = "ZombieApocalypseBedSiegeScheduleVersion";
    private static final String WAVE_NUMBER_TAG = "ZombieApocalypseBedSiegeWaveNumber";
    private static final String HOME_X_TAG = "ZombieApocalypseBedSiegeHomeX";
    private static final String HOME_Y_TAG = "ZombieApocalypseBedSiegeHomeY";
    private static final String HOME_Z_TAG = "ZombieApocalypseBedSiegeHomeZ";
    private static final String SPAWN_INDEX_TAG = "ZombieApocalypseBedSiegeSpawnIndex";
    private static final String SPAWN_COMPLETE_TAG = "ZombieApocalypseBedSiegeSpawnComplete";
    private static final String KILLED_COUNT_TAG = "ZombieApocalypseBedSiegeKilledCount";

    private static final String SIEGE_ZOMBIE_TAG = "ZombieApocalypseBedSiegeZombie";
    private static final String SIEGE_OWNER_TAG = "ZombieApocalypseBedSiegeOwner";
    private static final String ZOMBIE_HOME_X_TAG = "ZombieApocalypseBedSiegeZombieHomeX";
    private static final String ZOMBIE_HOME_Y_TAG = "ZombieApocalypseBedSiegeZombieHomeY";
    private static final String ZOMBIE_HOME_Z_TAG = "ZombieApocalypseBedSiegeZombieHomeZ";
    private static final String SIEGE_WAVE_TAG = "ZombieApocalypseBedSiegeZombieWave";
    private static final String KILL_CREDITED_TAG = "ZombieApocalypseBedSiegeKillCredited";
    private static final String STUCK_TICKS_TAG = "ZombieApocalypseBedSiegeStuckTicks";
    private static final String TRAVEL_TICKS_TAG = "ZombieApocalypseBedSiegeTravelTicks";
    private static final String LAST_HOME_DISTANCE_TAG = "ZombieApocalypseBedSiegeLastHomeDistance";
    private static final String FINAL_RESCUE_TAG = "ZombieApocalypseBedSiegeFinalRescue";
    private static final String AGGRO_LOCKED_TAG = "ZombieApocalypseBedSiegeAggroLocked";

    private static final int DAYS_BETWEEN_SIEGES = 10;
    private static final int TOTAL_ZOMBIES = 30;
    private static final int ZOMBIES_PER_TICK = 3;
    private static final int MIN_SPAWN_RADIUS = 40;
    private static final int MAX_SPAWN_RADIUS = 60;
    private static final int TRACK_RADIUS = 72;
    private static final double OWNER_AGGRO_LOCK_RADIUS = 48.0D;
    private static final double SURFACE_WAYPOINT_DISTANCE = 7.0D;
    private static final int STUCK_CHECK_INTERVAL = 20;
    private static final int STUCK_TELEPORT_TICKS = 200;
    private static final int MAX_TRAVEL_TICKS = 900;
    private static final double MIN_HOME_PROGRESS_PER_CHECK = 0.75D;
    private static final double STUCK_TELEPORT_MIN_RADIUS = 16.0D;
    private static final double STUCK_TELEPORT_MAX_RADIUS = 26.0D;
    private static final double FINAL_RESCUE_MIN_RADIUS = 24.0D;
    private static final double FINAL_RESCUE_MAX_RADIUS = 34.0D;

    private BedSiegeEvents() {}

    public static boolean hasActiveSiege(Player player) {
        return player.getPersistentData().getBoolean(ACTIVE_TAG);
    }

    public static boolean isSiegeZombie(Zombie zombie) {
        return zombie.getPersistentData().getBoolean(SIEGE_ZOMBIE_TAG);
    }

    /**
     * Check each online player's ten-day schedule once per second.
     * If the home chunks are unloaded, the siege remains pending rather than
     * force-loading a large area; spawning begins when that area is loaded.
     */
    @SubscribeEvent
    public static void tickBedSieges(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % 20 != 0) {
            return;
        }

        ServerLevel overworld = event.getServer().getLevel(Level.OVERWORLD);
        if (overworld == null) return;

        long currentDay = overworld.getDayTime() / 24000L;
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            var data = player.getPersistentData();

            if (data.getBoolean(ACTIVE_TAG) && currentDay >= data.getLong(NEXT_DAY_TAG)) {
                player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                        "§eНОВАЯ ВОЛНА НЕ НАЧАЛАСЬ! §fПредыдущая орда ещё не уничтожена. "
                                + "Добей всех зомби — после зачистки начнётся новый отсчёт в 10 дней."),
                        false);
                data.putLong(NEXT_DAY_TAG, currentDay + DAYS_BETWEEN_SIEGES);
            }

            if (!data.getBoolean(ACTIVE_TAG)) {
                BlockPos respawn = player.getRespawnPosition();
                boolean hasOverworldBedPoint = respawn != null
                        && player.getRespawnDimension().equals(Level.OVERWORLD);

                // The first siege is aligned to the tenth world day (then day 20,
                // day 30, etc.), rather than accidentally shifting to day 11 when
                // the player first sleeps and registers the bed on day 1.
                if (!data.contains(NEXT_DAY_TAG)) {
                    if (hasOverworldBedPoint) {
                        data.putLong(NEXT_DAY_TAG, getNextTenDayMilestone(currentDay));
                        data.putInt(SCHEDULE_VERSION_TAG, 1);
                    }
                    continue;
                }

                // Migrate schedules created by the previous implementation. This
                // also corrects an old day-11 target to day 10 if the player is
                // currently testing the first siege on day 10.
                if (data.getInt(SCHEDULE_VERSION_TAG) < 1 && hasOverworldBedPoint) {
                    data.putLong(NEXT_DAY_TAG, getNextTenDayMilestone(currentDay));
                    data.putInt(SCHEDULE_VERSION_TAG, 1);
                }

                if (currentDay < data.getLong(NEXT_DAY_TAG)) continue;

                // A removed bed or a spawn point in another dimension skips this cycle.
                // The next check is ten days later; placing a new bed does not cause
                // an immediate surprise attack.
                if (respawn == null || !player.getRespawnDimension().equals(Level.OVERWORLD)) {
                    postponeSiege(data, currentDay);
                    player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                            "§7Осада пропущена: нет зарегистрированной кровати в обычном мире. "
                                    + "Следующая проверка через 10 игровых дней."), false);
                    continue;
                }

                // Do not load a distant home chunk just to inspect it. Validate the
                // actual bed as soon as the chunk is naturally loaded.
                if (!overworld.hasChunkAt(respawn)) continue;

                if (!(overworld.getBlockState(respawn).getBlock()
                        instanceof net.minecraft.world.level.block.BedBlock)) {
                    postponeSiege(data, currentDay);
                    player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                            "§7Осада пропущена: зарегистрированная кровать уничтожена. "
                                    + "Установи и зарегистрируй новую кровать; следующая проверка через 10 игровых дней."),
                            false);
                    continue;
                }

                startSiege(player, respawn, currentDay);
            }

            if (data.getBoolean(ACTIVE_TAG)) {
                updateActiveSiege(player, overworld, currentDay);
            }
        }
    }

    private static void startSiege(ServerPlayer player, BlockPos bed, long currentDay) {
        var data = player.getPersistentData();
        data.putBoolean(ACTIVE_TAG, true);
        int waveNumber = data.getInt(WAVE_NUMBER_TAG) + 1;
        data.putInt(WAVE_NUMBER_TAG, waveNumber);
        data.putLong(NEXT_DAY_TAG, currentDay + DAYS_BETWEEN_SIEGES);
        data.putInt(HOME_X_TAG, bed.getX());
        data.putInt(HOME_Y_TAG, bed.getY());
        data.putInt(HOME_Z_TAG, bed.getZ());
        data.putInt(SPAWN_INDEX_TAG, 0);
        data.putBoolean(SPAWN_COMPLETE_TAG, false);
        data.putInt(KILLED_COUNT_TAG, 0);

        player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                "§4ВОЛНА №" + waveNumber + " НАЧАЛАСЬ! §cБольшая орда из 30 зомби направляется к твоему убежищу."), false);
    }

    private static long getNextTenDayMilestone(long currentDay) {
        if (currentDay <= 0L) return DAYS_BETWEEN_SIEGES;
        return ((currentDay + DAYS_BETWEEN_SIEGES - 1L) / DAYS_BETWEEN_SIEGES)
                * DAYS_BETWEEN_SIEGES;
    }

    private static void postponeSiege(net.minecraft.nbt.CompoundTag data, long currentDay) {
        data.putLong(NEXT_DAY_TAG, currentDay + DAYS_BETWEEN_SIEGES);
    }

    private static void updateActiveSiege(ServerPlayer player, ServerLevel overworld, long currentDay) {
        var data = player.getPersistentData();
        BlockPos home = new BlockPos(data.getInt(HOME_X_TAG),
                data.getInt(HOME_Y_TAG), data.getInt(HOME_Z_TAG));
        int spawned = data.getInt(SPAWN_INDEX_TAG);

        if (spawned < TOTAL_ZOMBIES) {
            int createdThisTick = 0;
            while (spawned < TOTAL_ZOMBIES && createdThisTick < ZOMBIES_PER_TICK) {
                if (!spawnSiegeZombie(overworld, player, home, spawned)) {
                    // The ring around the home is not currently loaded or has no
                    // safe ground. Retry later instead of loading or altering terrain.
                    break;
                }
                spawned++;
                createdThisTick++;
                data.putInt(SPAWN_INDEX_TAG, spawned);
            }

            if (spawned >= TOTAL_ZOMBIES) {
                data.putBoolean(SPAWN_COMPLETE_TAG, true);
                player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                        "§4ВОЛНА №" + data.getInt(WAVE_NUMBER_TAG) + " РАЗВЁРНУТА! §cВсе 30 зомби вышли к твоему убежищу."), false);
                if (data.getInt(KILLED_COUNT_TAG) >= TOTAL_ZOMBIES) {
                    completeSiege(player, currentDay);
                }
            }
            return;
        }

        if (data.getInt(KILLED_COUNT_TAG) >= TOTAL_ZOMBIES - 5
                && data.getInt(KILLED_COUNT_TAG) < TOTAL_ZOMBIES) {
            int rescued = rescueLastSiegeZombies(overworld, player, home);
            if (rescued > 0) {
                player.displayClientMessage(Component.literal(
                        "§eПОСЛЕДНИЕ ЗОМБИ ОРДЫ ПОДСВЕЧЕНЫ! §fОни выведены на безопасную поверхность в 24–34 блоках от кровати."),
                        false);
            }
            return;
        }

        // New waves finish from the death counter immediately. The old loaded-area
        // scan remains only for a siege that was already active before this update.
        if (data.contains(KILLED_COUNT_TAG)
                || !data.getBoolean(SPAWN_COMPLETE_TAG)
                || !isSiegeAreaLoaded(overworld, home)) {
            return;
        }

        AABB searchArea = new AABB(
                home.getX() - TRACK_RADIUS, overworld.getMinBuildHeight(), home.getZ() - TRACK_RADIUS,
                home.getX() + TRACK_RADIUS + 1, overworld.getMaxBuildHeight(),
                home.getZ() + TRACK_RADIUS + 1);
        String ownerId = player.getUUID().toString();
        boolean anySurvivors = !overworld.getEntitiesOfClass(
                Zombie.class, searchArea, zombie -> isSiegeZombieForPlayer(zombie, ownerId)
        ).isEmpty();

        if (!anySurvivors) {
            completeSiege(player, currentDay);
        }
    }

    @SubscribeEvent
    public static void countSiegeZombieDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Zombie zombie)
                || zombie.level().isClientSide
                || !isSiegeZombie(zombie)
                || !(zombie.level() instanceof ServerLevel level)) {
            return;
        }

        var zombieData = zombie.getPersistentData();
        if (zombieData.getBoolean(KILL_CREDITED_TAG)) return;

        String ownerId = zombieData.getString(SIEGE_OWNER_TAG);
        if (ownerId.isEmpty()) return;

        ServerPlayer owner;
        try {
            owner = level.getServer().getPlayerList().getPlayer(UUID.fromString(ownerId));
        } catch (IllegalArgumentException ignored) {
            return;
        }
        if (owner == null) return;

        var ownerData = owner.getPersistentData();
        int zombieWave = zombieData.getInt(SIEGE_WAVE_TAG);
        if (!ownerData.getBoolean(ACTIVE_TAG)
                || !ownerData.contains(KILLED_COUNT_TAG)
                || (zombieWave > 0 && zombieWave != ownerData.getInt(WAVE_NUMBER_TAG))) {
            return;
        }

        zombieData.putBoolean(KILL_CREDITED_TAG, true);
        int killed = Math.min(TOTAL_ZOMBIES, ownerData.getInt(KILLED_COUNT_TAG) + 1);
        ownerData.putInt(KILLED_COUNT_TAG, killed);

        if (killed >= TOTAL_ZOMBIES
                && ownerData.getInt(SPAWN_INDEX_TAG) >= TOTAL_ZOMBIES
                && ownerData.getBoolean(SPAWN_COMPLETE_TAG)) {
            completeSiege(owner, level.getDayTime() / 24000L);
        } else {
            owner.displayClientMessage(Component.literal(
                    "§eЗачистка орды: §f" + killed + "/" + TOTAL_ZOMBIES + " зомби уничтожено."), true);
            if (killed >= TOTAL_ZOMBIES - 5 && killed < TOTAL_ZOMBIES
                    && ownerData.getBoolean(SPAWN_COMPLETE_TAG)) {
                BlockPos home = new BlockPos(ownerData.getInt(HOME_X_TAG),
                        ownerData.getInt(HOME_Y_TAG), ownerData.getInt(HOME_Z_TAG));
                int rescued = rescueLastSiegeZombies(level, owner, home);
                if (rescued > 0) {
                    owner.displayClientMessage(Component.literal(
                            "§eПОСЛЕДНИЕ ЗОМБИ ОРДЫ ПОДСВЕЧЕНЫ! §fОни выведены на безопасную поверхность в 24–34 блоках от кровати."),
                            false);
                }
            }
        }
    }

    private static void completeSiege(ServerPlayer player, long currentDay) {
        var data = player.getPersistentData();
        if (!data.getBoolean(ACTIVE_TAG)) return;

        int waveNumber = data.getInt(WAVE_NUMBER_TAG);
        data.putBoolean(ACTIVE_TAG, false);
        data.putLong(NEXT_DAY_TAG, currentDay + DAYS_BETWEEN_SIEGES);
        data.remove(HOME_X_TAG);
        data.remove(HOME_Y_TAG);
        data.remove(HOME_Z_TAG);
        data.remove(SPAWN_INDEX_TAG);
        data.remove(SPAWN_COMPLETE_TAG);
        data.remove(KILLED_COUNT_TAG);

        player.displayClientMessage(Component.literal(
                "§aВОЛНА №" + waveNumber + " ПОЛНОСТЬЮ ЗАЧИЩЕНА! §fУничтожены все 30 зомби орды. "
                        + "Счётчик зачистки сброшен — следующая волна через 10 игровых дней."), false);
    }

    private static boolean isSiegeZombieForPlayer(Zombie zombie, String ownerId) {
        return isSiegeZombie(zombie)
                && ownerId.equals(zombie.getPersistentData().getString(SIEGE_OWNER_TAG));
    }

    private static boolean isSiegeZombieForWave(Zombie zombie, String ownerId, int waveNumber) {
        return isSiegeZombieForPlayer(zombie, ownerId)
                && zombie.getPersistentData().getInt(SIEGE_WAVE_TAG) == waveNumber;
    }

    /**
     * Selects a safe, exposed surface point around the outside of the home area.
     * The wider ring keeps the final straggler away from the bed itself, even
     * when the player's base is large.
     */
    private static Vec3 findFinalRescuePosition(ServerLevel level, Zombie zombie,
                                                 BlockPos home, ServerPlayer owner) {
        Vec3 best = null;
        double bestScore = Double.MAX_VALUE;

        for (int attempt = 0; attempt < 256; attempt++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0D;
            double radius = FINAL_RESCUE_MIN_RADIUS
                    + level.random.nextDouble() * (FINAL_RESCUE_MAX_RADIUS - FINAL_RESCUE_MIN_RADIUS);
            int x = (int) Math.floor(home.getX() + 0.5D + Math.cos(angle) * radius);
            int z = (int) Math.floor(home.getZ() + 0.5D + Math.sin(angle) * radius);
            if (!level.hasChunkAt(new BlockPos(x, level.getMinBuildHeight(), z))) continue;

            Vec3 surface = ZombieWorldEvents.findZombieSpawnPosition(level, x, z);
            if (surface == null || surface.y + 2.0D >= level.getMaxBuildHeight()) continue;

            double dx = surface.x - (home.getX() + 0.5D);
            double dz = surface.z - (home.getZ() + 0.5D);
            double distance = Math.sqrt(dx * dx + dz * dz);
            if (distance < FINAL_RESCUE_MIN_RADIUS - 1.0D
                    || distance > FINAL_RESCUE_MAX_RADIUS + 1.0D) continue;

            AABB destinationBox = zombie.getBoundingBox().move(
                    surface.x - zombie.getX(), surface.y - zombie.getY(), surface.z - zombie.getZ());
            if (!level.noCollision(zombie, destinationBox)) continue;
            if (!level.getEntitiesOfClass(Zombie.class,
                    destinationBox.inflate(1.25D, 0.35D, 1.25D),
                    other -> other != zombie && other.isAlive()).isEmpty()) continue;
            if (owner != null && owner.isAlive() && owner.serverLevel() == level
                    && owner.distanceToSqr(surface.x, surface.y, surface.z) < 16.0D) {
                continue;
            }

            double verticalPenalty = Math.abs(surface.y - (home.getY() + 1.0D));
            double score = Math.abs(distance - 29.0D) + verticalPenalty * 0.12D;
            if (score < bestScore) {
                bestScore = score;
                best = surface;
            }
        }
        return best;
    }

    /**
     * When five or fewer members remain, move every unrescued survivor to a
     * visible surface rally ring around the home. The search is retried until
     * a loaded safe point is available; each survivor is moved only once.
     */
    private static int rescueLastSiegeZombies(ServerLevel level, ServerPlayer owner, BlockPos home) {
        int rescueRadius = TRACK_RADIUS + 64;
        AABB searchArea = new AABB(
                home.getX() - rescueRadius, level.getMinBuildHeight(), home.getZ() - rescueRadius,
                home.getX() + rescueRadius + 1, level.getMaxBuildHeight(),
                home.getZ() + rescueRadius + 1);
        String ownerId = owner.getUUID().toString();
        int waveNumber = owner.getPersistentData().getInt(WAVE_NUMBER_TAG);
        int rescued = 0;

        for (Zombie zombie : level.getEntitiesOfClass(
                Zombie.class, searchArea,
                entity -> isSiegeZombieForWave(entity, ownerId, waveNumber)
                        && !entity.getPersistentData().getBoolean(KILL_CREDITED_TAG)
                        && !entity.getPersistentData().getBoolean(FINAL_RESCUE_TAG))) {
            Vec3 destination = findFinalRescuePosition(level, zombie, home, owner);
            if (destination == null) continue;

            zombie.getNavigation().stop();
            zombie.setTarget(null);
            zombie.moveTo(destination.x, destination.y, destination.z,
                    level.random.nextFloat() * 360.0F, 0.0F);
            zombie.setDeltaMovement(Vec3.ZERO);
            zombie.setGlowingTag(true);
            zombie.getPersistentData().putBoolean(FINAL_RESCUE_TAG, true);
            zombie.getPersistentData().putInt(STUCK_TICKS_TAG, 0);
            zombie.getPersistentData().putInt(TRAVEL_TICKS_TAG, 0);
            rescued++;
        }
        return rescued;
    }

    private static boolean isSiegeAreaLoaded(ServerLevel level, BlockPos home) {
        int minChunkX = (home.getX() - TRACK_RADIUS) >> 4;
        int maxChunkX = (home.getX() + TRACK_RADIUS) >> 4;
        int minChunkZ = (home.getZ() - TRACK_RADIUS) >> 4;
        int maxChunkZ = (home.getZ() + TRACK_RADIUS) >> 4;

        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                BlockPos probe = new BlockPos(chunkX << 4, level.getMinBuildHeight(), chunkZ << 4);
                if (!level.hasChunkAt(probe)) return false;
            }
        }
        return true;
    }

    private static boolean spawnSiegeZombie(ServerLevel level, ServerPlayer owner,
                                             BlockPos home, int index) {
        for (int attempt = 0; attempt < 128; attempt++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0D;
            int radius = MIN_SPAWN_RADIUS
                    + level.random.nextInt(MAX_SPAWN_RADIUS - MIN_SPAWN_RADIUS + 1);
            int x = home.getX() + (int) Math.round(Math.cos(angle) * radius);
            int z = home.getZ() + (int) Math.round(Math.sin(angle) * radius);

            BlockPos chunkProbe = new BlockPos(x, level.getMinBuildHeight(), z);
            if (!level.hasChunkAt(chunkProbe)) continue;

            Vec3 spawn = ZombieWorldEvents.findZombieSpawnPosition(level, x, z);
            if (spawn == null || spawn.y + 2.0D >= level.getMaxBuildHeight()) continue;
            BlockPos spawnPos = BlockPos.containing(spawn);

            Zombie zombie = net.minecraft.world.entity.EntityType.ZOMBIE.create(level);
            if (zombie == null) return false;

            zombie.moveTo(spawn.x, spawn.y, spawn.z,
                    level.random.nextFloat() * 360.0F, 0.0F);
            if (!level.noCollision(zombie)) {
                zombie.discard();
                continue;
            }

            zombie.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos),
                    MobSpawnType.EVENT, null, null);
            zombie.setPersistenceRequired();

            var zombieData = zombie.getPersistentData();
            zombieData.putBoolean(SIEGE_ZOMBIE_TAG, true);
            zombieData.putString(SIEGE_OWNER_TAG, owner.getUUID().toString());
            zombieData.putInt(ZOMBIE_HOME_X_TAG, home.getX());
            zombieData.putInt(ZOMBIE_HOME_Y_TAG, home.getY());
            zombieData.putInt(ZOMBIE_HOME_Z_TAG, home.getZ());
            zombieData.putInt(SIEGE_WAVE_TAG, owner.getPersistentData().getInt(WAVE_NUMBER_TAG));
            double initialHomeDx = spawn.x - (home.getX() + 0.5D);
            double initialHomeDz = spawn.z - (home.getZ() + 0.5D);
            zombieData.putDouble(LAST_HOME_DISTANCE_TAG,
                    Math.sqrt(initialHomeDx * initialHomeDx + initialHomeDz * initialHomeDz));
            zombieData.putInt(STUCK_TICKS_TAG, 0);
            zombieData.putInt(TRAVEL_TICKS_TAG, 0);
            // Keep siege zombies in the surface area around the registered home.
            zombie.restrictTo(home, TRACK_RADIUS);

            // Keep the proposed 30-zombie composition fixed for now.
            if (index < 20) {
                zombieData.putBoolean("ZombieApocalypseBedSiegeNormal", true);
            } else if (index < 22) {
                zombieData.putBoolean("ZombieApocalypseHordeRunner", true);
            } else if (index < 28) {
                zombieData.putBoolean("ZombieApocalypseHordeArmored", true);
            } else {
                zombieData.putBoolean("ZombieApocalypseHordeHeavy", true);
            }

            if (level.addFreshEntity(zombie)) return true;
            zombie.discard();
        }
        return false;
    }

    /**
     * Picks a walkable surface waypoint that makes measurable progress toward
     * the bed while keeping the next path segment short and near the current
     * surface height. The vanilla navigator then routes around local obstacles.
     */
    private static Vec3 findSurfaceWaypoint(ServerLevel level, Zombie zombie,
                                            int homeX, int homeY, int homeZ) {
        double toHomeX = homeX + 0.5D - zombie.getX();
        double toHomeZ = homeZ + 0.5D - zombie.getZ();
        double distance = Math.sqrt(toHomeX * toHomeX + toHomeZ * toHomeZ);
        if (distance < 1.5D) return null;

        double dirX = toHomeX / distance;
        double dirZ = toHomeZ / distance;
        double step = Math.min(SURFACE_WAYPOINT_DISTANCE, Math.max(2.0D, distance - 1.0D));
        int centerX = (int) Math.floor(zombie.getX() + dirX * step);
        int centerZ = (int) Math.floor(zombie.getZ() + dirZ * step);
        double currentHomeDistance = distance;
        Vec3 best = null;
        double bestScore = Double.MAX_VALUE;

        // Search a small fan ahead and to either side. Only real, dry ground
        // with two blocks of clearance is accepted by findZombieSpawnPosition.
        for (int radius = 0; radius <= 5; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    int x = centerX + dx;
                    int z = centerZ + dz;
                    BlockPos probe = new BlockPos(x, level.getMinBuildHeight(), z);
                    if (!level.hasChunkAt(probe)) continue;

                    Vec3 surface = ZombieWorldEvents.findZombieSpawnPosition(level, x, z);
                    if (surface == null) continue;
                    double verticalDelta = Math.abs(surface.y - zombie.getY());
                    if (verticalDelta > 3.5D) continue;

                    double nextHomeX = homeX + 0.5D - surface.x;
                    double nextHomeZ = homeZ + 0.5D - surface.z;
                    double nextHomeDistance = Math.sqrt(nextHomeX * nextHomeX + nextHomeZ * nextHomeZ);
                    if (nextHomeDistance >= currentHomeDistance - 1.0D) continue;

                    double lateralPenalty = Math.abs(dx * -dirZ + dz * dirX);
                    double score = nextHomeDistance + verticalDelta * 2.5D + lateralPenalty * 0.7D;
                    if (score < bestScore) {
                        bestScore = score;
                        best = surface;
                    }
                }
            }
            if (best != null) break;
        }
        return best;
    }

    /**
     * Finds a safe, loaded surface position much closer to the bed. This is the
     * recovery route for siege zombies that cannot make reliable pathfinding progress.
     */
    private static Vec3 findSiegeTeleportPosition(ServerLevel level, Zombie zombie,
                                                   int homeX, int homeZ, double currentDistance,
                                                   ServerPlayer owner) {
        boolean finalGroup = zombie.getPersistentData().getBoolean(FINAL_RESCUE_TAG);
        double minRadius = finalGroup ? FINAL_RESCUE_MIN_RADIUS : STUCK_TELEPORT_MIN_RADIUS;
        double allowedMaxRadius = finalGroup ? FINAL_RESCUE_MAX_RADIUS : STUCK_TELEPORT_MAX_RADIUS;
        if (currentDistance <= minRadius + 2.5D) return null;

        double maxRadius = Math.min(allowedMaxRadius, currentDistance - 2.5D);
        if (maxRadius <= minRadius) return null;
        Vec3 best = null;
        double bestScore = Double.MAX_VALUE;

        for (int attempt = 0; attempt < 96; attempt++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0D;
            double radius = minRadius + level.random.nextDouble() * (maxRadius - minRadius);
            int x = (int) Math.floor(homeX + 0.5D + Math.cos(angle) * radius);
            int z = (int) Math.floor(homeZ + 0.5D + Math.sin(angle) * radius);
            BlockPos probe = new BlockPos(x, level.getMinBuildHeight(), z);
            if (!level.hasChunkAt(probe)) continue;

            Vec3 surface = ZombieWorldEvents.findZombieSpawnPosition(level, x, z);
            if (surface == null || surface.y + 2.0D >= level.getMaxBuildHeight()) continue;

            double dx = surface.x - (homeX + 0.5D);
            double dz = surface.z - (homeZ + 0.5D);
            double distanceToHome = Math.sqrt(dx * dx + dz * dz);
            if (distanceToHome < minRadius
                    || distanceToHome > allowedMaxRadius
                    || distanceToHome >= currentDistance - 2.0D) continue;

            // Do not teleport into blocks, water, or directly on top of the player.
            AABB destinationBox = zombie.getBoundingBox().move(
                    surface.x - zombie.getX(), surface.y - zombie.getY(), surface.z - zombie.getZ());
            if (!level.noCollision(zombie, destinationBox)) continue;
            if (!level.getEntitiesOfClass(Zombie.class,
                    destinationBox.inflate(1.25D, 0.35D, 1.25D),
                    other -> other != zombie && other.isAlive()).isEmpty()) continue;
            if (owner != null && owner.isAlive() && owner.serverLevel() == level
                    && owner.distanceToSqr(surface.x, surface.y, surface.z) < 2.25D) {
                continue;
            }

            double preferredRadius = finalGroup ? 29.0D : 21.0D;
            double score = Math.abs(distanceToHome - preferredRadius)
                    + Math.abs(surface.y - zombie.getY()) * 0.05D;
            if (score < bestScore) {
                bestScore = score;
                best = surface;
            }
        }
        return best;
    }

    /**
     * Detects a siege zombie that has not closed the distance to the bed for
     * ten seconds, or has been travelling for 45 seconds, and moves it to a
     * safe surface point within roughly 16-26 blocks of the captured home.
     */
    private static boolean recoverStuckSiegeZombie(Zombie zombie, ServerLevel level,
                                                    int homeX, int homeZ, double homeDistance,
                                                    ServerPlayer owner) {
        var data = zombie.getPersistentData();

        if (homeDistance <= 2.0D) {
            data.putDouble(LAST_HOME_DISTANCE_TAG, homeDistance);
            data.putInt(STUCK_TICKS_TAG, 0);
            data.putInt(TRAVEL_TICKS_TAG, 0);
            return false;
        }

        if (!data.contains(LAST_HOME_DISTANCE_TAG)) {
            data.putDouble(LAST_HOME_DISTANCE_TAG, homeDistance);
            data.putInt(STUCK_TICKS_TAG, 0);
            data.putInt(TRAVEL_TICKS_TAG, 0);
            return false;
        }

        if (zombie.tickCount % STUCK_CHECK_INTERVAL != 0) return false;

        double previousDistance = data.getDouble(LAST_HOME_DISTANCE_TAG);
        int stuckTicks = data.getInt(STUCK_TICKS_TAG);
        int travelTicks = data.getInt(TRAVEL_TICKS_TAG) + STUCK_CHECK_INTERVAL;

        if (previousDistance - homeDistance >= MIN_HOME_PROGRESS_PER_CHECK) {
            stuckTicks = 0;
        } else {
            stuckTicks += STUCK_CHECK_INTERVAL;
        }

        data.putDouble(LAST_HOME_DISTANCE_TAG, homeDistance);
        data.putInt(STUCK_TICKS_TAG, stuckTicks);
        data.putInt(TRAVEL_TICKS_TAG, travelTicks);

        if (stuckTicks < STUCK_TELEPORT_TICKS && travelTicks < MAX_TRAVEL_TICKS) {
            return false;
        }

        Vec3 destination = findSiegeTeleportPosition(
                level, zombie, homeX, homeZ, homeDistance, owner);
        if (destination == null) return false;

        zombie.getNavigation().stop();
        zombie.setTarget(null);
        zombie.moveTo(destination.x, destination.y, destination.z,
                level.random.nextFloat() * 360.0F, 0.0F);
        zombie.setDeltaMovement(Vec3.ZERO);

        double newDx = destination.x - (homeX + 0.5D);
        double newDz = destination.z - (homeZ + 0.5D);
        data.putDouble(LAST_HOME_DISTANCE_TAG, Math.sqrt(newDx * newDx + newDz * newDz));
        data.putInt(STUCK_TICKS_TAG, 0);
        data.putInt(TRAVEL_TICKS_TAG, 0);
        return true;
    }

    /**
     * Siege zombies stay around the captured bed while their owner is away.
     * When that owner comes within range, they converge on the owner. Stalled
     * zombies are recovered to a safe surface position near the bed.
     */
    public static void tickSiegeZombie(Zombie zombie, ServerLevel level) {
        var data = zombie.getPersistentData();
        int homeX = data.getInt(ZOMBIE_HOME_X_TAG);
        int homeY = data.getInt(ZOMBIE_HOME_Y_TAG);
        int homeZ = data.getInt(ZOMBIE_HOME_Z_TAG);

        ServerPlayer owner = null;
        String ownerId = data.getString(SIEGE_OWNER_TAG);
        if (!ownerId.isEmpty()) {
            try {
                owner = level.getServer().getPlayerList().getPlayer(UUID.fromString(ownerId));
            } catch (IllegalArgumentException ignored) {
                // A malformed/missing owner id leaves the zombie waiting at its target.
            }
        }

        double homeDx = zombie.getX() - (homeX + 0.5D);
        double homeDz = zombie.getZ() - (homeZ + 0.5D);
        double homeDistanceSqr = homeDx * homeDx + homeDz * homeDz;
        double homeDistance = Math.sqrt(homeDistanceSqr);

        if (recoverStuckSiegeZombie(zombie, level, homeX, homeZ, homeDistance, owner)) {
            homeDx = zombie.getX() - (homeX + 0.5D);
            homeDz = zombie.getZ() - (homeZ + 0.5D);
            homeDistanceSqr = homeDx * homeDx + homeDz * homeDz;
        }

        // Once the owner enters the siege area, this zombie permanently locks
        // onto them. The flag survives distance, line-of-sight changes and reloads.
        // Until then, the captured bed remains the navigation objective.
        boolean ownerAvailable = owner != null && owner.isAlive() && owner.serverLevel() == level;
        boolean ownerInSiegeArea = ownerAvailable
                && owner.distanceToSqr(homeX + 0.5D, homeY + 1.0D, homeZ + 0.5D)
                <= OWNER_AGGRO_LOCK_RADIUS * OWNER_AGGRO_LOCK_RADIUS;
        if (ownerInSiegeArea) {
            data.putBoolean(AGGRO_LOCKED_TAG, true);
        }

        if (data.getBoolean(AGGRO_LOCKED_TAG) && ownerAvailable) {
            if (zombie.getTarget() != owner) {
                zombie.setTarget(owner);
            }
            return;
        }

        // If the owner is offline or in another dimension, keep advancing toward
        // the saved home coordinates. The persistent lock resumes on their return.
        if (zombie.getTarget() != null) {
            zombie.setTarget(null);
        }
        if (homeDistanceSqr <= 4.0D) {
            zombie.getNavigation().stop();
            return;
        }

        // Recalculate a short surface-only waypoint regularly. Short legs keep
        // vanilla pathfinding from choosing a long underground shortcut.
        if (zombie.tickCount % 10 == 0 || zombie.getNavigation().isDone()) {
            Vec3 waypoint = findSurfaceWaypoint(level, zombie, homeX, homeY, homeZ);
            if (waypoint != null) {
                zombie.getNavigation().moveTo(waypoint.x, waypoint.y, waypoint.z, 1.1D);
            } else {
                // If a cliff or structure blocks the direct leg, pause and retry
                // from a fresh surface search instead of accepting a cave route.
                zombie.getNavigation().stop();
            }
        }
    }
}
