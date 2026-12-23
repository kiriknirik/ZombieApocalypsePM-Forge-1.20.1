package com.kiriknirik.zombieapocalypsepm;

import com.mojang.brigadier.Command;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Command-generated underground metro dungeon and its localized radiation hazard.
 * /metro finds an existing metro nearby or creates one in a clear area, then teleports the player inside.
 */
@Mod.EventBusSubscriber(modid = ZombieApocalypsePM.MOD_ID)
public final class MetroWorldEvents {
    private static final int METRO_WIDTH = 48;
    private static final int METRO_DEPTH = 46;
    private static final String RADIATION_DOSE = "ZombieApocalypseMetroRadiationDose";

    private MetroWorldEvents() {}

    @SubscribeEvent
    public static void registerMetroCommand(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("metro")
                .requires(source -> source.hasPermission(2))
                .executes(context -> teleportToMetro(context.getSource().getPlayerOrException())));
    }

    private static int teleportToMetro(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        if (level.dimension() != Level.OVERWORLD) {
            player.sendSystemMessage(Component.literal("Заброшенное метро находится только в обычном мире."));
            return 0;
        }

        ChunkPos origin = player.chunkPosition();
        ChunkPos destination = findExistingMetro(level, origin);
        boolean created = false;

        if (destination == null) {
            int[][] offsets = {{6, 2}, {-6, 2}, {2, 6}, {2, -6}, {-6, -3}, {6, -3}, {-3, 6}, {-3, -6}};
            for (int[] offset : offsets) {
                ChunkPos candidate = new ChunkPos(origin.x + offset[0], origin.z + offset[1]);
                if (hasMetro(level, candidate)) {
                    destination = candidate;
                    break;
                }
                if (hasNearbyMarker(level, candidate, 3)) continue;
                buildMetro(level, candidate);
                if (hasMetro(level, candidate)) {
                    destination = candidate;
                    created = true;
                    break;
                }
            }
        }

        if (destination == null) {
            player.sendSystemMessage(Component.literal("Не удалось найти место для метро. Попробуй выполнить /metro в другой местности."));
            return 0;
        }

        int x = destination.getMinBlockX() + 8;
        int z = destination.getMinBlockZ() + 18;
        int y = findMetroFloor(level, destination) + 1;
        player.teleportTo(level, x + 0.5D, y, z + 0.5D, 90.0F, 0.0F);
        player.sendSystemMessage(Component.literal(created
                ? "Ты спустился в новое заброшенное метро. Будь осторожен: в глубине есть радиоактивная зона."
                : "Телепортация к найденному заброшенному метро. Следи за уровнем радиации."));
        return Command.SINGLE_SUCCESS;
    }

    private static ChunkPos findExistingMetro(ServerLevel level, ChunkPos origin) {
        for (int radius = 0; radius <= 32; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    ChunkPos candidate = new ChunkPos(origin.x + dx, origin.z + dz);
                    BlockPos probe = new BlockPos(candidate.getMinBlockX(), level.getMinBuildHeight(), candidate.getMinBlockZ());
                    if (level.hasChunkAt(probe) && hasMetro(level, candidate)) return candidate;
                }
            }
        }
        return null;
    }

    private static boolean hasMetro(ServerLevel level, ChunkPos chunk) {
        int x = chunk.getMinBlockX() + 2;
        int z = chunk.getMinBlockZ() + 2;
        for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight(); y++) {
            if (level.getBlockState(new BlockPos(x, y, z)).is(Blocks.LODESTONE)) return true;
        }
        return false;
    }

    private static int findMetroFloor(ServerLevel level, ChunkPos chunk) {
        int x = chunk.getMinBlockX() + 8;
        int z = chunk.getMinBlockZ() + 18;
        for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight(); y++) {
            if (level.getBlockState(new BlockPos(chunk.getMinBlockX() + 2, y, chunk.getMinBlockZ() + 2)).is(Blocks.LODESTONE)) {
                return y;
            }
        }
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 29;
    }

    private static boolean hasNearbyMarker(ServerLevel level, ChunkPos center, int radius) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                ChunkPos chunk = new ChunkPos(center.x + dx, center.z + dz);
                BlockPos probe = new BlockPos(chunk.getMinBlockX(), level.getMinBuildHeight(), chunk.getMinBlockZ());
                if (level.hasChunkAt(probe) && hasMetro(level, chunk)) return true;
            }
        }
        return false;
    }

    private static void buildMetro(ServerLevel level, ChunkPos chunk) {
        int x = chunk.getMinBlockX();
        int z = chunk.getMinBlockZ();
        // The station spans a 3x3 chunk footprint. Load it before placing across chunk boundaries.
        for (int dx = 0; dx < 3; dx++) {
            for (int dz = 0; dz < 3; dz++) level.getChunk(chunk.x + dx, chunk.z + dz);
        }

        int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + 24, z + 24) - 1;
        int floorY = Math.max(level.getMinBuildHeight() + 12, surface - 29);
        var wall = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        var cracked = Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        var floor = Blocks.POLISHED_ANDESITE.defaultBlockState();
        var ceiling = Blocks.GRAY_CONCRETE.defaultBlockState();
        var air = Blocks.AIR.defaultBlockState();

        // Main station hall: floor, ceiling, perimeter walls and a broad platform.
        fill(level, x + 4, floorY, z + 12, x + 43, floorY, z + 34, floor);
        fill(level, x + 4, floorY + 7, z + 12, x + 43, floorY + 7, z + 34, ceiling);
        fill(level, x + 4, floorY + 1, z + 12, x + 4, floorY + 6, z + 34, wall);
        fill(level, x + 43, floorY + 1, z + 12, x + 43, floorY + 6, z + 34, wall);
        fill(level, x + 5, floorY + 1, z + 12, x + 42, floorY + 6, z + 12, wall);
        fill(level, x + 5, floorY + 1, z + 34, x + 42, floorY + 6, z + 34, wall);
        // Keep a clear doorway where the descending entrance staircase meets the platform.
        fill(level, x + 5, floorY + 1, z + 34, x + 5, floorY + 5, z + 34, air);
        fill(level, x + 5, floorY + 1, z + 13, x + 42, floorY + 6, z + 33, air);

        // Platform edges, twin rails and regularly spaced support pillars.
        fill(level, x + 6, floorY, z + 17, x + 41, floorY, z + 18, Blocks.STONE_BRICKS.defaultBlockState());
        fill(level, x + 6, floorY, z + 28, x + 41, floorY, z + 29, Blocks.STONE_BRICKS.defaultBlockState());
        for (int px = x + 8; px <= x + 40; px += 8) {
            fill(level, px, floorY + 1, z + 14, px, floorY + 6, z + 14, wall);
            fill(level, px, floorY + 1, z + 32, px, floorY + 6, z + 32, wall);
        }
        for (int px = x + 7; px <= x + 40; px++) {
            level.setBlock(new BlockPos(px, floorY + 1, z + 22), Blocks.RAIL.defaultBlockState(), 3);
            level.setBlock(new BlockPos(px, floorY + 1, z + 24), Blocks.RAIL.defaultBlockState(), 3);
        }

        // Abandoned train cars, represented as open, walkable carriages with windows and seats.
        buildCarriage(level, x + 12, floorY, z + 20);
        buildCarriage(level, x + 27, floorY, z + 20);

        // Ticket hall and service rooms beside the platform.
        buildRoom(level, x + 5, floorY, z + 36, x + 18, floorY + 5, z + 44);
        buildRoom(level, x + 20, floorY, z + 36, x + 31, floorY + 5, z + 44);
        fill(level, x + 7, floorY + 1, z + 37, x + 7, floorY + 3, z + 37, Blocks.IRON_BARS.defaultBlockState());
        fill(level, x + 22, floorY + 1, z + 37, x + 22, floorY + 3, z + 37, Blocks.IRON_BARS.defaultBlockState());
        level.setBlock(new BlockPos(x + 10, floorY + 1, z + 39), Blocks.CHEST.defaultBlockState(), 3);
        level.setBlock(new BlockPos(x + 25, floorY + 1, z + 39), Blocks.BARREL.defaultBlockState(), 3);

        // Deep radioactive service chamber, physically separated from the normal platform.
        buildRoom(level, x + 32, floorY - 1, z + 36, x + 44, floorY + 5, z + 44);
        fill(level, x + 33, floorY - 1, z + 37, x + 43, floorY - 1, z + 43, Blocks.LIME_CONCRETE.defaultBlockState());
        for (int bx = x + 35; bx <= x + 42; bx += 3) {
            level.setBlock(new BlockPos(bx, floorY, z + 39), Blocks.LIME_STAINED_GLASS.defaultBlockState(), 3);
            level.setBlock(new BlockPos(bx, floorY, z + 41), Blocks.BARREL.defaultBlockState(), 3);
        }
        fill(level, x + 33, floorY + 5, z + 37, x + 43, floorY + 5, z + 43, Blocks.GREEN_STAINED_GLASS.defaultBlockState());
        fill(level, x + 32, floorY + 1, z + 40, x + 32, floorY + 3, z + 40, Blocks.IRON_BARS.defaultBlockState());
        level.setBlock(new BlockPos(x + 33, floorY + 1, z + 40), Blocks.REDSTONE_LAMP.defaultBlockState(), 3);

        // A long maintenance tunnel with collapsed sections and dim emergency lighting.
        fill(level, x + 5, floorY, z + 2, x + 42, floorY, z + 10, Blocks.COBBLESTONE.defaultBlockState());
        fill(level, x + 5, floorY + 6, z + 2, x + 42, floorY + 6, z + 10, ceiling);
        fill(level, x + 5, floorY + 1, z + 2, x + 5, floorY + 5, z + 10, wall);
        fill(level, x + 42, floorY + 1, z + 2, x + 42, floorY + 5, z + 10, wall);
        fill(level, x + 6, floorY + 1, z + 2, x + 41, floorY + 5, z + 10, air);
        fill(level, x + 8, floorY + 1, z + 2, x + 9, floorY + 2, z + 4, cracked);
        fill(level, x + 30, floorY + 1, z + 7, x + 34, floorY + 3, z + 9, Blocks.GRAVEL.defaultBlockState());
        for (int px = x + 10; px < x + 40; px += 10) {
            level.setBlock(new BlockPos(px, floorY + 5, z + 6), Blocks.REDSTONE_LAMP.defaultBlockState(), 3);
            level.setBlock(new BlockPos(px, floorY + 4, z + 6), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
        }

        // Surface entrance pavilion and enclosed descending staircase.
        fill(level, x + 2, surface, z + 2, x + 9, surface, z + 9, Blocks.STONE_BRICKS.defaultBlockState());
        fill(level, x + 2, surface + 1, z + 2, x + 2, surface + 4, z + 9, wall);
        fill(level, x + 9, surface + 1, z + 2, x + 9, surface + 4, z + 9, wall);
        fill(level, x + 3, surface + 1, z + 2, x + 8, surface + 4, z + 9, air);
        fill(level, x + 3, surface + 5, z + 2, x + 8, surface + 5, z + 9, ceiling);
        level.setBlock(new BlockPos(x + 5, surface + 1, z + 2), Blocks.GLOWSTONE.defaultBlockState(), 3);
        for (int step = 0; step < 25; step++) {
            int sy = surface - 1 - step;
            int sz = z + 10 + step;
            level.setBlock(new BlockPos(x + 5, sy, sz),
                    Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH), 3);
            fill(level, x + 3, sy + 1, sz, x + 3, sy + 3, sz, wall);
            fill(level, x + 7, sy + 1, sz, x + 7, sy + 3, sz, wall);
        }

        // Unique lodestone marker at the metro origin and scattered rubble.
        level.setBlock(new BlockPos(x + 2, floorY, z + 2), Blocks.LODESTONE.defaultBlockState(), 3);
        level.setBlock(new BlockPos(x + 6, floorY + 1, z + 15), Blocks.LANTERN.defaultBlockState(), 3);
        level.setBlock(new BlockPos(x + 40, floorY + 1, z + 15), Blocks.COBWEB.defaultBlockState(), 3);
        level.setBlock(new BlockPos(x + 18, floorY + 1, z + 31), Blocks.COBWEB.defaultBlockState(), 3);
        placeChestLoot(level, new BlockPos(x + 10, floorY + 1, z + 39));
    }

    private static void buildCarriage(ServerLevel level, int x, int floorY, int z) {
        fill(level, x, floorY + 1, z, x + 9, floorY + 4, z + 5, Blocks.IRON_BLOCK.defaultBlockState());
        fill(level, x + 1, floorY + 2, z + 1, x + 8, floorY + 3, z + 4, Blocks.AIR.defaultBlockState());
        fill(level, x + 2, floorY + 3, z, x + 7, floorY + 3, z, Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState());
        fill(level, x + 2, floorY + 3, z + 5, x + 7, floorY + 3, z + 5, Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState());
        for (int sx = x + 2; sx <= x + 7; sx += 3) {
            level.setBlock(new BlockPos(sx, floorY + 1, z + 2), Blocks.GRAY_CARPET.defaultBlockState(), 3);
            level.setBlock(new BlockPos(sx, floorY + 1, z + 3), Blocks.GRAY_CARPET.defaultBlockState(), 3);
        }
    }

    private static void buildRoom(ServerLevel level, int x1, int y1, int z1, int x2, int y2, int z2) {
        fill(level, x1, y1, z1, x2, y1, z2, Blocks.POLISHED_ANDESITE.defaultBlockState());
        fill(level, x1, y2, z1, x2, y2, z2, Blocks.GRAY_CONCRETE.defaultBlockState());
        fill(level, x1, y1 + 1, z1, x2, y2 - 1, z2, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
        fill(level, x1 + 1, y1 + 1, z1 + 1, x2 - 1, y2 - 1, z2 - 1, Blocks.AIR.defaultBlockState());
    }

    private static void placeChestLoot(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
            chest.setItem(0, new ItemStack(Items.IRON_INGOT, 5));
            chest.setItem(1, new ItemStack(Items.GUNPOWDER, 4));
            chest.setItem(2, new ItemStack(Items.BREAD, 3));
            chest.setItem(3, new ItemStack(Items.IRON_NUGGET, 12));
            chest.setChanged();
        }
    }

    private static void fill(ServerLevel level, int x1, int y1, int z1,
                             int x2, int y2, int z2,
                             net.minecraft.world.level.block.state.BlockState state) {
        int minX = Math.min(x1, x2), maxX = Math.max(x1, x2);
        int minY = Math.min(y1, y2), maxY = Math.max(y1, y2);
        int minZ = Math.min(z1, z2), maxZ = Math.max(z1, z2);
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) level.setBlock(new BlockPos(x, y, z), state, 3);
            }
        }
    }

    /** Radiation accumulates only while standing in the marked contaminated chamber. */
    @SubscribeEvent
    public static void applyMetroRadiation(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        Player player = event.player;
        if (player.tickCount % 20 != 0) return;

        BlockPos below = player.blockPosition().below();
        boolean contaminated = player.level().getBlockState(below).is(Blocks.LIME_CONCRETE);
        int dose = player.getPersistentData().getInt(RADIATION_DOSE);
        if (contaminated) {
            dose = Math.min(600, dose + 1);
            if (dose >= 100) player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0, true, false, true));
            if (dose >= 200) player.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0, true, false, true));
            if (dose >= 400 && player.tickCount % 100 == 0) {
                player.hurt(player.damageSources().magic(), 1.0F);
            }
        } else {
            dose = Math.max(0, dose - 1);
        }
        player.getPersistentData().putInt(RADIATION_DOSE, dose);
        if (dose == 0) {
            player.getPersistentData().remove(RADIATION_DOSE);
        }
    }
}
