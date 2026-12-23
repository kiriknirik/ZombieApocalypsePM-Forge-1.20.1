package com.kiriknirik.zombieapocalypsepm.registry;

import com.kiriknirik.zombieapocalypsepm.ZombieApocalypsePM;
import com.kiriknirik.zombieapocalypsepm.entity.ThrownUtilityEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ZombieApocalypsePM.MOD_ID);

    public static final RegistryObject<EntityType<ThrownUtilityEntity>> THROWN_UTILITY =
            ENTITY_TYPES.register("thrown_utility", () -> EntityType.Builder
                    .<ThrownUtilityEntity>of(ThrownUtilityEntity::new, MobCategory.MISC)
                    .sized(0.22F, 0.22F)
                    .clientTrackingRange(8)
                    .updateInterval(10)
                    .build("thrown_utility"));

    private ModEntities() {}

    public static void register(IEventBus bus) {
        ENTITY_TYPES.register(bus);
    }
}
