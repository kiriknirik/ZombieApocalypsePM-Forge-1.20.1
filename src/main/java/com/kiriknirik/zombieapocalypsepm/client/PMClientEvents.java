package com.kiriknirik.zombieapocalypsepm.client;

import com.kiriknirik.zombieapocalypsepm.ZombieApocalypsePM;
import com.kiriknirik.zombieapocalypsepm.item.*;
import com.kiriknirik.zombieapocalypsepm.network.*;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = ZombieApocalypsePM.MOD_ID, value = Dist.CLIENT)
public final class PMClientEvents {
    private static boolean aiming;
    private static int reloadAnimationTicks;
    private static int pumpAnimationTicks;

    private PMClientEvents() {}

    private static boolean weapon(Minecraft minecraft) {
        if (minecraft.player == null) return false;
        var item = minecraft.player.getMainHandItem().getItem();
        return item instanceof PMItem || item instanceof DoubleBarrelItem
                || item instanceof AK47Item || item instanceof AdditionalGunItem;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();

        if (reloadAnimationTicks > 0) reloadAnimationTicks--;
        if (pumpAnimationTicks > 0) pumpAnimationTicks--;
        if (!weapon(minecraft)) aiming = false;

        while (PMClientModEvents.RELOAD.consumeClick()) {
            if (minecraft.player == null || minecraft.screen != null || !weapon(minecraft)) continue;
            ItemStack held = minecraft.player.getMainHandItem();
            if (held.getItem() instanceof AdditionalGunItem gun
                    && gun.getKind() == AdditionalGunItem.Kind.MOSBERG) {
                // Start the pump-action animation on every R press. The client-side
                // NBT can briefly lag behind the server after firing, so do not gate
                // the visual animation on the synchronized "pumped" flag.
                pumpAnimationTicks = 16;
                reloadAnimationTicks = 0;
            } else if (held.getItem() instanceof AdditionalGunItem) {
                reloadAnimationTicks = 14;
            }
            ModNetwork.CHANNEL.sendToServer(new ReloadPMPacket());
        }

        while (PMClientModEvents.SWITCH_MODE.consumeClick()) {
            if (minecraft.player != null && minecraft.screen == null
                    && minecraft.player.getMainHandItem().getItem() instanceof AdditionalGunItem gun
                    && gun.getKind() == AdditionalGunItem.Kind.GLOCK) {
                ModNetwork.CHANNEL.sendToServer(new SwitchFireModePacket());
            }
        }

        if (minecraft.player != null && minecraft.screen == null && minecraft.gameMode != null) {
            var item = minecraft.player.getMainHandItem().getItem();
            boolean automatic = item instanceof AK47Item
                    || (item instanceof AdditionalGunItem gun && gun.getKind() == AdditionalGunItem.Kind.MP5);
            if (automatic && GLFW.glfwGetMouseButton(minecraft.getWindow().getWindow(),
                    GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS) {
                minecraft.gameMode.useItem(minecraft.player, InteractionHand.MAIN_HAND);
            }
        }
    }

    @SubscribeEvent
    public static void mouse(InputEvent.MouseButton.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.screen != null || !weapon(minecraft)) return;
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

    /**
     * First-person weapon animation. The baked 3D model is moved as one object:
     * recoil on every shot, a lowered/tilted reload, and a distinct pump-action
     * motion for the Mossberg 500. Gameplay values and server-side firing stay untouched.
     */
    @SubscribeEvent
    public static void animateWeapon(RenderHandEvent event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) return;

        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof AdditionalGunItem gun)) return;

        var pose = event.getPoseStack();
        float partial = event.getPartialTick();

        if (pumpAnimationTicks > 0 && gun.getKind() == AdditionalGunItem.Kind.MOSBERG) {
            // Visible two-stage pump stroke: pull the weapon back, then drive it
            // forward to its ready position. This is intentionally stronger than
            // ordinary recoil so the shotgun action is easy to see in first person.
            float progress = 1.0F - (pumpAnimationTicks - partial) / 16.0F;
            progress = Math.max(0.0F, Math.min(1.0F, progress));
            float stroke = progress < 0.5F ? progress * 2.0F : (1.0F - progress) * 2.0F;
            float direction = progress < 0.5F ? 1.0F : -1.0F;
            pose.translate(-0.18F * stroke, -0.12F * stroke, 0.14F * stroke);
            pose.mulPose(Axis.ZP.rotationDegrees(-30.0F * stroke * direction));
            pose.mulPose(Axis.XP.rotationDegrees(22.0F * stroke));
            pose.mulPose(Axis.YP.rotationDegrees(12.0F * stroke * direction));
            return;
        }

        if (reloadAnimationTicks > 0) {
            float duration = 14.0F;
            float progress = 1.0F - (reloadAnimationTicks - partial) / duration;
            progress = Math.max(0.0F, Math.min(1.0F, progress));
            float dip = (float) Math.sin(progress * Math.PI);
            float side = (float) Math.sin(progress * Math.PI * 2.0F);
            pose.translate(0.10F * dip, -0.20F * dip, 0.12F * dip);
            pose.mulPose(Axis.ZP.rotationDegrees((gun.getKind() == AdditionalGunItem.Kind.MOSBERG ? 32.0F : 23.0F) * dip));
            pose.mulPose(Axis.XP.rotationDegrees(-18.0F * dip));
            pose.mulPose(Axis.YP.rotationDegrees(7.0F * side));
            return;
        }

        float cooldown = minecraft.player.getCooldowns().getCooldownPercent(stack.getItem(), partial);
        float recoil = (float) Math.sin((1.0F - cooldown) * Math.PI);
        if (recoil <= 0.0F) return;

        float back = gun.getKind() == AdditionalGunItem.Kind.MOSBERG ? 0.13F
                : gun.getKind() == AdditionalGunItem.Kind.MP5 ? 0.075F : 0.055F;
        float kick = gun.getKind() == AdditionalGunItem.Kind.MOSBERG ? 9.0F
                : gun.getKind() == AdditionalGunItem.Kind.MP5 ? 5.5F : 4.0F;
        pose.translate(0.0F, -0.025F * recoil, back * recoil);
        pose.mulPose(Axis.XP.rotationDegrees(-kick * recoil));
        pose.mulPose(Axis.ZP.rotationDegrees((gun.getKind() == AdditionalGunItem.Kind.MOSBERG ? -2.5F : -1.2F) * recoil));
    }

    @SubscribeEvent
    public static void crosshair(RenderGuiOverlayEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (aiming && weapon(minecraft)
                && event.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void fov(ViewportEvent.ComputeFov event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (aiming && weapon(minecraft)) event.setFOV(event.getFOV() * 0.58D);
    }

    @SubscribeEvent
    public static void hideVanillaItemName(RenderGuiOverlayEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (weapon(minecraft)
                && event.getOverlay().id().equals(VanillaGuiOverlay.ITEM_NAME.id())) {
            // The vanilla selected-item title lingers above the hotbar for a few
            // seconds and overlaps the custom weapon ammo/accuracy HUD.
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void overlay(RenderGuiOverlayEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!weapon(minecraft)) return;

        ItemStack stack = minecraft.player.getMainHandItem();
        String label;
        if (stack.getItem() instanceof PMItem) {
            label = "ПМ | " + PMItem.getAmmo(stack) + "/5 | 82%";
        } else if (stack.getItem() instanceof AK47Item) {
            label = "АК-47 | " + AK47Item.getAmmo(stack) + "/30 | 79%";
        } else if (stack.getItem() instanceof DoubleBarrelItem) {
            label = "Двустволка | " + DoubleBarrelItem.getAmmo(stack) + "/2 | 75%";
        } else if (stack.getItem() instanceof AdditionalGunItem gun) {
            String name = gun.getKind() == AdditionalGunItem.Kind.MP5 ? "MP5"
                    : gun.getKind() == AdditionalGunItem.Kind.MOSBERG ? "Mossberg 500" : "Glock 17";
            label = name + " | " + AdditionalGunItem.getAmmo(stack) + "/" + gun.capacity()
                    + " | " + gun.accuracy() + "%";
            if (gun.getKind() == AdditionalGunItem.Kind.GLOCK) {
                label += AdditionalGunItem.isBurst(stack) ? " | ОЧЕРЕДЬ x3" : " | ОДИНОЧНЫЙ";
            }
            if (gun.getKind() == AdditionalGunItem.Kind.MOSBERG && !AdditionalGunItem.isPumped(stack)) {
                label += " | ПЕРЕДЁРНИТЕ (R)";
            }
        } else {
            return;
        }

        int width = event.getWindow().getGuiScaledWidth();
        int height = event.getWindow().getGuiScaledHeight();
        event.getGuiGraphics().drawString(minecraft.font, Component.literal(label),
                (width - minecraft.font.width(label)) / 2, height - 59, 0xFFFFFF, true);

        if (aiming) {
            int x = width / 2;
            int y = height / 2;
            event.getGuiGraphics().fill(x - 5, y, x - 2, y + 1, 0xFFE8E2D0);
            event.getGuiGraphics().fill(x + 2, y, x + 5, y + 1, 0xFFE8E2D0);
            event.getGuiGraphics().fill(x, y - 5, x + 1, y - 2, 0xFFE8E2D0);
            event.getGuiGraphics().fill(x, y + 2, x + 1, y + 5, 0xFFE8E2D0);
        }
    }
}