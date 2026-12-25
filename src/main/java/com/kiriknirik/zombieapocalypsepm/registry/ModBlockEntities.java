package com.kiriknirik.zombieapocalypsepm.registry;

import com.kiriknirik.zombieapocalypsepm.ZombieApocalypsePM;
import com.kiriknirik.zombieapocalypsepm.block.entity.RepairWorkbenchBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlockEntities {
    private ModBlockEntities() {}

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ZombieApocalypsePM.MOD_ID);

    public static final RegistryObject<BlockEntityType<RepairWorkbenchBlockEntity>> REPAIR_WORKBENCH =
            BLOCK_ENTITIES.register("repair_workbench", () -> BlockEntityType.Builder
                    .of(RepairWorkbenchBlockEntity::new, ModBlocks.REPAIR_WORKBENCH.get()).build(null));

    public static void register(IEventBus bus) {
        BLOCK_ENTITIES.register(bus);
    }
}
