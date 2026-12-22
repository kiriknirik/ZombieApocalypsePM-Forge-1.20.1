package com.kiriknirik.zombieapocalypsepm;

import com.mojang.brigadier.Command;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ZombieApocalypsePM.MOD_ID)
public final class SurvivorCommands {
    private SurvivorCommands() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("survivor")
                .then(Commands.literal("locate")
                        .executes(context -> locate(context.getSource().getPlayerOrException(), false)))
                .then(Commands.literal("city")
                        .executes(context -> locate(context.getSource().getPlayerOrException(), true))));
    }

    private static int locate(ServerPlayer player, boolean miniTown) {
        if (player.level().dimension() != Level.OVERWORLD) {
            player.sendSystemMessage(Component.literal("Поселения выживших находятся только в обычном мире."));
            return 0;
        }

        var level = player.serverLevel();
        ChunkPos origin = player.chunkPosition();
        long worldSeed = level.getSeed();
        long bestDistance = Long.MAX_VALUE;
        int bestX = 0;
        int bestZ = 0;
        boolean found = false;
        int chance = miniTown ? 5000 : 200;
        long salt = miniTown ? 0x5DEECE66DL : 0L;

        // Search a bounded 128-chunk square around the player; no chunks are force-loaded.
        for (int radius = 0; radius <= 128; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    ChunkPos pos = new ChunkPos(origin.x + dx, origin.z + dz);
                    long seed = (worldSeed ^ pos.toLong() * 341873128712L) ^ salt;
                    RandomSource random = RandomSource.create(seed);
                    if (random.nextInt(chance) != 0) continue;

                    long distance = (long) dx * dx + (long) dz * dz;
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        bestX = pos.getMinBlockX() + (miniTown ? 7 : 4);
                        bestZ = pos.getMinBlockZ() + (miniTown ? 3 : 4);
                        found = true;
                    }
                }
            }
            if (found) break;
        }

        if (!found) {
            player.sendSystemMessage(Component.literal(miniTown
                    ? "Мини-город рядом не найден. Попробуй поискать дальше."
                    : "Поселение выживших рядом не найдено. Попробуй поискать дальше."));
            return 0;
        }

        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bestX, bestZ) + 1;
        player.teleportTo(level, bestX + 0.5D, y, bestZ + 0.5D, player.getYRot(), player.getXRot());
        player.sendSystemMessage(Component.literal((miniTown ? "Телепортация к мини-городу: " : "Телепортация к поселению: ")
                + bestX + " " + y + " " + bestZ));
        return Command.SINGLE_SUCCESS;
    }
}
