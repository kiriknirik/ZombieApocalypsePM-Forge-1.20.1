package com.kiriknirik.zombieapocalypsepm;

import com.mojang.brigadier.Command;
import com.kiriknirik.zombieapocalypsepm.registry.ModItems;
import com.kiriknirik.zombieapocalypsepm.item.WeaponDurability;
import com.kiriknirik.zombieapocalypsepm.registry.ModBlocks;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ZombieApocalypsePM.MOD_ID)
public final class MetroWorldEvents {
    private static final String RADIATION_DOSE = "ZombieApocalypseMetroRadiationDose";
    private static final String METRO_INSIDE = "ZombieApocalypseMetroInside";
    private static final String EXPOSURE_TICKS = "ZombieApocalypseMetroExposureTicks";
    private static final String RED_VAULT_LOOT_MARKER = "ZombieApocalypseMetroRedVaultLootPlaced";
    private static final String BLUE_CARD_CACHE_MARKER = "ZombieApocalypseMetroBlueCardCachePlaced";
    private static final String BLUE_ROOM_LOOT_MARKER = "ZombieApocalypseMetroBlueRoomLootPlaced";
    private static final String YELLOW_ROOM_LOOT_MARKER = "ZombieApocalypseMetroYellowRoomLootPlaced";
    private static final String MAIN_HALL_RANDOM_LOOT_MARKER = "ZombieApocalypseMetroMainHallLootRandomized";
    private static final String BLUE_ROOM_RANDOM_LOOT_MARKER = "ZombieApocalypseMetroBlueRoomLootRandomized";
    private static final String YELLOW_ROOM_RANDOM_LOOT_MARKER = "ZombieApocalypseMetroYellowRoomLootRandomized";
    private static final String RED_VAULT_RANDOM_LOOT_MARKER = "ZombieApocalypseMetroRedVaultLootRandomized";
    private static final String RED_VAULT_ELITE_CRATE_MARKER = "ZombieApocalypseMetroRedVaultEliteCratePlaced";
    private static final String METRO_KEYCARD_CLEANUP_MARKER = "ZombieApocalypseMetroColoredKeycardsRemoved";


    @SubscribeEvent
    public static void protectMetroLootRoomsFromExplosions(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        event.getAffectedBlocks().removeIf(pos ->
                isInsideMetroLootRoom(level, pos) || isGeneratedMetroIronBlock(level, pos));
    }

    private static boolean isInsideMetroLootRoom(ServerLevel level, BlockPos pos) {
        ChunkPos current = new ChunkPos(pos);
        for (int dx = 0; dx <= 2; dx++) {
            for (int dz = 0; dz <= 2; dz++) {
                ChunkPos origin = new ChunkPos(current.x - dx, current.z - dz);
                int markerX = origin.getMinBlockX() + 2;
                int markerZ = origin.getMinBlockZ() + 2;
                BlockPos probe = new BlockPos(markerX, level.getMinBuildHeight(), markerZ);
                if (!level.hasChunkAt(probe)) continue;
                int floorY = Integer.MIN_VALUE;
                for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight(); y++) {
                    if (level.getBlockState(new BlockPos(markerX, y, markerZ)).is(Blocks.LODESTONE)) {
                        floorY = y;
                        break;
                    }
                }
                if (floorY == Integer.MIN_VALUE) continue;
                int baseX = origin.getMinBlockX();
                int baseZ = origin.getMinBlockZ();
                boolean inRoomY = pos.getY() >= floorY - 1 && pos.getY() <= floorY + 5;
                boolean inBlueRoom = pos.getX() >= baseX + 5 && pos.getX() <= baseX + 18
                        && pos.getZ() >= baseZ + 36 && pos.getZ() <= baseZ + 44;
                boolean inYellowRoom = pos.getX() >= baseX + 20 && pos.getX() <= baseX + 31
                        && pos.getZ() >= baseZ + 36 && pos.getZ() <= baseZ + 44;
                boolean inRedVault = pos.getX() >= baseX + 32 && pos.getX() <= baseX + 44
                        && pos.getZ() >= baseZ + 36 && pos.getZ() <= baseZ + 44;
                if (inRoomY && (inBlueRoom || inYellowRoom || inRedVault)) return true;
            }
        }
        return false;
    }


    private static boolean isGeneratedMetroIronBlock(ServerLevel level, BlockPos pos) {
        if (!level.getBlockState(pos).is(Blocks.IRON_BLOCK)) return false;

        ChunkPos current = new ChunkPos(pos);
        for (int dx = 0; dx <= 2; dx++) {
            for (int dz = 0; dz <= 2; dz++) {
                ChunkPos origin = new ChunkPos(current.x - dx, current.z - dz);
                int markerX = origin.getMinBlockX() + 2;
                int markerZ = origin.getMinBlockZ() + 2;
                BlockPos probe = new BlockPos(markerX, level.getMinBuildHeight(), markerZ);
                if (!level.hasChunkAt(probe)) continue;

                int floorY = Integer.MIN_VALUE;
                for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight(); y++) {
                    if (level.getBlockState(new BlockPos(markerX, y, markerZ)).is(Blocks.LODESTONE)) {
                        floorY = y;
                        break;
                    }
                }
                if (floorY == Integer.MIN_VALUE) continue;

                int baseX = origin.getMinBlockX();
                int baseZ = origin.getMinBlockZ();
                // Covers the station and both generated iron subway carriages,
                // without protecting unrelated iron blocks elsewhere in the world.
                if (pos.getX() >= baseX + 3 && pos.getX() <= baseX + 44
                        && pos.getZ() >= baseZ + 11 && pos.getZ() <= baseZ + 37
                        && pos.getY() >= floorY + 1 && pos.getY() <= floorY + 6) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Only the three loot rooms are protected. The entrance, stairs, platform
     * and main hall remain normally breakable; room doors still work by keycard.
     */
    @SubscribeEvent
    public static void protectMetroLootRooms(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level
                && (isInsideMetroLootRoom(level, event.getPos())
                || isGeneratedMetroIronBlock(level, event.getPos()))) {
            event.setCanceled(true);
        }
    }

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
        if (destination != null && !isUpdatedMetro(level, destination)) {
            buildMetro(level, destination);
        }

        if (destination == null) {
            int[][] offsets = {{6,2},{-6,2},{2,6},{2,-6},{-6,-3},{6,-3},{-3,6},{-3,-6}};
            for (int[] offset : offsets) {
                ChunkPos candidate = new ChunkPos(origin.x + offset[0], origin.z + offset[1]);
                if (hasMetro(level, candidate)) { destination = candidate; break; }
                if (hasNearbyMarker(level, candidate, 3)) continue;
                buildMetro(level, candidate);
                if (hasMetro(level, candidate)) { destination = candidate; created = true; break; }
            }
        }
        if (destination == null) {
            player.sendSystemMessage(Component.literal("Не удалось найти место для метро. Попробуй выполнить /metro в другой местности."));
            return 0;
        }
        // Safe in-place migration: add the red vault to both new and already generated metros.
        ensureMetroAccessRooms(level, destination);

        int x = destination.getMinBlockX() + 8;
        int z = destination.getMinBlockZ() + 18;
        int y = findMetroFloor(level, destination) + 1;
        player.teleportTo(level, x + 0.5D, y, z + 0.5D, 90.0F, 0.0F);
        player.sendSystemMessage(Component.literal(created
                ? "Ты спустился в заброшенное метро. Здесь опасный радиационный фон."
                : "Ты вернулся в заброшенное метро. Радиационный фон сохраняется."));
        return Command.SINGLE_SUCCESS;
    }

    private static ChunkPos findExistingMetro(ServerLevel level, ChunkPos origin) {
        for (int radius=0; radius<=32; radius++) for (int dx=-radius; dx<=radius; dx++) for (int dz=-radius; dz<=radius; dz++) {
            if (Math.max(Math.abs(dx),Math.abs(dz))!=radius) continue;
            ChunkPos c=new ChunkPos(origin.x+dx,origin.z+dz);
            BlockPos probe=new BlockPos(c.getMinBlockX(),level.getMinBuildHeight(),c.getMinBlockZ());
            if (level.hasChunkAt(probe) && hasMetro(level,c)) return c;
        }
        return null;
    }
    private static boolean hasMetro(ServerLevel level, ChunkPos chunk) {
        int x=chunk.getMinBlockX()+2,z=chunk.getMinBlockZ()+2;
        for(int y=level.getMinBuildHeight();y<level.getMaxBuildHeight();y++)
            if(level.getBlockState(new BlockPos(x,y,z)).is(Blocks.LODESTONE)) return true;
        return false;
    }
    private static boolean isUpdatedMetro(ServerLevel level, ChunkPos chunk) {
        int markerY = findMetroFloor(level, chunk);
        return level.getBlockState(new BlockPos(chunk.getMinBlockX() + 13, markerY, chunk.getMinBlockZ() + 2)).is(Blocks.CRYING_OBSIDIAN);
    }

    private static int findMetroFloor(ServerLevel level, ChunkPos chunk) {
        int x=chunk.getMinBlockX()+8,z=chunk.getMinBlockZ()+18;
        for(int y=level.getMinBuildHeight();y<level.getMaxBuildHeight();y++)
            if(level.getBlockState(new BlockPos(chunk.getMinBlockX()+2,y,chunk.getMinBlockZ()+2)).is(Blocks.LODESTONE)) return y;
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z)-25;
    }
    private static boolean hasNearbyMarker(ServerLevel level,ChunkPos center,int radius) {
        for(int dx=-radius;dx<=radius;dx++) for(int dz=-radius;dz<=radius;dz++) {
            ChunkPos c=new ChunkPos(center.x+dx,center.z+dz);
            BlockPos p=new BlockPos(c.getMinBlockX(),level.getMinBuildHeight(),c.getMinBlockZ());
            if(level.hasChunkAt(p)&&hasMetro(level,c)) return true;
        }
        return false;
    }

    /** Builds a naturally discovered metro selected by the Overworld structure generator. */
    public static void buildNaturalMetro(ServerLevel level, ChunkPos chunk) {
        if (level.dimension() != Level.OVERWORLD || hasNearbyMarker(level, chunk, 6)) return;
        int surfaceX = chunk.getMinBlockX() + 24;
        int surfaceZ = chunk.getMinBlockZ() + 24;
        int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, surfaceX, surfaceZ) - 1;
        if (level.getBlockState(new BlockPos(surfaceX, surfaceY, surfaceZ)).liquid()) return;
        buildMetro(level, chunk);
        ensureMetroAccessRooms(level, chunk);
    }

    private static void buildMetro(ServerLevel level,ChunkPos chunk) {
        int x=chunk.getMinBlockX(),z=chunk.getMinBlockZ();
        for(int dx=0;dx<3;dx++) for(int dz=0;dz<3;dz++) level.getChunk(chunk.x+dx,chunk.z+dz);
        int surface=level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x+24,z+24)-1;
        int floorY=Math.max(level.getMinBuildHeight()+12,surface-25);
        var wall=Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        var cracked=Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        var floor=Blocks.POLISHED_ANDESITE.defaultBlockState();
        var ceiling=Blocks.GRAY_CONCRETE.defaultBlockState();
        var air=Blocks.AIR.defaultBlockState();

        fill(level,x+4,floorY,z+12,x+43,floorY,z+34,floor);
        fill(level,x+4,floorY+7,z+12,x+43,floorY+7,z+34,ceiling);
        fill(level,x+4,floorY+1,z+12,x+4,floorY+6,z+34,wall);
        fill(level,x+43,floorY+1,z+12,x+43,floorY+6,z+34,wall);
        fill(level,x+5,floorY+1,z+12,x+42,floorY+6,z+12,wall);
        fill(level,x+5,floorY+1,z+34,x+42,floorY+6,z+34,wall);
        fill(level,x+5,floorY+1,z+34,x+5,floorY+5,z+34,air);
        fill(level,x+9,floorY+1,z+34,x+12,floorY+3,z+34,air);
        fill(level,x+24,floorY+1,z+34,x+27,floorY+3,z+34,air);
        fill(level,x+5,floorY+1,z+13,x+42,floorY+6,z+33,air);
        // Reinforce the station with a second outer shell against natural cave and ocean water.
        fill(level,x+3,floorY+1,z+12,x+3,floorY+6,z+34,wall);
        fill(level,x+44,floorY+1,z+12,x+44,floorY+6,z+34,wall);
        fill(level,x+4,floorY+1,z+11,x+43,floorY+6,z+11,wall);
        fill(level,x+5,floorY+1,z+35,x+42,floorY+6,z+35,wall);
        // Preserve both intended passages into the side rooms through the added shell.
        fill(level,x+9,floorY+1,z+34,x+12,floorY+4,z+37,air);
        fill(level,x+24,floorY+1,z+34,x+27,floorY+4,z+37,air);
        fill(level,x+6,floorY,z+17,x+41,floorY,z+18,Blocks.STONE_BRICKS.defaultBlockState());
        fill(level,x+6,floorY,z+28,x+41,floorY,z+29,Blocks.STONE_BRICKS.defaultBlockState());
        for(int px=x+8;px<=x+40;px+=8) {
            fill(level,px,floorY+1,z+14,px,floorY+6,z+14,wall);
            fill(level,px,floorY+1,z+32,px,floorY+6,z+32,wall);
        }
        for(int px=x+7;px<=x+40;px++) {
            level.setBlock(new BlockPos(px,floorY+1,z+22),Blocks.RAIL.defaultBlockState(),3);
            level.setBlock(new BlockPos(px,floorY+1,z+24),Blocks.RAIL.defaultBlockState(),3);
        }
        buildCarriage(level,x+12,floorY,z+20);
        buildCarriage(level,x+27,floorY,z+20);

        // Room doorways are deliberately left open so every side room can be explored.
        buildRoom(level,x+5,floorY,z+36,x+18,floorY+5,z+44);
        buildRoom(level,x+20,floorY,z+36,x+31,floorY+5,z+44);
        // Seal the gap between the station and side rooms; retain only the two intended entrances.
        fill(level,x+5,floorY+1,z+35,x+31,floorY+5,z+35,wall);
        fill(level,x+32,floorY+1,z+35,x+44,floorY+5,z+35,wall);
        // Fully clear wide, walkable doorways through the station wall, sealed connector, and room fronts.
        fill(level,x+9,floorY+1,z+34,x+12,floorY+4,z+37,air);
        fill(level,x+24,floorY+1,z+34,x+27,floorY+4,z+37,air);
        level.setBlock(new BlockPos(x+10,floorY+1,z+39),Blocks.CHEST.defaultBlockState(),3);
        level.setBlock(new BlockPos(x+25,floorY+1,z+39),Blocks.BARREL.defaultBlockState(),3);

        buildRoom(level,x+32,floorY-1,z+36,x+44,floorY+5,z+44);
        fill(level,x+33,floorY-1,z+37,x+43,floorY-1,z+43,Blocks.LIME_CONCRETE.defaultBlockState());
        for(int bx=x+35;bx<=x+42;bx+=3) {
            level.setBlock(new BlockPos(bx,floorY,z+39),Blocks.LIME_STAINED_GLASS.defaultBlockState(),3);
            level.setBlock(new BlockPos(bx,floorY,z+41),Blocks.BARREL.defaultBlockState(),3);
        }
        fill(level,x+33,floorY+5,z+37,x+43,floorY+5,z+43,Blocks.GREEN_STAINED_GLASS.defaultBlockState());
        // Provide a direct, full-height entrance from the main station hall into the large chamber.
        fill(level,x+35,floorY+1,z+33,x+38,floorY+4,z+37,air);
        // Keep the internal service-room connection open as a second route.
        fill(level,x+31,floorY+1,z+39,x+33,floorY+4,z+41,air);
        level.setBlock(new BlockPos(x+33,floorY+1,z+40),Blocks.REDSTONE_LAMP.defaultBlockState(),3);

        fill(level,x+5,floorY,z+2,x+42,floorY,z+10,Blocks.COBBLESTONE.defaultBlockState());
        fill(level,x+5,floorY+6,z+2,x+42,floorY+6,z+10,ceiling);
        fill(level,x+5,floorY+1,z+2,x+5,floorY+5,z+10,wall);
        fill(level,x+42,floorY+1,z+2,x+42,floorY+5,z+10,wall);
        fill(level,x+6,floorY+1,z+2,x+41,floorY+5,z+10,air);
        fill(level,x+8,floorY+1,z+2,x+9,floorY+2,z+4,cracked);
        fill(level,x+30,floorY+1,z+7,x+34,floorY+3,z+9,Blocks.GRAVEL.defaultBlockState());
        for(int px=x+10;px<x+40;px+=10) {
            level.setBlock(new BlockPos(px,floorY+5,z+6),Blocks.REDSTONE_LAMP.defaultBlockState(),3);
            level.setBlock(new BlockPos(px,floorY+4,z+6),Blocks.REDSTONE_BLOCK.defaultBlockState(),3);
        }
        // Seal the one-block gap between the entrance room and the main hall, leaving only a proper doorway.
        fill(level,x+5,floorY+1,z+11,x+42,floorY+6,z+11,wall);
        fill(level,x+23,floorY+1,z+11,x+28,floorY+4,z+13,air);

        // A continuous 25-step stair links the surface pavilion to the platform and works in both directions.
        fill(level,x+2,surface,z+2,x+9,surface,z+9,Blocks.STONE_BRICKS.defaultBlockState());
        fill(level,x+2,surface+1,z+2,x+2,surface+4,z+9,wall);
        fill(level,x+9,surface+1,z+2,x+9,surface+4,z+9,wall);
        fill(level,x+3,surface+1,z+2,x+8,surface+4,z+9,air);
        fill(level,x+3,surface+5,z+2,x+8,surface+5,z+9,ceiling);
        level.setBlock(new BlockPos(x+5,surface+1,z+2),Blocks.GLOWSTONE.defaultBlockState(),3);
        for(int step=0;step<25;step++) {
            int sy=surface-1-step,sz=z+10+step;
            // Clear the entire headroom above every stair step, including natural terrain.
            fill(level,x+4,sy+1,sz,x+6,sy+4,sz,air);
            // Three adjacent stair blocks across the full stairwell, not a single center step.
            for(int stairX=x+4;stairX<=x+6;stairX++) {
                level.setBlock(new BlockPos(stairX,sy,sz),Blocks.STONE_BRICK_STAIRS.defaultBlockState()
                        .setValue(StairBlock.FACING,Direction.NORTH),3);
            }
            fill(level,x+3,sy,sz,x+3,sy+4,sz,wall);
            fill(level,x+7,sy,sz,x+7,sy+4,sz,wall);
        }
        // Build a fully roofed, enclosed entrance vestibule. Players enter through a door,
        // then descend the clear stairwell; the roof and side walls stop surface water.
        fill(level,x+3,surface+5,z+8,x+7,surface+5,z+12,Blocks.DEEPSLATE_BRICKS.defaultBlockState());
        fill(level,x+3,surface+1,z+8,x+3,surface+4,z+12,wall);
        fill(level,x+7,surface+1,z+8,x+7,surface+4,z+12,wall);
        fill(level,x+4,surface+1,z+8,x+6,surface+4,z+8,wall);
        fill(level,x+4,surface+1,z+12,x+6,surface+4,z+12,wall);
        // Small centered 1-wide, 2-high doorway at the upper metro entrance.
        fill(level,x+5,surface+1,z+8,x+5,surface+2,z+8,air);
        // Entrance is left open; no iron door blocks or pressure plates at the surface.
        // Clear a safe, roofed landing inside the vestibule before the stairs begin.
        fill(level,x+4,surface+1,z+9,x+6,surface+4,z+11,air);
        // Close the single exposed ceiling spot at the upper end of the stair descent
        // so surface water cannot spill into the stairwell.
        level.setBlock(new BlockPos(x+6,surface+4,z+9),Blocks.DEEPSLATE_BRICKS.defaultBlockState(),3);
        // Continuous sloped roof above the full stair flight: closes the exposed stair opening
        // and prevents surface water from falling into the stairwell while preserving headroom.
        for(int step=0;step<25;step++) {
            int sy=surface-1-step,sz=z+10+step;
            fill(level,x+3,sy+5,sz,x+7,sy+5,sz,Blocks.DEEPSLATE_BRICKS.defaultBlockState());
        }
        // Keep the full three-block doorway open from the stairwell into the station hall.
        fill(level,x+4,floorY+1,z+33,x+6,floorY+4,z+35,air);
        // Preserve the existing bottom strip and add one adjoining three-wide strip.
        // Do not extend the cleared volume: surrounding walls and the doorway remain unchanged.
        for(int stairX=x+4;stairX<=x+6;stairX++) {
            level.setBlock(new BlockPos(stairX,floorY,z+35),Blocks.STONE_BRICK_STAIRS.defaultBlockState()
                    .setValue(StairBlock.FACING,Direction.NORTH),3);
            level.setBlock(new BlockPos(stairX,floorY,z+36),Blocks.STONE_BRICK_STAIRS.defaultBlockState()
                    .setValue(StairBlock.FACING,Direction.NORTH),3);
        }
        // Finish the side returns at the foot of the stairs in deepslate brick.
        // Replace the exposed natural granite/stone strip and its upper corner block,
        // while keeping the central passage into the station hall open.
        fill(level,x+3,floorY+1,z+33,x+3,floorY+4,z+36,Blocks.DEEPSLATE_BRICKS.defaultBlockState());
        fill(level,x+7,floorY+1,z+33,x+7,floorY+4,z+36,Blocks.DEEPSLATE_BRICKS.defaultBlockState());
        level.setBlock(new BlockPos(x+2,floorY,z+2),Blocks.LODESTONE.defaultBlockState(),3);
        level.setBlock(new BlockPos(x+13,floorY,z+2),Blocks.CRYING_OBSIDIAN.defaultBlockState(),3);
        level.setBlock(new BlockPos(x+6,floorY+1,z+15),Blocks.LANTERN.defaultBlockState(),3);
        level.setBlock(new BlockPos(x+40,floorY+1,z+15),Blocks.COBWEB.defaultBlockState(),3);
        level.setBlock(new BlockPos(x+18,floorY+1,z+31),Blocks.COBWEB.defaultBlockState(),3);
        placeChestLoot(level,new BlockPos(x+10,floorY+1,z+39));
    }



    /**
     * Adds keycard doors and one-time loot to the three existing rooms.
     * The existing room shells are left intact; only their doorway blocks and chests are updated.
     */
    private static void ensureMetroAccessRooms(ServerLevel level, ChunkPos chunk) {
        int x = chunk.getMinBlockX();
        int z = chunk.getMinBlockZ();
        int floorY = findMetroFloor(level, chunk);

        // Only touch this known metro layout.
        if (!level.getBlockState(new BlockPos(x + 33, floorY - 1, z + 37)).is(Blocks.LIME_CONCRETE)) {
            return;
        }

        var wall = Blocks.DEEPSLATE_BRICKS.defaultBlockState();

        // Blue room: existing left/nearest room. Close the old 4-wide opening around a 1-wide door.
        fill(level, x + 9, floorY + 1, z + 36, x + 12, floorY + 4, z + 36, wall);
        placeAccessDoor(level, new BlockPos(x + 10, floorY + 1, z + 36), ModBlocks.BLUE_ACCESS_DOOR.get());

        // Yellow room: existing middle room.
        fill(level, x + 24, floorY + 1, z + 36, x + 27, floorY + 4, z + 36, wall);
        placeAccessDoor(level, new BlockPos(x + 25, floorY + 1, z + 36), ModBlocks.YELLOW_ACCESS_DOOR.get());

        // Red room: existing large green-floored vault.
        fill(level, x + 35, floorY + 1, z + 36, x + 38, floorY + 4, z + 36, wall);
        placeAccessDoor(level, new BlockPos(x + 36, floorY + 1, z + 36), ModBlocks.RED_ACCESS_DOOR.get());

        // Prevent entering the red vault through its old side connection.
        fill(level, x + 32, floorY + 1, z + 39, x + 32, floorY + 4, z + 41, wall);

        // First key: blue card in a new, accessible supply chest in the main station hall.
        BlockPos supplyChestPos = new BlockPos(x + 8, floorY + 1, z + 30);
        if (!level.getBlockState(supplyChestPos).is(Blocks.CHEST)) {
            level.setBlock(supplyChestPos, Blocks.CHEST.defaultBlockState(), 3);
        }
        if (level.getBlockEntity(supplyChestPos) instanceof ChestBlockEntity chest
                && !chest.getPersistentData().getBoolean(BLUE_CARD_CACHE_MARKER)) {
            setMetroLootIfRolled(chest, level.random, 65, new ItemStack(Items.IRON_INGOT, 4));
            setMetroLootIfRolled(chest, level.random, 40,
                    new ItemStack(Items.GUNPOWDER, 2 + level.random.nextInt(2)));
            setMetroLootIfRolled(chest, level.random, 50, new ItemStack(ModItems.BANDAGE.get(), 2));
            // Rotten flesh and junk are rare Metro bonus loot; neither replaces normal supplies.
            if (level.random.nextInt(100) < 5) {
                addMetroRottenFleshBonus(chest, level.random);
            }
            if (level.random.nextInt(100) < 5) {
                addMetroJunkBonus(chest, level.random);
            }
            chest.getPersistentData().putBoolean(BLUE_CARD_CACHE_MARKER, true);
            chest.getPersistentData().putBoolean(MAIN_HALL_RANDOM_LOOT_MARKER, true);
            chest.setChanged();
        }
        // One-time pruning for older stations: remove some still-present guaranteed supplies,
        // but never restore items that a player has already taken.
        if (level.getBlockEntity(supplyChestPos) instanceof ChestBlockEntity chest
                && !chest.getPersistentData().getBoolean(MAIN_HALL_RANDOM_LOOT_MARKER)) {
            applyExistingMetroLootChance(chest, level.random, Items.IRON_INGOT, 65);
            applyExistingMetroGunpowderLoot(chest, level.random, 40);
            applyExistingMetroLootChance(chest, level.random, ModItems.BANDAGE.get(), 50);
            chest.getPersistentData().putBoolean(MAIN_HALL_RANDOM_LOOT_MARKER, true);
            chest.setChanged();
        }
        // Colored access cards are intentionally sourced outside the Metro.
        // Keep the existing blue-room supplies, but never place a keycard in its chest.
        BlockPos blueRoomChestPos = new BlockPos(x + 10, floorY + 1, z + 39);
        if (level.getBlockEntity(blueRoomChestPos) instanceof ChestBlockEntity chest
                && !chest.getPersistentData().getBoolean(BLUE_ROOM_LOOT_MARKER)) {
            chest.getPersistentData().putBoolean(BLUE_ROOM_LOOT_MARKER, true);
            chest.setChanged();
        }
        if (level.getBlockEntity(blueRoomChestPos) instanceof ChestBlockEntity chest
                && !chest.getPersistentData().getBoolean(BLUE_ROOM_RANDOM_LOOT_MARKER)) {
            applyExistingMetroLootChance(chest, level.random, Items.IRON_INGOT, 65);
            applyExistingMetroGunpowderLoot(chest, level.random, 40);
            applyExistingMetroLootChance(chest, level.random, Items.BREAD, 55);
            applyExistingMetroLootChance(chest, level.random, Items.IRON_NUGGET, 60);
            applyExistingMetroLootChance(chest, level.random, ModItems.DOSIMETER.get(), 35);
            applyExistingMetroLootChance(chest, level.random, ModItems.ANTIRAD.get(), 45);
            applyExistingMetroLootChance(chest, level.random, ModItems.CHEMICAL_SUIT.get(), 30);
            chest.getPersistentData().putBoolean(BLUE_ROOM_RANDOM_LOOT_MARKER, true);
            chest.setChanged();
        }

        // Yellow room: turn the existing barrel into a loot chest. Colored keycards
        // are deliberately not part of any Metro loot table.
        BlockPos yellowRoomChestPos = new BlockPos(x + 25, floorY + 1, z + 39);
        if (!level.getBlockState(yellowRoomChestPos).is(Blocks.CHEST)) {
            level.setBlock(yellowRoomChestPos, Blocks.CHEST.defaultBlockState(), 3);
        }
        if (level.getBlockEntity(yellowRoomChestPos) instanceof ChestBlockEntity chest
                && !chest.getPersistentData().getBoolean(YELLOW_ROOM_LOOT_MARKER)) {
            setMetroLootIfRolled(chest, level.random, 55, new ItemStack(ModItems.SKS_AMMO.get(), 24));
            setMetroLootIfRolled(chest, level.random, 50, new ItemStack(ModItems.M1_CARBINE_AMMO.get(), 20));
            setMetroLootIfRolled(chest, level.random, 60, new ItemStack(ModItems.MP5_AMMO.get(), 32));
            setMetroLootIfRolled(chest, level.random, 45, new ItemStack(ModItems.MEDKIT.get(), 1));
            setMetroLootIfRolled(chest, level.random, 40, new ItemStack(ModItems.ANTIRAD.get(), 1));
            setMetroLootIfRolled(chest, level.random, 25, new ItemStack(ModItems.RIFLE_SILENCER.get(), 1));
            setMetroLootIfRolled(chest, level.random, 20, new ItemStack(Items.GOLD_INGOT, 4));
            chest.getPersistentData().putBoolean(YELLOW_ROOM_LOOT_MARKER, true);
            chest.getPersistentData().putBoolean(YELLOW_ROOM_RANDOM_LOOT_MARKER, true);
            chest.setChanged();
        }
        if (level.getBlockEntity(yellowRoomChestPos) instanceof ChestBlockEntity chest
                && !chest.getPersistentData().getBoolean(YELLOW_ROOM_RANDOM_LOOT_MARKER)) {
            applyExistingMetroLootChance(chest, level.random, ModItems.SKS_AMMO.get(), 55);
            applyExistingMetroLootChance(chest, level.random, ModItems.M1_CARBINE_AMMO.get(), 50);
            applyExistingMetroLootChance(chest, level.random, ModItems.MP5_AMMO.get(), 60);
            applyExistingMetroLootChance(chest, level.random, ModItems.MEDKIT.get(), 45);
            applyExistingMetroLootChance(chest, level.random, ModItems.ANTIRAD.get(), 40);
            applyExistingMetroLootChance(chest, level.random, ModItems.RIFLE_SILENCER.get(), 25);
            applyExistingMetroLootChance(chest, level.random, Items.GOLD_INGOT, 20);
            chest.getPersistentData().putBoolean(YELLOW_ROOM_RANDOM_LOOT_MARKER, true);
            chest.setChanged();
        }

        // Keep the high-tier VSS cache and rare elite weapon crate in the red vault.
        BlockPos vaultChestPos = new BlockPos(x + 39, floorY, z + 40);
        if (!level.getBlockState(vaultChestPos).is(Blocks.CHEST)) {
            level.setBlock(vaultChestPos, Blocks.CHEST.defaultBlockState(), 3);
        }
        if (level.getBlockEntity(vaultChestPos) instanceof ChestBlockEntity chest) {
            var data = chest.getPersistentData();
            boolean createdVaultLoot = !data.getBoolean(RED_VAULT_LOOT_MARKER);

            if (createdVaultLoot) {
                    setMetroLootIfRolled(chest, level.random, 25, new ItemStack(ModItems.VSS.get()));
                setMetroLootIfRolled(chest, level.random, 65, new ItemStack(ModItems.VSS_AMMO.get(), 24));
                setMetroLootIfRolled(chest, level.random, 40, new ItemStack(ModItems.MP5_ARMOR_PIERCING_AMMO.get(), 16));
                setMetroLootIfRolled(chest, level.random, 60, new ItemStack(ModItems.MEDKIT.get(), 2));
                setMetroLootIfRolled(chest, level.random, 50, new ItemStack(ModItems.ANTIRAD.get(), 2));
                setMetroLootIfRolled(chest, level.random, 35, new ItemStack(ModItems.RIFLE_SILENCER.get()));
                setMetroLootIfRolled(chest, level.random, 45, new ItemStack(ModItems.SKS_AMMO.get(), 16));
                setMetroLootIfRolled(chest, level.random, 45, new ItemStack(ModItems.M1_CARBINE_AMMO.get(), 16));
                data.putBoolean(RED_VAULT_LOOT_MARKER, true);
                data.putBoolean(RED_VAULT_RANDOM_LOOT_MARKER, true);
                chest.setChanged();
            }

            if (!data.getBoolean(RED_VAULT_RANDOM_LOOT_MARKER)) {
                applyExistingMetroLootChance(chest, level.random, ModItems.VSS.get(), 25);
                applyExistingMetroLootChance(chest, level.random, ModItems.VSS_AMMO.get(), 65);
                applyExistingMetroLootChance(chest, level.random, ModItems.MP5_ARMOR_PIERCING_AMMO.get(), 40);
                applyExistingMetroLootChance(chest, level.random, ModItems.MEDKIT.get(), 60);
                applyExistingMetroLootChance(chest, level.random, ModItems.ANTIRAD.get(), 50);
                applyExistingMetroLootChance(chest, level.random, ModItems.RIFLE_SILENCER.get(), 35);
                applyExistingMetroLootChance(chest, level.random, ModItems.SKS_AMMO.get(), 45);
                applyExistingMetroLootChance(chest, level.random, ModItems.M1_CARBINE_AMMO.get(), 45);
                data.putBoolean(RED_VAULT_RANDOM_LOOT_MARKER, true);
                chest.setChanged();
            }

            // Existing unopened vaults get a one-time migration roll. Completely
            // emptied chests are treated as already looted and are never refilled.
            if (!data.getBoolean(RED_VAULT_ELITE_CRATE_MARKER)) {
                boolean alreadyHasEliteCrate = false;
                for (int slot = 0; slot < chest.getContainerSize(); slot++) {
                    if (chest.getItem(slot).is(ModItems.ELITE_WEAPON_CRATE.get())) {
                        alreadyHasEliteCrate = true;
                        break;
                    }
                }

                if (!alreadyHasEliteCrate && (createdVaultLoot || !chest.isEmpty())
                        && level.random.nextInt(100) < 60) {
                    addMetroLootToRandomFreeSlot(chest,
                            new ItemStack(ModItems.ELITE_WEAPON_CRATE.get()), level.random);
                }

                data.putBoolean(RED_VAULT_ELITE_CRATE_MARKER, true);
                chest.setChanged();
            }
        }

        // Remove any colored Metro keycards left in old station containers.
        // Military keycards are separate and are not touched.
        removeMetroKeycards(level, supplyChestPos);
        removeMetroKeycards(level, blueRoomChestPos);
        removeMetroKeycards(level, yellowRoomChestPos);
        removeMetroKeycards(level, vaultChestPos);
    }

    private static void removeMetroKeycards(ServerLevel level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof ChestBlockEntity chest)
                || chest.getPersistentData().getBoolean(METRO_KEYCARD_CLEANUP_MARKER)) {
            return;
        }

        for (int slot = 0; slot < chest.getContainerSize(); slot++) {
            ItemStack stack = chest.getItem(slot);
            if (stack.is(ModItems.BLUE_KEYCARD.get())
                    || stack.is(ModItems.YELLOW_KEYCARD.get())
                    || stack.is(ModItems.RED_KEYCARD.get())) {
                chest.setItem(slot, ItemStack.EMPTY);
            }
        }

        chest.getPersistentData().putBoolean(METRO_KEYCARD_CLEANUP_MARKER, true);
        // Persist the migration marker even when the chest contained no old keycards.
        chest.setChanged();
    }

    private static void placeAccessDoor(ServerLevel level, BlockPos lowerPos, DoorBlock door) {
        BlockState lower = door.defaultBlockState()
                .setValue(DoorBlock.FACING, Direction.NORTH)
                .setValue(DoorBlock.HINGE, DoorHingeSide.LEFT)
                .setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER)
                .setValue(DoorBlock.OPEN, false)
                .setValue(DoorBlock.POWERED, false);
        BlockState upper = lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER);
        level.setBlock(lowerPos, lower, 2);
        level.setBlock(lowerPos.above(), upper, 3);
    }

    private static void buildCarriage(ServerLevel level,int x,int floorY,int z) {
        fill(level,x,floorY+1,z,x+9,floorY+4,z+5,Blocks.IRON_BLOCK.defaultBlockState());
        fill(level,x+1,floorY+2,z+1,x+8,floorY+3,z+4,Blocks.AIR.defaultBlockState());
        fill(level,x+2,floorY+3,z,x+7,floorY+3,z,Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState());
        fill(level,x+2,floorY+3,z+5,x+7,floorY+3,z+5,Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState());
        for(int sx=x+2;sx<=x+7;sx+=3) {
            level.setBlock(new BlockPos(sx,floorY+1,z+2),Blocks.GRAY_CARPET.defaultBlockState(),3);
            level.setBlock(new BlockPos(sx,floorY+1,z+3),Blocks.GRAY_CARPET.defaultBlockState(),3);
        }
    }
    private static void buildRoom(ServerLevel level,int x1,int y1,int z1,int x2,int y2,int z2) {
        fill(level,x1,y1,z1,x2,y1,z2,Blocks.POLISHED_ANDESITE.defaultBlockState());
        fill(level,x1,y2,z1,x2,y2,z2,Blocks.GRAY_CONCRETE.defaultBlockState());
        fill(level,x1,y1+1,z1,x2,y2-1,z2,Blocks.DEEPSLATE_BRICKS.defaultBlockState());
        fill(level,x1+1,y1+1,z1+1,x2-1,y2-1,z2-1,Blocks.AIR.defaultBlockState());
    }
    private static void placeChestLoot(ServerLevel level,BlockPos pos) {
        if(level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
            setMetroLootIfRolled(chest, level.random, 65, new ItemStack(Items.IRON_INGOT, 5));
            setMetroLootIfRolled(chest, level.random, 40,
                    new ItemStack(Items.GUNPOWDER, 2 + level.random.nextInt(2)));
            setMetroLootIfRolled(chest, level.random, 55, new ItemStack(Items.BREAD, 3));
            setMetroLootIfRolled(chest, level.random, 60, new ItemStack(Items.IRON_NUGGET, 12));
            setMetroLootIfRolled(chest, level.random, 35, new ItemStack(ModItems.DOSIMETER.get()));
            setMetroLootIfRolled(chest, level.random, 45, new ItemStack(ModItems.ANTIRAD.get(), 2));
            setMetroLootIfRolled(chest, level.random, 30, new ItemStack(ModItems.CHEMICAL_SUIT.get()));
            chest.getPersistentData().putBoolean(BLUE_ROOM_RANDOM_LOOT_MARKER, true);
            chest.setChanged();
        }
    }

    /** Adds 1-3 low-value junk items as individual stacks. */
    private static void addMetroJunkBonus(ChestBlockEntity chest,
                                          net.minecraft.util.RandomSource random) {
        int roll = random.nextInt(100);
        int count = roll < 70 ? 1 : (roll < 95 ? 2 : 3);
        Item[] junk = {Items.STRING, Items.STICK, Items.FEATHER, Items.BOWL, Items.FLINT};
        for (int i = 0; i < count; i++) {
            addMetroLootToRandomFreeSlot(chest, new ItemStack(junk[random.nextInt(junk.length)], 1), random);
        }
        chest.setChanged();
    }

    private static void addMetroRottenFleshBonus(ChestBlockEntity chest,
                                                  net.minecraft.util.RandomSource random) {
        int roll = random.nextInt(100);
        int count = roll < 70 ? 1 : (roll < 95 ? 2 : 3);
        for (int i = 0; i < count; i++) {
            addMetroLootToRandomFreeSlot(chest, new ItemStack(Items.ROTTEN_FLESH, 1), random);
        }
        chest.setChanged();
    }

    private static void setMetroLootIfRolled(ChestBlockEntity chest,
                                              net.minecraft.util.RandomSource random,
                                              int chance, ItemStack stack) {
        if (random.nextInt(100) < chance) {
            if (WeaponDurability.isWeapon(stack)) {
                WeaponDurability.initializeLootCondition(stack, random);
            }
            addMetroLootToRandomFreeSlot(chest, stack, random);
        }
    }

    /** Keeps metal resources one per slot; ordinary Metro loot remains normally stacked. */
    private static void addMetroLootToRandomFreeSlot(ChestBlockEntity chest, ItemStack stack,
                                                      net.minecraft.util.RandomSource random) {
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

    /**
     * One-time migration for existing stations: remove some of the old guaranteed items
     * without adding anything back or disturbing keycards and unrelated player items.
     */
    private static void applyExistingMetroGunpowderLoot(ChestBlockEntity chest,
                                                          net.minecraft.util.RandomSource random,
                                                          int chance) {
        for (int slot = 0; slot < chest.getContainerSize(); slot++) {
            ItemStack stack = chest.getItem(slot);
            if (stack.isEmpty() || !stack.is(Items.GUNPOWDER)) continue;
            if (random.nextInt(100) >= chance) {
                chest.setItem(slot, ItemStack.EMPTY);
            } else if (stack.getCount() > 3) {
                stack.setCount(2 + random.nextInt(2));
            }
        }
    }

    private static void applyExistingMetroLootChance(ChestBlockEntity chest,
                                                      net.minecraft.util.RandomSource random,
                                                      net.minecraft.world.item.Item item,
                                                      int chance) {
        for (int slot = 0; slot < chest.getContainerSize(); slot++) {
            ItemStack stack = chest.getItem(slot);
            if (!stack.isEmpty() && stack.is(item)) {
                if (random.nextInt(100) >= chance) {
                    chest.setItem(slot, ItemStack.EMPTY);
                } else if (WeaponDurability.isWeapon(stack)) {
                    WeaponDurability.initializeLootCondition(stack, random);
                }
            }
        }
    }
    private static void fill(ServerLevel level,int x1,int y1,int z1,int x2,int y2,int z2,
                             net.minecraft.world.level.block.state.BlockState state) {
        for(int x=Math.min(x1,x2);x<=Math.max(x1,x2);x++)
            for(int y=Math.min(y1,y2);y<=Math.max(y1,y2);y++)
                for(int z=Math.min(z1,z2);z<=Math.max(z1,z2);z++) level.setBlock(new BlockPos(x,y,z),state,3);
    }

    private static BlockPos findMetroMarker(Player player) {
        if (!(player.level() instanceof ServerLevel level)) return null;
        ChunkPos here=player.chunkPosition();
        for(int dx=-3;dx<=3;dx++) for(int dz=-3;dz<=3;dz++) {
            int bx=(here.x+dx)*16+2,bz=(here.z+dz)*16+2;
            for(int y=level.getMinBuildHeight();y<level.getMaxBuildHeight();y++) {
                BlockPos p=new BlockPos(bx,y,bz);
                if(level.getBlockState(p).is(Blocks.LODESTONE)) {
                    int px=player.blockPosition().getX(),pz=player.blockPosition().getZ();
                    if(px>=bx-2&&px<=bx+45&&pz>=bz-2&&pz<=bz+43) return p;
                }
            }
        }
        return null;
    }

    /**
     * The metro is a deliberately dangerous indoor location: small groups enter
     * the station every three seconds, regardless of daylight or block light.
     * Spawns are restricted to the actual station rooms and platform, never the surface.
     */
    @SubscribeEvent
    public static void spawnMetroZombies(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % 60L != 0L) {
            return;
        }

        for (ServerLevel level : event.getServer().getAllLevels()) {
            if (level.dimension() != Level.OVERWORLD
                    || level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL
                    || !level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING)) {
                continue;
            }

            // Do not multiply the spawn rate when several players share one station.
            java.util.Set<Long> handledMetros = new java.util.HashSet<>();
            for (Player player : level.players()) {
                if (player.isSpectator()) {
                    continue;
                }

                BlockPos marker = findMetroMarker(player);
                if (marker == null
                        || player.getY() < marker.getY() - 2
                        || player.getY() > marker.getY() + 8
                        || !handledMetros.add(marker.asLong())) {
                    continue;
                }

                AABB stationBounds = new AABB(
                        marker.getX() - 2, marker.getY() - 2, marker.getZ() - 2,
                        marker.getX() + 46, marker.getY() + 9, marker.getZ() + 44);
                int existing = level.getEntitiesOfClass(
                        net.minecraft.world.entity.monster.Zombie.class, stationBounds).size();
                if (existing >= 18) {
                    continue;
                }

                int groupSize = Math.min(1 + level.random.nextInt(2), 18 - existing);
                for (int i = 0; i < groupSize; i++) {
                    for (int attempt = 0; attempt < 64; attempt++) {
                        int spawnX;
                        int spawnY;
                        int spawnZ;
                        int zone = level.random.nextInt(10);

                        if (zone < 6) {
                            // Main platform and hall.
                            spawnX = marker.getX() + 3 + level.random.nextInt(38);
                            spawnY = marker.getY() + 1;
                            spawnZ = marker.getZ() + 11 + level.random.nextInt(21);
                        } else if (zone == 6) {
                            // First side room.
                            spawnX = marker.getX() + 3 + level.random.nextInt(13);
                            spawnY = marker.getY() + 1;
                            spawnZ = marker.getZ() + 34 + level.random.nextInt(9);
                        } else if (zone == 7) {
                            // Second side room.
                            spawnX = marker.getX() + 18 + level.random.nextInt(12);
                            spawnY = marker.getY() + 1;
                            spawnZ = marker.getZ() + 34 + level.random.nextInt(9);
                        } else {
                            // Lower access chamber.
                            spawnX = marker.getX() + 30 + level.random.nextInt(13);
                            spawnY = marker.getY();
                            spawnZ = marker.getZ() + 34 + level.random.nextInt(9);
                        }

                        BlockPos spawnPos = new BlockPos(spawnX, spawnY, spawnZ);
                        if (!level.hasChunkAt(spawnPos)
                                || !level.getBlockState(spawnPos).isAir()
                                || !level.getBlockState(spawnPos.above()).isAir()
                                || !level.getBlockState(spawnPos.below()).isSolid()) {
                            continue;
                        }

                        double distanceSqr = player.distanceToSqr(
                                spawnX + 0.5D, spawnY, spawnZ + 0.5D);
                        if (distanceSqr < 36.0D || distanceSqr > 625.0D) {
                            continue;
                        }

                        net.minecraft.world.entity.monster.Zombie zombie =
                                net.minecraft.world.entity.EntityType.ZOMBIE.create(level);
                        if (zombie == null) {
                            break;
                        }
                        zombie.moveTo(spawnX + 0.5D, spawnY, spawnZ + 0.5D,
                                level.random.nextFloat() * 360.0F, 0.0F);
                        if (!level.noCollision(zombie) || player.hasLineOfSight(zombie)) {
                            zombie.discard();
                            continue;
                        }

                        zombie.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos),
                                net.minecraft.world.entity.MobSpawnType.EVENT, null, null);
                        if (level.addFreshEntity(zombie)) {
                            break;
                        }
                        zombie.discard();
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void applyMetroRadiation(TickEvent.PlayerTickEvent event) {
        if(event.phase!=TickEvent.Phase.END||event.player.level().isClientSide) return;
        Player player=event.player;
        if(player.tickCount%20!=0) return;
        boolean inMetro=findMetroMarker(player)!=null;
        boolean wasInside=player.getPersistentData().getBoolean(METRO_INSIDE);
        if(inMetro&&!wasInside) {
            player.level().playSound(null,player.blockPosition(),SoundEvents.IRON_DOOR_CLOSE,SoundSource.AMBIENT,1.0F,0.65F);
            player.displayClientMessage(Component.literal("§2☢ Радиационный фон обнаружен. Дозиметр рекомендуется держать под рукой."),true);
        }
        if(inMetro&&player.tickCount%200==0) {
            player.level().playSound(null,player.blockPosition(),SoundEvents.IRON_DOOR_CLOSE,SoundSource.AMBIENT,0.55F,0.8F);
        }
        player.getPersistentData().putBoolean(METRO_INSIDE,inMetro);
        int dose=player.getPersistentData().getInt(RADIATION_DOSE);
        if(inMetro) {
            boolean protectedBySuit=player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.CHEMICAL_SUIT.get());
            int exposure=player.getPersistentData().getInt(EXPOSURE_TICKS)+1;
            if(!protectedBySuit||exposure>=4) {
                dose=Math.min(600,dose+1);
                exposure=0;
            }
            player.getPersistentData().putInt(EXPOSURE_TICKS,exposure);
            if(dose>=100) player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,80,0,true,false,true));
            if(dose>=200) player.addEffect(new MobEffectInstance(MobEffects.POISON,80,0,true,false,true));
            if(dose>=400&&player.tickCount%100==0) player.hurt(player.damageSources().magic(),1.0F);
        } else {
            player.getPersistentData().putInt(EXPOSURE_TICKS,0);
            dose=Math.max(0,dose-2);
        }
        player.getPersistentData().putInt(RADIATION_DOSE,dose);
        if(dose==0) player.getPersistentData().remove(RADIATION_DOSE);
    }

    public static int getRadiationDose(Player player) {
        return player.getPersistentData().getInt(RADIATION_DOSE);
    }
    public static void reduceRadiation(Player player,int amount) {
        int dose=Math.max(0,getRadiationDose(player)-amount);
        player.getPersistentData().putInt(RADIATION_DOSE,dose);
        if(dose==0) player.getPersistentData().remove(RADIATION_DOSE);
    }
}
