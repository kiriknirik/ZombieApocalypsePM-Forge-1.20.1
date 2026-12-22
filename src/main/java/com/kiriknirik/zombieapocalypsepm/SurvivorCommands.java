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
                        .executes(context -> locate(context.getSource().getPlayerOrException()))));
    }

    private static int locate(ServerPlayer player) {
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

        // Search a bounded 128-chunk square around the player. This runs only on command use.
        for (int radius = 0; radius <= 128; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    ChunkPos pos = new ChunkPos(origin.x + dx, origin.z + dz);
                    long seed = worldSeed ^ pos.toLong() * 341873128712L;
                    RandomSource random = RandomSource.create(seed);
                    if (random.nextInt(120) != 0) continue;
                    random.nextInt(100); // One city-wide weapon roll.
                    random.nextInt(4);   // Which of the four houses may contain it.
                    int x = pos.getMinBlockX() + 1;
                    int z = pos.getMinBlockZ() + 1;
                    long distance = (long) dx * dx + (long) dz * dz;
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        bestX = x + 2;
                        bestZ = z + 2;
                        found = true;
                    }
                }
            }
            if (found) break;
        }

        if (!found) {
            player.sendSystemMessage(Component.literal("Рядом поселение не найдено. Попробуй ещё раз после исследования новых территорий."));
            return 0;
        }

        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bestX, bestZ) + 1;
        player.teleportTo(level, bestX + 0.5D, y, bestZ + 0.5D, player.getYRot(), player.getXRot());
        player.sendSystemMessage(Component.literal("Телепортация к месту ближайшего поселения: "
                + bestX + " " + y + " " + bestZ));
        return Command.SINGLE_SUCCESS;
    }
}
