package com.kiriknirik.zombieapocalypsepm.client;

import com.kiriknirik.zombieapocalypsepm.ZombieApocalypsePM;
import com.kiriknirik.zombieapocalypsepm.item.PMItem;
import com.kiriknirik.zombieapocalypsepm.network.ModNetwork;
import com.kiriknirik.zombieapocalypsepm.network.ReloadPMPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = ZombieApocalypsePM.MOD_ID, value = Dist.CLIENT)
public final class PMClientEvents {
    private static boolean aiming;

    private PMClientEvents() {}

    @SubscribeEvent
    public static void clientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || !(minecraft.player.getMainHandItem().getItem() instanceof PMItem)) {
            aiming = false;
        }
        while (PMClientModEvents.RELOAD.consumeClick()) {
            if (minecraft.player != null && minecraft.screen == null
                    && minecraft.player.getMainHandItem().getItem() instanceof PMItem) {
                ModNetwork.CHANNEL.sendToServer(new ReloadPMPacket());
            }
        }
    }

    @SubscribeEvent
    public static void mouseButton(InputEvent.MouseButton.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.screen != null
                || !(minecraft.player.getMainHandItem().getItem() instanceof PMItem)) return;

        // Hold right mouse to aim; left mouse fires the pistol.
        if (event.getButton() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            aiming = event.getAction() != GLFW.GLFW_RELEASE;
            event.setCanceled(true);
        } else if (event.getButton() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            event.setCanceled(true);
            if (event.getAction() == GLFW.GLFW_PRESS && minecraft.gameMode != null) {
                minecraft.gameMode.useItem(minecraft.player, InteractionHand.MAIN_HAND);
            }
        }
    }

    @SubscribeEvent
    public static void computeFov(ViewportEvent.ComputeFov event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (aiming && minecraft.player != null
                && minecraft.player.getMainHandItem().getItem() instanceof PMItem) {
            event.setFOV(event.getFOV() * 0.58D);
        }
    }

    @SubscribeEvent
    public static void renderOverlay(RenderGuiOverlayEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || !(minecraft.player.getMainHandItem().getItem() instanceof PMItem)) return;
        int ammo = PMItem.getAmmo(minecraft.player.getMainHandItem());
        String label = "ПМ  |  " + ammo + "/5";
        int width = event.getWindow().getGuiScaledWidth();
        int height = event.getWindow().getGuiScaledHeight();
        int x = (width - minecraft.font.width(label)) / 2;
        int y = height - 59;
        event.getGuiGraphics().drawString(minecraft.font, Component.literal(label), x, y, 0xFFFFFF, true);

        if (aiming) {
            int cx = width / 2;
            int cy = height / 2;
            // Small, unobtrusive pixel reticle.
            event.getGuiGraphics().fill(cx - 5, cy, cx - 2, cy + 1, 0xFFE8E2D0);
            event.getGuiGraphics().fill(cx + 2, cy, cx + 5, cy + 1, 0xFFE8E2D0);
            event.getGuiGraphics().fill(cx, cy - 5, cx + 1, cy - 2, 0xFFE8E2D0);
            event.getGuiGraphics().fill(cx, cy + 2, cx + 1, cy + 5, 0xFFE8E2D0);
        }
    }
}
