package com.kiriknirik.zombieapocalypsepm;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.world.BiomeLoadingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ZombieApocalypsePM.MOD_ID)
public final class ZombieWorldEvents {
    private ZombieWorldEvents() {}

    /**
     * Adds extra zombie spawn entries to every loaded biome, including biomes
     * where vanilla's zombie weight is low or absent.
     */
    @SubscribeEvent
    public static void addZombieSpawns(BiomeLoadingEvent event) {
        event.getSpawns().getSpawner(MobCategory.MONSTER)
                .add(new MobSpawnSettings.SpawnerData(EntityType.ZOMBIE, 35, 1, 3));
    }

    /** Keep zombies from remaining on fire in daylight. */
    @SubscribeEvent
    public static void extinguishZombies(LivingEvent.LivingTickEvent event) {
        if (event.getEntity() instanceof Zombie zombie && zombie.isOnFire()) {
            zombie.clearFire();
        }
    }

    /** Safety net: sunlight/fire damage is ignored even if a fire tick slips through. */
    @SubscribeEvent
    public static void blockZombieFireDamage(LivingDamageEvent event) {
        if (event.getEntity() instanceof Zombie && event.getSource().isFire()) {
            event.setCanceled(true);
        }
    }
}
