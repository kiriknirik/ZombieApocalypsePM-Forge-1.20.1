package com.kiriknirik.zombieapocalypsepm.client;

import com.kiriknirik.zombieapocalypsepm.ZombieApocalypsePM;
import net.minecraft.client.model.ZombieModel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;

/**
 * Small transparent pixel-art details layered over the vanilla zombie skin.
 * Max health is synchronized to tracking clients, so no custom entity packet is needed.
 */
public final class ZombieVariantTextureLayer extends RenderLayer<Zombie, ZombieModel<Zombie>> {
    private static final ResourceLocation RUNNER = new ResourceLocation(
            ZombieApocalypsePM.MOD_ID, "textures/entity/zombie/runner_overlay.png");
    private static final ResourceLocation ARMORED = new ResourceLocation(
            ZombieApocalypsePM.MOD_ID, "textures/entity/zombie/armored_overlay.png");
    private static final ResourceLocation HEAVY = new ResourceLocation(
            ZombieApocalypsePM.MOD_ID, "textures/entity/zombie/heavy_overlay.png");

    public ZombieVariantTextureLayer(RenderLayerParent<Zombie, ZombieModel<Zombie>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, Zombie zombie,
                      float limbSwing, float limbSwingAmount, float partialTick,
                      float ageInTicks, float netHeadYaw, float headPitch) {
        double maxHealth = zombie.getAttributeValue(Attributes.MAX_HEALTH);
        ResourceLocation texture = maxHealth <= 11.0D ? RUNNER
                : maxHealth >= 50.0D ? HEAVY
                : maxHealth >= 29.0D ? ARMORED : null;
        if (texture == null) return;

        getParentModel().renderToBuffer(poseStack,
                buffer.getBuffer(RenderType.entityCutoutNoCull(texture)),
                packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
    }
}
