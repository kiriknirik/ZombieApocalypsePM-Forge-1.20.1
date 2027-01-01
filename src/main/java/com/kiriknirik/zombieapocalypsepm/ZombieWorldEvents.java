package com.kiriknirik.zombieapocalypsepm;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.trading.MerchantOffer;
import com.kiriknirik.zombieapocalypsepm.registry.ModItems;
import com.kiriknirik.zombieapocalypsepm.registry.ModBlocks;
import com.kiriknirik.zombieapocalypsepm.block.MilitaryAccessDoorBlock;
import com.kiriknirik.zombieapocalypsepm.item.WeaponDamage;
import com.kiriknirik.zombieapocalypsepm.item.WeaponDurability;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.player.Player;
import java.util.Comparator;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.Difficulty;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.network.PacketDistributor;
import com.kiriknirik.zombieapocalypsepm.network.ModNetwork;
import com.kiriknirik.zombieapocalypsepm.network.BleedingStatusPacket;
import net.minecraft.world.InteractionResult;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ZombieApocalypsePM.MOD_ID)
public final class ZombieWorldEvents {
    private static final ConcurrentLinkedQueue<PendingOutpost> OUTPOST_QUEUE = new ConcurrentLinkedQueue<>();
    private static final Set<String> QUEUED_OUTPOSTS = ConcurrentHashMap.newKeySet();
    private static final ConcurrentLinkedQueue<PendingMilitaryBase> MILITARY_BASE_QUEUE = new ConcurrentLinkedQueue<>();
    private static final ConcurrentLinkedQueue<PendingSurvivorSettlement> SETTLEMENT_QUEUE = new ConcurrentLinkedQueue<>();
    private static final ConcurrentLinkedQueue<PendingSurvivorCamp> SURVIVOR_CAMP_QUEUE = new ConcurrentLinkedQueue<>();
    private static final Set<String> QUEUED_SURVIVOR_CAMPS = ConcurrentHashMap.newKeySet();
    private static final Set<String> QUEUED_SETTLEMENTS = ConcurrentHashMap.newKeySet();
    private static final ConcurrentLinkedQueue<PendingGasStation> GAS_STATION_QUEUE = new ConcurrentLinkedQueue<>();
    private static final ConcurrentLinkedQueue<PendingCheckpoint> CHECKPOINT_QUEUE = new ConcurrentLinkedQueue<>();
    private static final Set<String> QUEUED_CHECKPOINTS = ConcurrentHashMap.newKeySet();
    private static final ConcurrentLinkedQueue<PendingMilitaryWreck> MILITARY_WRECK_QUEUE = new ConcurrentLinkedQueue<>();
    private static final ConcurrentLinkedQueue<PendingMetro> METRO_QUEUE = new ConcurrentLinkedQueue<>();
    private static final Set<String> QUEUED_METROS = ConcurrentHashMap.newKeySet();
    private static final Set<String> QUEUED_MILITARY_WRECKS = ConcurrentHashMap.newKeySet();
    private static final Set<String> QUEUED_GAS_STATIONS = ConcurrentHashMap.newKeySet();
    private static final Set<String> QUEUED_MILITARY_BASES = ConcurrentHashMap.newKeySet();
    private static final int LOCATION_REGION_CHUNKS = 9;
    private static final int LOCATION_TOTAL_WEIGHT = 16405;
    private record PendingOutpost(ServerLevel level, ChunkPos pos, boolean miniTown) {}
    private record PendingMilitaryBase(ServerLevel level, ChunkPos pos) {}
    private record PendingSurvivorSettlement(ServerLevel level, ChunkPos pos) {}
    private record PendingSurvivorCamp(ServerLevel level, ChunkPos pos) {}
    private record PendingGasStation(ServerLevel level, ChunkPos pos) {}
    private record GasStationLootTarget(
            net.minecraft.world.level.block.entity.ChestBlockEntity chest, int slot) {}
    private record PendingCheckpoint(ServerLevel level, ChunkPos pos) {}
    private record PendingMilitaryWreck(ServerLevel level, ChunkPos pos) {}
    private record PendingMetro(ServerLevel level, ChunkPos pos) {}
    private static final String MILITARY_ZOMBIE_TAG = "ZombieApocalypseMilitaryZombie";
    private static final String RUNNER_ZOMBIE_TAG = "ZombieApocalypseRunner";
    private static final String ARMORED_ZOMBIE_TAG = "ZombieApocalypseArmored";
    private static final String HEAVY_ZOMBIE_TAG = "ZombieApocalypseHeavy";

    private static final String SETTLEMENT_NPC_TAG = "ZombieApocalypseSettlementNPC";
    private static final String SETTLEMENT_TRADE_TAG = "ZombieApocalypseSettlementTrade";
    private static final String PLAYER_BLEEDING_TAG = "ZombieApocalypseBleeding";
    private static final String PLAYER_BLEED_NEXT_DAMAGE_TAG = "ZombieApocalypseBleedNextDamage";
    private static final long BLEED_DAMAGE_INTERVAL_TICKS = 60L; // Every 3 seconds.
    private static final float BLEED_DAMAGE = 1.0F; // Half a heart per tick.

    /**
     * Protects generated military compounds and generated iron supports without
     * making ordinary player-built iron blocks unbreakable.
     */
    @SubscribeEvent
    public static void protectGeneratedStructureBlocks(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        BlockPos pos = event.getPos();

        if (isInsideProtectedMilitaryBase(level, pos)) {
            event.setCanceled(true);
            return;
        }

        if (event.getState().is(net.minecraft.world.level.block.Blocks.IRON_BLOCK)
                && isGeneratedIronBlock(level, pos)) {
            event.setCanceled(true);
        }
    }


    @SubscribeEvent
    public static void protectGeneratedStructuresFromExplosions(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        event.getAffectedBlocks().removeIf(pos ->
                isInsideProtectedMilitaryBase(level, pos)
                        || (level.getBlockState(pos).is(net.minecraft.world.level.block.Blocks.IRON_BLOCK)
                        && isGeneratedIronBlock(level, pos)));
    }

    private static boolean isInsideProtectedMilitaryBase(ServerLevel level, BlockPos pos) {
        ChunkPos current = new ChunkPos(pos);
        for (int dx = 0; dx < 6; dx++) {
            for (int dz = 0; dz < 6; dz++) {
                ChunkPos origin = new ChunkPos(current.x - dx, current.z - dz);
                int footprint = getMilitaryBaseFootprintChunks(level, origin);
                if (footprint == 0 || dx >= footprint || dz >= footprint) continue;

                int baseX = origin.getMinBlockX();
                int baseZ = origin.getMinBlockZ();
                int ground = findMilitaryBaseGround(level, baseX, baseZ, footprint);
                if (ground == Integer.MIN_VALUE) continue;

                return pos.getX() >= baseX && pos.getX() < baseX + footprint * 16
                        && pos.getZ() >= baseZ && pos.getZ() < baseZ + footprint * 16
                        && pos.getY() >= ground - 1 && pos.getY() <= ground + 10;
            }
        }
        return false;
    }

    private static int findMilitaryBaseGround(ServerLevel level, int baseX, int baseZ, int footprint) {
        int markerY = findBlockYAtColumn(level, baseX + 1, baseZ + 1,
                net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN);
        if (markerY != Integer.MIN_VALUE) return markerY + 1;

        int centerOffset = footprint >= 6 ? 48 : 32;
        int chestY = findBlockYAtColumn(level, baseX + centerOffset, baseZ + centerOffset,
                net.minecraft.world.level.block.Blocks.CHEST);
        return chestY == Integer.MIN_VALUE ? Integer.MIN_VALUE : chestY - 1;
    }

    private static int findBlockYAtColumn(ServerLevel level, int x, int z,
                                          net.minecraft.world.level.block.Block block) {
        BlockPos probe = new BlockPos(x, level.getMinBuildHeight(), z);
        if (!level.hasChunkAt(probe)) return Integer.MIN_VALUE;
        for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight(); y++) {
            if (level.getBlockState(new BlockPos(x, y, z)).is(block)) return y;
        }
        return Integer.MIN_VALUE;
    }

    private static boolean isGeneratedIronBlock(ServerLevel level, BlockPos pos) {
        ChunkPos chunk = new ChunkPos(pos);
        int x = chunk.getMinBlockX();
        int z = chunk.getMinBlockZ();

        // Gas stations occupy one 16x16 chunk. Their four canopy supports are iron blocks.
        if (hasExpandedGasStation(level, chunk) || hasGasStation(level, chunk)) {
            int markerY = findBlockYAtColumn(level, x + 15, z + 15,
                    net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN);
            if (markerY == Integer.MIN_VALUE) {
                int oldMarkerY = findBlockYAtColumn(level, x + 2, z + 10,
                        net.minecraft.world.level.block.Blocks.BARREL);
                markerY = oldMarkerY == Integer.MIN_VALUE ? Integer.MIN_VALUE : oldMarkerY - 2;
            }
            int ground = markerY == Integer.MIN_VALUE
                    ? level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + 8, z + 8) - 1
                    : markerY + 1;
            if (pos.getX() >= x && pos.getX() < x + 16
                    && pos.getZ() >= z && pos.getZ() < z + 16
                    && pos.getY() >= ground && pos.getY() <= ground + 7) return true;
        }

        // Military wrecks contain iron-block chassis and bodywork on their 12x12 display pad.
        if (hasMilitaryWreck(level, chunk)) {
            int ground = findBlockYAtColumn(level, chunk.getMinBlockX() + 15,
                    chunk.getMinBlockZ() + 15, net.minecraft.world.level.block.Blocks.OBSIDIAN);
            if (ground != Integer.MIN_VALUE
                    && pos.getX() >= x && pos.getX() < x + 12
                    && pos.getZ() >= z && pos.getZ() < z + 12
                    && pos.getY() >= ground && pos.getY() <= ground + 10) return true;
        }

        // Checkpoints contain a tall iron-block watchtower and an iron-block gate support.
        if (hasCheckpoint(level, chunk)) {
            int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + 8, z + 8) - 1;
            return pos.getX() >= x && pos.getX() < x + 16
                    && pos.getZ() >= z && pos.getZ() < z + 16
                    && pos.getY() >= ground && pos.getY() <= ground + 9;
        }
        return false;
    }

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

        if (event.getEntity() instanceof Mob mob && mob.getType() != EntityType.ZOMBIE
                && !(mob instanceof Villager villager
                && villager.getPersistentData().getBoolean(SETTLEMENT_NPC_TAG))) {
            event.setCanceled(true);
            return;
        }

        // Zombies do not receive the player's position just because they spawned.
    }


    /**
     * Give a portion of newly spawned ordinary zombies a specialized role.
     * Existing military zombies and entities loaded from disk keep their identity.
     */
    @SubscribeEvent
    public static void assignZombieVariants(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || event.loadedFromDisk()
                || !(event.getEntity() instanceof Zombie zombie)
                || zombie.getPersistentData().getBoolean(MILITARY_ZOMBIE_TAG)
                || zombie.getPersistentData().getBoolean(RUNNER_ZOMBIE_TAG)
                || zombie.getPersistentData().getBoolean(ARMORED_ZOMBIE_TAG)
                || zombie.getPersistentData().getBoolean(HEAVY_ZOMBIE_TAG)) {
            return;
        }

        // Heavy and armored variants are guaranteed members of scripted nighttime hordes.
        if (zombie.getPersistentData().getBoolean("ZombieApocalypseHordeHeavy")) {
            applyHeavyZombieVariant(zombie);
            return;
        }
        if (zombie.getPersistentData().getBoolean("ZombieApocalypseHordeArmored")) {
            applyArmoredZombieVariant(zombie);
            return;
        }
        if (zombie.getPersistentData().getBoolean("ZombieApocalypseHordeRunner")) {
            applyRunnerZombieVariant(zombie);
            return;
        }
        if (zombie.getPersistentData().getBoolean("ZombieApocalypseBedSiegeNormal")) {
            return;
        }

        // Spawn eggs set a marker before the entity joins the world, so each egg
        // creates its exact variant instead of relying on the random variant roll.
        var data = zombie.getPersistentData();
        if (data.getBoolean("ZombieApocalypseSpawnEggRunner")) {
            applyRunnerZombieVariant(zombie);
            return;
        }
        if (data.getBoolean("ZombieApocalypseSpawnEggArmored")) {
            applyArmoredZombieVariant(zombie);
            return;
        }
        if (data.getBoolean("ZombieApocalypseSpawnEggHeavy")) {
            applyHeavyZombieVariant(zombie);
            return;
        }

        int roll = zombie.getRandom().nextInt(100);
        if (roll < 15) {
            applyRunnerZombieVariant(zombie);
        } else if (roll < 30) {
            // 15% of naturally spawned zombies become armored.
            applyArmoredZombieVariant(zombie);
        }
    }

    private static void applyRunnerZombieVariant(Zombie zombie) {
        zombie.getPersistentData().putBoolean(RUNNER_ZOMBIE_TAG, true);
        setZombieAttribute(zombie, net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH, 10.0D);
        setZombieAttribute(zombie, net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED, 0.34D);
        setZombieAttribute(zombie, net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE, 2.5D);
        zombie.setHealth(10.0F);
    }

    private static void applyArmoredZombieVariant(Zombie zombie) {
        zombie.getPersistentData().putBoolean(ARMORED_ZOMBIE_TAG, true);
        // 50 health: 2.5 times the vanilla zombie's 20 health.
        setZombieAttribute(zombie, net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH, 50.0D);
        setZombieAttribute(zombie, net.minecraft.world.entity.ai.attributes.Attributes.ARMOR, 10.0D);
        setZombieAttribute(zombie, net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE, 3.5D);
        zombie.setHealth(50.0F);
        equipVariantArmor(zombie, Items.IRON_HELMET, Items.IRON_CHESTPLATE,
                Items.CHAINMAIL_LEGGINGS, Items.IRON_BOOTS);
    }

    private static void applyHeavyZombieVariant(Zombie zombie) {
        zombie.getPersistentData().putBoolean(HEAVY_ZOMBIE_TAG, true);
        setZombieAttribute(zombie, net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH, 52.0D);
        setZombieAttribute(zombie, net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED, 0.16D);
        setZombieAttribute(zombie, net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE, 9.0D);
        setZombieAttribute(zombie, net.minecraft.world.entity.ai.attributes.Attributes.ARMOR, 6.0D);
        zombie.setHealth(52.0F);
        // Bright red dyed armor makes the heavy variant immediately recognizable.
        // Its defensive stats are still supplied by the zombie's armor attribute above.
        equipHeavyRedArmor(zombie);
    }

    private static void equipHeavyRedArmor(Zombie zombie) {
        ItemStack helmet = new ItemStack(Items.LEATHER_HELMET);
        ItemStack chest = new ItemStack(Items.LEATHER_CHESTPLATE);
        ItemStack legs = new ItemStack(Items.LEATHER_LEGGINGS);
        ItemStack boots = new ItemStack(Items.LEATHER_BOOTS);
        int deepRed = 0xA51F28;
        ((net.minecraft.world.item.DyeableLeatherItem) helmet.getItem()).setColor(helmet, deepRed);
        ((net.minecraft.world.item.DyeableLeatherItem) chest.getItem()).setColor(chest, deepRed);
        ((net.minecraft.world.item.DyeableLeatherItem) legs.getItem()).setColor(legs, deepRed);
        ((net.minecraft.world.item.DyeableLeatherItem) boots.getItem()).setColor(boots, deepRed);
        zombie.setItemSlot(EquipmentSlot.HEAD, helmet);
        zombie.setItemSlot(EquipmentSlot.CHEST, chest);
        zombie.setItemSlot(EquipmentSlot.LEGS, legs);
        zombie.setItemSlot(EquipmentSlot.FEET, boots);
        zombie.setDropChance(EquipmentSlot.HEAD, 0.0F);
        zombie.setDropChance(EquipmentSlot.CHEST, 0.0F);
        zombie.setDropChance(EquipmentSlot.LEGS, 0.0F);
        zombie.setDropChance(EquipmentSlot.FEET, 0.0F);
    }

    private static void setZombieAttribute(Zombie zombie,
            net.minecraft.world.entity.ai.attributes.Attribute attribute, double value) {
        var instance = zombie.getAttribute(attribute);
        if (instance != null) instance.setBaseValue(value);
    }

    private static void equipVariantArmor(Zombie zombie, Item helmet, Item chest,
                                          Item legs, Item boots) {
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(helmet));
        zombie.setItemSlot(EquipmentSlot.CHEST, new ItemStack(chest));
        zombie.setItemSlot(EquipmentSlot.LEGS, new ItemStack(legs));
        zombie.setItemSlot(EquipmentSlot.FEET, new ItemStack(boots));
        zombie.setDropChance(EquipmentSlot.HEAD, 0.0F);
        zombie.setDropChance(EquipmentSlot.CHEST, 0.0F);
        zombie.setDropChance(EquipmentSlot.LEGS, 0.0F);
        zombie.setDropChance(EquipmentSlot.FEET, 0.0F);
    }

    private static final String NOISE_X = "ZombieApocalypseNoiseX";
    private static final String NOISE_Y = "ZombieApocalypseNoiseY";
    private static final String NOISE_Z = "ZombieApocalypseNoiseZ";
    private static final String NOISE_UNTIL = "ZombieApocalypseNoiseUntil";
    private static final String HEAVY_LAST_KNOWN_X = "ZombieApocalypseHeavyLastKnownX";
    private static final String HEAVY_LAST_KNOWN_Y = "ZombieApocalypseHeavyLastKnownY";
    private static final String HEAVY_LAST_KNOWN_Z = "ZombieApocalypseHeavyLastKnownZ";
    private static final String HEAVY_AGGRO_UNTIL = "ZombieApocalypseHeavyAggroUntil";
    private static final String HEAVY_PROCESSED_NOISE_UNTIL = "ZombieApocalypseHeavyProcessedNoiseUntil";
    private static final long HEAVY_MEMORY_TICKS = 200L; // 10 seconds at 20 ticks per second.

    /**
     * A noise stores its actual source position. Zombies investigate that position
     * for a short time instead of tracking the player entity.
     */
    private static void reportNoise(ServerLevel level, double x, double y, double z,
                                    double radius, int durationTicks) {
        AABB soundArea = new AABB(x - radius, y - radius, z - radius,
                x + radius, y + radius, z + radius);
        long until = level.getGameTime() + durationTicks;
        for (Zombie zombie : level.getEntitiesOfClass(Zombie.class, soundArea)) {
            if (!zombie.isAlive() || zombie.isNoAi()) continue;
            var data = zombie.getPersistentData();
            data.putDouble(NOISE_X, x);
            data.putDouble(NOISE_Y, y);
            data.putDouble(NOISE_Z, z);
            data.putLong(NOISE_UNTIL, until);
            zombie.setTarget(null);
            zombie.getNavigation().moveTo(x, y, z, 1.12D);
        }
    }

    /** Gunshots attract zombies to the position where the shot was fired. */
    public static void reportGunshot(ServerLevel level, Player shooter, double radius) {
        reportNoise(level, shooter.getX(), shooter.getY(), shooter.getZ(), radius, 400);
    }

    /** Deployed distractions refresh a fixed sound position for nearby zombies. */
    public static void reportDistractionNoise(ServerLevel level, double x, double y, double z,
                                               double radius, int durationTicks) {
        reportNoise(level, x, y, z, radius, durationTicks);
    }

    /** Sprinting creates a much quieter, short-range noise at the player's position. */
    private static void reportRunning(ServerLevel level, Player player) {
        reportNoise(level, player.getX(), player.getY(), player.getZ(), 13.0D, 35);
    }

    /**
     * Rare, large nighttime hordes spawn outside the player's immediate view and
     * pathfind toward either the player or a nearby survivor-settlement guard.
     */
    @SubscribeEvent
    public static void spawnNightHordes(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % 1200 != 0) {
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
                if (player.isSpectator() || BedSiegeEvents.hasActiveSiege(player)) continue;

                // One major outbreak per player roughly every 20-30 in-game minutes.
                long now = event.getServer().getTickCount();
                long nextHorde = player.getPersistentData().getLong("ZombieApocalypseNextHordeTick");
                if (now < nextHorde) continue;

                AABB area = player.getBoundingBox().inflate(96.0D);
                if (level.getEntitiesOfClass(Zombie.class, area).size() >= 60) {
                    player.getPersistentData().putLong("ZombieApocalypseNextHordeTick", now + 2400L);
                    continue;
                }

                // If an armed settlement guard is nearby, the horde attacks the settlement;
                // otherwise it converges on the player.
                Villager settlementTarget = level.getEntitiesOfClass(Villager.class, area,
                                villager -> villager.isAlive()
                                        && villager.getPersistentData().getBoolean(SETTLEMENT_NPC_TAG))
                        .stream()
                        .min(Comparator.comparingDouble(villager -> villager.distanceToSqr(player)))
                        .orElse(null);
                net.minecraft.world.entity.LivingEntity target =
                        settlementTarget != null ? settlementTarget : player;

                int groupSize = 12 + level.random.nextInt(7); // 12-18 zombies
                int spawned = 0;
                for (int i = 0; i < groupSize; i++) {
                    for (int attempt = 0; attempt < 32; attempt++) {
                        double angle = level.random.nextDouble() * Math.PI * 2.0D;
                        int distance = 30 + level.random.nextInt(19);
                        int x = target.blockPosition().getX() + (int) Math.round(Math.cos(angle) * distance);
                        int z = target.blockPosition().getZ() + (int) Math.round(Math.sin(angle) * distance);
                        Vec3 spawn = findZombieSpawnPosition(level, x, z);
                        if (spawn == null) continue;
                        BlockPos pos = BlockPos.containing(spawn);

                        Zombie zombie = EntityType.ZOMBIE.create(level);
                        if (zombie == null) break;
                        zombie.moveTo(spawn.x, spawn.y, spawn.z,
                                level.random.nextFloat() * 360.0F, 0.0F);
                        if (!level.noCollision(zombie)) {
                            zombie.discard();
                            continue;
                        }
                        zombie.finalizeSpawn(level, level.getCurrentDifficultyAt(pos),
                                MobSpawnType.EVENT, null, null);
                        // The first two successfully spawned horde members are guaranteed
                        // to be one heavy and one armored zombie, regardless of the random roll.
                        if (spawned == 0) {
                            zombie.getPersistentData().putBoolean("ZombieApocalypseHordeHeavy", true);
                        } else if (spawned == 1) {
                            zombie.getPersistentData().putBoolean("ZombieApocalypseHordeArmored", true);
                        }
                        // Hordes spawn around the area but must still detect targets naturally.
                        if (level.addFreshEntity(zombie)) {
                            spawned++;
                        }
                        break;
                    }
                }

                if (spawned > 0) {
                    player.getPersistentData().putLong("ZombieApocalypseNextHordeTick",
                            now + 24000L + level.random.nextInt(12001));
                    player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                            settlementTarget != null
                                    ? "§4ВНИМАНИЕ! Орда зомби движется к поселению!"
                                    : "§4ВНИМАНИЕ! Большая орда зомби приближается!"), false);
                } else {
                    // Retry later if terrain prevented valid spawn positions.
                    player.getPersistentData().putLong("ZombieApocalypseNextHordeTick", now + 2400L);
                }
            }
        }
    }

    /** Running is audible nearby, but ordinary walking does not broadcast the player's location. */
    @SubscribeEvent
    public static void hearRunning(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Player player)
                || player.level().isClientSide
                || !(player.level() instanceof ServerLevel serverLevel)
                || player.isSpectator()
                || !player.isSprinting()
                || player.isSwimming()) {
            return;
        }
        long next = player.getPersistentData().getLong("ZombieApocalypseNextRunNoise");
        if (serverLevel.getGameTime() >= next) {
            reportRunning(serverLevel, player);
            player.getPersistentData().putLong("ZombieApocalypseNextRunNoise",
                    serverLevel.getGameTime() + 12L);
        }
    }

    /** Keep zombies from remaining on fire in daylight. */
    @SubscribeEvent
    public static void extinguishZombies(LivingEvent.LivingTickEvent event) {
        if (event.getEntity() instanceof Zombie zombie) {
            if (zombie.isOnFire()) {
                zombie.clearFire();
            }

            if (zombie.level() instanceof ServerLevel serverLevel) {
                if (BedSiegeEvents.isSiegeZombie(zombie)) {
                    BedSiegeEvents.tickSiegeZombie(zombie, serverLevel);
                    if (zombie.getPersistentData().getBoolean(HEAVY_ZOMBIE_TAG)) {
                        heavyZombieBreakBarricade(zombie, serverLevel);
                    }
                    return;
                }
                if (zombie.getPersistentData().getBoolean(HEAVY_ZOMBIE_TAG)) {
                    heavyZombieBreakBarricade(zombie, serverLevel);
                }
                var data = zombie.getPersistentData();
                if (data.getBoolean(HEAVY_ZOMBIE_TAG)) {
                    updateHeavyZombieAwareness(zombie, serverLevel);
                } else {
                    long noiseUntil = data.getLong(NOISE_UNTIL);
                    if (noiseUntil > serverLevel.getGameTime()) {
                        // Sight takes priority over sound for ordinary zombies.
                        Player visible = serverLevel.players().stream()
                                .filter(player -> !player.isSpectator() && player.isAlive())
                                .filter(player -> player.distanceToSqr(zombie) <= 32.0D * 32.0D)
                                .filter(player -> zombie.getSensing().hasLineOfSight(player))
                                .min(Comparator.comparingDouble(player -> player.distanceToSqr(zombie)))
                                .orElse(null);
                        if (visible != null) {
                            zombie.setTarget(visible);
                            data.remove(NOISE_X);
                            data.remove(NOISE_Y);
                            data.remove(NOISE_Z);
                            data.remove(NOISE_UNTIL);
                        } else {
                            // Keep investigating the remembered sound location, not the player's live position.
                            zombie.setTarget(null);
                            if (zombie.tickCount % 20 == 0 && zombie.getNavigation().isDone()) {
                                zombie.getNavigation().moveTo(data.getDouble(NOISE_X),
                                        data.getDouble(NOISE_Y), data.getDouble(NOISE_Z), 1.12D);
                            }
                        }
                    } else if (noiseUntil != 0L) {
                        data.remove(NOISE_X);
                        data.remove(NOISE_Y);
                        data.remove(NOISE_Z);
                        data.remove(NOISE_UNTIL);
                    }
                }
            }
        }
    }


    /**
     * Heavy zombies remember the last player they saw or heard for ten seconds.
     * They keep moving toward that position even after the player gets behind a wall.
     */
    private static void updateHeavyZombieAwareness(Zombie zombie, ServerLevel level) {
        var data = zombie.getPersistentData();
        long now = level.getGameTime();

        Player visible = level.players().stream()
                .filter(player -> !player.isSpectator() && player.isAlive())
                .filter(player -> player.distanceToSqr(zombie) <= 32.0D * 32.0D)
                .filter(player -> zombie.getSensing().hasLineOfSight(player))
                .min(Comparator.comparingDouble(player -> player.distanceToSqr(zombie)))
                .orElse(null);

        if (visible != null) {
            zombie.setTarget(visible);
            data.putDouble(HEAVY_LAST_KNOWN_X, visible.getX());
            data.putDouble(HEAVY_LAST_KNOWN_Y, visible.getY());
            data.putDouble(HEAVY_LAST_KNOWN_Z, visible.getZ());
            data.putLong(HEAVY_AGGRO_UNTIL, now + HEAVY_MEMORY_TICKS);

            // Direct sight takes priority over an older sound marker.
            data.remove(NOISE_X);
            data.remove(NOISE_Y);
            data.remove(NOISE_Z);
            data.remove(NOISE_UNTIL);
            data.remove(HEAVY_PROCESSED_NOISE_UNTIL);
            return;
        }

        // A fresh running/gunshot noise refreshes the ten-second memory.
        long noiseUntil = data.getLong(NOISE_UNTIL);
        if (noiseUntil > now && noiseUntil != data.getLong(HEAVY_PROCESSED_NOISE_UNTIL)) {
            data.putDouble(HEAVY_LAST_KNOWN_X, data.getDouble(NOISE_X));
            data.putDouble(HEAVY_LAST_KNOWN_Y, data.getDouble(NOISE_Y));
            data.putDouble(HEAVY_LAST_KNOWN_Z, data.getDouble(NOISE_Z));
            data.putLong(HEAVY_AGGRO_UNTIL, now + HEAVY_MEMORY_TICKS);
            data.putLong(HEAVY_PROCESSED_NOISE_UNTIL, noiseUntil);
        }

        long aggroUntil = data.getLong(HEAVY_AGGRO_UNTIL);
        if (aggroUntil > now) {
            // Continue toward the last known position without requiring line of sight.
            zombie.setTarget(null);
            if (zombie.tickCount % 10 == 0 && zombie.getNavigation().isDone()) {
                zombie.getNavigation().moveTo(data.getDouble(HEAVY_LAST_KNOWN_X),
                        data.getDouble(HEAVY_LAST_KNOWN_Y),
                        data.getDouble(HEAVY_LAST_KNOWN_Z), 1.0D);
            }
        } else if (aggroUntil != 0L) {
            // The trail has gone cold: stop pursuing and clear the remembered position.
            zombie.setTarget(null);
            zombie.getNavigation().stop();
            data.remove(HEAVY_LAST_KNOWN_X);
            data.remove(HEAVY_LAST_KNOWN_Y);
            data.remove(HEAVY_LAST_KNOWN_Z);
            data.remove(HEAVY_AGGRO_UNTIL);
            data.remove(HEAVY_PROCESSED_NOISE_UNTIL);
            data.remove(NOISE_X);
            data.remove(NOISE_Y);
            data.remove(NOISE_Z);
            data.remove(NOISE_UNTIL);
        }
    }

    /**
     * Heavy zombies smash nearby wooden barricade pieces when they are close to
     * their current target or the last position they remember.
     */
    private static void heavyZombieBreakBarricade(Zombie zombie, ServerLevel level) {
        if (zombie.tickCount % 20 != 0) return;

        var data = zombie.getPersistentData();
        var target = zombie.getTarget();
        double targetX;
        double targetZ;
        if (target != null && target.isAlive()) {
            targetX = target.getX();
            targetZ = target.getZ();
        } else if (data.getLong(HEAVY_AGGRO_UNTIL) > level.getGameTime()) {
            targetX = data.getDouble(HEAVY_LAST_KNOWN_X);
            targetZ = data.getDouble(HEAVY_LAST_KNOWN_Z);
        } else {
            return;
        }

        double dx = targetX - zombie.getX();
        double dz = targetZ - zombie.getZ();
        if (dx * dx + dz * dz > 25.0D) return;
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 0.001D) return;
        dx /= length;
        dz /= length;

        BlockPos front = BlockPos.containing(zombie.getX() + dx * 1.15D,
                zombie.getY() + 0.6D, zombie.getZ() + dz * 1.15D);
        for (int yOffset = 0; yOffset <= 1; yOffset++) {
            BlockPos pos = front.above(yOffset);
            var state = level.getBlockState(pos);
            var block = state.getBlock();
            // Heavy zombies can smash common player-built barricades and
            // fragile obstacles, but never chew through solid natural terrain.
            boolean barricade = state.is(net.minecraft.tags.BlockTags.PLANKS)
                    || state.is(net.minecraft.tags.BlockTags.LOGS)
                    || state.is(net.minecraft.tags.BlockTags.WOODEN_DOORS)
                    || state.is(net.minecraft.tags.BlockTags.FENCE_GATES)
                    || state.is(net.minecraft.tags.BlockTags.WOODEN_TRAPDOORS)
                    || state.is(net.minecraft.tags.BlockTags.WOODEN_FENCES)
                    || state.is(net.minecraft.tags.BlockTags.WOOL)
                    || state.is(net.minecraft.tags.BlockTags.LEAVES)
                    || state.is(net.minecraft.world.level.block.Blocks.GLASS)
                    || state.is(net.minecraft.world.level.block.Blocks.GLASS_PANE)
                    || state.is(net.minecraft.world.level.block.Blocks.IRON_BARS)
                    || state.is(net.minecraft.world.level.block.Blocks.COBWEB);
            if (barricade && state.getDestroySpeed(level, pos) >= 0.0F) {
                level.destroyBlock(pos, true, zombie);
                // A single heavy strike tears down the whole two-block door.
                if (state.is(net.minecraft.tags.BlockTags.WOODEN_DOORS)) {
                    var otherHalf = state.getValue(net.minecraft.world.level.block.DoorBlock.HALF)
                            == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER
                            ? pos.above() : pos.below();
                    var otherState = level.getBlockState(otherHalf);
                    if (otherState.is(net.minecraft.tags.BlockTags.WOODEN_DOORS)) {
                        level.destroyBlock(otherHalf, true, zombie);
                    }
                }
                break;
            }
        }
    }

    /** Safety net: fire damage is ignored even if a fire tick slips through. */
    @SubscribeEvent
    public static void blockZombieFireDamage(LivingDamageEvent event) {
        if (event.getEntity() instanceof Zombie zombie) {
            event.setAmount(WeaponDamage.applyPartialArmorPenetration(zombie, event.getAmount()));
        }
        if (event.getEntity() instanceof Zombie zombie
                && zombie.getPersistentData().getBoolean(MILITARY_ZOMBIE_TAG)
                && event.getSource().getEntity() instanceof Player) {
            // Military armor reduces both firearm and melee hits without making the zombie immune.
            event.setAmount(event.getAmount() * 0.68F);
        }
        if (event.getEntity() instanceof Zombie zombie
                && zombie.getPersistentData().getBoolean(ARMORED_ZOMBIE_TAG)
                && !zombie.getPersistentData().getBoolean("ZombieApocalypseMP5APBypassArmoredReduction")) {
            event.setAmount(event.getAmount() * 0.75F);
        }
        if (event.getEntity() instanceof Zombie zombie
                && zombie.getPersistentData().getBoolean(HEAVY_ZOMBIE_TAG)) {
            event.setAmount(event.getAmount() * 0.78F);
        }
        if (event.getEntity() instanceof Zombie && event.getSource().is(DamageTypeTags.IS_FIRE)) {
            event.setCanceled(true);
        }
    }


    /** Returns whether this player currently has untreated bleeding. */
    public static boolean isBleeding(Player player) {
        return player.getPersistentData().getBoolean(PLAYER_BLEEDING_TAG);
    }

    /** Sends the authoritative bleeding state to this player's client. */
    private static void syncBleedingStatus(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> serverPlayer),
                    new BleedingStatusPacket(isBleeding(player)));
        }
    }

    /**
     * Applies one bleeding wound to a player and synchronizes its HUD effect.
     * Returns false when the player is already bleeding.
     */
    public static boolean applyBleeding(Player player) {
        if (player.level().isClientSide || !player.isAlive() || isBleeding(player)) {
            return false;
        }
        player.getPersistentData().putBoolean(PLAYER_BLEEDING_TAG, true);
        player.getPersistentData().putLong(PLAYER_BLEED_NEXT_DAMAGE_TAG,
                player.level().getGameTime() + BLEED_DAMAGE_INTERVAL_TICKS);
        syncBleedingStatus(player);
        player.displayClientMessage(Component.translatable(
                "message.zombieapocalypsepm.bleeding_started"), true);
        return true;
    }

    /** Clears the bleeding state and immediately removes its client-side HUD effect. */
    public static boolean stopBleeding(Player player) {
        boolean wasBleeding = isBleeding(player);
        player.getPersistentData().remove(PLAYER_BLEEDING_TAG);
        player.getPersistentData().remove(PLAYER_BLEED_NEXT_DAMAGE_TAG);
        if (wasBleeding) syncBleedingStatus(player);
        return wasBleeding;
    }

    /** Test command: applies the real bleeding effect to the command sender. */
    @SubscribeEvent
    public static void registerBleedingCommand(RegisterCommandsEvent event) {
        var command = Commands.literal("bleed")
                .requires(source -> source.hasPermission(2))
                .executes(context -> {
                    Player player = context.getSource().getPlayerOrException();
                    if (!applyBleeding(player)) {
                        context.getSource().sendFailure(Component.literal(
                                "У вас уже есть кровотечение."));
                        return 0;
                    }
                    context.getSource().sendSuccess(() -> Component.literal(
                            "На вас наложено кровотечение."), false);
                    return 1;
                });
        event.getDispatcher().register(command);
        event.getDispatcher().register(Commands.literal("bleeding")
                .requires(source -> source.hasPermission(2))
                .executes(command.getCommand()));
    }

    /** Restores the HUD state after login or changing dimensions. */
    @SubscribeEvent
    public static void syncBleedingOnLogin(PlayerEvent.PlayerLoggedInEvent event) {
        syncBleedingStatus(event.getEntity());
    }

    @SubscribeEvent
    public static void syncBleedingOnDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        syncBleedingStatus(event.getEntity());
    }

    @SubscribeEvent
    public static void resetBleedingOnRespawn(PlayerEvent.PlayerRespawnEvent event) {
        Player player = event.getEntity();
        player.getPersistentData().remove(PLAYER_BLEEDING_TAG);
        player.getPersistentData().remove(PLAYER_BLEED_NEXT_DAMAGE_TAG);
        syncBleedingStatus(player);
    }

    @SubscribeEvent
    public static void clearBleedingOnDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide) {
            stopBleeding(player);
        }
    }

    /**
     * Some zombie melee hits cause a persistent wound. Stronger variants are
     * more likely to cause bleeding, but repeated hits never stack the effect.
     */
    @SubscribeEvent
    public static void applyZombieBleeding(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)
                || player.level().isClientSide
                || player.isCreative()
                || player.isSpectator()
                || event.getAmount() <= 0.0F
                || !(event.getSource().getEntity() instanceof Zombie attacker)
                || isBleeding(player)) {
            return;
        }

        var attackerData = attacker.getPersistentData();
        float chance = 0.20F;
        if (attackerData.getBoolean(HEAVY_ZOMBIE_TAG)) {
            chance = 0.40F;
        } else if (attackerData.getBoolean(ARMORED_ZOMBIE_TAG)) {
            chance = 0.30F;
        } else if (attackerData.getBoolean(RUNNER_ZOMBIE_TAG)) {
            chance = 0.30F;
        } else if (attackerData.getBoolean(MILITARY_ZOMBIE_TAG)) {
            chance = 0.25F;
        }

        if (attacker.getRandom().nextFloat() < chance) {
            applyBleeding(player);
        }
    }

    /** Applies small periodic damage until a bandage or medkit treats the wound. */
    @SubscribeEvent
    public static void tickPlayerBleeding(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide) {
            return;
        }
        if (!player.isAlive() || player.isCreative() || player.isSpectator()) {
            stopBleeding(player);
            return;
        }
        if (!isBleeding(player) || !(player.level() instanceof ServerLevel level)) {
            return;
        }

        long now = level.getGameTime();
        long nextDamage = player.getPersistentData().getLong(PLAYER_BLEED_NEXT_DAMAGE_TAG);
        if (nextDamage <= 0L) {
            player.getPersistentData().putLong(PLAYER_BLEED_NEXT_DAMAGE_TAG,
                    now + BLEED_DAMAGE_INTERVAL_TICKS);
        } else if (now >= nextDamage) {
            player.getPersistentData().putLong(PLAYER_BLEED_NEXT_DAMAGE_TAG,
                    now + BLEED_DAMAGE_INTERVAL_TICKS);
            player.hurt(level.damageSources().magic(), BLEED_DAMAGE);
        }
    }

    /** Every zombie always drops exactly one gunpowder, independent of Looting. */
    @SubscribeEvent
    public static void dropGunpowderFromZombies(LivingDropsEvent event) {
        if (event.getEntity() instanceof Villager villager
                && villager.getPersistentData().getBoolean(SETTLEMENT_NPC_TAG)) {
            event.getDrops().clear();
            return;
        }
        if (!(event.getEntity() instanceof Zombie zombie) || zombie.level().isClientSide) {
            return;
        }

        // Keep only vanilla rotten flesh; remove every other natural zombie drop.
        event.getDrops().removeIf(drop -> !drop.getItem().is(Items.ROTTEN_FLESH));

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
     * Finds a safe surface for scripted zombie spawns in any Overworld biome.
     * Unlike BlockState.isSolid(), the collision-shape check accepts thin snow
     * layers and other legitimate walkable surfaces. The zombie is placed at
     * the actual top of that surface, without modifying terrain.
     */
    public static Vec3 findZombieSpawnPosition(ServerLevel level, int x, int z) {
        int height = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos groundPos = new BlockPos(x, height - 1, z);
        if (!level.hasChunkAt(groundPos) || groundPos.getY() <= level.getMinBuildHeight()) {
            return null;
        }

        var groundState = level.getBlockState(groundPos);
        if (!level.getFluidState(groundPos).isEmpty()) return null;
        var shape = groundState.getCollisionShape(level, groundPos);
        if (shape.isEmpty()) return null;

        double surfaceY = groundPos.getY() + shape.bounds().maxY;
        if (surfaceY <= groundPos.getY()) return null;

        // Require enough clear space for a standing zombie; plants with no
        // collision are harmless, while solid blocks and fluids are rejected.
        for (int dy = 1; dy <= 2; dy++) {
            BlockPos clearance = groundPos.above(dy);
            if (!level.getBlockState(clearance).getCollisionShape(level, clearance).isEmpty()
                    || !level.getFluidState(clearance).isEmpty()) {
                return null;
            }
        }

        return new Vec3(x + 0.5D, surfaceY, z + 0.5D);
    }

    /**
     * Scripted outbreak groups: daytime is slower for the first three days (15 seconds),
     * while nights always use 6 seconds. From day four onward, 6-second groups run
     * around the clock. Large scripted night hordes remain a separate unchanged system.
     */
    @SubscribeEvent
    public static void spawnDaytimeZombies(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        for (ServerLevel level : event.getServer().getAllLevels()) {
            long dayTime = level.getDayTime();
            long dayNumber = Math.floorDiv(dayTime, 24000L);
            boolean isDaytime = dayTime % 24000L < 12000L;
            long intervalTicks = dayNumber < 3L && isDaytime ? 300L : 120L;
            if (level.dimension() != Level.OVERWORLD
                    || level.getDifficulty() == Difficulty.PEACEFUL
                    || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)
                    || dayTime % intervalTicks != 0L) {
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
                        Vec3 spawn = findZombieSpawnPosition(level, x, z);
                        if (spawn == null) continue;
                        BlockPos pos = BlockPos.containing(spawn);

                        Zombie zombie = net.minecraft.world.entity.EntityType.ZOMBIE.create(level);
                        if (zombie == null) {
                            break;
                        }
                        zombie.moveTo(spawn.x, spawn.y, spawn.z, level.random.nextFloat() * 360.0F, 0.0F);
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
                || !event.isNewChunk()
                || level.dimension() != Level.OVERWORLD) {
            return;
        }

        ChunkPos pos = chunk.getPos();

        // The Overworld is divided into 9x9-chunk regions. Each region has exactly
        // one deterministic candidate point in its central 3x3 chunks and exactly
        // one selected location type. This prevents independent rolls from stacking
        // several different structures around the same area.
        int regionX = Math.floorDiv(pos.x, LOCATION_REGION_CHUNKS);
        int regionZ = Math.floorDiv(pos.z, LOCATION_REGION_CHUNKS);
        long regionSeed = level.getSeed()
                ^ ((long) regionX * 341873128712L)
                ^ ((long) regionZ * 132897987541L)
                ^ 0xD1B54A32D192ED03L;
        net.minecraft.util.RandomSource regionRandom =
                net.minecraft.util.RandomSource.create(regionSeed);

        int targetX = regionX * LOCATION_REGION_CHUNKS + 3 + regionRandom.nextInt(3);
        int targetZ = regionZ * LOCATION_REGION_CHUNKS + 3 + regionRandom.nextInt(3);
        int locationRoll = regionRandom.nextInt(LOCATION_TOTAL_WEIGHT);

        if (pos.x != targetX || pos.z != targetZ) {
            return;
        }

        String baseKey = level.dimension().location() + ":" + pos.toLong();

        // One structure type is selected per 9x9-chunk region.
        // Camps, mini-towns and settlements are slightly more common; metro is very rare.
        if (locationRoll < 6300) {
            String key = baseKey + ":outpost";
            if (QUEUED_OUTPOSTS.add(key)) OUTPOST_QUEUE.add(new PendingOutpost(level, pos, false));
        } else if (locationRoll < 6660) {
            String key = baseKey + ":city";
            if (QUEUED_OUTPOSTS.add(key)) OUTPOST_QUEUE.add(new PendingOutpost(level, pos, true));
        } else if (locationRoll < 10260) {
            String key = baseKey + ":gas_station";
            if (QUEUED_GAS_STATIONS.add(key)) GAS_STATION_QUEUE.add(new PendingGasStation(level, pos));
        } else if (locationRoll < 10365) {
            String key = baseKey + ":military";
            if (QUEUED_MILITARY_BASES.add(key)) MILITARY_BASE_QUEUE.add(new PendingMilitaryBase(level, pos));
        } else if (locationRoll < 12885) {
            String key = baseKey + ":checkpoint";
            if (QUEUED_CHECKPOINTS.add(key)) CHECKPOINT_QUEUE.add(new PendingCheckpoint(level, pos));
        } else if (locationRoll < 14685) {
            String key = baseKey + ":military_wreck";
            if (QUEUED_MILITARY_WRECKS.add(key)) MILITARY_WRECK_QUEUE.add(new PendingMilitaryWreck(level, pos));
        } else if (locationRoll < 15945) {
            String key = baseKey + ":survivor_camp";
            if (QUEUED_SURVIVOR_CAMPS.add(key)) SURVIVOR_CAMP_QUEUE.add(new PendingSurvivorCamp(level, pos));
        } else if (locationRoll < 16155) {
            String key = baseKey + ":settlement";
            if (QUEUED_SETTLEMENTS.add(key)) SETTLEMENT_QUEUE.add(new PendingSurvivorSettlement(level, pos));
        } else {
            String key = baseKey + ":metro";
            if (QUEUED_METROS.add(key)) METRO_QUEUE.add(new PendingMetro(level, pos));
        }
    }

    /** Finds a generated survivor camp nearby, or builds one on suitable terrain and teleports there. */
    @SubscribeEvent
    public static void registerSurvivorCampCommand(RegisterCommandsEvent event) {
        var command = Commands.literal("survivorcamp")
                .requires(source -> source.hasPermission(2))
                .executes(context -> {
                    var player = context.getSource().getPlayerOrException();
                    ServerLevel level = player.serverLevel();
                    if (level.dimension() != Level.OVERWORLD) {
                        context.getSource().sendFailure(Component.literal("Команда работает только в обычном мире."));
                        return 0;
                    }

                    ChunkPos origin = player.chunkPosition();
                    ChunkPos destination = null;
                    // First look for a camp that has already generated in loaded chunks.
                    for (int radius = 0; radius <= 32 && destination == null; radius++) {
                        for (int dx = -radius; dx <= radius && destination == null; dx++) {
                            for (int dz = -radius; dz <= radius; dz++) {
                                if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                                ChunkPos candidate = new ChunkPos(origin.x + dx, origin.z + dz);
                                BlockPos probe = new BlockPos(candidate.getMinBlockX(), 64, candidate.getMinBlockZ());
                                if (level.hasChunkAt(probe) && hasSurvivorCamp(level, candidate)) {
                                    destination = candidate;
                                    break;
                                }
                            }
                        }
                    }

                    boolean created = false;
                    // If no camp exists nearby, create one in a free chunk a short distance away.
                    if (destination == null) {
                        int[][] offsets = {{4,0},{-4,0},{0,4},{0,-4},{4,4},{-4,4},{4,-4},{-4,-4},
                                {6,1},{-6,1},{1,6},{1,-6},{7,0},{-7,0},{0,7},{0,-7},
                                {8,3},{-8,3},{3,8},{3,-8}};
                        for (int[] offset : offsets) {
                            ChunkPos candidate = new ChunkPos(origin.x + offset[0], origin.z + offset[1]);
                            level.getChunk(candidate.x, candidate.z);
                            if (hasAnyStructureInChunk(level, candidate)) continue;
                            buildSurvivorCamp(level, candidate, false);
                            if (hasSurvivorCamp(level, candidate)) {
                                destination = candidate;
                                created = true;
                                break;
                            }
                        }
                    }

                    if (destination == null) {
                        context.getSource().sendFailure(Component.literal(
                                "Не удалось найти подходящее место для лагеря выживших поблизости."));
                        return 0;
                    }

                    int x = destination.getMinBlockX() + 8;
                    int z = destination.getMinBlockZ() + 8;
                    int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + 1;
                    player.teleportTo(level, x + 0.5D, y, z + 0.5D, player.getYRot(), player.getXRot());
                    final boolean createdCamp = created;
                    context.getSource().sendSuccess(() -> Component.literal(createdCamp
                            ? "Телепортация к новому лагерю выживших!"
                            : "Телепортация к найденному лагерю выживших!"), false);
                    return 1;
                });
        event.getDispatcher().register(command);
        event.getDispatcher().register(Commands.literal("survivor_camp")
                .requires(source -> source.hasPermission(2))
                .executes(command.getCommand()));
    }

    /** Teleports to an existing abandoned survivor camp, or creates one nearby for testing. */
    @SubscribeEvent
    public static void registerAbandonedCampCommand(RegisterCommandsEvent event) {
        var command = Commands.literal("abandonedcamp")
                .requires(source -> source.hasPermission(2))
                .executes(context -> {
                    var player = context.getSource().getPlayerOrException();
                    ServerLevel level = player.serverLevel();
                    if (level.dimension() != Level.OVERWORLD) {
                        context.getSource().sendFailure(Component.literal("Команда работает только в обычном мире."));
                        return 0;
                    }

                    ChunkPos origin = player.chunkPosition();
                    ChunkPos destination = null;
                    // Search already-generated chunks only; do not force-load a large search area.
                    for (int radius = 0; radius <= 32 && destination == null; radius++) {
                        for (int dx = -radius; dx <= radius && destination == null; dx++) {
                            for (int dz = -radius; dz <= radius; dz++) {
                                if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                                ChunkPos candidate = new ChunkPos(origin.x + dx, origin.z + dz);
                                BlockPos probe = new BlockPos(candidate.getMinBlockX(), 64, candidate.getMinBlockZ());
                                if (level.hasChunkAt(probe) && hasAbandonedSurvivorCamp(level, candidate)) {
                                    destination = candidate;
                                    break;
                                }
                            }
                        }
                    }

                    boolean created = false;
                    if (destination == null) {
                        int[][] offsets = {{4,0},{-4,0},{0,4},{0,-4},{4,4},{-4,4},{4,-4},{-4,-4},
                                {6,1},{-6,1},{1,6},{1,-6},{7,0},{-7,0},{0,7},{0,-7},
                                {8,3},{-8,3},{3,8},{3,-8}};
                        for (int[] offset : offsets) {
                            ChunkPos candidate = new ChunkPos(origin.x + offset[0], origin.z + offset[1]);
                            level.getChunk(candidate.x, candidate.z);
                            if (hasAnyStructureInChunk(level, candidate)) continue;
                            buildSurvivorCamp(level, candidate, true);
                            if (hasAbandonedSurvivorCamp(level, candidate)) {
                                destination = candidate;
                                created = true;
                                break;
                            }
                        }
                    }

                    if (destination == null) {
                        context.getSource().sendFailure(Component.literal(
                                "Не удалось найти место для заброшенного лагеря поблизости."));
                        return 0;
                    }

                    int x = destination.getMinBlockX() + 8;
                    int z = destination.getMinBlockZ() + 8;
                    int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + 1;
                    player.teleportTo(level, x + 0.5D, y, z + 0.5D, player.getYRot(), player.getXRot());
                    final boolean createdCamp = created;
                    context.getSource().sendSuccess(() -> Component.literal(createdCamp
                            ? "Телепортация к новому заброшенному лагерю!"
                            : "Телепортация к найденному заброшенному лагерю!"), false);
                    return 1;
                });
        event.getDispatcher().register(command);
        event.getDispatcher().register(Commands.literal("abandoned_camp")
                .requires(source -> source.hasPermission(2))
                .executes(command.getCommand()));
    }

    /** Teleports to a nearby existing checkpoint or creates a new one on safe terrain. */
    @SubscribeEvent
    public static void registerCheckpointCommand(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("checkpoint")
                .requires(source -> source.hasPermission(2))
                .executes(context -> {
                    var player = context.getSource().getPlayerOrException();
                    ServerLevel level = player.serverLevel();
                    if (level.dimension() != Level.OVERWORLD) {
                        context.getSource().sendFailure(Component.literal("Команда работает только в обычном мире."));
                        return 0;
                    }
                    ChunkPos origin = player.chunkPosition();
                    ChunkPos destination = null;
                    for (int radius = 0; radius <= 32 && destination == null; radius++) {
                        for (int dx = -radius; dx <= radius && destination == null; dx++) for (int dz = -radius; dz <= radius; dz++) {
                            if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                            ChunkPos candidate = new ChunkPos(origin.x + dx, origin.z + dz);
                            BlockPos probe = new BlockPos(candidate.getMinBlockX(), 64, candidate.getMinBlockZ());
                            if (level.hasChunkAt(probe) && hasCheckpoint(level, candidate)) { destination = candidate; break; }
                        }
                    }
                    boolean created = false;
                    if (destination == null) {
                        int[][] offsets = {{4,0},{-4,0},{0,4},{0,-4},{4,4},{-4,4},{4,-4},{-4,-4},{6,1},{-6,1},{1,6},{1,-6}};
                        for (int[] offset : offsets) {
                            ChunkPos candidate = new ChunkPos(origin.x + offset[0], origin.z + offset[1]);
                            level.getChunk(candidate.x, candidate.z);
                            if (hasAnyStructureInChunk(level, candidate)) continue;
                            buildMilitaryCheckpoint(level, candidate, level.random);
                            destination = candidate;
                            created = true;
                            break;
                        }
                    }
                    if (destination == null) {
                        context.getSource().sendFailure(Component.literal("Не удалось найти свободное место для блокпоста."));
                        return 0;
                    }
                    level.getChunk(destination.x, destination.z);
                    ensureMilitaryCheckpointKeycard(level, destination);
                    int x = destination.getMinBlockX() + 8, z = destination.getMinBlockZ() + 8;
                    int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + 1;
                    player.teleportTo(level, x + 0.5D, y, z + 0.5D, player.getYRot(), player.getXRot());
                    final boolean createdCheckpoint = created;
                    context.getSource().sendSuccess(() -> Component.literal(createdCheckpoint
                            ? "Телепортация к новому военному блокпосту!" : "Телепортация к найденному военному блокпосту!"), false);
                    return 1;
                }));
    }

    /** Creates a fresh military truck site nearby and teleports the player to its cargo bed. */
    @SubscribeEvent
    public static void registerMilitaryWreckCommand(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("militarywreck")
                .requires(source -> source.hasPermission(2))
                .executes(context -> {
                    var player = context.getSource().getPlayerOrException();
                    ServerLevel level = player.serverLevel();
                    if (level.dimension() != Level.OVERWORLD) {
                        context.getSource().sendFailure(Component.literal("Команда работает только в обычном мире."));
                        return 0;
                    }

                    ChunkPos origin = player.chunkPosition();
                    ChunkPos destination = null;
                    int[][] offsets = {{4,0},{-4,0},{0,4},{0,-4},{4,4},{-4,4},{4,-4},{-4,-4},
                            {6,1},{-6,1},{1,6},{1,-6},{7,0},{-7,0},{0,7},{0,-7},
                            {8,3},{-8,3},{3,8},{3,-8}};
                    for (int[] offset : offsets) {
                        ChunkPos candidate = new ChunkPos(origin.x + offset[0], origin.z + offset[1]);
                        level.getChunk(candidate.x, candidate.z);
                        if (hasAnyStructureInChunk(level, candidate)) continue;
                        if (buildOverturnedMilitaryTruck(level, candidate,
                                net.minecraft.util.RandomSource.create(level.random.nextLong()))) {
                            destination = candidate;
                            break;
                        }
                    }
                    if (destination == null) {
                        context.getSource().sendFailure(Component.literal("Не удалось найти свободное место для военного грузовика."));
                        return 0;
                    }

                    int x = destination.getMinBlockX() + 8;
                    int z = destination.getMinBlockZ() + 7;
                    int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                            destination.getMinBlockX() + 7, destination.getMinBlockZ() + 7) - 1;
                    // Spawn in the open middle of the cargo bed, between the two chests.
                    int y = ground + 4;
                    player.teleportTo(level, x + 0.5D, y, z + 0.5D, player.getYRot(), player.getXRot());
                    context.getSource().sendSuccess(() -> Component.literal(
                            "Создан военный грузовик на платформе. Припасы находятся в двух сундуках кузова!"), false);
                    return 1;
                }));
    }

    /** Teleports the player to a safe gas station; creates one nearby if none exists in the search area. */
    @SubscribeEvent
    public static void registerGasStationCommand(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("gasstation")
                .requires(source -> source.hasPermission(2))
                .executes(context -> {
                    var player = context.getSource().getPlayerOrException();
                    ServerLevel level = player.serverLevel();
                    if (level.dimension() != Level.OVERWORLD) {
                        context.getSource().sendFailure(Component.literal("Команда работает только в обычном мире."));
                        return 0;
                    }

                    ChunkPos origin = player.chunkPosition();
                    ChunkPos destination = null;
                    // Search only already-loaded chunks first, avoiding a costly forced chunk scan.
                    for (int radius = 0; radius <= 32 && destination == null; radius++) {
                        for (int dx = -radius; dx <= radius && destination == null; dx++) {
                            for (int dz = -radius; dz <= radius; dz++) {
                                if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                                ChunkPos candidate = new ChunkPos(origin.x + dx, origin.z + dz);
                                BlockPos probe = new BlockPos(candidate.getMinBlockX(), 64, candidate.getMinBlockZ());
                                if (level.hasChunkAt(probe) && hasGasStation(level, candidate)) {
                                    destination = candidate;
                                    break;
                                }
                            }
                        }
                    }

                    boolean created = false;
                    if (destination == null) {
                        // Place a fresh station a few chunks away, respecting every existing structure footprint.
                        int[][] offsets = {{3,0},{-3,0},{0,3},{0,-3},{3,3},{-3,3},{3,-3},{-3,-3},
                                {5,0},{-5,0},{0,5},{0,-5},{6,2},{-6,2},{6,-2},{-6,-2}};
                        for (int[] offset : offsets) {
                            ChunkPos candidate = new ChunkPos(origin.x + offset[0], origin.z + offset[1]);
                            level.getChunk(candidate.x, candidate.z);
                            if (hasGasStation(level, candidate) || hasSurvivorHouse(level, candidate)
                                    || hasMiniTown(level, candidate) || hasSurvivorSettlement(level, candidate)
                                    || hasCheckpoint(level, candidate) || isInsideMilitaryBaseFootprint(level, candidate)
                                    || hasNearbyStructure(level, candidate, 6)) continue;
                            buildAbandonedGasStation(level, candidate);
                            destination = candidate;
                            created = true;
                            break;
                        }
                    }

                    if (destination == null) {
                        context.getSource().sendFailure(Component.literal("Не удалось найти безопасное место для заправки."));
                        return 0;
                    }

                    level.getChunk(destination.x, destination.z);
                    ensureExpandedGasStation(level, destination);
                    int x = destination.getMinBlockX() + 7;
                    int z = destination.getMinBlockZ() + 5;
                    int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + 1;
                    player.teleportTo(level, x + 0.5D, y, z + 0.5D, player.getYRot(), player.getXRot());
                    final boolean createdStation = created;
                    context.getSource().sendSuccess(() -> Component.literal(
                            createdStation ? "Телепортация к новой заброшенной заправке!" : "Телепортация к найденной заправке!"), false);
                    return 1;
                }));
    }

    /** Ensures that a seed-selected mini-town really exists before a locate command uses it. */
    public static boolean ensureMiniTown(ServerLevel level, ChunkPos pos) {
        long seed = level.getSeed() ^ pos.toLong() * 341873128712L;
        net.minecraft.util.RandomSource random = net.minecraft.util.RandomSource.create(seed ^ 0x5DEECE66DL);
        if (random.nextInt(5000) != 0) return false;

        // Loading the target chunk makes terrain and height checks available.
        level.getChunk(pos.x, pos.z);
        if (hasMiniTown(level, pos)) return true;
        if (hasSurvivorHouse(level, pos) || hasGasStation(level, pos)
                || hasSurvivorSettlement(level, pos) || hasCheckpoint(level, pos)
                || isInsideMilitaryBaseFootprint(level, pos)) return false;

        buildMiniTown(level, pos, random);
        return hasMiniTown(level, pos);
    }

    /**
     * Ordinary survivor houses are placed at chunk offset (5, 5), with their
     * loot chest at offset (8, 8). The chest is a stable marker for that house.
     */
    private static boolean hasGasStation(ServerLevel level, ChunkPos chunk) {
        int markerX = chunk.getMinBlockX() + 2;
        int markerZ = chunk.getMinBlockZ() + 10;
        for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight(); y++) {
            if (level.getBlockState(new BlockPos(markerX, y, markerZ))
                    .is(net.minecraft.world.level.block.Blocks.BARREL)) return true;
        }
        return false;
    }

    private static boolean hasSurvivorHouse(ServerLevel level, ChunkPos chunk) {
        int chestX = chunk.getMinBlockX() + 8;
        int chestZ = chunk.getMinBlockZ() + 8;
        for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight(); y++) {
            if (level.getBlockState(new BlockPos(chestX, y, chestZ))
                    .is(net.minecraft.world.level.block.Blocks.CHEST)) return true;
        }
        return false;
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
        PendingMetro metro = METRO_QUEUE.poll();
        if (metro != null) {
            String metroKey = metro.level().dimension().location() + ":" + metro.pos().toLong() + ":metro";
            try {
                if (metro.level().hasChunkAt(new BlockPos(metro.pos().getMinBlockX(), 64, metro.pos().getMinBlockZ()))
                        && !hasNearbyStructure(metro.level(), metro.pos(), 6)) {
                    MetroWorldEvents.buildNaturalMetro(metro.level(), metro.pos());
                }
            } finally {
                QUEUED_METROS.remove(metroKey);
            }
            return;
        }

        PendingSurvivorCamp camp = SURVIVOR_CAMP_QUEUE.poll();
        if (camp != null) {
            String campKey = camp.level().dimension().location() + ":" + camp.pos().toLong() + ":survivor_camp";
            try {
                if (camp.level().hasChunkAt(new BlockPos(camp.pos().getMinBlockX(), 64, camp.pos().getMinBlockZ()))
                        && !hasNearbyStructure(camp.level(), camp.pos(), 6)) {
                    buildSurvivorCamp(camp.level(), camp.pos(), false);
                }
            } finally {
                QUEUED_SURVIVOR_CAMPS.remove(campKey);
            }
            return;
        }

        PendingSurvivorSettlement settlement = SETTLEMENT_QUEUE.poll();
        if (settlement != null) {
            String settlementKey = settlement.level().dimension().location() + ":" + settlement.pos().toLong() + ":settlement";
            try {
                if (settlement.level().hasChunkAt(new BlockPos(settlement.pos().getMinBlockX(), 64,
                        settlement.pos().getMinBlockZ())) && !hasSurvivorSettlement(settlement.level(), settlement.pos())
                        && !hasNearbyStructure(settlement.level(), settlement.pos(), 6)) {
                    buildSurvivorSettlement(settlement.level(), settlement.pos());
                }
            } finally {
                QUEUED_SETTLEMENTS.remove(settlementKey);
            }
            return;
        }
        PendingGasStation gasStation = GAS_STATION_QUEUE.poll();
        if (gasStation != null) {
            String gasKey = gasStation.level().dimension().location() + ":" + gasStation.pos().toLong() + ":gas_station";
            try {
                ServerLevel gasLevel = gasStation.level();
                ChunkPos gasPos = gasStation.pos();
                BlockPos gasProbe = new BlockPos(gasPos.getMinBlockX(), 64, gasPos.getMinBlockZ());
                if (gasLevel.hasChunkAt(gasProbe) && hasGasStation(gasLevel, gasPos)) {
                    ensureExpandedGasStation(gasLevel, gasPos);
                } else if (gasLevel.hasChunkAt(gasProbe)
                        && !hasSurvivorHouse(gasLevel, gasPos)
                        && !hasMiniTown(gasLevel, gasPos)
                        && !hasSurvivorSettlement(gasLevel, gasPos)
                        && !hasCheckpoint(gasLevel, gasPos)
                        && !isInsideMilitaryBaseFootprint(gasLevel, gasPos)
                        && !hasNearbyStructure(gasLevel, gasPos, 6)) {
                    buildAbandonedGasStation(gasLevel, gasPos);
                }
            } finally {
                QUEUED_GAS_STATIONS.remove(gasKey);
            }
            return;
        }

        PendingMilitaryWreck wreck = MILITARY_WRECK_QUEUE.poll();
        if (wreck != null) {
            String wreckKey = wreck.level().dimension().location() + ":" + wreck.pos().toLong() + ":military_wreck";
            try {
                ServerLevel wreckLevel = wreck.level();
                ChunkPos wreckPos = wreck.pos();
                if (wreckLevel.hasChunkAt(new BlockPos(wreckPos.getMinBlockX(), 64, wreckPos.getMinBlockZ()))
                        && !hasNearbyStructure(wreckLevel, wreckPos, 6)) {
                    buildOverturnedMilitaryTruck(wreckLevel, wreckPos,
                            net.minecraft.util.RandomSource.create(wreckLevel.getSeed() ^ wreckPos.toLong() * 341873128712L ^ 0x1F83D9ABFB41BD6BL));
                }
            } finally {
                QUEUED_MILITARY_WRECKS.remove(wreckKey);
            }
            return;
        }

        PendingCheckpoint checkpoint = CHECKPOINT_QUEUE.poll();
        if (checkpoint != null) {
            String checkpointKey = checkpoint.level().dimension().location() + ":" + checkpoint.pos().toLong() + ":checkpoint";
            try {
                ServerLevel checkpointLevel = checkpoint.level();
                ChunkPos checkpointPos = checkpoint.pos();
                if (checkpointLevel.hasChunkAt(new BlockPos(checkpointPos.getMinBlockX(), 64, checkpointPos.getMinBlockZ()))) {
                    if (hasCheckpoint(checkpointLevel, checkpointPos)) {
                        ensureMilitaryCheckpointKeycard(checkpointLevel, checkpointPos);
                    } else if (!hasNearbyStructure(checkpointLevel, checkpointPos, 6)) {
                        buildMilitaryCheckpoint(checkpointLevel, checkpointPos,
                                net.minecraft.util.RandomSource.create(checkpointLevel.getSeed() ^ checkpointPos.toLong() * 341873128712L ^ 0x510E527FADE682D1L));
                    }
                }
            } finally {
                QUEUED_CHECKPOINTS.remove(checkpointKey);
            }
            return;
        }

        PendingMilitaryBase military = MILITARY_BASE_QUEUE.poll();
        if (military != null) {
            String militaryKey = military.level().dimension().location() + ":" + military.pos().toLong() + ":military";
            try {
                if (military.level().hasChunkAt(new BlockPos(military.pos().getMinBlockX(), 64,
                        military.pos().getMinBlockZ()))) {
                    // Load the old marker chunk as well so pre-96x96 bases remain detectable.
                    military.level().getChunk(military.pos().x + 2, military.pos().z + 2);
                    // The first 96x96 versions had no hidden marker; load the central chest chunk too.
                    military.level().getChunk(military.pos().x + 3, military.pos().z + 3);
                    if (hasMilitaryBase(military.level(), military.pos())) {
                        ensureMilitaryBaseAccessDoors(military.level(), military.pos());
                    } else if (!hasNearbyStructure(military.level(), military.pos(), 6)) {
                        buildMilitaryBase(military.level(), military.pos());
                    }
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
                if (hasMiniTown(level, pos)
                        || hasSurvivorHouse(level, pos) || hasGasStation(level, pos)
                        || hasSurvivorSettlement(level, pos) || hasCheckpoint(level, pos)
                        || isInsideMilitaryBaseFootprint(level, pos)
                        || hasNearbyStructure(level, pos, 6)) return;
                buildMiniTown(level, pos, random);
            } else {
                // One small house at most per chunk. Keep its complete 5x5 footprint
                // inside that chunk so neighboring chunk generation can never stack
                // or overlap houses. Also leave towns, settlements and military bases intact.
                if (hasMiniTown(level, pos)
                        || hasGasStation(level, pos) || hasSurvivorSettlement(level, pos)
                        || hasCheckpoint(level, pos) || isInsideMilitaryBaseFootprint(level, pos)
                        || hasNearbyStructure(level, pos, 6)) return;

                int x = pos.getMinBlockX() + 5;
                int z = pos.getMinBlockZ() + 5;
                buildSurvivorHouse(level, new BlockPos(x, 0, z), random, ItemStack.EMPTY);
            }
        } finally {
            QUEUED_OUTPOSTS.remove(key);
        }
    }

    /** Ensures a rare three-house settlement with its two armed survivor villagers exists. */
    public static boolean ensureSurvivorSettlement(ServerLevel level, ChunkPos chunk) {
        long seed = level.getSeed() ^ chunk.toLong() * 341873128712L;
        net.minecraft.util.RandomSource random = net.minecraft.util.RandomSource.create(
                seed ^ 0x3C6EF372FE94F82AL);
        if (random.nextInt(9000) != 0) return false;

        level.getChunk(chunk.x, chunk.z);
        if (!hasSurvivorSettlement(level, chunk)) {
            buildSurvivorSettlement(level, chunk);
        }

        // Existing settlements are repaired by restoring any missing armed villagers.
        if (hasSurvivorSettlement(level, chunk)) {
            int x = chunk.getMinBlockX() + 8;
            int z = chunk.getMinBlockZ() + 8;
            int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
            int existing = level.getEntitiesOfClass(Villager.class,
                    new net.minecraft.world.phys.AABB(
                            chunk.getMinBlockX(), level.getMinBuildHeight(), chunk.getMinBlockZ(),
                            chunk.getMinBlockX() + 16, level.getMaxBuildHeight(), chunk.getMinBlockZ() + 16),
                    villager -> villager.getPersistentData().getBoolean(SETTLEMENT_NPC_TAG)).size();
            if (existing == 0) {
                spawnSettlementVillager(level, x - 0.5D, ground + 1, z - 0.5D);
                spawnSettlementVillager(level, x + 1.5D, ground + 1, z + 0.5D);
            } else if (existing == 1) {
                spawnSettlementVillager(level, x + 1.5D, ground + 1, z + 0.5D);
            }
        }
        return hasSurvivorSettlement(level, chunk)
                && level.getEntitiesOfClass(Villager.class,
                    new net.minecraft.world.phys.AABB(
                            chunk.getMinBlockX(), level.getMinBuildHeight(), chunk.getMinBlockZ(),
                            chunk.getMinBlockX() + 16, level.getMaxBuildHeight(), chunk.getMinBlockZ() + 16),
                    villager -> villager.getPersistentData().getBoolean(SETTLEMENT_NPC_TAG))
                    .size() >= 2;
    }

    private static boolean hasSurvivorSettlement(ServerLevel level, ChunkPos chunk) {
        int x = chunk.getMinBlockX() + 8, z = chunk.getMinBlockZ() + 8;
        for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight(); y++)
            if (level.getBlockState(new BlockPos(x, y, z)).is(net.minecraft.world.level.block.Blocks.BELL)) return true;
        return false;
    }

    private static void buildSurvivorSettlement(ServerLevel level, ChunkPos chunk) {
        int x = chunk.getMinBlockX(), z = chunk.getMinBlockZ();
        if (hasWaterInFootprint(level, x, z, 16, 16)) return;
        clearTreeVegetation(level, x, z, 16, 16);
        net.minecraft.util.RandomSource random = net.minecraft.util.RandomSource.create(
                level.getSeed() ^ chunk.toLong() * 341873128712L ^ 0x3C6EF372FE94F82AL);
        int[] settlementHouseX = {x + 1, x + 10, x + 5};
        int[] settlementHouseZ = {z + 1, z + 1, z + 10};
        BlockPos[] settlementChests = new BlockPos[3];
        for (int i = 0; i < settlementHouseX.length; i++) {
            int houseX = settlementHouseX[i];
            int houseZ = settlementHouseZ[i];
            int houseGround = getNaturalGroundHeight(level, houseX + 2, houseZ + 2);
            if (buildWoodTownHouse(level, houseX, houseZ, random, ItemStack.EMPTY)) {
                settlementChests[i] = new BlockPos(houseX + 3, houseGround + 1, houseZ + 2);
            }
        }
        addRottenFleshBonusToRandomChest(level, settlementChests, random, 20);
        addJunkBonusToRandomChest(level, settlementChests, random, 20);
        int cx = x + 8, cz = z + 8;
        int ground = getNaturalGroundHeight(level, cx, cz);
        level.setBlock(new BlockPos(cx, ground, cz), net.minecraft.world.level.block.Blocks.COBBLESTONE.defaultBlockState(), 3);
        level.setBlock(new BlockPos(cx, ground + 1, cz), net.minecraft.world.level.block.Blocks.BELL.defaultBlockState(), 3);
        spawnSettlementVillager(level, cx - 0.5D, ground + 1, cz - 0.5D);
        spawnSettlementVillager(level, cx + 1.5D, ground + 1, cz + 0.5D);
    }

    private static void spawnSettlementVillager(ServerLevel level, double x, double y, double z) {
        Villager villager = EntityType.VILLAGER.create(level);
        if (villager == null) return;
        villager.getPersistentData().putBoolean(SETTLEMENT_NPC_TAG, true);
        villager.setVillagerData(villager.getVillagerData().setProfession(VillagerProfession.FLETCHER));
        // A small amount of XP prevents the villager from losing its assigned profession.
        villager.setVillagerXp(1);
        villager.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.MP5.get()));
        villager.setPersistenceRequired();
        ensureSettlementVillagerTrade(villager);
        villager.moveTo(x, y, z, level.random.nextFloat() * 360.0F, 0.0F);
        level.addFreshEntity(villager);
    }

    private static final String CAMP_GUARD_TAG = "ZombieApocalypseCampGuard";
    private static final String CAMP_HOME_X = "ZombieApocalypseCampHomeX";
    private static final String CAMP_HOME_Y = "ZombieApocalypseCampHomeY";
    private static final String CAMP_HOME_Z = "ZombieApocalypseCampHomeZ";
    private static final String CAMP_CENTER_X = "ZombieApocalypseCampCenterX";
    private static final String CAMP_CENTER_Z = "ZombieApocalypseCampCenterZ";
    private static final double CAMP_GUARD_RADIUS = 15.0D;

    private static void spawnCampGuard(ServerLevel level, double x, double y, double z,
                                       double centerX, double centerY, double centerZ) {
        Villager villager = EntityType.VILLAGER.create(level);
        if (villager == null) return;
        villager.getPersistentData().putBoolean(SETTLEMENT_NPC_TAG, true);
        villager.getPersistentData().putBoolean(CAMP_GUARD_TAG, true);
        villager.getPersistentData().putDouble(CAMP_HOME_X, x);
        villager.getPersistentData().putDouble(CAMP_HOME_Y, centerY);
        villager.getPersistentData().putDouble(CAMP_HOME_Z, z);
        villager.getPersistentData().putDouble(CAMP_CENTER_X, centerX);
        villager.getPersistentData().putDouble(CAMP_CENTER_Z, centerZ);
        villager.setVillagerData(villager.getVillagerData().setProfession(VillagerProfession.FLETCHER));
        villager.setVillagerXp(1);
        villager.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.MP5.get()));
        villager.setPersistenceRequired();
        ensureSettlementVillagerTrade(villager);
        villager.moveTo(x, y, z, level.random.nextFloat() * 360.0F, 0.0F);
        level.addFreshEntity(villager);
    }

    /** Camp guards patrol locally, engage zombies only inside 15 blocks, and return to their post. */
    @SubscribeEvent
    public static void patrolSurvivorCampGuards(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Villager guard)
                || !guard.getPersistentData().getBoolean(CAMP_GUARD_TAG)
                || guard.level().isClientSide || !(guard.level() instanceof ServerLevel level)
                || guard.tickCount % 20 != 0) return;

        var data = guard.getPersistentData();
        double centerX = data.getDouble(CAMP_CENTER_X);
        double centerZ = data.getDouble(CAMP_CENTER_Z);
        double dx = guard.getX() - centerX;
        double dz = guard.getZ() - centerZ;
        double centerDistanceSqr = dx * dx + dz * dz;

        Zombie target = level.getEntitiesOfClass(Zombie.class,
                        new AABB(centerX - CAMP_GUARD_RADIUS, guard.getY() - 8.0D,
                                centerZ - CAMP_GUARD_RADIUS, centerX + CAMP_GUARD_RADIUS,
                                guard.getY() + 8.0D, centerZ + CAMP_GUARD_RADIUS),
                        zombie -> zombie.isAlive()
                                && !zombie.isNoAi()
                                && Math.pow(zombie.getX() - centerX, 2)
                                   + Math.pow(zombie.getZ() - centerZ, 2)
                                   <= CAMP_GUARD_RADIUS * CAMP_GUARD_RADIUS)
                .stream().min(Comparator.comparingDouble(guard::distanceToSqr)).orElse(null);

        if (centerDistanceSqr > CAMP_GUARD_RADIUS * CAMP_GUARD_RADIUS) {
            guard.getNavigation().moveTo(data.getDouble(CAMP_HOME_X),
                    data.getDouble(CAMP_HOME_Y), data.getDouble(CAMP_HOME_Z), 1.1D);
            return;
        }

        if (target != null) {
            // Approach only to a point inside the camp perimeter; never follow a zombie out.
            double tx = target.getX() - centerX;
            double tz = target.getZ() - centerZ;
            double distance = Math.sqrt(tx * tx + tz * tz);
            double stopDistance = Math.min(10.0D, Math.max(0.0D, distance - 2.0D));
            double approachX = centerX + (distance > 0.0D ? tx / distance * stopDistance : 0.0D);
            double approachZ = centerZ + (distance > 0.0D ? tz / distance * stopDistance : 0.0D);
            guard.getNavigation().moveTo(approachX, target.getY(), approachZ, 1.0D);
        } else if (guard.distanceToSqr(data.getDouble(CAMP_HOME_X), data.getDouble(CAMP_HOME_Y),
                data.getDouble(CAMP_HOME_Z)) > 9.0D) {
            guard.getNavigation().moveTo(data.getDouble(CAMP_HOME_X),
                    data.getDouble(CAMP_HOME_Y), data.getDouble(CAMP_HOME_Z), 1.0D);
        } else if (guard.getRandom().nextInt(4) == 0) {
            double angle = guard.getRandom().nextDouble() * Math.PI * 2.0D;
            double patrolX = centerX + Math.cos(angle) * (2.0D + guard.getRandom().nextDouble() * 5.0D);
            double patrolZ = centerZ + Math.sin(angle) * (2.0D + guard.getRandom().nextDouble() * 5.0D);
            guard.getNavigation().moveTo(patrolX, guard.getY(), patrolZ, 0.75D);
        }
    }

    private static void ensureSettlementVillagerTrade(Villager villager) {
        if (villager.getVillagerData().getProfession() != VillagerProfession.FLETCHER) {
            villager.setVillagerData(villager.getVillagerData().setProfession(VillagerProfession.FLETCHER));
            villager.setVillagerXp(Math.max(1, villager.getVillagerXp()));
        }
        if (villager.getOffers().isEmpty()
                || !villager.getPersistentData().getBoolean(SETTLEMENT_TRADE_TAG)) {
            villager.getOffers().clear();
            villager.getOffers().add(new MerchantOffer(new ItemStack(Items.ROTTEN_FLESH, 30),
                    new ItemStack(Items.GUNPOWDER, 1), 16, 2, 0.05F));
            villager.getPersistentData().putBoolean(SETTLEMENT_TRADE_TAG, true);
        }
        if (!villager.getMainHandItem().is(ModItems.MP5.get())) {
            villager.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.MP5.get()));
        }
    }

    /**
     * Open the merchant screen ourselves for settlement defenders. This guarantees
     * their offer is present before vanilla handles the interaction and avoids
     * the empty-offer screen closing immediately.
     */
    @SubscribeEvent
    public static void openSettlementDefenderTrade(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof Villager villager)
                || !villager.getPersistentData().getBoolean(SETTLEMENT_NPC_TAG)
                || villager.level().isClientSide) return;

        ensureSettlementVillagerTrade(villager);
        Player player = event.getEntity();
        if (player.isSpectator() || villager.isTrading()) return;

        villager.setTradingPlayer(player);
        villager.openTradingScreen(player, villager.getDisplayName(), 1);
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }

    /** Guards cannot hurt players or other tagged guards; zombie damage remains enabled. */
    @SubscribeEvent
    public static void preventSurvivorFriendlyFire(net.minecraftforge.event.entity.living.LivingHurtEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel)) return;

        var source = event.getSource();
        net.minecraft.world.entity.Entity attacker = source.getEntity();
        net.minecraft.world.entity.Entity direct = source.getDirectEntity();

        boolean fromGuard = isSettlementGuard(attacker) || isSettlementGuard(direct);
        if (!fromGuard) return;

        if (event.getEntity() instanceof Player || isSettlementGuard(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    private static boolean isSettlementGuard(net.minecraft.world.entity.Entity entity) {
        return entity instanceof Villager villager
                && villager.getPersistentData().getBoolean(SETTLEMENT_NPC_TAG);
    }

    @SubscribeEvent
    public static void settlementVillagersShootZombies(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Villager villager)
                || !villager.getPersistentData().getBoolean(SETTLEMENT_NPC_TAG)
                || villager.level().isClientSide || !(villager.level() instanceof ServerLevel level)
                || villager.tickCount % 6 != 0) return;

        Zombie target = level.getEntitiesOfClass(Zombie.class, villager.getBoundingBox().inflate(
                        villager.getPersistentData().getBoolean(CAMP_GUARD_TAG) ? CAMP_GUARD_RADIUS : 24.0D),
                zombie -> zombie.isAlive() && !zombie.isNoAi()
                        && (!villager.getPersistentData().getBoolean(CAMP_GUARD_TAG)
                            || Math.pow(zombie.getX() - villager.getPersistentData().getDouble(CAMP_CENTER_X), 2)
                             + Math.pow(zombie.getZ() - villager.getPersistentData().getDouble(CAMP_CENTER_Z), 2)
                             <= CAMP_GUARD_RADIUS * CAMP_GUARD_RADIUS))
                .stream().min(Comparator.comparingDouble(villager::distanceToSqr)).orElse(null);
        if (target == null || !villager.hasLineOfSight(target)) return;

        villager.getLookControl().setLookAt(target, 30.0F, 30.0F);
        Arrow bullet = new Arrow(level, villager);
        bullet.shoot(target.getX() - villager.getX(), target.getY(0.55D) - bullet.getY(),
                target.getZ() - villager.getZ(), 3.0F, 1.5F);
        bullet.setBaseDamage(2.5D);
        bullet.setKnockback(0);
        bullet.setInvisible(true);

        var velocity = bullet.getDeltaMovement();
        double length = velocity.length();
        if (length > 0.0D) {
            double stepX = velocity.x / length * 0.38D;
            double stepY = velocity.y / length * 0.38D;
            double stepZ = velocity.z / length * 0.38D;
            for (int i = 0; i < 5; i++) {
                double distance = i * 0.32D;
                level.sendParticles(ParticleTypes.END_ROD,
                        bullet.getX() + stepX * distance,
                        bullet.getY() + stepY * distance,
                        bullet.getZ() + stepZ * distance,
                        1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
        level.addFreshEntity(bullet);
    }

    private static boolean hasCheckpoint(ServerLevel level, ChunkPos chunk) {
        int x = chunk.getMinBlockX() + 14;
        int z = chunk.getMinBlockZ() + 14;
        for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight(); y++) {
            if (level.getBlockState(new BlockPos(x, y, z)).is(net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK)) return true;
        }
        return false;
    }

    private static boolean hasMilitaryWreck(ServerLevel level, ChunkPos chunk) {
        BlockPos marker = new BlockPos(chunk.getMinBlockX() + 15, level.getMinBuildHeight(), chunk.getMinBlockZ() + 15);
        for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight(); y++) {
            if (level.getBlockState(new BlockPos(marker.getX(), y, marker.getZ()))
                    .is(net.minecraft.world.level.block.Blocks.OBSIDIAN)) return true;
        }
        return false;
    }

    private static boolean hasSurvivorCamp(ServerLevel level, ChunkPos chunk) {
        int markerX = chunk.getMinBlockX() + 15;
        int markerZ = chunk.getMinBlockZ() + 15;
        for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight(); y++) {
            if (level.getBlockState(new BlockPos(markerX, y, markerZ))
                    .is(net.minecraft.world.level.block.Blocks.LANTERN)) return true;
        }
        return false;
    }

    /** Uses a unique crying-obsidian marker so military checkpoints cannot match abandoned camps. */
    private static boolean hasAbandonedSurvivorCamp(ServerLevel level, ChunkPos chunk) {
        int markerX = chunk.getMinBlockX() + 14;
        int markerZ = chunk.getMinBlockZ() + 14;
        for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight(); y++) {
            if (level.getBlockState(new BlockPos(markerX, y, markerZ))
                    .is(net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN)) return true;
        }
        return false;
    }

    /**
     * Keeps naturally generated landmarks from clustering together.
     * Only checks already-loaded neighboring chunks, so this does not force-load a large area.
     */
    private static boolean hasNearbyStructure(ServerLevel level, ChunkPos center, int radiusChunks) {
        for (int dx = -radiusChunks; dx <= radiusChunks; dx++) {
            for (int dz = -radiusChunks; dz <= radiusChunks; dz++) {
                ChunkPos nearby = new ChunkPos(center.x + dx, center.z + dz);
                BlockPos probe = new BlockPos(nearby.getMinBlockX(), 64, nearby.getMinBlockZ());
                if (level.hasChunkAt(probe) && hasAnyStructureInChunk(level, nearby)) return true;
            }
        }
        return false;
    }

    private static boolean hasAnyStructureInChunk(ServerLevel level, ChunkPos chunk) {
        return hasCheckpoint(level, chunk) || hasMilitaryWreck(level, chunk) || hasGasStation(level, chunk)
                || hasSurvivorHouse(level, chunk) || hasMiniTown(level, chunk)
                || hasSurvivorSettlement(level, chunk) || hasSurvivorCamp(level, chunk)
                || isInsideMilitaryBaseFootprint(level, chunk);
    }

    /**
     * Finds the real terrain surface beneath tree trunks, branches, leaves and small plants.
     * A sturdy upward-facing surface is required, so leaves and logs never become the build height.
     */
    private static int getNaturalGroundHeight(ServerLevel level, int x, int z) {
        int topY = Math.min(level.getMaxBuildHeight() - 1,
                level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1);
        for (int y = topY; y > level.getMinBuildHeight(); y--) {
            BlockPos pos = new BlockPos(x, y, z);
            var state = level.getBlockState(pos);
            if (state.isAir() || !state.getFluidState().isEmpty()
                    || state.is(net.minecraft.tags.BlockTags.LOGS)
                    || state.is(net.minecraft.tags.BlockTags.LEAVES)
                    || state.getCollisionShape(level, pos).isEmpty()) {
                continue;
            }
            if (state.isFaceSturdy(level, pos, net.minecraft.core.Direction.UP)) {
                return y;
            }
        }
        return level.getMinBuildHeight();
    }

    /** True when a terrain column has water above its natural seabed/ground. */
    private static boolean isWaterColumn(ServerLevel level, int x, int z) {
        int groundY = getNaturalGroundHeight(level, x, z);
        int topY = Math.min(level.getMaxBuildHeight() - 1,
                level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1);
        for (int y = groundY + 1; y <= topY; y++) {
            if (level.getFluidState(new BlockPos(x, y, z))
                    .is(net.minecraft.tags.FluidTags.WATER)) return true;
        }
        return false;
    }

    /**
     * Prepares a small waterfront structure at the shoreline's natural floor height.
     * At most half of the footprint may be water. Water is cleared only from the
     * structure's interior volume; no pillars are built down to the river/lake bed,
     * and water outside the footprint is never changed.
     */
    private static boolean prepareWaterfrontFoundation(ServerLevel level, int minX, int minZ,
                                                       int width, int depth, int floorY,
                                                       int clearHeight) {
        int waterColumns = 0;
        int totalColumns = width * depth;
        for (int dx = 0; dx < width; dx++) {
            for (int dz = 0; dz < depth; dz++) {
                if (isWaterColumn(level, minX + dx, minZ + dz)) waterColumns++;
            }
        }
        if (waterColumns * 2 > totalColumns) return false;

        // Keep the water surface below the structure's roof/clearance.
        for (int dx = 0; dx < width; dx++) {
            for (int dz = 0; dz < depth; dz++) {
                int x = minX + dx;
                int z = minZ + dz;
                if (!isWaterColumn(level, x, z)) continue;
                int topY = Math.min(level.getMaxBuildHeight() - 1,
                        level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1);
                for (int y = floorY + clearHeight + 1; y <= topY; y++) {
                    if (level.getFluidState(new BlockPos(x, y, z))
                            .is(net.minecraft.tags.FluidTags.WATER)) return false;
                }
            }
        }

        var air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        var deck = net.minecraft.world.level.block.Blocks.COBBLESTONE.defaultBlockState();
        for (int dx = 0; dx < width; dx++) {
            for (int dz = 0; dz < depth; dz++) {
                int x = minX + dx;
                int z = minZ + dz;
                boolean waterColumn = isWaterColumn(level, x, z);

                // Remove water only above the shared floor and only inside the footprint.
                if (waterColumn) {
                    int naturalGround = getNaturalGroundHeight(level, x, z);
                    int clearTo = Math.max(floorY + clearHeight, naturalGround);
                    for (int y = floorY + 1; y <= clearTo; y++) {
                        BlockPos pos = new BlockPos(x, y, z);
                        if (!level.getBlockState(pos).isAir()) {
                            level.setBlock(pos, air, 3);
                        }
                    }

                    // A single deck-level block is a floor, not a support pillar.
                    // The house and gas-station builders replace it with their own floor material.
                    level.setBlock(new BlockPos(x, floorY, z), deck, 3);
                }
            }
        }
        return true;
    }

    /** Returns true when any column in a strict all-land structure footprint contains water. */
    private static boolean hasWaterInFootprint(ServerLevel level, int minX, int minZ,
                                               int width, int depth) {
        for (int dx = 0; dx < width; dx++) {
            for (int dz = 0; dz < depth; dz++) {
                if (isWaterColumn(level, minX + dx, minZ + dz)) return true;
            }
        }
        return false;
    }

    /**
     * Removes trees and foliage only inside the future structure footprint.
     * Ground blocks and liquids are preserved; terrain is measured separately from vegetation.
     */
    private static void clearTreeVegetation(ServerLevel level, int minX, int minZ,
                                            int width, int depth) {
        var air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        for (int dx = 0; dx < width; dx++) {
            for (int dz = 0; dz < depth; dz++) {
                int x = minX + dx;
                int z = minZ + dz;
                int groundY = getNaturalGroundHeight(level, x, z);
                int topY = Math.min(level.getMaxBuildHeight() - 1,
                        level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1);
                topY = Math.max(topY, groundY + 2);
                for (int y = groundY + 1; y <= topY; y++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    var state = level.getBlockState(pos);
                    if (!state.getFluidState().isEmpty() || state.isAir()) continue;
                    boolean treeBlock = state.is(net.minecraft.tags.BlockTags.LOGS)
                            || state.is(net.minecraft.tags.BlockTags.LEAVES);
                    boolean smallVegetation = state.getCollisionShape(level, pos).isEmpty();
                    if (treeBlock || smallVegetation) {
                        level.setBlock(pos, air, 3);
                    }
                }
            }
        }
    }

    /** Compact improvised camp with tents, a fire, supply crates and the existing armed trader NPCs. */
    private static void buildSurvivorCamp(ServerLevel level, ChunkPos chunk, boolean forceAbandoned) {
        int x = chunk.getMinBlockX() + 2;
        int z = chunk.getMinBlockZ() + 2;
        if (isWaterColumn(level, x + 5, z + 5)) return;
        int ground = getNaturalGroundHeight(level, x + 5, z + 5);

        // Land portions must remain reasonably level; up to half the camp may extend over water.
        for (int dx = 0; dx < 14; dx++) {
            for (int dz = 0; dz < 14; dz++) {
                int columnX = x - 1 + dx;
                int columnZ = z - 1 + dz;
                int surface = getNaturalGroundHeight(level, columnX, columnZ);
                if (!isWaterColumn(level, columnX, columnZ) && Math.abs(surface - ground) > 2) return;
            }
        }
        if (!prepareWaterfrontFoundation(level, x - 1, z - 1, 14, 14, ground, 5)) return;

        clearTreeVegetation(level, x - 1, z - 1, 14, 14);
        var air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        var dirt = net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState();
        var spruce = net.minecraft.world.level.block.Blocks.SPRUCE_PLANKS.defaultBlockState();
        var fence = net.minecraft.world.level.block.Blocks.SPRUCE_FENCE.defaultBlockState();
        var wool = net.minecraft.world.level.block.Blocks.GREEN_WOOL.defaultBlockState();
        var whiteWool = net.minecraft.world.level.block.Blocks.WHITE_WOOL.defaultBlockState();
        var log = net.minecraft.world.level.block.Blocks.SPRUCE_LOG.defaultBlockState();
        var cobweb = net.minecraft.world.level.block.Blocks.COBWEB.defaultBlockState();
        // Most camps are occupied; occasionally generate an abandoned, damaged camp.
        boolean abandonedCamp = forceAbandoned || level.random.nextInt(4) == 0;

        for (int dx = -1; dx < 13; dx++) {
            for (int dz = -1; dz < 13; dz++) {
                int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + dx, z + dz) - 1;
                for (int y = ground + 1; y <= ground + 5; y++) {
                    level.setBlock(new BlockPos(x + dx, y, z + dz), air, 3);
                }
                if (surface < ground) {
                    for (int y = surface + 1; y <= ground; y++) level.setBlock(new BlockPos(x + dx, y, z + dz), dirt, 3);
                }
            }
        }

        // Expanded 14x14 perimeter with a two-block-wide entrance.
        for (int i = 0; i < 14; i++) {
            if (i != 6 && i != 7) {
                level.setBlock(new BlockPos(x - 1 + i, ground + 1, z - 1), fence, 3);
                level.setBlock(new BlockPos(x - 1 + i, ground + 1, z + 12), fence, 3);
                level.setBlock(new BlockPos(x - 1, ground + 1, z - 1 + i), fence, 3);
                level.setBlock(new BlockPos(x + 12, ground + 1, z - 1 + i), fence, 3);
            }
        }

        // Two proper walk-in A-frame tents: 5x5 each, clear two-block-high interiors,
        // open entrances and a raised canvas ridge.
        buildCampTent(level, x + 1, ground, z + 1, spruce, wool, whiteWool);
        buildCampTent(level, x + 8, ground, z + 7, spruce, wool, whiteWool);

        if (abandonedCamp) {
            // Abandoned camps have torn canvas, a broken fence, cobwebs and no living guards.
            level.setBlock(new BlockPos(x + 3, ground + 3, z + 3), air, 3);
            level.setBlock(new BlockPos(x + 2, ground + 3, z + 2), air, 3);
            level.setBlock(new BlockPos(x + 8, ground + 3, z + 9), air, 3);
            level.setBlock(new BlockPos(x + 9, ground + 3, z + 8), air, 3);
            level.setBlock(new BlockPos(x, ground + 2, z + 3), air, 3);
            level.setBlock(new BlockPos(x + 12, ground + 2, z + 9), air, 3);
            level.setBlock(new BlockPos(x + 5, ground + 1, z - 1), air, 3);
            level.setBlock(new BlockPos(x + 6, ground + 1, z - 1), air, 3);
            level.setBlock(new BlockPos(x + 2, ground + 2, z + 2), cobweb, 3);
            level.setBlock(new BlockPos(x + 9, ground + 2, z + 9), cobweb, 3);
        } else {
            level.setBlock(new BlockPos(x + 6, ground + 1, z + 6), net.minecraft.world.level.block.Blocks.CAMPFIRE.defaultBlockState(), 3);
        }

        level.setBlock(new BlockPos(x + 6, ground + 1, z + 10), net.minecraft.world.level.block.Blocks.BARREL.defaultBlockState(), 3);
        BlockPos campSupplyChestPos = new BlockPos(x + 7, ground + 1, z + 10);
        level.setBlock(campSupplyChestPos, net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState(), 3);
        if (level.getBlockEntity(campSupplyChestPos)
                instanceof net.minecraft.world.level.block.entity.ChestBlockEntity campSupplyChest) {
            if (level.random.nextInt(100) < 12) {
                addLootToRandomFreeSlot(campSupplyChest,
                        new ItemStack(ModItems.BANDAGE.get(), 1 + level.random.nextInt(2)), level.random);
            }
            if (level.random.nextInt(100) < 2) {
                addLootToRandomFreeSlot(campSupplyChest,
                        new ItemStack(ModItems.MEDKIT.get(), 1), level.random);
            }
            // A blue Metro keycard is rare survivor-camp loot.
            tryAddKeycardToChest(campSupplyChest, level.random, ModItems.BLUE_KEYCARD.get(), 5);
            // One small ammunition stack at most for the entire camp.
            if (level.random.nextInt(100) < 25) {
                addLootToRandomFreeSlot(campSupplyChest, rollCampAmmo(level.random), level.random);
            }
            if (level.random.nextInt(100) < 20) {
                addRottenFleshItemsToChest(campSupplyChest, level.random);
            }
            if (level.random.nextInt(100) < 20) {
                addJunkItemsToChest(campSupplyChest, level.random);
            }
            campSupplyChest.setChanged();
        }
        level.setBlock(new BlockPos(x + 10, ground + 1, z + 3), log, 3);
        level.setBlock(new BlockPos(x + 10, ground + 2, z + 3), net.minecraft.world.level.block.Blocks.LANTERN.defaultBlockState(), 3);
        level.setBlock(new BlockPos(chunk.getMinBlockX() + 15, ground + 1,
                chunk.getMinBlockZ() + 15), net.minecraft.world.level.block.Blocks.LANTERN.defaultBlockState(), 3);
        // A separate persistent marker lets the admin command distinguish abandoned camps.
        if (abandonedCamp) {
            level.setBlock(new BlockPos(chunk.getMinBlockX() + 14, ground + 1,
                    chunk.getMinBlockZ() + 14), net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN.defaultBlockState(), 3);
        }

        // Occupied camps get the armed MP5 defenders and their usual trading behavior.
        if (!abandonedCamp) {
            double campCenterX = x + 6.0D;
            double campCenterZ = z + 6.0D;
            spawnCampGuard(level, x + 4.5D, ground + 1, z + 6.5D, campCenterX, ground + 1, campCenterZ);
            spawnCampGuard(level, x + 7.5D, ground + 1, z + 5.5D, campCenterX, ground + 1, campCenterZ);
            if (level.random.nextBoolean()) {
                spawnCampGuard(level, x + 6.5D, ground + 1, z + 8.5D, campCenterX, ground + 1, campCenterZ);
            }
        }
    }

    /** Recreates the user's reference tent: open front, wooden interior, olive canvas and striped ridge. */
    private static void buildCampTent(ServerLevel level, int x, int ground, int z,
                                      net.minecraft.world.level.block.state.BlockState spruce,
                                      net.minecraft.world.level.block.state.BlockState mainCanvas,
                                      net.minecraft.world.level.block.state.BlockState trimCanvas) {
        var air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();

        // Keep the tent floor natural/open; retain the solid wooden rear wall.
        for (int dx = 1; dx <= 3; dx++) {
            for (int dz = 1; dz <= 3; dz++) {
                level.setBlock(new BlockPos(x + dx, ground + 1, z + dz), air, 3);
            }
            level.setBlock(new BlockPos(x + dx, ground + 1, z), spruce, 3);
            level.setBlock(new BlockPos(x + dx, ground + 2, z), spruce, 3);
        }

        // Olive side canvas rises above the wooden lower panels; leave a clear walk-in entrance.
        for (int dz = 1; dz <= 3; dz++) {
            level.setBlock(new BlockPos(x, ground + 1, z + dz), mainCanvas, 3);
            level.setBlock(new BlockPos(x + 4, ground + 1, z + dz), mainCanvas, 3);
            level.setBlock(new BlockPos(x, ground + 2, z + dz), mainCanvas, 3);
            level.setBlock(new BlockPos(x + 4, ground + 2, z + dz), mainCanvas, 3);
            level.setBlock(new BlockPos(x + 1, ground + 3, z + dz), trimCanvas, 3);
            level.setBlock(new BlockPos(x + 2, ground + 3, z + dz), mainCanvas, 3);
            level.setBlock(new BlockPos(x + 3, ground + 3, z + dz), trimCanvas, 3);
        }

        // Keep the entrance headroom clear and avoid leftover blocks from earlier tent layouts.
        for (int dx = 1; dx <= 3; dx++) {
            level.setBlock(new BlockPos(x + dx, ground + 2, z + 4), air, 3);
            level.setBlock(new BlockPos(x + dx, ground + 3, z + 4), air, 3);
        }
    }

    /**
     * Compact military cargo truck displayed on a raised concrete platform.
     * The open cargo bed has two-block side walls and two stocked chests.
     */
    private static boolean buildOverturnedMilitaryTruck(ServerLevel level, ChunkPos chunk,
                                                          net.minecraft.util.RandomSource random) {
        int x = chunk.getMinBlockX() + 2;
        int z = chunk.getMinBlockZ() + 2;
        int ground = getNaturalGroundHeight(level, x + 5, z + 5);

        var air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        var concrete = net.minecraft.world.level.block.Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
        var darkConcrete = net.minecraft.world.level.block.Blocks.GRAY_CONCRETE.defaultBlockState();
        var black = net.minecraft.world.level.block.Blocks.BLACK_CONCRETE.defaultBlockState();
        var green = net.minecraft.world.level.block.Blocks.GREEN_CONCRETE.defaultBlockState();
        var olive = net.minecraft.world.level.block.Blocks.GREEN_TERRACOTTA.defaultBlockState();
        var metal = net.minecraft.world.level.block.Blocks.IRON_BLOCK.defaultBlockState();
        var glass = net.minecraft.world.level.block.Blocks.GRAY_STAINED_GLASS.defaultBlockState();
        var yellow = net.minecraft.world.level.block.Blocks.YELLOW_CONCRETE.defaultBlockState();

        // Flatten and raise a complete display pad; reject water and steep ground.
        for (int dx = 0; dx < 12; dx++) {
            for (int dz = 0; dz < 12; dz++) {
                int surface = getNaturalGroundHeight(level, x + dx, z + dz);
                if (Math.abs(surface - ground) > 2
                        || level.getFluidState(new BlockPos(x + dx, surface + 1, z + dz))
                                .is(net.minecraft.tags.FluidTags.WATER)) return false;
            }
        }
        clearTreeVegetation(level, x, z, 12, 12);
        for (int dx = 0; dx < 12; dx++) {
            for (int dz = 0; dz < 12; dz++) {
                int surface = getNaturalGroundHeight(level, x + dx, z + dz);
                for (int y = ground + 1; y <= Math.max(surface, ground) + 7; y++)
                    level.setBlock(new BlockPos(x + dx, y, z + dz), air, 3);
                for (int y = surface + 1; y < ground; y++)
                    level.setBlock(new BlockPos(x + dx, y, z + dz), darkConcrete, 3);
                boolean edge = dx == 0 || dx == 11 || dz == 0 || dz == 11;
                level.setBlock(new BlockPos(x + dx, ground, z + dz), edge ? darkConcrete : concrete, 3);
                level.setBlock(new BlockPos(x + dx, ground + 1, z + dz), edge ? darkConcrete : concrete, 3);
            }
        }
        int deck = ground + 1;

        // Heavy ladder-frame chassis, long enough for a real cargo truck silhouette.
        for (int dx = 3; dx <= 8; dx++) {
            for (int dz = 2; dz <= 11; dz++) {
                level.setBlock(new BlockPos(x + dx, deck + 1, z + dz), black, 3);
            }
        }
        for (int dx = 4; dx <= 7; dx++) {
            for (int dz = 2; dz <= 11; dz++) {
                level.setBlock(new BlockPos(x + dx, deck + 2, z + dz), olive, 3);
            }
        }

        // Open military cargo bed: two-block side boards, front bulkhead, no rear wall.
        for (int dz = 2; dz <= 7; dz++) {
            for (int dy = 3; dy <= 4; dy++) {
                level.setBlock(new BlockPos(x + 3, deck + dy, z + dz), green, 3);
                level.setBlock(new BlockPos(x + 8, deck + dy, z + dz), green, 3);
            }
            for (int dx = 3; dx <= 8; dx++) {
                level.setBlock(new BlockPos(x + dx, deck + 3, z + 7), green, 3);
                level.setBlock(new BlockPos(x + dx, deck + 4, z + 7), olive, 3);
            }
        }
        // Reinforced top rails and rear corner posts make the open tail obvious.
        for (int dz = 2; dz <= 7; dz++) {
            level.setBlock(new BlockPos(x + 3, deck + 5, z + dz), olive, 3);
            level.setBlock(new BlockPos(x + 8, deck + 5, z + dz), olive, 3);
        }
        for (int dx : new int[]{3, 8}) {
            for (int dy = 3; dy <= 5; dy++) {
                level.setBlock(new BlockPos(x + dx, deck + dy, z + 2), metal, 3);
            }
        }

        // Two loot chests sit inside the bed, not outside or buried in the floor.
        BlockPos[] cargoChestPositions = {
                new BlockPos(x + 4, deck + 3, z + 4),
                new BlockPos(x + 7, deck + 3, z + 4)
        };
        // Each resource is rolled once for the whole wreck, never once per chest.
        boolean wreckHasGunpowder = random.nextInt(100) < 30;
        int gunpowderChestIndex = wreckHasGunpowder ? random.nextInt(cargoChestPositions.length) : -1;
        boolean wreckHasAmmo = random.nextInt(100) < 30;
        int ammoChestIndex = wreckHasAmmo ? random.nextInt(cargoChestPositions.length) : -1;
        for (int chestIndex = 0; chestIndex < cargoChestPositions.length; chestIndex++) {
            BlockPos chestPos = cargoChestPositions[chestIndex];
            level.setBlock(chestPos, net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.ChestBlock.FACING, net.minecraft.core.Direction.SOUTH), 3);
            if (level.getBlockEntity(chestPos) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) {
                // Three reduced loot rolls per cargo chest; gunpowder is excluded from these repeated rolls.
                for (int i = 0; i < 3; i++) {
                    ItemStack loot = new ItemStack(Items.IRON_INGOT, 1 + random.nextInt(3));
                    addLootToRandomFreeSlot(chest, loot, random);
                }
                if (chestIndex == gunpowderChestIndex) {
                    addLootToRandomFreeSlot(chest, new ItemStack(Items.GUNPOWDER, 1 + random.nextInt(2)), random);
                }
                if (chestIndex == ammoChestIndex) {
                    ItemStack ammo = random.nextBoolean()
                            ? new ItemStack(ModItems.PM_AMMO.get(), 1 + random.nextInt(2))
                            : new ItemStack(ModItems.SHOTGUN_SHELL.get(), 1 + random.nextInt(2));
                    addLootToRandomFreeSlot(chest, ammo, random);
                }
                if (random.nextInt(100) < 4) {
                    Item gear = random.nextBoolean()
                            ? ModItems.TACTICAL_VEST.get() : ModItems.MILITARY_HELMET.get();
                    addLootToRandomFreeSlot(chest, new ItemStack(gear), random);
                }
                // Yellow keycards keep their existing independent chance per cargo chest.
                tryAddKeycardToChest(chest, random, ModItems.YELLOW_KEYCARD.get(), 3);
                chest.setChanged();
            }
        }

        // Cab: full-width squared military cab, solid doors, tall split windshield and roof.
        for (int dx = 4; dx <= 7; dx++) {
            for (int dz = 8; dz <= 10; dz++) {
                for (int dy = 2; dy <= 5; dy++) {
                    boolean windshield = dz == 10 && dy >= 3 && dx >= 5 && dx <= 6;
                    boolean sideGlass = (dx == 4 || dx == 7) && dz == 9 && dy == 4;
                    if (!windshield && !sideGlass)
                        level.setBlock(new BlockPos(x + dx, deck + dy, z + dz), green, 3);
                }
            }
        }
        for (int dx = 4; dx <= 7; dx++)
            for (int dz = 8; dz <= 10; dz++)
                level.setBlock(new BlockPos(x + dx, deck + 6, z + dz), olive, 3);
        for (int dx = 5; dx <= 6; dx++) {
            for (int dy = 3; dy <= 5; dy++)
                level.setBlock(new BlockPos(x + dx, deck + dy, z + 10), glass, 3);
        }
        for (int dz = 9; dz <= 10; dz++) {
            level.setBlock(new BlockPos(x + 4, deck + 4, z + dz), glass, 3);
            level.setBlock(new BlockPos(x + 7, deck + 4, z + dz), glass, 3);
        }

        // Short sloped-looking bonnet, radiator grille, bumper and paired headlights.
        for (int dx = 4; dx <= 7; dx++) {
            level.setBlock(new BlockPos(x + dx, deck + 2, z + 11), metal, 3);
            level.setBlock(new BlockPos(x + dx, deck + 3, z + 11), dx == 4 || dx == 7 ? metal : black, 3);
            level.setBlock(new BlockPos(x + dx, deck + 4, z + 11), olive, 3);
        }
        for (int dx : new int[]{4, 7}) {
            level.setBlock(new BlockPos(x + dx, deck + 3, z + 11),
                    net.minecraft.world.level.block.Blocks.SEA_LANTERN.defaultBlockState(), 3);
            level.setBlock(new BlockPos(x + dx, deck + 4, z + 10),
                    net.minecraft.world.level.block.Blocks.IRON_TRAPDOOR.defaultBlockState(), 3);
        }
        for (int dy = 3; dy <= 4; dy++) {
            level.setBlock(new BlockPos(x + 3, deck + dy, z + 10), metal, 3);
            level.setBlock(new BlockPos(x + 8, deck + dy, z + 10), metal, 3);
        }

        // Six substantial vertical tyres (three axles), with visible metal hubs and guards.
        for (int wheelX : new int[]{3, 8}) {
            for (int wheelZ : new int[]{3, 6, 9}) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dy * dy + dz * dz <= 2)
                            level.setBlock(new BlockPos(x + wheelX, deck + 2 + dy, z + wheelZ + dz), black, 3);
                    }
                }
                int hubX = wheelX == 3 ? 2 : 9;
                level.setBlock(new BlockPos(x + hubX, deck + 2, z + wheelZ), metal, 3);
                level.setBlock(new BlockPos(x + hubX, deck + 1, z + wheelZ), metal, 3);
                level.setBlock(new BlockPos(x + hubX, deck + 3, z + wheelZ), metal, 3);
            }
        }

        // Platform edge markings, corner lamps and small military equipment.
        for (int dz = 1; dz <= 10; dz++) {
            if (dz % 3 == 0) {
                level.setBlock(new BlockPos(x + 1, deck + 1, z + dz), yellow, 3);
                level.setBlock(new BlockPos(x + 10, deck + 1, z + dz), yellow, 3);
            }
        }
        for (int[] p : new int[][]{{1,1},{10,1},{1,10},{10,10}})
            level.setBlock(new BlockPos(x + p[0], deck + 1, z + p[1]),
                    net.minecraft.world.level.block.Blocks.SEA_LANTERN.defaultBlockState(), 3);
        level.setBlock(new BlockPos(x + 9, deck + 1, z + 3),
                net.minecraft.world.level.block.Blocks.BARREL.defaultBlockState(), 3);
        level.setBlock(new BlockPos(chunk.getMinBlockX() + 15, ground, chunk.getMinBlockZ() + 15),
                net.minecraft.world.level.block.Blocks.OBSIDIAN.defaultBlockState(), 3);

        return level.getBlockState(cargoChestPositions[0]).is(net.minecraft.world.level.block.Blocks.CHEST)
                && level.getBlockState(cargoChestPositions[1]).is(net.minecraft.world.level.block.Blocks.CHEST);
    }

    /** Small roadside checkpoint with a gate, guard booth, sandbags and a watch platform. */
    private static void buildMilitaryCheckpoint(ServerLevel level, ChunkPos chunk, net.minecraft.util.RandomSource random) {
        int x = chunk.getMinBlockX(), z = chunk.getMinBlockZ();
        if (hasWaterInFootprint(level, x, z, 16, 16)) return;
        clearTreeVegetation(level, x, z, 16, 16);
        int ground = getNaturalGroundHeight(level, x + 8, z + 8);
        var gray = net.minecraft.world.level.block.Blocks.GRAY_CONCRETE.defaultBlockState();
        var lightGray = net.minecraft.world.level.block.Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
        var dark = net.minecraft.world.level.block.Blocks.BLACK_CONCRETE.defaultBlockState();
        var green = net.minecraft.world.level.block.Blocks.GREEN_CONCRETE.defaultBlockState();
        var darkGreen = net.minecraft.world.level.block.Blocks.DARK_OAK_PLANKS.defaultBlockState();
        var white = net.minecraft.world.level.block.Blocks.WHITE_CONCRETE.defaultBlockState();
        var yellow = net.minecraft.world.level.block.Blocks.YELLOW_CONCRETE.defaultBlockState();
        var air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();

        // Level the complete 16x16 footprint and make a clearly readable road surface.
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int surface = getNaturalGroundHeight(level, x + dx, z + dz);
                for (int y = ground + 1; y <= Math.max(surface, ground) + 8; y++)
                    level.setBlock(new BlockPos(x + dx, y, z + dz), air, 3);
                for (int y = ground - 1; y > surface; y--)
                    level.setBlock(new BlockPos(x + dx, y, z + dz), net.minecraft.world.level.block.Blocks.COBBLESTONE.defaultBlockState(), 3);
                level.setBlock(new BlockPos(x + dx, ground, z + dz),
                        dx >= 6 && dx <= 9 ? net.minecraft.world.level.block.Blocks.GRAY_CONCRETE.defaultBlockState() : net.minecraft.world.level.block.Blocks.COARSE_DIRT.defaultBlockState(), 3);
            }
        }
        // Road center dashes and edge lines make the vehicle checkpoint obvious from a distance.
        for (int dz = 0; dz < 16; dz++) {
            if (dz % 4 < 2) level.setBlock(new BlockPos(x + 7, ground, z + dz), white, 3);
            level.setBlock(new BlockPos(x + 6, ground, z + dz), dark, 3);
            level.setBlock(new BlockPos(x + 9, ground, z + dz), dark, 3);
        }

        // Heavy Jersey barriers with yellow warning caps and a controlled vehicle opening.
        for (int dz = 1; dz <= 14; dz++) {
            if (dz >= 7 && dz <= 9) continue;
            for (int h = 1; h <= 2; h++) {
                level.setBlock(new BlockPos(x + 5, ground + h, z + dz), gray, 3);
                level.setBlock(new BlockPos(x + 10, ground + h, z + dz), gray, 3);
            }
            if (dz % 3 == 0) {
                level.setBlock(new BlockPos(x + 5, ground + 3, z + dz), yellow, 3);
                level.setBlock(new BlockPos(x + 10, ground + 3, z + dz), yellow, 3);
            }
        }
        // Removable-looking striped swing gate across the lane.
        for (int dx = 6; dx <= 9; dx++) {
            level.setBlock(new BlockPos(x + dx, ground + 2, z + 7), dx % 2 == 0 ? yellow : dark, 3);
        }
        level.setBlock(new BlockPos(x + 6, ground + 1, z + 7), net.minecraft.world.level.block.Blocks.IRON_BLOCK.defaultBlockState(), 3);

        // Guard booth: solid framed walls, actual glass windows, lit interior and a visible layered roof.
        for (int dx = 0; dx < 5; dx++) {
            for (int dz = 0; dz < 5; dz++) {
                level.setBlock(new BlockPos(x + 1 + dx, ground, z + 1 + dz), lightGray, 3);
                boolean edge = dx == 0 || dx == 4 || dz == 0 || dz == 4;
                if (!edge) continue;
                for (int h = 1; h <= 3; h++) {
                    boolean doorway = dz == 0 && dx == 2 && h <= 2;
                    boolean window = h == 2 && ((dx == 0 || dx == 4) && dz == 2 || (dz == 4 && dx == 2));
                    if (doorway) continue;
                    if (window) {
                        level.setBlock(new BlockPos(x + 1 + dx, ground + h, z + 1 + dz),
                                net.minecraft.world.level.block.Blocks.GLASS_PANE.defaultBlockState(), 3);
                    } else {
                        level.setBlock(new BlockPos(x + 1 + dx, ground + h, z + 1 + dz),
                                h == 3 ? darkGreen : (h == 1 && (dx == 0 || dx == 4) ? lightGray : gray), 3);
                    }
                }
            }
        }
        // Supported two-block iron door, facing the checkpoint lane.
        var door = net.minecraft.world.level.block.Blocks.IRON_DOOR.defaultBlockState()
                .setValue(net.minecraft.world.level.block.DoorBlock.FACING, net.minecraft.core.Direction.SOUTH);
        level.setBlock(new BlockPos(x + 3, ground + 1, z + 1),
                door.setValue(net.minecraft.world.level.block.DoorBlock.HALF,
                        net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER), 3);
        level.setBlock(new BlockPos(x + 3, ground + 2, z + 1),
                door.setValue(net.minecraft.world.level.block.DoorBlock.HALF,
                        net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 3);

        // Roof is deliberately wider than the booth, with a contrasting rim and a raised center.
        for (int dx = 0; dx < 7; dx++) {
            for (int dz = 0; dz < 7; dz++) {
                BlockPos roof = new BlockPos(x + dx, ground + 4, z + dz);
                level.setBlock(roof, dx == 0 || dx == 6 || dz == 0 || dz == 6 ? dark : green, 3);
            }
        }
        for (int dx = 2; dx <= 4; dx++)
            for (int dz = 2; dz <= 4; dz++)
                level.setBlock(new BlockPos(x + dx, ground + 5, z + dz), darkGreen, 3);
        // Roof fascia and corner lamps remove the "plain cube" look.
        for (int[] p : new int[][]{{1,1},{5,1},{1,5},{5,5}}) {
            level.setBlock(new BlockPos(x + p[0], ground + 4, z + p[1]), net.minecraft.world.level.block.Blocks.SEA_LANTERN.defaultBlockState(), 3);
        }
        level.setBlock(new BlockPos(x + 4, ground + 1, z + 3), net.minecraft.world.level.block.Blocks.BARREL.defaultBlockState(), 3);
        level.setBlock(new BlockPos(x + 4, ground + 1, z + 3), net.minecraft.world.level.block.Blocks.LANTERN.defaultBlockState(), 3);

        // Sandbag firing positions on both sides of the road, arranged as low defensive walls.
        for (int[] p : new int[][]{
                {11,2},{12,2},{13,2},{11,3},{13,3},{11,4},{12,4},{13,4},
                {1,10},{2,10},{3,10},{1,11},{3,11},{1,12},{2,12},{3,12}
        }) {
            level.setBlock(new BlockPos(x + p[0], ground + 1, z + p[1]), net.minecraft.world.level.block.Blocks.SANDSTONE.defaultBlockState(), 3);
            if ((p[0] + p[1]) % 3 == 0)
                level.setBlock(new BlockPos(x + p[0], ground + 2, z + p[1]), net.minecraft.world.level.block.Blocks.SAND.defaultBlockState(), 3);
        }

        // Proper watch platform: four supports, a full deck, railings, ladder and a small roof.
        int towerX = x + 11, towerZ = z + 10;
        for (int[] corner : new int[][]{{0,0},{3,0},{0,3},{3,3}}) {
            for (int h = 1; h <= 7; h++)
                level.setBlock(new BlockPos(towerX + corner[0], ground + h, towerZ + corner[1]),
                        net.minecraft.world.level.block.Blocks.IRON_BLOCK.defaultBlockState(), 3);
        }
        for (int dx = 0; dx < 4; dx++) for (int dz = 0; dz < 4; dz++) {
            level.setBlock(new BlockPos(towerX + dx, ground + 7, towerZ + dz), dark, 3);
            if (dx == 0 || dx == 3 || dz == 0 || dz == 3)
                level.setBlock(new BlockPos(towerX + dx, ground + 8, towerZ + dz),
                        net.minecraft.world.level.block.Blocks.IRON_BARS.defaultBlockState(), 3);
        }
        // Ladder is attached to the outer face, not an isolated bar in the middle of the tower.
        for (int h = 1; h <= 6; h++)
            level.setBlock(new BlockPos(towerX + 1, ground + h, towerZ),
                    net.minecraft.world.level.block.Blocks.LADDER.defaultBlockState()
                            .setValue(net.minecraft.world.level.block.LadderBlock.FACING, net.minecraft.core.Direction.SOUTH), 3);
        for (int dx = -1; dx <= 4; dx++) for (int dz = -1; dz <= 4; dz++) {
            level.setBlock(new BlockPos(towerX + dx, ground + 9, towerZ + dz),
                    dx == -1 || dx == 4 || dz == -1 || dz == 4 ? green : darkGreen, 3);
        }
        level.setBlock(new BlockPos(towerX + 1, ground + 8, towerZ + 1), net.minecraft.world.level.block.Blocks.LANTERN.defaultBlockState(), 3);

        // Floodlights and warning details at the entrance.
        for (int[] p : new int[][]{{1,7},{14,7}}) {
            level.setBlock(new BlockPos(x + p[0], ground + 1, z + p[1]), net.minecraft.world.level.block.Blocks.IRON_BLOCK.defaultBlockState(), 3);
            level.setBlock(new BlockPos(x + p[0], ground + 2, z + p[1]), net.minecraft.world.level.block.Blocks.IRON_BARS.defaultBlockState(), 3);
            level.setBlock(new BlockPos(x + p[0], ground + 3, z + p[1]), net.minecraft.world.level.block.Blocks.LANTERN.defaultBlockState(), 3);
        }
        level.setBlock(new BlockPos(x + 14, ground + 1, z + 14), net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);

        // Supply chest with a small mixed military ration and ammunition cache.
        BlockPos chestPos = new BlockPos(x + 2, ground + 1, z + 3);
        level.setBlock(chestPos, net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState(), 3);
        if (level.getBlockEntity(chestPos) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) {
            int rolls = 3 + random.nextInt(2);
            for (int i = 0; i < rolls; i++) {
                int lootRoll = random.nextInt(100);
                ItemStack loot;
                if (lootRoll < 35) {
                    loot = new ItemStack(Items.COOKED_BEEF, 1 + random.nextInt(3));
                } else if (lootRoll < 95) {
                    loot = new ItemStack(Items.IRON_INGOT, 1 + random.nextInt(3));
                } else {
                    loot = random.nextInt(100) < 70
                            ? new ItemStack(ModItems.BANDAGE.get(), 1 + random.nextInt(2))
                            : new ItemStack(ModItems.MEDKIT.get(), 1);
                }
                addLootToRandomFreeSlot(chest, loot, random);
            }
            // Ammunition and gunpowder are each rolled once for the whole checkpoint.
            if (random.nextInt(100) < 30) {
                ItemStack ammo = random.nextBoolean()
                        ? new ItemStack(ModItems.PM_AMMO.get(), 1 + random.nextInt(2))
                        : new ItemStack(ModItems.AK47_AMMO.get(), 1 + random.nextInt(2));
                addLootToRandomFreeSlot(chest, ammo, random);
            }
            if (random.nextInt(100) < 30) {
                addLootToRandomFreeSlot(chest,
                        new ItemStack(Items.GUNPOWDER, 1 + random.nextInt(2)), random);
            }
            // A single gold ingot is an uncommon bonus for the whole checkpoint.
            if (random.nextInt(100) < 5) {
                addLootToRandomFreeSlot(chest, new ItemStack(Items.GOLD_INGOT, 1), random);
            }
            // Weapon parts are rare checkpoint-only loot: a small 1–2 piece stack.
            if (random.nextInt(12) == 0) {
                addLootToRandomFreeSlot(chest,
                        new ItemStack(ModItems.WEAPON_PARTS.get(), 1 + random.nextInt(2)), random);
            }
            // One 10% roll for a standard weapon crate across the entire checkpoint.
            if (random.nextInt(100) < 10) {
                addLootToRandomFreeSlot(chest, new ItemStack(ModItems.WEAPON_CRATE.get()), random);
            }
            // A checkpoint may contain one piece of surplus tactical protection.
            if (random.nextInt(100) < 8) {
                Item gear = random.nextBoolean()
                        ? ModItems.TACTICAL_VEST.get() : ModItems.MILITARY_HELMET.get();
                addLootToRandomFreeSlot(chest, new ItemStack(gear), random);
            }
            // Exactly one access card at most: military 12.5%, yellow Metro 4%, or none.
            rollExclusiveCheckpointKeycard(chest, random);
            chest.getPersistentData().putBoolean("ZombieApocalypseYellowMetroKeycardRollComplete", true);
            chest.getPersistentData().putBoolean("ZombieApocalypseMilitaryKeycardRollComplete", true);
            chest.getPersistentData().putBoolean("ZombieApocalypseCheckpointGearRollComplete", true);
            chest.setChanged();
        }
    }

    /** Adds the same one-in-eight keycard roll to old checkpoints without disturbing their loot. */
    private static void ensureMilitaryCheckpointKeycard(ServerLevel level, ChunkPos chunk) {
        int x = chunk.getMinBlockX();
        int z = chunk.getMinBlockZ();
        level.getChunk(chunk.x, chunk.z);
        int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + 8, z + 8) - 1;
        BlockPos chestPos = new BlockPos(x + 2, ground + 1, z + 3);
        if (!(level.getBlockEntity(chestPos)
                instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest)) return;

        var data = chest.getPersistentData();
        String gearMarker = "ZombieApocalypseCheckpointGearRollComplete";
        if (!data.getBoolean(gearMarker)) {
            if (!chest.isEmpty() && level.random.nextInt(100) < 8) {
                Item gear = level.random.nextBoolean()
                        ? ModItems.TACTICAL_VEST.get() : ModItems.MILITARY_HELMET.get();
                addMilitaryBaseLoot(chest, level.random, new ItemStack(gear));
            }
            data.putBoolean(gearMarker, true);
            chest.setChanged();
        }
        String militaryMarker = "ZombieApocalypseMilitaryKeycardRollComplete";
        String yellowMarker = "ZombieApocalypseYellowMetroKeycardRollComplete";

        boolean hasMilitaryCard = false;
        boolean hasYellowCard = false;
        for (int slot = 0; slot < chest.getContainerSize(); slot++) {
            ItemStack stack = chest.getItem(slot);
            if (stack.is(ModItems.MILITARY_KEYCARD.get())) hasMilitaryCard = true;
            if (stack.is(ModItems.YELLOW_KEYCARD.get())) hasYellowCard = true;
        }

        // Older builds could roll both cards independently. Keep the military card
        // if both are still in the chest; never leave both access cards together.
        if (hasMilitaryCard && hasYellowCard) {
            for (int slot = 0; slot < chest.getContainerSize(); slot++) {
                if (chest.getItem(slot).is(ModItems.YELLOW_KEYCARD.get())) {
                    chest.setItem(slot, ItemStack.EMPTY);
                }
            }
            hasYellowCard = false;
        }

        // Preserve any card already found in a legacy chest. If no card exists,
        // finish only the roll(s) that were not already processed by an older version.
        if (!hasMilitaryCard && !hasYellowCard && !chest.isEmpty()) {
            net.minecraft.util.RandomSource random = net.minecraft.util.RandomSource.create(
                    level.getSeed() ^ chunk.toLong() * 341873128712L ^ 0xD1B54A32D192ED03L);
            boolean militaryRollDone = data.getBoolean(militaryMarker);
            boolean yellowRollDone = data.getBoolean(yellowMarker);

            if (!militaryRollDone && !yellowRollDone) {
                rollExclusiveCheckpointKeycard(chest, random);
            } else if (militaryRollDone && !yellowRollDone) {
                // The 5% military roll already failed. Conditional odds preserve
                // the yellow card's 4% overall chance across all checkpoints.
                if (random.nextInt(95) < 4) {
                    addMilitaryBaseLoot(chest, random, new ItemStack(ModItems.YELLOW_KEYCARD.get()));
                }
            } else if (!militaryRollDone && yellowRollDone) {
                // The 4% yellow roll already failed. Conditional odds preserve
                // the military card's new 5% overall chance.
                if (random.nextInt(96) < 5) {
                    addMilitaryBaseLoot(chest, random, new ItemStack(ModItems.MILITARY_KEYCARD.get()));
                }
            }
        }

        data.putBoolean(militaryMarker, true);
        data.putBoolean(yellowMarker, true);
        chest.setChanged();
    }

    /** Locate command helper: generate the rare, large military compound if it has not been built yet. */
    public static boolean ensureMilitaryBase(ServerLevel level, ChunkPos chunk) {
        long seed = level.getSeed() ^ chunk.toLong() * 341873128712L;
        net.minecraft.util.RandomSource random = net.minecraft.util.RandomSource.create(
                seed ^ 0x6A09E667F3BCC909L);
        if (random.nextInt(12000) != 0) return false;

        level.getChunk(chunk.x, chunk.z);
        // Older 64x64 bases stored their identifying chest in chunk +2,+2.
        level.getChunk(chunk.x + 2, chunk.z + 2);
        // Also load the center chunk to recognize 96x96 bases generated before their hidden marker existed.
        level.getChunk(chunk.x + 3, chunk.z + 3);
        if (hasMilitaryBase(level, chunk)) {
            ensureMilitaryBaseAccessDoors(level, chunk);
            return true;
        }
        if (checkpointInMilitaryFootprint(level, chunk) || hasNearbyStructure(level, chunk, 6)) return false;
        buildMilitaryBase(level, chunk);
        return hasMilitaryBase(level, chunk);
    }

    private static boolean checkpointInMilitaryFootprint(ServerLevel level, ChunkPos origin) {
        for (int dx = 0; dx < 6; dx++) {
            for (int dz = 0; dz < 6; dz++) {
                ChunkPos part = new ChunkPos(origin.x + dx, origin.z + dz);
                BlockPos probe = new BlockPos(part.getMinBlockX(), 64, part.getMinBlockZ());
                if (level.hasChunkAt(probe) && hasCheckpoint(level, part)) return true;
            }
        }
        return false;
    }

    private static boolean hasBlockAtColumn(ServerLevel level, int x, int z,
                                             net.minecraft.world.level.block.Block block) {
        BlockPos probe = new BlockPos(x, level.getMinBuildHeight(), z);
        if (!level.hasChunkAt(probe)) return false;
        for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight(); y++) {
            if (level.getBlockState(new BlockPos(x, y, z)).is(block)) return true;
        }
        return false;
    }

    private static boolean hasChestAtColumn(ServerLevel level, int x, int z) {
        return hasBlockAtColumn(level, x, z, net.minecraft.world.level.block.Blocks.CHEST);
    }

    /** A hidden crying-obsidian marker identifies new 96x96 bases; +32 chest marks old 64x64 bases. */
    private static int getMilitaryBaseFootprintChunks(ServerLevel level, ChunkPos chunk) {
        int x = chunk.getMinBlockX();
        int z = chunk.getMinBlockZ();
        if (hasBlockAtColumn(level, x + 1, z + 1,
                net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN)) return 6;
        // Compatibility: early 96x96 bases stored their main chest at the center but had no marker.
        if (hasChestAtColumn(level, x + 48, z + 48)) return 6;
        if (hasChestAtColumn(level, x + 32, z + 32)) return 4;
        return 0;
    }

    private static boolean hasMilitaryBase(ServerLevel level, ChunkPos chunk) {
        return getMilitaryBaseFootprintChunks(level, chunk) > 0;
    }

    /** New bases occupy 6x6 chunks; previously generated bases retain their 4x4 footprint. */
    private static boolean isInsideMilitaryBaseFootprint(ServerLevel level, ChunkPos chunk) {
        for (int dx = 0; dx < 6; dx++) {
            for (int dz = 0; dz < 6; dz++) {
                ChunkPos origin = new ChunkPos(chunk.x - dx, chunk.z - dz);
                int footprint = getMilitaryBaseFootprintChunks(level, origin);
                if (dx < footprint && dz < footprint) return true;
            }
        }
        return false;
    }

    /** Spawn point just inside the entrance, with legacy coordinates for old bases. */
    public static BlockPos getMilitaryBaseArrivalPosition(ServerLevel level, ChunkPos chunk) {
        int footprint = getMilitaryBaseFootprintChunks(level, chunk);
        int x = chunk.getMinBlockX() + (footprint >= 6 ? 48 : 32);
        int z = chunk.getMinBlockZ() + (footprint >= 6 ? 10 : 17);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + 1;
        return new BlockPos(x, y, z);
    }

    /**
     * Converts doors in previously generated 96x96 bases. The unlocked state of
     * new doors is persisted by Minecraft as part of each block state.
     */
    private static void ensureMilitaryBaseAccessDoors(ServerLevel level, ChunkPos chunk) {
        if (getMilitaryBaseFootprintChunks(level, chunk) < 6) return;

        int baseX = chunk.getMinBlockX();
        int baseZ = chunk.getMinBlockZ();
        level.getChunk(chunk.x + 3, chunk.z + 3);
        // Read the cleared road outside the command-building chest so the chest cannot skew the floor height.
        int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                baseX + 48, baseZ + 38) - 1;

        // Upgrade older 96x96 bases to the origin-chunk marker so they remain detectable permanently.
        BlockPos marker = new BlockPos(baseX + 1, ground - 1, baseZ + 1);
        if (!level.getBlockState(marker).is(net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN)) {
            level.setBlock(marker, net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN.defaultBlockState(), 3);
        }

        int[][] doors = {
                {23, 14}, {73, 14}, {23, 66}, {73, 66}, {48, 40}
        };
        for (int[] offset : doors) {
            BlockPos lowerPos = new BlockPos(baseX + offset[0], ground + 1, baseZ + offset[1]);
            level.getChunk(lowerPos.getX() >> 4, lowerPos.getZ() >> 4);
            var oldLower = level.getBlockState(lowerPos);
            var oldUpper = level.getBlockState(lowerPos.above());
            if (!oldLower.is(net.minecraft.world.level.block.Blocks.IRON_DOOR)
                    || !oldUpper.is(net.minecraft.world.level.block.Blocks.IRON_DOOR)
                    || oldLower.getValue(net.minecraft.world.level.block.DoorBlock.HALF)
                    != net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER
                    || oldUpper.getValue(net.minecraft.world.level.block.DoorBlock.HALF)
                    != net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER) {
                continue;
            }

            var newLower = ModBlocks.MILITARY_ACCESS_DOOR.get().defaultBlockState()
                    .setValue(net.minecraft.world.level.block.DoorBlock.FACING,
                            oldLower.getValue(net.minecraft.world.level.block.DoorBlock.FACING))
                    .setValue(net.minecraft.world.level.block.DoorBlock.HINGE,
                            oldLower.getValue(net.minecraft.world.level.block.DoorBlock.HINGE))
                    .setValue(net.minecraft.world.level.block.DoorBlock.HALF,
                            net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER)
                    .setValue(net.minecraft.world.level.block.DoorBlock.OPEN, false)
                    .setValue(net.minecraft.world.level.block.DoorBlock.POWERED, false)
                    .setValue(MilitaryAccessDoorBlock.UNLOCKED, false);
            level.setBlock(lowerPos, newLower, 3);
            level.setBlock(lowerPos.above(), newLower.setValue(
                    net.minecraft.world.level.block.DoorBlock.HALF,
                    net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 3);
        }

        ensureMilitaryBaseLootRooms(level, chunk, baseX, baseZ, ground);
    }

    /**
     * Adds five one-time supply chests behind the five military access doors.
     * Existing player containers are never overwritten; each generated chest carries
     * its own marker so revisiting or migrating a base cannot refill looted supplies.
     */
    private static void ensureMilitaryBaseLootRooms(ServerLevel level, ChunkPos chunk,
                                                     int baseX, int baseZ, int ground) {
        BlockPos[] chestPositions = {
                new BlockPos(baseX + 17, ground + 1, baseZ + 23), // Barracks: materials
                new BlockPos(baseX + 67, ground + 1, baseZ + 25), // Armory: ammunition
                new BlockPos(baseX + 17, ground + 1, baseZ + 76), // Infirmary: medical
                new BlockPos(baseX + 67, ground + 1, baseZ + 76), // Garage: repairs
                new BlockPos(baseX + 43, ground + 1, baseZ + 52)  // Command: armory reserve
        };

        for (int room = 0; room < chestPositions.length; room++) {
            BlockPos chestPos = chestPositions[room];
            net.minecraft.util.RandomSource random = net.minecraft.util.RandomSource.create(
                    level.getSeed() ^ chunk.toLong() * 341873128712L
                            ^ (0x9E3779B97F4A7C15L + room * 0x632BE59BD9B4E019L));
            if (!level.getBlockState(chestPos).isAir()) {
                if (level.getBlockState(chestPos).is(net.minecraft.world.level.block.Blocks.CHEST)
                        && level.getBlockEntity(chestPos)
                        instanceof net.minecraft.world.level.block.entity.ChestBlockEntity existingChest) {
                    var gearData = existingChest.getPersistentData();
                    String roomMarker = "ZombieApocalypseMilitaryBaseLootRoom" + room + "Placed";
                    String gearMarker = "ZombieApocalypseMilitaryBaseGearRollRoom" + room + "Complete";
                    if (gearData.getBoolean(roomMarker) && !gearData.getBoolean(gearMarker)) {
                        if (!existingChest.isEmpty()) {
                            rollMilitaryBaseGearLoot(existingChest, random, room);
                        }
                        gearData.putBoolean(gearMarker, true);
                        existingChest.setChanged();
                    }
                }
                // Never replace a chest or block that a player may have placed here.
                // A marked reserve chest from an older version receives one safe keycard migration.
                if (room == 4
                        && level.getBlockState(chestPos).is(net.minecraft.world.level.block.Blocks.CHEST)
                        && level.getBlockEntity(chestPos)
                        instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest
                        && chest.getPersistentData().getBoolean("ZombieApocalypseMilitaryBaseLootRoom4Placed")) {
                    var data = chest.getPersistentData();
                    String keycardMarker = "ZombieApocalypseMilitaryBaseRedKeycardRollComplete";
                    if (!data.getBoolean(keycardMarker)) {
                        boolean alreadyHasRedCard = false;
                        for (int slot = 0; slot < chest.getContainerSize(); slot++) {
                            if (chest.getItem(slot).is(ModItems.RED_KEYCARD.get())) {
                                alreadyHasRedCard = true;
                                break;
                            }
                        }
                        if (!alreadyHasRedCard && !chest.isEmpty()) {
                            net.minecraft.util.RandomSource keycardRandom = net.minecraft.util.RandomSource.create(
                                    level.getSeed() ^ chunk.toLong() * 341873128712L ^ 0x94D049BB133111EBL);
                            tryAddKeycardToChest(chest, keycardRandom, ModItems.RED_KEYCARD.get(), 8);
                        }
                        data.putBoolean(keycardMarker, true);
                        chest.setChanged();
                    }
                }
                continue;
            }
            level.setBlock(chestPos, net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState(), 3);
            if (!(level.getBlockEntity(chestPos)
                    instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest)) {
                continue;
            }

            fillMilitaryBaseLootChest(chest, random, room);
            chest.getPersistentData().putBoolean(
                    "ZombieApocalypseMilitaryBaseLootRoom" + room + "Placed", true);
            chest.getPersistentData().putBoolean(
                    "ZombieApocalypseMilitaryBaseGearRollRoom" + room + "Complete", true);
            if (room == 4) {
                net.minecraft.util.RandomSource keycardRandom = net.minecraft.util.RandomSource.create(
                        level.getSeed() ^ chunk.toLong() * 341873128712L ^ 0x94D049BB133111EBL);
                tryAddKeycardToChest(chest, keycardRandom, ModItems.RED_KEYCARD.get(), 8);
                chest.getPersistentData().putBoolean(
                        "ZombieApocalypseMilitaryBaseRedKeycardRollComplete", true);
            }
            chest.setChanged();
        }
    }

    private static void fillMilitaryBaseLootChest(
            net.minecraft.world.level.block.entity.ChestBlockEntity chest,
            net.minecraft.util.RandomSource random, int room) {
        if (room == 0) { // Barracks: material storage.
            if (random.nextInt(100) < 80) {
                addMilitaryBaseLoot(chest, random, new ItemStack(Items.IRON_INGOT, 6 + random.nextInt(3)));
            }
            if (random.nextInt(100) < 70) {
                addMilitaryBaseLoot(chest, random, new ItemStack(Items.COPPER_INGOT, 3 + random.nextInt(3)));
            }
            if (random.nextInt(100) < 65) {
                addMilitaryBaseLoot(chest, random, new ItemStack(Items.GUNPOWDER, 4 + random.nextInt(3)));
            }
        } else if (room == 1) { // Armory: common and rare ammunition.
            if (random.nextInt(100) < 90) addMilitaryBaseLoot(chest, random, rollMilitaryBaseAmmo(random));
            if (random.nextInt(100) < 80) addMilitaryBaseLoot(chest, random, rollMilitaryBaseAmmo(random));
            if (random.nextInt(100) < 45) addMilitaryBaseLoot(chest, random, rollMilitaryBaseAmmo(random));
            if (random.nextInt(100) < 70) {
                addMilitaryBaseLoot(chest, random, new ItemStack(Items.GUNPOWDER, 4 + random.nextInt(3)));
            }
        } else if (room == 2) { // Infirmary: medical supplies.
            if (random.nextInt(100) < 70) {
                addMilitaryBaseLoot(chest, random, new ItemStack(ModItems.MEDKIT.get(), 2));
            }
            if (random.nextInt(100) < 85) {
                addMilitaryBaseLoot(chest, random, new ItemStack(ModItems.BANDAGE.get(), 4 + random.nextInt(3)));
            }
            if (random.nextInt(100) < 45) {
                addMilitaryBaseLoot(chest, random, new ItemStack(ModItems.ANTIRAD.get(), 1));
            }
        } else if (room == 3) { // Garage: weapon repair.
            if (random.nextInt(100) < 75) {
                addMilitaryBaseLoot(chest, random, new ItemStack(ModItems.WEAPON_PARTS.get(), 2 + random.nextInt(2)));
            }
            if (random.nextInt(100) < 60) {
                ItemStack silencer = switch (random.nextInt(3)) {
                    case 0 -> new ItemStack(ModItems.PISTOL_SILENCER.get());
                    case 1 -> new ItemStack(ModItems.AUTOMATIC_SILENCER.get());
                    default -> new ItemStack(ModItems.RIFLE_SILENCER.get());
                };
                addMilitaryBaseLoot(chest, random, silencer);
            }
            if (random.nextInt(100) < 18) {
                addMilitaryBaseLoot(chest, random, new ItemStack(ModItems.CROWBAR.get()));
            }
            if (random.nextInt(100) < 8) {
                addMilitaryBaseLoot(chest, random, new ItemStack(ModItems.MACHETE.get()));
            }
        } else { // Command: reserve armory.
            if (random.nextInt(100) < 35) {
                addMilitaryBaseLoot(chest, random, new ItemStack(ModItems.WEAPON_CRATE.get()));
            }
            if (random.nextInt(100) < 85) addMilitaryBaseLoot(chest, random, rollMilitaryBaseAmmo(random));
            if (random.nextInt(100) < 60) addMilitaryBaseLoot(chest, random, rollMilitaryBaseAmmo(random));
            if (random.nextInt(100) < 50) {
                addMilitaryBaseLoot(chest, random, new ItemStack(ModItems.MEDKIT.get(), 1));
            }
        }
        rollMilitaryBaseGearLoot(chest, random, room);
    }

    private static void rollMilitaryBaseGearLoot(
            net.minecraft.world.level.block.entity.ChestBlockEntity chest,
            net.minecraft.util.RandomSource random, int room) {
        int vestChance = room == 0 ? 18 : room == 1 ? 12 : room == 4 ? 24 : 0;
        int helmetChance = room == 0 ? 20 : room == 1 ? 15 : room == 4 ? 28 : 0;
        if (random.nextInt(100) < vestChance) {
            addMilitaryBaseLoot(chest, random, new ItemStack(ModItems.TACTICAL_VEST.get()));
        }
        if (random.nextInt(100) < helmetChance) {
            addMilitaryBaseLoot(chest, random, new ItemStack(ModItems.MILITARY_HELMET.get()));
        }
    }

    private static ItemStack rollMilitaryBaseAmmo(net.minecraft.util.RandomSource random) {
        boolean rare = random.nextInt(100) < 30;
        int type = random.nextInt(6);
        if (rare) {
            return switch (type) {
                case 0 -> new ItemStack(ModItems.GLOCK_AMMO.get(), 6 + random.nextInt(11));
                case 1 -> new ItemStack(ModItems.NAGANT_M1895_AMMO.get(), 6 + random.nextInt(11));
                case 2 -> new ItemStack(ModItems.COLT_PYTHON_AMMO.get(), 6 + random.nextInt(11));
                case 3 -> new ItemStack(ModItems.BERETTA_92FS_AMMO.get(), 6 + random.nextInt(11));
                case 4 -> new ItemStack(ModItems.P90_AMMO.get(), 6 + random.nextInt(11));
                default -> new ItemStack(ModItems.WINCHESTER_AMMO.get(), 6 + random.nextInt(11));
            };
        }
        return switch (type) {
            case 0 -> new ItemStack(ModItems.PM_AMMO.get(), 12 + random.nextInt(13));
            case 1 -> new ItemStack(ModItems.SHOTGUN_SHELL.get(), 8 + random.nextInt(13));
            case 2 -> new ItemStack(ModItems.AKSU_AMMO.get(), 12 + random.nextInt(13));
            case 3 -> new ItemStack(ModItems.MP5_AMMO.get(), 12 + random.nextInt(13));
            case 4 -> new ItemStack(ModItems.SKS_AMMO.get(), 12 + random.nextInt(13));
            default -> new ItemStack(ModItems.M1_CARBINE_AMMO.get(), 12 + random.nextInt(13));
        };
    }

    private static void addMilitaryBaseLoot(
            net.minecraft.world.level.block.entity.ChestBlockEntity chest,
            net.minecraft.util.RandomSource random, ItemStack stack) {
        addLootToRandomFreeSlot(chest, stack, random);
    }

    /** Adds a rare keycard to a free chest slot without replacing any existing loot. */
    private static void tryAddKeycardToChest(
            net.minecraft.world.level.block.entity.ChestBlockEntity chest,
            net.minecraft.util.RandomSource random, Item keycard, int chance) {
        if (random.nextInt(100) >= chance) return;
        addMilitaryBaseLoot(chest, random, new ItemStack(keycard));
    }

    /** One mutually exclusive checkpoint access-card roll: 5% military, 4% yellow. */
    private static void rollExclusiveCheckpointKeycard(
            net.minecraft.world.level.block.entity.ChestBlockEntity chest,
            net.minecraft.util.RandomSource random) {
        int roll = random.nextInt(10000);
        if (roll < 500) {
            addMilitaryBaseLoot(chest, random, new ItemStack(ModItems.MILITARY_KEYCARD.get()));
        } else if (roll < 900) {
            addMilitaryBaseLoot(chest, random, new ItemStack(ModItems.YELLOW_KEYCARD.get()));
        }
    }

    /**
     * Builds a large 96x96 abandoned military compound with a perimeter wall,
     * four corner watchtowers, five buildings, connected roads and a distributed garrison.
     */
    private static void buildMilitaryBase(ServerLevel level, ChunkPos chunk) {
        int x = chunk.getMinBlockX();
        int z = chunk.getMinBlockZ();
        if (checkpointInMilitaryFootprint(level, chunk)) return;

        int size = 96;
        for (int cx = 0; cx < 6; cx++) {
            for (int cz = 0; cz < 6; cz++) level.getChunk(chunk.x + cx, chunk.z + cz);
        }

        if (hasWaterInFootprint(level, x, z, size, size)) return;
        clearTreeVegetation(level, x, z, size, size);
        int ground = getNaturalGroundHeight(level, x + size / 2, z + size / 2);
        var concrete = net.minecraft.world.level.block.Blocks.GRAY_CONCRETE.defaultBlockState();
        var crackedConcrete = net.minecraft.world.level.block.Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
        var floor = net.minecraft.world.level.block.Blocks.POLISHED_ANDESITE.defaultBlockState();
        var air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();

        // Level the whole compound to a shared ground height.
        for (int dx = 0; dx < size; dx++) {
            for (int dz = 0; dz < size; dz++) {
                int surface = getNaturalGroundHeight(level, x + dx, z + dz);
                for (int y = ground + 1; y <= Math.max(surface, ground) + 9; y++) {
                    level.setBlock(new BlockPos(x + dx, y, z + dz), air, 3);
                }
                for (int y = ground - 1; y > surface; y--) {
                    level.setBlock(new BlockPos(x + dx, y, z + dz),
                            net.minecraft.world.level.block.Blocks.COBBLESTONE.defaultBlockState(), 3);
                }
                level.setBlock(new BlockPos(x + dx, ground, z + dz), floor, 3);
            }
        }

        // Continuous five-block perimeter with a central six-block gate on the south side.
        for (int i = 0; i < size; i++) {
            for (int h = 1; h <= 5; h++) {
                for (int[] p : new int[][]{{i, 0}, {i, size - 1}, {0, i}, {size - 1, i}}) {
                    boolean gate = p[1] == 0 && p[0] >= 45 && p[0] <= 50;
                    if (gate && h <= 3) continue;
                    boolean corner = (p[0] == 0 || p[0] == size - 1)
                            && (p[1] == 0 || p[1] == size - 1);
                    level.setBlock(new BlockPos(x + p[0], ground + h, z + p[1]),
                            corner || h == 5 ? concrete : crackedConcrete, 3);
                }
            }
        }
        for (int gx : new int[]{44, 51}) {
            for (int h = 1; h <= 6; h++) level.setBlock(new BlockPos(x + gx, ground + h, z), concrete, 3);
        }
        for (int gx = 45; gx <= 50; gx++) {
            // Keep a two-block opening in the middle so the entrance is passable without breaking the bars.
            if (gx == 47 || gx == 48) continue;
            for (int h = 1; h <= 3; h++) {
                level.setBlock(new BlockPos(x + gx, ground + h, z),
                        net.minecraft.world.level.block.Blocks.IRON_BARS.defaultBlockState(), 3);
            }
        }

        // Four larger corner watchtowers.
        for (int[] tower : new int[][]{{4, 4}, {84, 4}, {4, 84}, {84, 84}}) {
            for (int dx = 0; dx < 8; dx++) {
                for (int dz = 0; dz < 8; dz++) {
                    boolean edge = dx == 0 || dx == 7 || dz == 0 || dz == 7;
                    for (int h = 1; h <= 9; h++) {
                        if (edge || h == 9) {
                            level.setBlock(new BlockPos(x + tower[0] + dx, ground + h,
                                    z + tower[1] + dz), h == 9 ? concrete : crackedConcrete, 3);
                        }
                    }
                }
            }
            level.setBlock(new BlockPos(x + tower[0] + 3, ground + 9, z + tower[1] + 3),
                    net.minecraft.world.level.block.Blocks.LANTERN.defaultBlockState(), 3);
            for (int h = 1; h <= 8; h++) {
                level.setBlock(new BlockPos(x + tower[0] + 3, ground + h, z + tower[1] + 7),
                        net.minecraft.world.level.block.Blocks.LADDER.defaultBlockState()
                                .setValue(net.minecraft.world.level.block.LadderBlock.FACING,
                                        net.minecraft.core.Direction.NORTH), 3);
            }
        }

        // Four main facilities around an open central yard and a separate command building.
        buildMilitaryBuilding(level, x + 12, z + 14, ground, 22, 16, concrete, false);         // Barracks
        buildMilitaryBuilding(level, x + 62, z + 14, ground, 22, 18, crackedConcrete, false); // Armory / warehouse
        buildMilitaryBuilding(level, x + 12, z + 66, ground, 22, 17, concrete, false);         // Infirmary
        buildMilitaryBuilding(level, x + 62, z + 66, ground, 22, 18, crackedConcrete, false); // Garage
        buildMilitaryBuilding(level, x + 39, z + 40, ground, 18, 18, concrete, true);          // Command

        // Entrance and rear service roads, plus a loop around the command building.
        for (int roadZ = 4; roadZ <= 38; roadZ++) {
            for (int w = -2; w <= 2; w++) {
                level.setBlock(new BlockPos(x + 48 + w, ground, z + roadZ),
                        net.minecraft.world.level.block.Blocks.GRAY_CONCRETE.defaultBlockState(), 3);
            }
        }
        for (int roadZ = 58; roadZ <= 92; roadZ++) {
            for (int w = -2; w <= 2; w++) {
                level.setBlock(new BlockPos(x + 48 + w, ground, z + roadZ),
                        net.minecraft.world.level.block.Blocks.GRAY_CONCRETE.defaultBlockState(), 3);
            }
        }
        for (int roadX = 7; roadX < size - 7; roadX++) {
            for (int w = -2; w <= 2; w++) {
                level.setBlock(new BlockPos(x + roadX, ground, z + 36 + w),
                        net.minecraft.world.level.block.Blocks.GRAY_CONCRETE.defaultBlockState(), 3);
                level.setBlock(new BlockPos(x + roadX, ground, z + 61 + w),
                        net.minecraft.world.level.block.Blocks.GRAY_CONCRETE.defaultBlockState(), 3);
            }
        }
        for (int roadZ = 38; roadZ <= 60; roadZ++) {
            for (int w = -1; w <= 1; w++) {
                level.setBlock(new BlockPos(x + 35 + w, ground, z + roadZ),
                        net.minecraft.world.level.block.Blocks.GRAY_CONCRETE.defaultBlockState(), 3);
                level.setBlock(new BlockPos(x + 60 + w, ground, z + roadZ),
                        net.minecraft.world.level.block.Blocks.GRAY_CONCRETE.defaultBlockState(), 3);
            }
        }
        // A front service road connects the gate to the barracks and warehouse driveways.
        for (int roadX = 12; roadX <= 84; roadX++) {
            for (int w = -1; w <= 1; w++) {
                level.setBlock(new BlockPos(x + roadX, ground, z + 10 + w),
                        net.minecraft.world.level.block.Blocks.GRAY_CONCRETE.defaultBlockState(), 3);
            }
        }
        for (int roadZ = 8; roadZ <= 13; roadZ++) {
            for (int w = -1; w <= 1; w++) {
                for (int centerX : new int[]{23, 73}) {
                    level.setBlock(new BlockPos(x + centerX + w, ground, z + roadZ),
                            net.minecraft.world.level.block.Blocks.GRAY_CONCRETE.defaultBlockState(), 3);
                }
            }
        }
        // The rear facilities use the same north-facing entrance orientation.
        for (int roadZ = 63; roadZ <= 66; roadZ++) {
            for (int w = -1; w <= 1; w++) {
                for (int centerX : new int[]{23, 73}) {
                    level.setBlock(new BlockPos(x + centerX + w, ground, z + roadZ),
                            net.minecraft.world.level.block.Blocks.GRAY_CONCRETE.defaultBlockState(), 3);
                }
            }
        }

        for (int[] lamp : new int[][]{
                {48, 19}, {23, 11}, {73, 11}, {36, 48},
                {60, 48}, {23, 61}, {73, 61}, {48, 78}
        }) {
            level.setBlock(new BlockPos(x + lamp[0], ground + 4, z + lamp[1]),
                    net.minecraft.world.level.block.Blocks.LANTERN.defaultBlockState(), 3);
            level.setBlock(new BlockPos(x + lamp[0], ground + 3, z + lamp[1]),
                    net.minecraft.world.level.block.Blocks.IRON_BARS.defaultBlockState(), 3);
        }

        // The command-building supply chest also marks a new 96x96 base.
        // Hidden in the origin chunk so the base is detectable even when the far chunks are unloaded.
        level.setBlock(new BlockPos(x + 1, ground - 1, z + 1),
                net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN.defaultBlockState(), 3);
        BlockPos chestPos = new BlockPos(x + 48, ground + 1, z + 48);
        level.setBlock(chestPos, net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState(), 3);
        if (level.getBlockEntity(chestPos)
                instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) {
            addLootToRandomFreeSlot(chest, new ItemStack(Items.GUNPOWDER, 12), level.random);
            addLootToRandomFreeSlot(chest, new ItemStack(Items.COOKED_BEEF, 8), level.random);
            addLootToRandomFreeSlot(chest, new ItemStack(Items.IRON_INGOT, 12), level.random);
            addLootToRandomFreeSlot(chest, new ItemStack(Items.ARROW, 16), level.random);
            chest.setChanged();
        }

        // Add five separate loot chests behind the five card-locked facility doors.
        // The original fixed command-building supply chest above remains unchanged.
        ensureMilitaryBaseLootRooms(level, chunk, x, z, ground);

        // Eight ordinary guards cover the gate, facility approaches and outer lanes.
        int[][] standardGuards = {
                {44, 8}, {52, 8},
                {24, 34}, {72, 34},
                {24, 62}, {72, 62},
                {30, 54}, {66, 54}
        };
        for (int[] guard : standardGuards) {
            spawnMilitaryGuard(level, x + guard[0], ground + 1, z + guard[1], MilitaryGuardRank.STANDARD);
        }

        // Two veterans hold the narrow routes around the command building.
        int[][] veteranGuards = {{36, 49}, {60, 49}};
        for (int[] guard : veteranGuards) {
            spawnMilitaryGuard(level, x + guard[0], ground + 1, z + guard[1], MilitaryGuardRank.VETERAN);
        }

        // One heavy guard protects the direct approach to the command building.
        spawnMilitaryGuard(level, x + 48, ground + 1, z + 37, MilitaryGuardRank.HEAVY);

        // Add zero, one or two extra guards at distinct positions along the perimeter.
        int[][] patrolSpots = {{8, 48}, {87, 48}, {48, 87}, {35, 61}, {61, 61}, {48, 16}};
        boolean[] usedPatrolSpots = new boolean[patrolSpots.length];
        int patrolCount = level.random.nextInt(3);
        for (int i = 0; i < patrolCount; i++) {
            int pick;
            do {
                pick = level.random.nextInt(patrolSpots.length);
            } while (usedPatrolSpots[pick]);
            usedPatrolSpots[pick] = true;
            int[] patrol = patrolSpots[pick];
            spawnMilitaryGuard(level, x + patrol[0], ground + 1, z + patrol[1],
                    MilitaryGuardRank.STANDARD);
        }
    }

    /** A rectangular, roofed military building with a doorway and windows. */
    private static void buildMilitaryBuilding(ServerLevel level, int x, int z, int ground,
                                               int width, int depth,
                                               net.minecraft.world.level.block.state.BlockState material,
                                               boolean commandBuilding) {
        var air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        var roof = net.minecraft.world.level.block.Blocks.STONE_BRICK_SLAB.defaultBlockState();
        for (int dx = 0; dx < width; dx++) {
            for (int dz = 0; dz < depth; dz++) {
                boolean edge = dx == 0 || dx == width - 1 || dz == 0 || dz == depth - 1;
                for (int h = 1; h <= 5; h++) {
                    if (edge) {
                        boolean doorway = dz == 0 && dx == width / 2 && h <= 2;
                        boolean window = h == 3 && ((dx == 0 || dx == width - 1) && dz == depth / 2);
                        if (!doorway && !window) {
                            level.setBlock(new BlockPos(x + dx, ground + h, z + dz),
                                    h == 5 ? material : material, 3);
                        }
                    } else if (h == 5) {
                        level.setBlock(new BlockPos(x + dx, ground + h, z + dz), roof, 3);
                    } else {
                        level.setBlock(new BlockPos(x + dx, ground + h, z + dz), air, 3);
                    }
                }
            }
        }
        // Reinforced corners and a visible military entrance.
        for (int[] corner : new int[][]{{0, 0}, {width - 1, 0}, {0, depth - 1}, {width - 1, depth - 1}}) {
            for (int h = 1; h <= 5; h++) {
                level.setBlock(new BlockPos(x + corner[0], ground + h, z + corner[1]), material, 3);
            }
        }
        BlockPos door = new BlockPos(x + width / 2, ground + 1, z);
        var lowerDoor = ModBlocks.MILITARY_ACCESS_DOOR.get().defaultBlockState()
                .setValue(MilitaryAccessDoorBlock.UNLOCKED, false);
        level.setBlock(door, lowerDoor.setValue(net.minecraft.world.level.block.DoorBlock.HALF,
                net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER), 3);
        level.setBlock(door.above(), lowerDoor.setValue(net.minecraft.world.level.block.DoorBlock.HALF,
                net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 3);
        if (commandBuilding) {
            level.setBlock(new BlockPos(x + width / 2, ground + 1, z + depth / 2),
                    net.minecraft.world.level.block.Blocks.BARREL.defaultBlockState(), 3);
            level.setBlock(new BlockPos(x + width / 2 - 2, ground + 1, z + depth / 2),
                    net.minecraft.world.level.block.Blocks.CRAFTING_TABLE.defaultBlockState(), 3);
        }
    }

    private enum MilitaryGuardRank {
        STANDARD,
        VETERAN,
        HEAVY
    }

    private static void spawnMilitaryGuard(ServerLevel level, int x, int y, int z,
                                            MilitaryGuardRank rank) {
        Zombie zombie = EntityType.ZOMBIE.create(level);
        if (zombie == null) return;

        zombie.moveTo(x + 0.5D, y, z + 0.5D, level.random.nextFloat() * 360.0F, 0.0F);
        zombie.finalizeSpawn(level, level.getCurrentDifficultyAt(zombie.blockPosition()),
                MobSpawnType.STRUCTURE, null, null);

        if (rank == MilitaryGuardRank.HEAVY) {
            applyHeavyZombieVariant(zombie);
        } else {
            zombie.getPersistentData().putBoolean(MILITARY_ZOMBIE_TAG, true);
            boolean veteran = rank == MilitaryGuardRank.VETERAN;
            if (veteran) {
                setZombieAttribute(zombie, net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH, 30.0D);
                zombie.setHealth(30.0F);
            }

            zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD,
                    new ItemStack(Items.IRON_HELMET));
            zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST,
                    new ItemStack(veteran ? Items.IRON_CHESTPLATE : Items.CHAINMAIL_CHESTPLATE));
            zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS,
                    new ItemStack(Items.IRON_LEGGINGS));
            zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET,
                    new ItemStack(veteran ? Items.IRON_BOOTS : Items.CHAINMAIL_BOOTS));

            zombie.getPersistentData().putBoolean("ZombieApocalypseMilitaryVeteran", veteran);
            var attack = zombie.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
            if (attack != null) attack.setBaseValue(veteran ? 6.0D : 5.0D);
        }

        for (net.minecraft.world.entity.EquipmentSlot slot : new net.minecraft.world.entity.EquipmentSlot[]{
                net.minecraft.world.entity.EquipmentSlot.HEAD,
                net.minecraft.world.entity.EquipmentSlot.CHEST,
                net.minecraft.world.entity.EquipmentSlot.LEGS,
                net.minecraft.world.entity.EquipmentSlot.FEET
        }) {
            zombie.setDropChance(slot, 0.0F);
        }

        zombie.setPersistenceRequired();
        zombie.setTarget(level.players().stream()
                .filter(player -> !player.isSpectator())
                .filter(player -> player.distanceToSqr(zombie) < 64.0D * 64.0D)
                .min(Comparator.comparingDouble(player -> player.distanceToSqr(zombie)))
                .orElse(null));
        level.addFreshEntity(zombie);
    }

    /**
     * A compact, detailed roadside gas station that fits inside one chunk:
     * a damaged shop, a red-trimmed canopy, two fuel pumps and a forecourt.
     */
    /**
     * Expanded abandoned gas station with a proper forecourt, two pumps and a
     * three-room shop: cashier, stockroom and technical room.
     */
    private static void buildAbandonedGasStation(ServerLevel level, ChunkPos chunk) {
        int x = chunk.getMinBlockX();
        int z = chunk.getMinBlockZ();
        if (isWaterColumn(level, x + 8, z + 8)) return;
        int ground = getNaturalGroundHeight(level, x + 8, z + 8);
        if (!prepareWaterfrontFoundation(level, x, z, 16, 16, ground, 7)) return;
        clearTreeVegetation(level, x, z, 16, 16);

        var concrete = net.minecraft.world.level.block.Blocks.GRAY_CONCRETE.defaultBlockState();
        var cracked = net.minecraft.world.level.block.Blocks.COBBLESTONE.defaultBlockState();
        var air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        var red = net.minecraft.world.level.block.Blocks.RED_CONCRETE.defaultBlockState();
        var white = net.minecraft.world.level.block.Blocks.WHITE_CONCRETE.defaultBlockState();
        var wall = net.minecraft.world.level.block.Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
        var glass = net.minecraft.world.level.block.Blocks.GLASS_PANE.defaultBlockState();
        var roof = net.minecraft.world.level.block.Blocks.GRAY_CONCRETE.defaultBlockState();

        // The station now uses the full 16x16 chunk footprint, leaving a larger
        // shop behind a proper forecourt instead of squeezing everything together.
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int sx = x + dx;
                int sz = z + dz;
                int surface = getNaturalGroundHeight(level, sx, sz);
                for (int y = ground + 1; y <= Math.max(surface, ground) + 7; y++) {
                    level.setBlock(new BlockPos(sx, y, sz), air, 3);
                }
                // Level lower land columns, but never extend cobblestone down through water.
                if (!isWaterColumn(level, sx, sz)) {
                    for (int y = ground - 1; y > surface; y--) {
                        level.setBlock(new BlockPos(sx, y, sz), cracked, 3);
                    }
                }
                level.setBlock(new BlockPos(sx, ground, sz),
                        (dx == 0 || dz == 0 || dx == 15 || dz == 15) ? cracked : concrete, 3);
            }
        }

        // Main shop footprint: 14x10. The left side is the cashier/shop area;
        // the rear-right and front-right sections are physically separated rooms.
        for (int dx = 1; dx <= 14; dx++) {
            for (int dz = 6; dz <= 15; dz++) {
                boolean edge = dx == 1 || dx == 14 || dz == 6 || dz == 15;
                if (edge) {
                    for (int dy = 1; dy <= 3; dy++) {
                        boolean entrance = dz == 6 && dx == 7 && dy <= 2;
                        if (entrance) continue;
                        boolean window = dy == 2
                                && ((dz == 6 && (dx == 3 || dx == 4 || dx == 11 || dx == 12))
                                || ((dx == 1 || dx == 14) && (dz == 9 || dz == 13)));
                        level.setBlock(new BlockPos(x + dx, ground + dy, z + dz),
                                window ? glass : (dy == 3 ? red : wall), 3);
                    }
                }
                level.setBlock(new BlockPos(x + dx, ground + 4, z + dz), roof, 3);
            }
        }

        // Different floor finishes make the three spaces easy to distinguish.
        for (int dx = 2; dx <= 13; dx++) {
            for (int dz = 7; dz <= 14; dz++) {
                var floor = dx <= 7
                        ? net.minecraft.world.level.block.Blocks.POLISHED_ANDESITE.defaultBlockState()
                        : (dz <= 10
                        ? net.minecraft.world.level.block.Blocks.COBBLESTONE.defaultBlockState()
                        : net.minecraft.world.level.block.Blocks.STONE_BRICKS.defaultBlockState());
                level.setBlock(new BlockPos(x + dx, ground, z + dz), floor, 3);
            }
        }

        // Internal walls: two openings from the cashier area lead separately
        // to the stockroom and the technical room.
        for (int dz = 7; dz <= 14; dz++) {
            if (dz == 8 || dz == 13) continue;
            for (int dy = 1; dy <= 3; dy++) {
                level.setBlock(new BlockPos(x + 8, ground + dy, z + dz), wall, 3);
            }
        }
        // A full partition keeps the stockroom and technical room separate.
        for (int dx = 9; dx <= 14; dx++) {
            for (int dy = 1; dy <= 3; dy++) {
                level.setBlock(new BlockPos(x + dx, ground + dy, z + 11), wall, 3);
            }
        }

        // Wide, usable front entrance facing the fuel pumps.
        var frontDoor = net.minecraft.world.level.block.Blocks.OAK_DOOR.defaultBlockState()
                .setValue(net.minecraft.world.level.block.DoorBlock.FACING, net.minecraft.core.Direction.NORTH);
        level.setBlock(new BlockPos(x + 7, ground + 1, z + 6),
                frontDoor.setValue(net.minecraft.world.level.block.DoorBlock.HALF,
                        net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER), 3);
        level.setBlock(new BlockPos(x + 7, ground + 2, z + 6),
                frontDoor.setValue(net.minecraft.world.level.block.DoorBlock.HALF,
                        net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 3);

        // Cashier counter and register. The barrel at its fixed coordinate is
        // also the long-standing marker used to find existing gas stations.
        level.setBlock(new BlockPos(x + 2, ground + 1, z + 10),
                net.minecraft.world.level.block.Blocks.BARREL.defaultBlockState(), 3);
        level.setBlock(new BlockPos(x + 5, ground + 1, z + 9),
                net.minecraft.world.level.block.Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), 3);
        level.setBlock(new BlockPos(x + 6, ground + 1, z + 9),
                net.minecraft.world.level.block.Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), 3);
        level.setBlock(new BlockPos(x + 6, ground + 1, z + 10),
                net.minecraft.world.level.block.Blocks.LECTERN.defaultBlockState(), 3);
        level.setBlock(new BlockPos(x + 5, ground + 1, z + 11),
                net.minecraft.world.level.block.Blocks.COBWEB.defaultBlockState(), 3);

        // Stockroom: shelving, stored supplies and its own loot chest.
        level.setBlock(new BlockPos(x + 10, ground + 1, z + 8),
                net.minecraft.world.level.block.Blocks.BARREL.defaultBlockState(), 3);
        level.setBlock(new BlockPos(x + 10, ground + 1, z + 9),
                net.minecraft.world.level.block.Blocks.BOOKSHELF.defaultBlockState(), 3);
        level.setBlock(new BlockPos(x + 13, ground + 1, z + 9),
                net.minecraft.world.level.block.Blocks.COBWEB.defaultBlockState(), 3);

        // Technical room: a damaged maintenance station with workshop equipment.
        level.setBlock(new BlockPos(x + 10, ground + 1, z + 13),
                net.minecraft.world.level.block.Blocks.BLAST_FURNACE.defaultBlockState(), 3);
        level.setBlock(new BlockPos(x + 13, ground + 1, z + 13),
                net.minecraft.world.level.block.Blocks.CRAFTING_TABLE.defaultBlockState(), 3);
        level.setBlock(new BlockPos(x + 10, ground + 1, z + 14),
                net.minecraft.world.level.block.Blocks.ANVIL.defaultBlockState(), 3);
        level.setBlock(new BlockPos(x + 13, ground + 1, z + 14),
                net.minecraft.world.level.block.Blocks.IRON_BARS.defaultBlockState(), 3);

        // Roll ammunition and gunpowder once for the entire station; each can appear in one room only.
        boolean stationHasGunpowder = level.random.nextInt(100) < 30;
        int gunpowderRoom = stationHasGunpowder ? level.random.nextInt(3) : -1;
        boolean stationHasAmmo = level.random.nextInt(100) < 30;
        int ammoRoom = stationHasAmmo ? level.random.nextInt(3) : -1;
        BlockPos[] stationChestPositions = {
                new BlockPos(x + 3, ground + 1, z + 13),
                new BlockPos(x + 12, ground + 1, z + 8),
                new BlockPos(x + 12, ground + 1, z + 13)
        };
        placeGasStationLootChest(level, stationChestPositions[0], level.random, 0, gunpowderRoom == 0, ammoRoom == 0);
        placeGasStationLootChest(level, stationChestPositions[1], level.random, 1, gunpowderRoom == 1, ammoRoom == 1);
        placeGasStationLootChest(level, stationChestPositions[2], level.random, 2, gunpowderRoom == 2, ammoRoom == 2);
        addGasStationFoodPair(level, stationChestPositions, level.random);
        // Rotten flesh and junk are additional bonuses; neither replaces ordinary station loot.
        addGasStationRottenFleshBonus(level, stationChestPositions, level.random);
        addJunkBonusToRandomChest(level, stationChestPositions, level.random, 20);
        // Very rare finds replace ordinary supplies instead of increasing total chest loot.
        addRareGasStationFinds(level, stationChestPositions, level.random);

        // Flat canopy with a red perimeter stripe and four steel supports.
        for (int dx = 0; dx < 12; dx++) {
            for (int dz = 0; dz < 5; dz++) {
                BlockPos canopy = new BlockPos(x + 2 + dx, ground + 5, z + dz);
                level.setBlock(canopy, (dx == 0 || dx == 11 || dz == 0 || dz == 4) ? red : white, 3);
            }
        }
        for (int[] post : new int[][]{{2,1},{13,1},{2,5},{13,5}}) {
            for (int dy = 1; dy <= 4; dy++) {
                level.setBlock(new BlockPos(x + post[0], ground + dy, z + post[1]),
                        net.minecraft.world.level.block.Blocks.IRON_BLOCK.defaultBlockState(), 3);
            }
        }

        // Two old fuel pumps, spaced farther apart under the expanded canopy.
        for (int pumpX : new int[]{5, 10}) {
            level.setBlock(new BlockPos(x + pumpX, ground + 1, z + 3),
                    net.minecraft.world.level.block.Blocks.BLACK_CONCRETE.defaultBlockState(), 3);
            level.setBlock(new BlockPos(x + pumpX, ground + 2, z + 3), red, 3);
            level.setBlock(new BlockPos(x + pumpX, ground + 3, z + 3), white, 3);
            level.setBlock(new BlockPos(x + pumpX + 1, ground + 2, z + 3),
                    net.minecraft.world.level.block.Blocks.IRON_BARS.defaultBlockState(), 3);
        }

        // A damaged roadside sign and scattered debris finish the forecourt.
        level.setBlock(new BlockPos(x + 15, ground + 1, z + 7),
                net.minecraft.world.level.block.Blocks.IRON_BARS.defaultBlockState(), 3);
        level.setBlock(new BlockPos(x + 15, ground + 2, z + 7), red, 3);
        level.setBlock(new BlockPos(x + 15, ground + 3, z + 7), white, 3);
        level.setBlock(new BlockPos(x + 1, ground + 1, z + 4),
                net.minecraft.world.level.block.Blocks.DEAD_BUSH.defaultBlockState(), 3);
        level.setBlock(new BlockPos(x + 14, ground + 1, z + 4),
                net.minecraft.world.level.block.Blocks.COBWEB.defaultBlockState(), 3);

        // Hidden version marker: old stations are rebuilt once, while already
        // expanded stations keep their chests and any loot the player has taken.
        level.setBlock(new BlockPos(x + 15, ground - 1, z + 15),
                net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN.defaultBlockState(), 3);
    }

    private static void placeGasStationLootChest(ServerLevel level, BlockPos pos,
                                                   net.minecraft.util.RandomSource random, int room,
                                                   boolean addGunpowder, boolean addAmmo) {
        level.setBlock(pos, net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState()
                .setValue(net.minecraft.world.level.block.ChestBlock.FACING, net.minecraft.core.Direction.SOUTH), 3);
        if (!(level.getBlockEntity(pos)
                instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest)) return;

        int rolls = 2 + random.nextInt(2);
        for (int i = 0; i < rolls; i++) {
            addLootToRandomFreeSlot(chest, rollGasStationLoot(random, room), random);
        }
        if (addGunpowder) {
            addLootToRandomFreeSlot(chest, new ItemStack(Items.GUNPOWDER, 1 + random.nextInt(2)), random);
        }
        if (addAmmo) {
            addLootToRandomFreeSlot(chest, rollCommonGasStationAmmo(random, 1 + random.nextInt(2)), random);
        }
        chest.setChanged();
    }

    /** Every new station receives two different small food stacks, placed in separate rooms. */
    private static void addGasStationFoodPair(ServerLevel level, BlockPos[] chestPositions,
                                               net.minecraft.util.RandomSource random) {
        Item[] ordinaryFoodOptions = {
                Items.BREAD, Items.SWEET_BERRIES, Items.APPLE,
                Items.COOKIE, Items.BAKED_POTATO, Items.COOKED_BEEF
        };

        // One guaranteed canned-food stack; a second food find is now a 75% chance.
        addGasStationFoodToChest(level, chestPositions[0], ModItems.CANNED_FOOD.get(), random);
        if (random.nextInt(100) < 75) {
            int secondRoom = 1 + random.nextInt(chestPositions.length - 1);
            Item secondFood = random.nextInt(100) < 70
                    ? ModItems.CANNED_FOOD.get()
                    : ordinaryFoodOptions[random.nextInt(ordinaryFoodOptions.length)];
            addGasStationFoodToChest(level, chestPositions[secondRoom], secondFood, random);
        }

        // Reusable can openers have a 30% chance to appear at a gas station.
        if (random.nextInt(100) < 30) {
            int openerRoom = random.nextInt(chestPositions.length);
            if (level.getBlockEntity(chestPositions[openerRoom])
                    instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) {
                addLootToRandomFreeSlot(chest, new ItemStack(ModItems.CAN_OPENER.get()), random);
                chest.setChanged();
            }
        }
    }

    private static void addGasStationFoodToChest(ServerLevel level, BlockPos chestPos, Item food,
                                                  net.minecraft.util.RandomSource random) {
        if (!(level.getBlockEntity(chestPos)
                instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest)) return;
        int count = food == Items.SWEET_BERRIES ? 2 + random.nextInt(3) : 1 + random.nextInt(2);
        addLootToRandomFreeSlot(chest, new ItemStack(food, count), random);
        chest.setChanged();
    }

    /**
     * Adds 1-3 individual rotten-flesh items to one random station chest.
     * This is an additional station-wide roll and never replaces existing loot.
     */
    private static void addGasStationRottenFleshBonus(ServerLevel level, BlockPos[] chestPositions,
                                                       net.minecraft.util.RandomSource random) {
        int roll = random.nextInt(100);
        int count = roll < 70 ? 1 : (roll < 95 ? 2 : 3);
        BlockPos chestPos = chestPositions[random.nextInt(chestPositions.length)];
        if (!(level.getBlockEntity(chestPos)
                instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest)) return;

        for (int i = 0; i < count; i++) {
            addLootToRandomFreeSlot(chest, new ItemStack(Items.ROTTEN_FLESH, 1), random);
        }
        chest.setChanged();
    }

    /** Adds 1-3 rotten flesh as separate single-item stacks to one chest. */
    private static void addRottenFleshItemsToChest(
            net.minecraft.world.level.block.entity.ChestBlockEntity chest,
            net.minecraft.util.RandomSource random) {
        int roll = random.nextInt(100);
        int count = roll < 70 ? 1 : (roll < 95 ? 2 : 3);
        for (int i = 0; i < count; i++) {
            addLootToRandomFreeSlot(chest, new ItemStack(Items.ROTTEN_FLESH, 1), random);
        }
        chest.setChanged();
    }

    /** Adds 1-3 low-value junk items to one random chest, each in its own slot. */
    private static void addJunkBonusToRandomChest(
            ServerLevel level, BlockPos[] chestPositions,
            net.minecraft.util.RandomSource random, int chance) {
        if (random.nextInt(100) >= chance) return;
        java.util.List<BlockPos> validChests = new java.util.ArrayList<>();
        for (BlockPos pos : chestPositions) {
            if (pos != null && level.getBlockEntity(pos)
                    instanceof net.minecraft.world.level.block.entity.ChestBlockEntity) {
                validChests.add(pos);
            }
        }
        if (validChests.isEmpty()) return;
        BlockPos chosen = validChests.get(random.nextInt(validChests.size()));
        if (level.getBlockEntity(chosen)
                instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) {
            addJunkItemsToChest(chest, random);
        }
    }

    /** Adds 1-3 random junk items as separate single-item stacks. */
    private static void addJunkItemsToChest(
            net.minecraft.world.level.block.entity.ChestBlockEntity chest,
            net.minecraft.util.RandomSource random) {
        int roll = random.nextInt(100);
        int count = roll < 70 ? 1 : (roll < 95 ? 2 : 3);
        Item[] junk = {Items.STRING, Items.STICK, Items.FEATHER, Items.BOWL, Items.FLINT};
        for (int i = 0; i < count; i++) {
            Item item = junk[random.nextInt(junk.length)];
            addLootToRandomFreeSlot(chest, new ItemStack(item, 1), random);
        }
        chest.setChanged();
    }

    private static void addRottenFleshBonusToRandomChest(
            ServerLevel level, BlockPos[] chestPositions,
            net.minecraft.util.RandomSource random, int chance) {
        if (random.nextInt(100) >= chance) return;
        java.util.List<BlockPos> validChests = new java.util.ArrayList<>();
        for (BlockPos pos : chestPositions) {
            if (pos != null && level.getBlockEntity(pos)
                    instanceof net.minecraft.world.level.block.entity.ChestBlockEntity) {
                validChests.add(pos);
            }
        }
        if (validChests.isEmpty()) return;
        BlockPos chosen = validChests.get(random.nextInt(validChests.size()));
        if (level.getBlockEntity(chosen)
                instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) {
            addRottenFleshItemsToChest(chest, random);
        }
    }

    /**
     * Rare station finds replace ordinary food/material stacks. Rolls are per whole station:
     * 15% for one weapon part, 5% for two weapon parts, and 7% for one antirad medicine.
     */
    private static void addRareGasStationFinds(ServerLevel level, BlockPos[] chestPositions,
                                                net.minecraft.util.RandomSource random) {
        java.util.List<GasStationLootTarget> replaceableSlots = new java.util.ArrayList<>();
        for (BlockPos chestPos : chestPositions) {
            if (!(level.getBlockEntity(chestPos)
                    instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest)) continue;
            for (int slot = 0; slot < chest.getContainerSize(); slot++) {
                if (isReplaceableGasStationLoot(chest.getItem(slot))) {
                    replaceableSlots.add(new GasStationLootTarget(chest, slot));
                }
            }
        }

        int partsRoll = random.nextInt(100);
        int partsCount = partsRoll < 15 ? 1 : (partsRoll < 20 ? 2 : 0);
        if (partsCount > 0) {
            replaceRandomGasStationLoot(replaceableSlots,
                    new ItemStack(ModItems.WEAPON_PARTS.get(), partsCount), random);
        }

        if (random.nextInt(100) < 7) {
            replaceRandomGasStationLoot(replaceableSlots,
                    new ItemStack(ModItems.ANTIRAD.get(), 1), random);
        }
    }

    private static boolean isReplaceableGasStationLoot(ItemStack stack) {
        return stack.is(ModItems.CANNED_FOOD.get())
                || stack.is(Items.BREAD)
                || stack.is(Items.SWEET_BERRIES)
                || stack.is(Items.APPLE)
                || stack.is(Items.COOKIE)
                || stack.is(Items.BAKED_POTATO)
                || stack.is(Items.COOKED_BEEF)
                || stack.is(Items.IRON_NUGGET)
                || stack.is(Items.COPPER_INGOT)
                || stack.is(Items.IRON_INGOT);
    }

    private static void replaceRandomGasStationLoot(java.util.List<GasStationLootTarget> slots,
                                                     ItemStack replacement,
                                                     net.minecraft.util.RandomSource random) {
        if (slots.isEmpty()) return;
        GasStationLootTarget target = slots.remove(random.nextInt(slots.size()));
        target.chest().setItem(target.slot(), replacement);
        target.chest().setChanged();
    }

    private static ItemStack rollGasStationLoot(net.minecraft.util.RandomSource random, int room) {
        int roll = random.nextInt(100);
        if (room == 0) {
            if (roll < 12) return new ItemStack(ModItems.CANNED_FOOD.get(), 1 + random.nextInt(2));
            if (roll < 15) return new ItemStack(Items.BREAD, 1 + random.nextInt(2));
            if (roll < 17) return new ItemStack(Items.SWEET_BERRIES, 2 + random.nextInt(3));
            if (roll < 19) return new ItemStack(Items.APPLE, 1 + random.nextInt(2));
            if (roll < 20) return new ItemStack(ModItems.BANDAGE.get(), 1 + random.nextInt(2));
            if (roll < 21) return new ItemStack(ModItems.MEDKIT.get(), 1);
            if (roll < 44) return new ItemStack(Items.IRON_NUGGET, 2 + random.nextInt(4));
            if (roll < 60) return new ItemStack(Items.COPPER_INGOT, 1 + random.nextInt(2));
            return new ItemStack(Items.IRON_INGOT, 1 + random.nextInt(2));
        }
        if (room == 1) {
            if (roll < 25) return new ItemStack(Items.IRON_INGOT, 1 + random.nextInt(3));
            if (roll < 40) return new ItemStack(Items.COPPER_INGOT, 1 + random.nextInt(2));
            if (roll < 55) return new ItemStack(ModItems.CANNED_FOOD.get(), 1 + random.nextInt(2));
            if (roll < 58) return new ItemStack(Items.BREAD, 1 + random.nextInt(2));
            if (roll < 60) return new ItemStack(Items.SWEET_BERRIES, 2 + random.nextInt(3));
            if (roll < 62) return new ItemStack(Items.APPLE, 1 + random.nextInt(2));
            if (roll < 63) return new ItemStack(Items.COOKIE, 1 + random.nextInt(2));
            if (roll < 64) return new ItemStack(ModItems.BANDAGE.get(), 1 + random.nextInt(2));
            if (roll < 65) return new ItemStack(ModItems.MEDKIT.get(), 1);
            if (roll < 92) return new ItemStack(Items.IRON_NUGGET, 2 + random.nextInt(4));
            return new ItemStack(Items.IRON_INGOT, 1 + random.nextInt(2));
        }
        if (roll < 25) return new ItemStack(Items.IRON_INGOT, 1 + random.nextInt(2));
        if (roll < 45) return new ItemStack(Items.IRON_NUGGET, 3 + random.nextInt(6));
        if (roll < 60) return new ItemStack(Items.COPPER_INGOT, 1 + random.nextInt(2));
        if (roll < 73) return new ItemStack(ModItems.CANNED_FOOD.get(), 1 + random.nextInt(2));
        if (roll < 75) return new ItemStack(Items.BREAD, 1 + random.nextInt(2));
        if (roll < 76) return new ItemStack(Items.SWEET_BERRIES, 2 + random.nextInt(3));
        if (roll < 77) return new ItemStack(Items.APPLE, 1 + random.nextInt(2));
        if (roll < 78) return new ItemStack(Items.COOKIE, 1 + random.nextInt(2));
        if (roll < 79) return new ItemStack(ModItems.BANDAGE.get(), 1 + random.nextInt(2));
        if (roll < 80) return new ItemStack(ModItems.MEDKIT.get(), 1);
        return new ItemStack(Items.IRON_INGOT, 1 + random.nextInt(2));
    }

    private static ItemStack rollCommonGasStationAmmo(net.minecraft.util.RandomSource random, int count) {
        return switch (random.nextInt(6)) {
            case 0 -> new ItemStack(ModItems.PM_AMMO.get(), count);
            case 1 -> new ItemStack(ModItems.AKSU_AMMO.get(), count);
            case 2 -> new ItemStack(ModItems.MP5_AMMO.get(), count);
            case 3 -> new ItemStack(ModItems.SKS_AMMO.get(), count);
            case 4 -> new ItemStack(ModItems.M1_CARBINE_AMMO.get(), count);
            default -> new ItemStack(ModItems.SHOTGUN_SHELL.get(), count);
        };
    }

    private static boolean hasExpandedGasStation(ServerLevel level, ChunkPos chunk) {
        int markerX = chunk.getMinBlockX() + 15;
        int markerZ = chunk.getMinBlockZ() + 15;
        for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight(); y++) {
            if (level.getBlockState(new BlockPos(markerX, y, markerZ))
                    .is(net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN)) return true;
        }
        return false;
    }

    private static void ensureExpandedGasStation(ServerLevel level, ChunkPos chunk) {
        if (hasGasStation(level, chunk) && !hasExpandedGasStation(level, chunk)) {
            buildAbandonedGasStation(level, chunk);
        }
    }

    /** Six separate houses with yards and connected paths form a small abandoned settlement. */
    private static void buildMiniTown(ServerLevel level, ChunkPos chunk, net.minecraft.util.RandomSource random) {
        // Mini-towns and single survivor houses share a chunk-sized footprint.
        // Never overwrite a house, settlement, or an existing military compound.
        if (hasMiniTown(level, chunk) || hasSurvivorHouse(level, chunk)
                || hasGasStation(level, chunk) || hasSurvivorSettlement(level, chunk)
                || hasCheckpoint(level, chunk) || isInsideMilitaryBaseFootprint(level, chunk)) return;

        int baseX = chunk.getMinBlockX();
        int baseZ = chunk.getMinBlockZ();
        if (hasWaterInFootprint(level, baseX, baseZ, 16, 16)) return;
        clearTreeVegetation(level, baseX, baseZ, 16, 16);
        // Keep the existing 26% chance for a firearm in a mini-town;
        // the ordinary weapon pool now includes eight civilian firearms.
        int weaponRoll = random.nextInt(100);
        ItemStack weapon = weaponRoll < 26 ? rollOrdinaryWeapon(random) : ItemStack.EMPTY;
        int weaponHouse = random.nextInt(6);

        // Compact 5x4 houses are deliberately spaced apart: two columns, three rows.
        // The gaps leave room for yards and paths instead of merging the buildings together.
        int[] houseX = {1, 10};
        int[] houseZ = {1, 6, 11};
        BlockPos[] miniTownChests = new BlockPos[6];
        int index = 0;
        for (int row = 0; row < houseZ.length; row++) {
            for (int col = 0; col < houseX.length; col++) {
                int houseBlockX = baseX + houseX[col];
                int houseBlockZ = baseZ + houseZ[row];
                int houseGround = getNaturalGroundHeight(level, houseBlockX + 2, houseBlockZ + 2);
                boolean built = buildWoodTownHouse(level, houseBlockX, houseBlockZ,
                        random, index == weaponHouse ? weapon : ItemStack.EMPTY);
                if (built) {
                    miniTownChests[index] = new BlockPos(houseBlockX + 3, houseGround + 1, houseBlockZ + 2);
                }
                if (built && index == weaponHouse) weapon = ItemStack.EMPTY;
                index++;
            }
        }
        addRottenFleshBonusToRandomChest(level, miniTownChests, random, 100);
        addJunkBonusToRandomChest(level, miniTownChests, random, 30);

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
            BlockPos fence = new BlockPos(baseX + 0, getNaturalGroundHeight(level, baseX, baseZ + z), baseZ + z);
            level.setBlock(fence, net.minecraft.world.level.block.Blocks.SPRUCE_FENCE.defaultBlockState(), 3);
            BlockPos rubble = new BlockPos(baseX + 15, getNaturalGroundHeight(level, baseX + 15, baseZ + z), baseZ + z);
            level.setBlock(rubble, random.nextBoolean()
                    ? net.minecraft.world.level.block.Blocks.MOSSY_COBBLESTONE.defaultBlockState()
                    : net.minecraft.world.level.block.Blocks.COBBLESTONE.defaultBlockState(), 3);
        }
    }

    private static void placeTownPath(ServerLevel level, int x, int z) {
        int y = getNaturalGroundHeight(level, x, z);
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
        clearTreeVegetation(level, x, z, 5, 4);
        int ground = getNaturalGroundHeight(level, x + 2, z + 2);
        for (int dx = 0; dx < 5; dx++) {
            for (int dz = 0; dz < 4; dz++) {
                int columnX = x + dx;
                int columnZ = z + dz;
                int surface = getNaturalGroundHeight(level, columnX, columnZ);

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
        if (isWaterColumn(level, x + 2, z + 2)) return false;
        int ground = getNaturalGroundHeight(level, x + 2, z + 2);
        // Keep land portions level; water columns are supported by the raised foundation.
        for (int dx = 0; dx < 5; dx++) {
            for (int dz = 0; dz < 5; dz++) {
                int columnX = x + dx;
                int columnZ = z + dz;
                int y = getNaturalGroundHeight(level, columnX, columnZ);
                if (!isWaterColumn(level, columnX, columnZ) && Math.abs(y - ground) > 1) {
                    return false;
                }
            }
        }
        if (!prepareWaterfrontFoundation(level, x, z, 5, 5, ground, 5)) return false;

        clearTreeVegetation(level, x, z, 5, 5);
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
            addRottenFleshItemsToChest(chest, random);
            if (random.nextInt(100) < 20) {
                addJunkItemsToChest(chest, random);
            }

            // Weapon crates are rare; ammunition crates are somewhat more available.
            if (random.nextInt(100) < 6) {
                addLootToRandomFreeSlot(chest, new ItemStack(ModItems.WEAPON_CRATE.get()), random);
            }
            if (random.nextInt(100) < 15) {
                addLootToRandomFreeSlot(chest, new ItemStack(ModItems.AMMO_CRATE.get()), random);
            }
            // Blue cards are limited to ordinary survivor houses, not every house-like structure.
            tryAddKeycardToChest(chest, random, ModItems.BLUE_KEYCARD.get(), 3);
            chest.setChanged();
            return true;
        }
        return false;
    }

    /** Inserts ordinary loot as a stack, but keeps metal resources and weapon parts one per slot. */
    private static void addLootToRandomFreeSlot(
            net.minecraft.world.level.block.entity.ChestBlockEntity chest,
            ItemStack stack, net.minecraft.util.RandomSource random) {
        if (stack.isEmpty()) return;

        boolean splitIntoSingles = stack.is(Items.IRON_INGOT)
                || stack.is(Items.GOLD_INGOT)
                || stack.is(Items.COPPER_INGOT)
                || stack.is(Items.IRON_NUGGET)
                || stack.is(Items.GOLD_NUGGET)
                || stack.is(ModItems.WEAPON_PARTS.get());

        int itemsToPlace = splitIntoSingles ? stack.getCount() : 1;
        ItemStack oneItem = splitIntoSingles ? stack.copyWithCount(1) : stack;

        for (int itemIndex = 0; itemIndex < itemsToPlace; itemIndex++) {
            int start = random.nextInt(chest.getContainerSize());
            boolean placed = false;
            for (int offset = 0; offset < chest.getContainerSize(); offset++) {
                int slot = (start + offset) % chest.getContainerSize();
                if (chest.getItem(slot).isEmpty()) {
                    chest.setItem(slot, splitIntoSingles ? oneItem.copy() : oneItem);
                    chest.setChanged();
                    placed = true;
                    break;
                }
            }
            if (!placed) break;
        }
    }

    private static ItemStack rollCampAmmo(net.minecraft.util.RandomSource random) {
        return random.nextBoolean()
                ? new ItemStack(ModItems.MP5_AMMO.get(), 1 + random.nextInt(2))
                : new ItemStack(ModItems.PM_AMMO.get(), 1 + random.nextInt(2));
    }

    private static ItemStack rollCivilianHouseAmmo(net.minecraft.util.RandomSource random) {
        return switch (random.nextInt(5)) {
            case 0 -> new ItemStack(ModItems.PM_AMMO.get(), 1 + random.nextInt(2));
            case 1 -> new ItemStack(ModItems.NAGANT_M1895_AMMO.get(), 1 + random.nextInt(2));
            case 2 -> new ItemStack(ModItems.COLT_PYTHON_AMMO.get(), 1 + random.nextInt(2));
            case 3 -> new ItemStack(ModItems.BERETTA_92FS_AMMO.get(), 1 + random.nextInt(2));
            default -> new ItemStack(ModItems.SHOTGUN_SHELL.get(), 1 + random.nextInt(2));
        };
    }

    /** Rolls one civilian firearm from an ordinary weapon crate. */
    private static ItemStack rollOrdinaryWeapon(net.minecraft.util.RandomSource random) {
        int roll = random.nextInt(100);
        ItemStack weapon;
        if (roll < 22) weapon = new ItemStack(ModItems.PM.get());
        else if (roll < 42) weapon = new ItemStack(ModItems.GLOCK_17.get());
        else if (roll < 54) weapon = new ItemStack(ModItems.NAGANT_M1895.get());
        else if (roll < 60) weapon = new ItemStack(ModItems.COLT_PYTHON.get());
        else if (roll < 75) weapon = new ItemStack(ModItems.BERETTA_92FS.get());
        else if (roll < 87) weapon = new ItemStack(ModItems.DOUBLE_BARREL.get());
        else if (roll < 94) weapon = new ItemStack(ModItems.WINCHESTER_1894.get());
        else weapon = new ItemStack(ModItems.MOSBERG_500.get());

        WeaponDurability.initializeLootCondition(weapon, random);
        return weapon;
    }

    private static void fillSurvivorChest(net.minecraft.world.level.block.entity.ChestBlockEntity chest,
                                           net.minecraft.util.RandomSource random, ItemStack weapon) {
        // Keep civilian supplies useful without letting one house provide a long-term food stockpile.
        int rolls = 2 + random.nextInt(2);
        for (int i = 0; i < rolls; i++) {
            int choice = random.nextInt(100);
            ItemStack stack;
            if (choice < 70) {
                stack = new ItemStack(ModItems.CANNED_FOOD.get(), 1 + random.nextInt(2));
            } else if (choice < 85) {
                Item[] ordinaryFood = {
                        Items.BREAD, Items.SWEET_BERRIES, Items.APPLE,
                        Items.COOKIE, Items.BAKED_POTATO, Items.COOKED_BEEF
                };
                Item food = ordinaryFood[random.nextInt(ordinaryFood.length)];
                int count = food == Items.SWEET_BERRIES ? 2 + random.nextInt(3) : 1 + random.nextInt(2);
                stack = new ItemStack(food, count);
            } else if (choice < 99) {
                stack = new ItemStack(ModItems.BANDAGE.get(), 1 + random.nextInt(2));
            } else {
                stack = new ItemStack(ModItems.MEDKIT.get(), 1);
            }
            addLootToRandomFreeSlot(chest, stack, random);
        }
        // Useful melee tools can turn up in abandoned civilian homes as well.
        if (random.nextInt(100) < 4) {
            addLootToRandomFreeSlot(chest, new ItemStack(ModItems.CROWBAR.get()), random);
        }
        if (random.nextInt(100) < 2) {
            addLootToRandomFreeSlot(chest, new ItemStack(ModItems.MACHETE.get()), random);
        }
        // A reusable can opener is a useful but still special find.
        if (random.nextInt(100) < 25) {
            addLootToRandomFreeSlot(chest, new ItemStack(ModItems.CAN_OPENER.get()), random);
        }
        // One ammunition roll for the entire house: at most one 1-2 round stack.
        if (random.nextInt(100) < 25) {
            addLootToRandomFreeSlot(chest, rollCivilianHouseAmmo(random), random);
        }
        // One independent 30% gunpowder roll for the entire house.
        if (random.nextInt(100) < 30) {
            addLootToRandomFreeSlot(chest,
                    new ItemStack(Items.GUNPOWDER, 1 + random.nextInt(2)), random);
        }
        if (!weapon.isEmpty()) {
            addLootToRandomFreeSlot(chest, weapon.copy(), random);
        }
        chest.setChanged();
    }

}
