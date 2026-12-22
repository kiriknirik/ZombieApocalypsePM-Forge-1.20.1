package com.kiriknirik.zombieapocalypsepm.client;

import com.kiriknirik.zombieapocalypsepm.ModEntities;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.kiriknirik.zombieapocalypsepm.ZombieApocalypsePM;

@Mod.EventBusSubscriber(modid = ZombieApocalypsePM.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class GuardRenderers {
    private GuardRenderers() {}
    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.SETTLEMENT_GUARD.get(), ZombieRenderer::new);
    }
}
