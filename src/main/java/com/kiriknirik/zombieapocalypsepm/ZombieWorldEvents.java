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
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.world.level.ChunkPos;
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
    private static final ConcurrentLinkedQueue<PendingOutpost> OUTPOST_QUEUE = new ConcurrentLinkedQueue<>();
    private static final Set<String> QUEUED_OUTPOSTS = ConcurrentHashMap.newKeySet();
    private static final ConcurrentLinkedQueue<PendingMilitaryBase> MILITARY_BASE_QUEUE = new ConcurrentLinkedQueue<>();
    private static final Set<String> QUEUED_MILITARY_BASES = ConcurrentHashMap.newKeySet();
    private record PendingOutpost(ServerLevel level, ChunkPos pos, boolean miniTown) {}
    private record PendingMilitaryBase(ServerLevel level, ChunkPos pos) {}
    private static final String MILITARY_ZOMBIE_TAG = "ZombieApocalypseMilitaryZombie";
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

    /** Gunshots attract every nearby zombie to the shooter. */
    public static void reportGunshot(ServerLevel level, Player shooter, double radius) {
        AABB soundArea = shooter.getBoundingBox().inflate(radius);
        for (Zombie zombie : level.getEntitiesOfClass(Zombie.class, soundArea)) {
            if (zombie.isAlive() && !zombie.isNoAi()) {
                zombie.setTarget(shooter);
            }
        }
    }

    /** Nighttime hordes arrive in small groups around active players. */
    @SubscribeEvent
    public static void spawnNightHordes(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % 400 != 0) {
            return;
        }

        for (ServerLevel level : event.getServer().getAllLevels()) {
            long time = level.getDayTime() % 24000L;
            if (level.dimension() != Level.OVERWORLD
                    || level.getDifficulty() == Difficulty.PEACEFUL
                    || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)
                    || time < 13000L || time >= 23000L) {
                continue;
            }

            for (Player player : level.players()) {
                if (player.isSpectator()) continue;
                AABB area = player.getBoundingBox().inflate(64.0D);
                if (level.getEntitiesOfClass(Zombie.class, area).size() >= 35) continue;

                int groupSize = 3 + level.random.nextInt(3);
                int spawned = 0;
                for (int i = 0; i < groupSize; i++) {
                    for (int attempt = 0; attempt < 24; attempt++) {
                        double angle = level.random.nextDouble() * Math.PI * 2.0D;
                        int distance = 24 + level.random.nextInt(13);
                        int x = player.blockPosition().getX() + (int) Math.round(Math.cos(angle) * distance);
                        int z = player.blockPosition().getZ() + (int) Math.round(Math.sin(angle) * distance);
                        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                        BlockPos pos = new BlockPos(x, y, z);
                        if (!level.hasChunkAt(pos)
                                || !level.getBlockState(pos).isAir()
                                || !level.getBlockState(pos.above()).isAir()
                                || !level.getFluidState(pos).isEmpty()
                                || !level.getBlockState(pos.below()).isSolid()) {
                            continue;
                        }

                        Zombie zombie = EntityType.ZOMBIE.create(level);
                        if (zombie == null) break;
                        zombie.moveTo(x + 0.5D, y, z + 0.5D,
                                level.random.nextFloat() * 360.0F, 0.0F);
                        if (!level.noCollision(zombie)) {
                            zombie.discard();
                            continue;
                        }
                        zombie.finalizeSpawn(level, level.getCurrentDifficultyAt(pos),
                                MobSpawnType.EVENT, null, null);
                        zombie.setTarget(player);
                        if (level.addFreshEntity(zombie)) {
                            spawned++;
                        }
                        break;
                    }
                }
            }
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
        if (event.getEntity() instanceof Zombie zombie
                && zombie.getPersistentData().getBoolean(MILITARY_ZOMBIE_TAG)
                && event.getSource().getEntity() instanceof Player) {
            // Military armor reduces both firearm and melee hits without making the zombie immune.
            event.setAmount(event.getAmount() * 0.68F);
        }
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
    /**
     * Small survivor outposts are generated once when a fresh chunk is first loaded.
     * Each outpost contains a few compact houses and loot chests. AK-47 is deliberately
     * excluded from the loot table; it remains craft-only.
     */
    @SubscribeEvent
    public static void generateSurvivorOutposts(net.minecraftforge.event.level.ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level)
                || !(event.getChunk() instanceof net.minecraft.world.level.chunk.LevelChunk chunk)
                || level.dimension() != Level.OVERWORLD) {
            return;
        }

        ChunkPos pos = chunk.getPos();
        long seed = level.getSeed() ^ pos.toLong() * 341873128712L;
        net.minecraft.util.RandomSource random = net.minecraft.util.RandomSource.create(seed);
        String baseKey = level.dimension().location() + ":" + pos.toLong();

        // The original survivor settlement remains more common than the rare mini-town.
        if (random.nextInt(200) == 0) {
            String key = baseKey + ":outpost";
            if (QUEUED_OUTPOSTS.add(key)) OUTPOST_QUEUE.add(new PendingOutpost(level, pos, false));
        }

        net.minecraft.util.RandomSource cityRandom = net.minecraft.util.RandomSource.create(seed ^ 0x5DEECE66DL);
        if (cityRandom.nextInt(5000) == 0) {
            String key = baseKey + ":city";
            if (QUEUED_OUTPOSTS.add(key)) OUTPOST_QUEUE.add(new PendingOutpost(level, pos, true));
        }

        // Military compounds are rare and occupy one chunk, so they generate independently
        // from survivor houses and towns.
        net.minecraft.util.RandomSource militaryRandom = net.minecraft.util.RandomSource.create(seed ^ 0x6A09E667F3BCC909L);
        if (militaryRandom.nextInt(1200) == 0) {
            String key = baseKey + ":military";
            if (QUEUED_MILITARY_BASES.add(key)) MILITARY_BASE_QUEUE.add(new PendingMilitaryBase(level, pos));
        }
    }

    /** Ensures that a seed-selected mini-town really exists before a locate command uses it. */
    public static boolean ensureMiniTown(ServerLevel level, ChunkPos pos) {
        long seed = level.getSeed() ^ pos.toLong() * 341873128712L;
        net.minecraft.util.RandomSource random = net.minecraft.util.RandomSource.create(seed ^ 0x5DEECE66DL);
        if (random.nextInt(5000) != 0) return false;

        // Loading the target chunk makes terrain and height checks available.
        level.getChunk(pos.x, pos.z);
        if (hasMiniTown(level, pos)) return true;

        buildMiniTown(level, pos, random);
        return hasMiniTown(level, pos);
    }

    private static boolean hasMiniTown(ServerLevel level, ChunkPos chunk) {
        int baseX = chunk.getMinBlockX();
        int baseZ = chunk.getMinBlockZ();
        int[] houseX = {1, 10};
        int[] houseZ = {1, 6, 11};
        for (int x : houseX) {
            for (int z : houseZ) {
                int chestX = baseX + x + 3;
                int chestZ = baseZ + z + 2;
                for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight(); y++) {
                    if (level.getBlockState(new BlockPos(chestX, y, chestZ))
                            .is(net.minecraft.world.level.block.Blocks.CHEST)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    // Build at most one queued structure per server tick, never inside the chunk-load callback.
    @SubscribeEvent
    public static void processOutpostQueue(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        PendingMilitaryBase military = MILITARY_BASE_QUEUE.poll();
        if (military != null) {
            String militaryKey = military.level().dimension().location() + ":" + military.pos().toLong() + ":military";
            try {
                if (military.level().hasChunkAt(new BlockPos(military.pos().getMinBlockX(), 64,
                        military.pos().getMinBlockZ())) && !hasMilitaryBase(military.level(), military.pos())) {
                    buildMilitaryBase(military.level(), military.pos());
                }
            } finally {
                QUEUED_MILITARY_BASES.remove(militaryKey);
            }
            return;
        }
        PendingOutpost pending = OUTPOST_QUEUE.poll();
        if (pending == null) return;
        ServerLevel level = pending.level();
        ChunkPos pos = pending.pos();
        String key = level.dimension().location() + ":" + pos.toLong() + (pending.miniTown() ? ":city" : ":outpost");
        try {
            if (!level.hasChunkAt(new BlockPos(pos.getMinBlockX(), 64, pos.getMinBlockZ()))) return;
            long seed = level.getSeed() ^ pos.toLong() * 341873128712L;
            net.minecraft.util.RandomSource random = net.minecraft.util.RandomSource.create(
                    pending.miniTown() ? seed ^ 0x5DEECE66DL : seed);
            if (pending.miniTown()) {
                if (random.nextInt(5000) != 0 || hasMiniTown(level, pos)) return;
                buildMiniTown(level, pos, random);
            } else {
                if (random.nextInt(200) != 0) return;
                int count = 1 + random.nextInt(2);
                for (int i = 0; i < count; i++) {
                    int x = pos.getMinBlockX() + 2 + random.nextInt(8);
                    int z = pos.getMinBlockZ() + 2 + random.nextInt(8);
                    buildSurvivorHouse(level, new BlockPos(x, 0, z), random, ItemStack.EMPTY);
                }
            }
        } finally {
            QUEUED_OUTPOSTS.remove(key);
        }
    }

    /** Locate command helper: generate the seed-selected military base if its chunk has not built it yet. */
    public static boolean ensureMilitaryBase(ServerLevel level, ChunkPos chunk) {
        long seed = level.getSeed() ^ chunk.toLong() * 341873128712L;
        net.minecraft.util.RandomSource random = net.minecraft.util.RandomSource.create(
                seed ^ 0x6A09E667F3BCC909L);
        if (random.nextInt(1200) != 0) return false;

        level.getChunk(chunk.x, chunk.z);
        if (hasMilitaryBase(level, chunk)) return true;
        buildMilitaryBase(level, chunk);
        return hasMilitaryBase(level, chunk);
    }

    private static boolean hasMilitaryBase(ServerLevel level, ChunkPos chunk) {
        int x = chunk.getMinBlockX() + 12;
        int z = chunk.getMinBlockZ() + 12;
        for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight(); y++) {
            if (level.getBlockState(new BlockPos(x, y, z))
                    .is(net.minecraft.world.level.block.Blocks.CHEST)) return true;
        }
        return false;
    }

    /** A compact abandoned military compound with walls, watchtowers, barracks and guards. */
    private static void buildMilitaryBase(ServerLevel level, ChunkPos chunk) {
        int x = chunk.getMinBlockX() + 1;
        int z = chunk.getMinBlockZ() + 1;
        int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + 7, z + 7) - 1;
        var concrete = net.minecraft.world.level.block.Blocks.GRAY_CONCRETE.defaultBlockState();
        var cracked = net.minecraft.world.level.block.Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        var wall = net.minecraft.world.level.block.Blocks.STONE_BRICKS.defaultBlockState();
        var floor = net.minecraft.world.level.block.Blocks.POLISHED_ANDESITE.defaultBlockState();

        // Level the 14x14 compound footprint and provide supports on uneven ground.
        for (int dx = 0; dx < 14; dx++) {
            for (int dz = 0; dz < 14; dz++) {
                int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + dx, z + dz) - 1;
                for (int y = ground + 1; y <= Math.max(surface, ground) + 8; y++) {
                    level.setBlock(new BlockPos(x + dx, y, z + dz),
                            net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                }
                for (int y = ground - 1; y > surface; y--) {
                    level.setBlock(new BlockPos(x + dx, y, z + dz),
                            net.minecraft.world.level.block.Blocks.COBBLESTONE.defaultBlockState(), 3);
                }
                level.setBlock(new BlockPos(x + dx, ground, z + dz), floor, 3);
            }
        }

        // Perimeter wall with a broken vehicle gate.
        for (int i = 0; i < 14; i++) {
            for (int h = 1; h <= 3; h++) {
                if ((i == 6 || i == 7) && h <= 2) continue;
                for (int[] p : new int[][]{{i, 0}, {i, 13}, {0, i}, {13, i}}) {
                    level.setBlock(new BlockPos(x + p[0], ground + h, z + p[1]),
                            h == 3 ? concrete : (level.random.nextInt(5) == 0 ? cracked : wall), 3);
                }
            }
        }
        for (int i = 5; i <= 8; i++) {
            level.setBlock(new BlockPos(x + i, ground + 1, z), 
                    net.minecraft.world.level.block.Blocks.IRON_BARS.defaultBlockState(), 3);
        }

        // Two squat watchtowers at the rear corners.
        for (int[] tower : new int[][]{{1, 10}, {10, 10}}) {
            for (int dx = 0; dx < 3; dx++) {
                for (int dz = 0; dz < 3; dz++) {
                    for (int h = 1; h <= 5; h++) {
                        boolean edge = dx == 0 || dx == 2 || dz == 0 || dz == 2;
                        if (edge || h == 5) {
                            level.setBlock(new BlockPos(x + tower[0] + dx, ground + h,
                                    z + tower[1] + dz), h == 5 ? concrete : wall, 3);
                        }
                    }
                }
            }
            level.setBlock(new BlockPos(x + tower[0] + 1, ground + 5, z + tower[1] + 1),
                    net.minecraft.world.level.block.Blocks.LANTERN.defaultBlockState(), 3);
        }

        // Barracks: concrete shell, damaged roof, entrance and windows.
        for (int dx = 0; dx < 7; dx++) {
            for (int dz = 0; dz < 5; dz++) {
                boolean edge = dx == 0 || dx == 6 || dz == 0 || dz == 4;
                for (int h = 1; h <= 3; h++) {
                    if (edge && !(dz == 0 && dx == 3 && h <= 2)
                            && !(h == 2 && (dx == 0 || dx == 6) && dz == 2)) {
                        level.setBlock(new BlockPos(x + 4 + dx, ground + h, z + 3 + dz),
                                h == 3 ? cracked : concrete, 3);
                    }
                }
                if (dz == 1 || dz == 2) {
                    level.setBlock(new BlockPos(x + 4 + dx, ground + 4, z + 3 + dz),
                            net.minecraft.world.level.block.Blocks.STONE_SLAB.defaultBlockState(), 3);
                }
            }
        }
        level.setBlock(new BlockPos(x + 7, ground + 1, z + 3),
                net.minecraft.world.level.block.Blocks.IRON_DOOR.defaultBlockState(), 3);
        level.setBlock(new BlockPos(x + 12, ground + 1, z + 12),
                net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState(), 3);
        if (level.getBlockEntity(new BlockPos(x + 12, ground + 1, z + 12))
                instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) {
            chest.setItem(0, new ItemStack(Items.GUNPOWDER, 4));
            chest.setItem(1, new ItemStack(Items.COOKED_BEEF, 2));
            chest.setItem(2, new ItemStack(Items.IRON_INGOT, 3));
            chest.setChanged();
        }

        // One or two armored military zombies guard the compound.
        int guards = 1 + level.random.nextInt(2);
        for (int i = 0; i < guards; i++) {
            int spawnX = x + (i == 0 ? 3 : 11);
            int spawnZ = z + 8;
            spawnMilitaryZombie(level, spawnX, ground + 1, spawnZ);
        }
    }

    private static void spawnMilitaryZombie(ServerLevel level, int x, int y, int z) {
        Zombie zombie = EntityType.ZOMBIE.create(level);
        if (zombie == null) return;
        zombie.moveTo(x + 0.5D, y, z + 0.5D, level.random.nextFloat() * 360.0F, 0.0F);
        zombie.finalizeSpawn(level, level.getCurrentDifficultyAt(zombie.blockPosition()),
                MobSpawnType.STRUCTURE, null, null);
        zombie.getPersistentData().putBoolean(MILITARY_ZOMBIE_TAG, true);
        zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD,
                new ItemStack(Items.IRON_HELMET));
        zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST,
                new ItemStack(Items.CHAINMAIL_CHESTPLATE));
        zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS,
                new ItemStack(Items.IRON_LEGGINGS));
        zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET,
                new ItemStack(Items.CHAINMAIL_BOOTS));
        zombie.setDropChance(net.minecraft.world.entity.EquipmentSlot.HEAD, 0.0F);
        zombie.setDropChance(net.minecraft.world.entity.EquipmentSlot.CHEST, 0.0F);
        zombie.setDropChance(net.minecraft.world.entity.EquipmentSlot.LEGS, 0.0F);
        zombie.setDropChance(net.minecraft.world.entity.EquipmentSlot.FEET, 0.0F);
        var attack = zombie.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
        if (attack != null) attack.setBaseValue(5.0D);
        zombie.setTarget(level.players().stream().filter(p -> !p.isSpectator())
                .filter(p -> p.distanceToSqr(zombie) < 64.0D * 64.0D)
                .min(Comparator.comparingDouble(p -> p.distanceToSqr(zombie))).orElse(null));
        level.addFreshEntity(zombie);
    }

    /** Six separate houses with yards and connected paths form a small abandoned settlement. */
    private static void buildMiniTown(ServerLevel level, ChunkPos chunk, net.minecraft.util.RandomSource random) {
        int baseX = chunk.getMinBlockX();
        int baseZ = chunk.getMinBlockZ();
        int weaponRoll = random.nextInt(100);
        ItemStack weapon = weaponRoll < 6
                ? new ItemStack(com.kiriknirik.zombieapocalypsepm.registry.ModItems.PM.get())
                : weaponRoll < 26
                ? new ItemStack(com.kiriknirik.zombieapocalypsepm.registry.ModItems.DOUBLE_BARREL.get())
                : ItemStack.EMPTY;
        int weaponHouse = random.nextInt(6);

        // Compact 5x4 houses are deliberately spaced apart: two columns, three rows.
        // The gaps leave room for yards and paths instead of merging the buildings together.
        int[] houseX = {1, 10};
        int[] houseZ = {1, 6, 11};
        int index = 0;
        for (int row = 0; row < houseZ.length; row++) {
            for (int col = 0; col < houseX.length; col++) {
                boolean built = buildWoodTownHouse(level, baseX + houseX[col], baseZ + houseZ[row],
                        random, index == weaponHouse ? weapon : ItemStack.EMPTY);
                if (built && index == weaponHouse) weapon = ItemStack.EMPTY;
                index++;
            }
        }

        // Main footpaths and short branches to each front door.
        for (int z = 0; z < 16; z++) {
            placeTownPath(level, baseX + 7, baseZ + z);
        }
        for (int z : new int[] {0, 5, 10}) {
            for (int x = 3; x <= 12; x++) {
                placeTownPath(level, baseX + x, baseZ + z);
            }
        }
        for (int x : new int[] {3, 12}) {
            for (int z : new int[] {0, 5, 10}) {
                placeTownPath(level, baseX + x, baseZ + z);
            }
        }

        // Small details make the place read as a former village: lamps, garden edges and rubble.
        for (int z : new int[] {4, 9, 14}) {
            BlockPos fence = new BlockPos(baseX + 0, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, baseX, baseZ + z) - 1, baseZ + z);
            level.setBlock(fence, net.minecraft.world.level.block.Blocks.SPRUCE_FENCE.defaultBlockState(), 3);
            BlockPos rubble = new BlockPos(baseX + 15, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, baseX + 15, baseZ + z) - 1, baseZ + z);
            level.setBlock(rubble, random.nextBoolean()
                    ? net.minecraft.world.level.block.Blocks.MOSSY_COBBLESTONE.defaultBlockState()
                    : net.minecraft.world.level.block.Blocks.COBBLESTONE.defaultBlockState(), 3);
        }
    }

    private static void placeTownPath(ServerLevel level, int x, int z) {
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
        BlockPos pos = new BlockPos(x, y, z);
        if (level.getFluidState(pos).isEmpty()
                && level.getBlockState(pos.above()).isAir()
                && level.getBlockState(pos).getDestroySpeed(level, pos) >= 0.0F) {
            level.setBlock(pos, net.minecraft.world.level.block.Blocks.DIRT_PATH.defaultBlockState(), 3);
        }
    }

    private static boolean buildWoodTownHouse(ServerLevel level, int x, int z,
                                               net.minecraft.util.RandomSource random, ItemStack weapon) {
        // Always build all six cottages. Level each 5x4 footprint to the center height
        // instead of skipping houses on uneven terrain or shallow water.
        int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + 2, z + 2) - 1;
        for (int dx = 0; dx < 5; dx++) {
            for (int dz = 0; dz < 4; dz++) {
                int columnX = x + dx;
                int columnZ = z + dz;
                int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, columnX, columnZ) - 1;

                // Remove terrain/water above the shared floor height.
                for (int y = ground + 1; y <= Math.max(surface, ground) + 6; y++) {
                    level.setBlock(new BlockPos(columnX, y, columnZ),
                            net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                }

                // Add simple cobblestone supports where the terrain is lower.
                for (int y = ground - 1; y > surface; y--) {
                    level.setBlock(new BlockPos(columnX, y, columnZ),
                            net.minecraft.world.level.block.Blocks.COBBLESTONE.defaultBlockState(), 3);
                }
            }
        }

        var blocks = net.minecraft.world.level.block.Blocks.class;
        var floor = net.minecraft.world.level.block.Blocks.COBBLESTONE.defaultBlockState();
        var wall = (random.nextBoolean()
                ? net.minecraft.world.level.block.Blocks.OAK_PLANKS
                : net.minecraft.world.level.block.Blocks.SPRUCE_PLANKS).defaultBlockState();
        var log = net.minecraft.world.level.block.Blocks.SPRUCE_LOG.defaultBlockState();
        var mossy = net.minecraft.world.level.block.Blocks.MOSSY_COBBLESTONE.defaultBlockState();
        var glass = net.minecraft.world.level.block.Blocks.GLASS_PANE.defaultBlockState();

        for (int dx = 0; dx < 5; dx++) {
            for (int dz = 0; dz < 4; dz++) {
                level.setBlock(new BlockPos(x + dx, ground, z + dz),
                        random.nextInt(7) == 0 ? mossy : floor, 3);
            }
        }

        // Three-block walls, framed corners, a proper doorway and bright window openings.
        for (int dx = 0; dx < 5; dx++) {
            for (int dz = 0; dz < 4; dz++) {
                boolean edge = dx == 0 || dx == 4 || dz == 0 || dz == 3;
                if (!edge) continue;
                boolean corner = (dx == 0 || dx == 4) && (dz == 0 || dz == 3);
                for (int dy = 1; dy <= 3; dy++) {
                    if (dz == 0 && dx == 2 && dy <= 2) continue;
                    if ((dx == 0 || dx == 4) && dz == 1 && dy == 2) continue;
                    if (dy == 2 && random.nextInt(24) == 0) continue;
                    level.setBlock(new BlockPos(x + dx, ground + dy, z + dz),
                            corner ? log : wall, 3);
                }
            }
        }

        // A tidy pitched roof, with only a couple of missing pieces from age and neglect.
        var stair = net.minecraft.world.level.block.Blocks.SPRUCE_STAIRS.defaultBlockState();
        var slab = net.minecraft.world.level.block.Blocks.SPRUCE_SLAB.defaultBlockState();
        for (int dx = 0; dx < 5; dx++) {
            level.setBlock(new BlockPos(x + dx, ground + 4, z), stair
                    .setValue(net.minecraft.world.level.block.StairBlock.FACING, net.minecraft.core.Direction.SOUTH), 3);
            level.setBlock(new BlockPos(x + dx, ground + 4, z + 3), stair
                    .setValue(net.minecraft.world.level.block.StairBlock.FACING, net.minecraft.core.Direction.NORTH), 3);
            level.setBlock(new BlockPos(x + dx, ground + 5, z + 1), slab, 3);
            level.setBlock(new BlockPos(x + dx, ground + 5, z + 2), slab, 3);
        }
        if (random.nextBoolean()) {
            level.setBlock(new BlockPos(x + 1 + random.nextInt(3), ground + 5, z + 1 + random.nextInt(2)),
                    net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
        }

        BlockPos door = new BlockPos(x + 2, ground + 1, z);
        var lowerDoor = net.minecraft.world.level.block.Blocks.SPRUCE_DOOR.defaultBlockState()
                .setValue(net.minecraft.world.level.block.DoorBlock.FACING, net.minecraft.core.Direction.SOUTH)
                .setValue(net.minecraft.world.level.block.DoorBlock.HALF,
                        net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER);
        level.setBlock(door, lowerDoor, 3);
        level.setBlock(door.above(), lowerDoor.setValue(net.minecraft.world.level.block.DoorBlock.HALF,
                net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 3);

        level.setBlock(new BlockPos(x, ground + 2, z + 1), glass, 3);
        level.setBlock(new BlockPos(x + 4, ground + 2, z + 1), glass, 3);
        level.setBlock(new BlockPos(x + 1, ground + 2, z + 3), glass, 3);
        level.setBlock(new BlockPos(x + 3, ground + 2, z + 3), glass, 3);

        // Furniture, a little greenery and restrained signs of abandonment.
        level.setBlock(new BlockPos(x + 1, ground + 1, z + 2),
                net.minecraft.world.level.block.Blocks.BARREL.defaultBlockState(), 3);
        if (random.nextBoolean()) {
            level.setBlock(new BlockPos(x + 3, ground + 1, z + 2),
                    net.minecraft.world.level.block.Blocks.COBWEB.defaultBlockState(), 3);
        }
        if (random.nextBoolean()) {
            level.setBlock(new BlockPos(x, ground + 1, z + 2),
                    net.minecraft.world.level.block.Blocks.VINE.defaultBlockState()
                            .setValue(net.minecraft.world.level.block.VineBlock.EAST, true), 3);
        }
        level.setBlock(new BlockPos(x + 2, ground, z - 1),
                net.minecraft.world.level.block.Blocks.COARSE_DIRT.defaultBlockState(), 3);
        level.setBlock(new BlockPos(x + 3, ground, z - 1),
                random.nextBoolean() ? mossy : net.minecraft.world.level.block.Blocks.GRAVEL.defaultBlockState(), 3);

        BlockPos chestPos = new BlockPos(x + 3, ground + 1, z + 2);
        if (level.getBlockState(chestPos).is(net.minecraft.world.level.block.Blocks.CHEST)) return false;
        level.setBlock(chestPos, net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState()
                .setValue(net.minecraft.world.level.block.ChestBlock.FACING, net.minecraft.core.Direction.SOUTH), 3);
        if (level.getBlockEntity(chestPos) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) {
            fillSurvivorChest(chest, random, weapon);
            return true;
        }
        return false;
    }

    private static boolean buildSurvivorHouse(ServerLevel level, BlockPos corner, net.minecraft.util.RandomSource random, ItemStack weapon) {
        int x = corner.getX();
        int z = corner.getZ();
        int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + 2, z + 2) - 1;
        // Reject water and very uneven sites rather than burying houses or building on cliffs.
        for (int dx = 0; dx < 5; dx++) {
            for (int dz = 0; dz < 5; dz++) {
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + dx, z + dz) - 1;
                if (Math.abs(y - ground) > 1 || !level.getFluidState(new BlockPos(x + dx, y, z + dz)).isEmpty()) {
                    return false;
                }
            }
        }

        var floor = net.minecraft.world.level.block.Blocks.COBBLESTONE.defaultBlockState();
        var wall = random.nextBoolean()
                ? net.minecraft.world.level.block.Blocks.OAK_PLANKS.defaultBlockState()
                : net.minecraft.world.level.block.Blocks.SPRUCE_PLANKS.defaultBlockState();
        var log = net.minecraft.world.level.block.Blocks.SPRUCE_LOG.defaultBlockState();
        var roof = net.minecraft.world.level.block.Blocks.SPRUCE_SLAB.defaultBlockState();
        for (int dx = 0; dx < 5; dx++) {
            for (int dz = 0; dz < 5; dz++) {
                level.setBlock(new BlockPos(x + dx, ground, z + dz), floor, 3);
                for (int dy = 1; dy <= 3; dy++) {
                    boolean edge = dx == 0 || dx == 4 || dz == 0 || dz == 4;
                    if (!edge) continue;
                    // Leave a doorway in the front wall and two simple window openings.
                    if (dz == 0 && dx == 2 && dy <= 2) continue;
                    if ((dx == 0 || dx == 4) && dz == 2 && dy == 2) continue;
                    boolean cornerPost = (dx == 0 || dx == 4) && (dz == 0 || dz == 4);
                    level.setBlock(new BlockPos(x + dx, ground + dy, z + dz),
                            cornerPost ? log : wall, 3);
                }
                level.setBlock(new BlockPos(x + dx, ground + 4, z + dz), roof, 3);
            }
        }

        BlockPos chestPos = new BlockPos(x + 3, ground + 1, z + 3);
        // Chunk load events can fire again after reload; an existing chest means
        // this house was already generated, so preserve its loot.
        if (level.getBlockState(chestPos).is(net.minecraft.world.level.block.Blocks.CHEST)) {
            return false;
        }
        level.setBlock(chestPos, net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState()
                .setValue(net.minecraft.world.level.block.ChestBlock.FACING, net.minecraft.core.Direction.SOUTH), 3);
        if (level.getBlockEntity(chestPos) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) {
            fillSurvivorChest(chest, random, weapon);
            return true;
        }
        return false;
    }

    private static void fillSurvivorChest(net.minecraft.world.level.block.entity.ChestBlockEntity chest,
                                           net.minecraft.util.RandomSource random, ItemStack weapon) {
        // Ammunition and supplies are common; the whole mini-town can contain at most one weapon.
        int rolls = 4 + random.nextInt(3);
        for (int i = 0; i < rolls; i++) {
            int slot = random.nextInt(chest.getContainerSize());
            int choice = random.nextInt(100);
            ItemStack stack;
            if (choice < 28) {
                stack = new ItemStack(com.kiriknirik.zombieapocalypsepm.registry.ModItems.PM_AMMO.get(),
                        1 + random.nextInt(4));
            } else if (choice < 48) {
                stack = new ItemStack(com.kiriknirik.zombieapocalypsepm.registry.ModItems.SHOTGUN_SHELL.get(),
                        1 + random.nextInt(3));
            } else if (choice < 72) {
                stack = new ItemStack(Items.GUNPOWDER, 1 + random.nextInt(4));
            } else {
                stack = new ItemStack(Items.BREAD, 1 + random.nextInt(2));
            }
            if (chest.getItem(slot).isEmpty()) {
                chest.setItem(slot, stack);
            } else {
                // Find another free slot if the random slot was already occupied.
                for (int attempt = 0; attempt < chest.getContainerSize(); attempt++) {
                    int free = (slot + attempt) % chest.getContainerSize();
                    if (chest.getItem(free).isEmpty()) {
                        chest.setItem(free, stack);
                        break;
                    }
                }
            }
        }
        if (!weapon.isEmpty()) {
            for (int slot = 0; slot < chest.getContainerSize(); slot++) {
                if (chest.getItem(slot).isEmpty()) {
                    chest.setItem(slot, weapon.copy());
                    break;
                }
            }
        }
        chest.setChanged();
    }

}
