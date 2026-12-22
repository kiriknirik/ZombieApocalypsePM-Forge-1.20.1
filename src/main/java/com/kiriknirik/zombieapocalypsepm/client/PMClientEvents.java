package com.kiriknirik.zombieapocalypsepm.client;

import com.kiriknirik.zombieapocalypsepm.ZombieApocalypsePM;
import com.kiriknirik.zombieapocalypsepm.item.AK47Item;
import com.kiriknirik.zombieapocalypsepm.item.PMItem;
import com.kiriknirik.zombieapocalypsepm.item.DoubleBarrelItem;
import com.kiriknirik.zombieapocalypsepm.network.ModNetwork;
import com.kiriknirik.zombieapocalypsepm.network.ReloadPMPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = ZombieApocalypsePM.MOD_ID, value = Dist.CLIENT)
public final class PMClientEvents {
    private static boolean aiming;
    private PMClientEvents() {}

    private static boolean isWeapon(Minecraft minecraft) {
        if (minecraft.player == null) return false;
        var item = minecraft.player.getMainHandItem().getItem();
        return item instanceof PMItem || item instanceof DoubleBarrelItem || item instanceof AK47Item;
    }

    @SubscribeEvent
    public static void clientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (!isWeapon(minecraft)) aiming = false;

        while (PMClientModEvents.RELOAD.consumeClick()) {
            if (minecraft.player != null && minecraft.screen == null && isWeapon(minecraft))
                ModNetwork.CHANNEL.sendToServer(new ReloadPMPacket());
        }

        // The AK is fully automatic: hold the left mouse button to keep firing.
        if (minecraft.player != null && minecraft.screen == null && minecraft.gameMode != null
                && minecraft.player.getMainHandItem().getItem() instanceof AK47Item
                && GLFW.glfwGetMouseButton(minecraft.getWindow().getWindow(), GLFW.GLFW_MOUSE_BUTTON_LEFT)
                    == GLFW.GLFW_PRESS) {
            minecraft.gameMode.useItem(minecraft.player, InteractionHand.MAIN_HAND);
        }
    }

    @SubscribeEvent
    public static void mouseButton(InputEvent.MouseButton.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.screen != null || !isWeapon(minecraft)) return;
        if (event.getButton() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            aiming = event.getAction() != GLFW.GLFW_RELEASE;
            event.setCanceled(true);
        } else if (event.getButton() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            event.setCanceled(true);
            if (event.getAction() == GLFW.GLFW_PRESS && minecraft.gameMode != null)
                minecraft.gameMode.useItem(minecraft.player, InteractionHand.MAIN_HAND);
        }
    }

    @SubscribeEvent
    public static void hideVanillaCrosshair(RenderGuiOverlayEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (aiming && isWeapon(minecraft)
                && event.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id()))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void computeFov(ViewportEvent.ComputeFov event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (aiming && isWeapon(minecraft)) event.setFOV(event.getFOV() * 0.58D);
    }

    @SubscribeEvent
    public static void renderOverlay(RenderGuiOverlayEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!isWeapon(minecraft)) return;
        var held = minecraft.player.getMainHandItem();
        String label;
        if (held.getItem() instanceof PMItem)
            label = "ПМ  |  " + PMItem.getAmmo(held) + "/5";
        else if (held.getItem() instanceof AK47Item)
            label = "АК-47  |  " + AK47Item.getAmmo(held) + "/30";
        else
            label = "Двустволка  |  " + DoubleBarrelItem.getAmmo(held) + "/2";
        int width = event.getWindow().getGuiScaledWidth();
        int height = event.getWindow().getGuiScaledHeight();
        int x = (width - minecraft.font.width(label)) / 2;
        event.getGuiGraphics().drawString(minecraft.font, Component.literal(label), x, height - 59, 0xFFFFFF, true);
        if (aiming) {
            int cx = width / 2, cy = height / 2;
            event.getGuiGraphics().fill(cx - 5, cy, cx - 2, cy + 1, 0xFFE8E2D0);
            event.getGuiGraphics().fill(cx + 2, cy, cx + 5, cy + 1, 0xFFE8E2D0);
            event.getGuiGraphics().fill(cx, cy - 5, cx + 1, cy - 2, 0xFFE8E2D0);
            event.getGuiGraphics().fill(cx, cy + 2, cx + 1, cy + 5, 0xFFE8E2D0);
        }
    }
}
