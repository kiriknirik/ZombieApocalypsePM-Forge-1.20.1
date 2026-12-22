package com.kiriknirik.zombieapocalypsepm;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    private ModEntities() {}
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ZombieApocalypsePM.MOD_ID);

    public static final RegistryObject<EntityType<SettlementGuard>> SETTLEMENT_GUARD =
            ENTITY_TYPES.register("settlement_guard", () -> EntityType.Builder
                    .of(SettlementGuard::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(8)
                    .build("settlement_guard"));

    public static void register(IEventBus bus) {
        ENTITY_TYPES.register(bus);
    }
}
