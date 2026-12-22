package com.kiriknirik.zombieapocalypsepm;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ZombieApocalypsePM.MOD_ID)
public final class ZombieWorldEvents {
    private ZombieWorldEvents() {}

    /** Keep zombies from remaining on fire in daylight. */
    @SubscribeEvent
    public static void extinguishZombies(LivingEvent.LivingTickEvent event) {
        if (event.getEntity() instanceof Zombie zombie && zombie.isOnFire()) {
            zombie.clearFire();
        }
    }

    /** Safety net: fire damage is ignored even if a fire tick slips through. */
    @SubscribeEvent
    public static void blockZombieFireDamage(LivingDamageEvent event) {
        if (event.getEntity() instanceof Zombie && event.getSource().is(DamageTypeTags.IS_FIRE)) {
            event.setCanceled(true);
        }
    }
}
