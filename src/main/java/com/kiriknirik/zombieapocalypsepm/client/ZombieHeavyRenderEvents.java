package com.kiriknirik.zombieapocalypsepm.client;

import com.kiriknirik.zombieapocalypsepm.ZombieApocalypsePM;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client-side visual scaling for the heavy zombie variant. */
@Mod.EventBusSubscriber(modid = ZombieApocalypsePM.MOD_ID, value = Dist.CLIENT)
public final class ZombieHeavyRenderEvents {
    private ZombieHeavyRenderEvents() {}

    @SubscribeEvent
    public static void enlargeHeavyZombie(RenderLivingEvent.Pre<?, ?> event) {
        if (event.getEntity() instanceof Zombie zombie
                && zombie.getPersistentData().getBoolean("ZombieApocalypseHeavy")) {
            event.getPoseStack().scale(1.25F, 1.25F, 1.25F);
        }
    }
}
