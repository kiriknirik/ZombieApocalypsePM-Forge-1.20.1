package com.kiriknirik.zombieapocalypsepm.registry;

import com.kiriknirik.zombieapocalypsepm.ZombieApocalypsePM;
import com.kiriknirik.zombieapocalypsepm.block.LockedMetroDoorBlock;
import com.kiriknirik.zombieapocalypsepm.block.MilitaryAccessDoorBlock;
import com.kiriknirik.zombieapocalypsepm.block.RepairWorkbenchBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    private ModBlocks() {}

    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, ZombieApocalypsePM.MOD_ID);

    public static final RegistryObject<DoorBlock> BLUE_ACCESS_DOOR = BLOCKS.register("blue_access_door",
            () -> new LockedMetroDoorBlock(Block.Properties.copy(Blocks.IRON_DOOR), () -> ModItems.BLUE_KEYCARD.get()));
    public static final RegistryObject<DoorBlock> YELLOW_ACCESS_DOOR = BLOCKS.register("yellow_access_door",
            () -> new LockedMetroDoorBlock(Block.Properties.copy(Blocks.IRON_DOOR), () -> ModItems.YELLOW_KEYCARD.get()));
    public static final RegistryObject<DoorBlock> RED_ACCESS_DOOR = BLOCKS.register("red_access_door",
            () -> new LockedMetroDoorBlock(Block.Properties.copy(Blocks.IRON_DOOR), () -> ModItems.RED_KEYCARD.get()));
    public static final RegistryObject<DoorBlock> MILITARY_ACCESS_DOOR = BLOCKS.register("military_access_door",
            () -> new MilitaryAccessDoorBlock(Block.Properties.copy(Blocks.IRON_DOOR)));
    public static final RegistryObject<RepairWorkbenchBlock> REPAIR_WORKBENCH = BLOCKS.register("repair_workbench",
            () -> new RepairWorkbenchBlock(Block.Properties.copy(Blocks.CRAFTING_TABLE).strength(3.5F)));

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
    }
}
