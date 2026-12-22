package com.kiriknirik.zombieapocalypsepm.client;

import com.kiriknirik.zombieapocalypsepm.ZombieApocalypsePM;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ZombieApocalypsePM.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ZombieVariantRenderEvents {
    private ZombieVariantRenderEvents() {}

    @SubscribeEvent
    public static void addZombieVariantLayer(EntityRenderersEvent.AddLayers event) {
        ZombieRenderer renderer = event.getRenderer(EntityType.ZOMBIE);
        if (renderer != null) {
            renderer.addLayer(new ZombieVariantTextureLayer(renderer));
        }
    }

    /** Make heavy zombies visibly bulkier without changing their gameplay hitbox. */
    @SubscribeEvent
    public static void enlargeHeavyZombie(RenderLivingEvent.Pre<?, ?> event) {
        if (event.getEntity() instanceof Zombie zombie
                && zombie.getPersistentData().getBoolean("ZombieApocalypseHeavy")) {
            event.getPoseStack().scale(1.25F, 1.25F, 1.25F);
        }
    }
}
