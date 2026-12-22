package com.kiriknirik.zombieapocalypsepm.client;

import com.kiriknirik.zombieapocalypsepm.ZombieApocalypsePM;
import com.kiriknirik.zombieapocalypsepm.item.PMItem;
import com.kiriknirik.zombieapocalypsepm.network.ModNetwork;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.client.event.InputEvent;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = ZombieApocalypsePM.MOD_ID, value = Dist.CLIENT)
public final class PMClientEvents {
    private static final KeyMapping RELOAD = new KeyMapping(
            "key.zombieapocalypsepm.reload", GLFW.GLFW_KEY_R, "key.categories.zombieapocalypsepm");
    private static boolean aiming;

    private PMClientEvents() {}

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(RELOAD);
    }

    @SubscribeEvent
    public static void clientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();
        while (RELOAD.consumeClick()) {
            if (minecraft.player != null && minecraft.player.getMainHandItem().getItem() instanceof PMItem) {
                ModNetwork.CHANNEL.sendToServer(new com.kiriknirik.zombieapocalypsepm.network.ReloadPMPacket());
            }
        }
    }

    @SubscribeEvent
    public static void mouseButton(InputEvent.MouseButton.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || !(minecraft.player.getMainHandItem().getItem() instanceof PMItem)) return;
        if (event.getButton() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            aiming = event.getAction() != GLFW.GLFW_RELEASE;
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void computeFov(ViewportEvent.ComputeFov event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (aiming && minecraft.player != null && minecraft.player.getMainHandItem().getItem() instanceof PMItem) {
            event.setFOV(event.getFOV() * 0.72D);
        }
    }

    @SubscribeEvent
    public static void renderOverlay(RenderGuiOverlayEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || !(minecraft.player.getMainHandItem().getItem() instanceof PMItem)) return;
        int ammo = PMItem.getAmmo(minecraft.player.getMainHandItem());
        String label = "ПМ  |  " + ammo + "/5";
        int x = (event.getWindow().getGuiScaledWidth() - minecraft.font.width(label)) / 2;
        int y = event.getWindow().getGuiScaledHeight() - 59;
        event.getGuiGraphics().drawString(minecraft.font, Component.literal(label), x, y, 0xFFFFFF, true);
    }
}
