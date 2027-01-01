package com.kiriknirik.zombieapocalypsepm.client;

import com.kiriknirik.zombieapocalypsepm.ZombieApocalypsePM;
import com.kiriknirik.zombieapocalypsepm.item.*;
import com.kiriknirik.zombieapocalypsepm.network.*;
import com.kiriknirik.zombieapocalypsepm.registry.ModItems;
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
    private static float berettaAimPreviousProgress;
    private static float berettaAimProgress;
    private static float newWeaponAimPreviousProgress;
    private static float newWeaponAimProgress;
    private static boolean bleeding;
    private static int bleedingAnimationTicks;
    private static int reloadAnimationTicks;
    private static int pumpAnimationTicks;
    private static int recoilSuppressionTicks;
    private static float previousCooldown;
    private static float cameraRecoilPitch;
    private static float cameraRecoilYaw;
    private static ItemStack trackedWeapon = ItemStack.EMPTY;
    public static boolean isAiming() { return aiming; }

    private static boolean isBerettaMainHandFirstPerson(Minecraft minecraft) {
        return minecraft.player != null
                && minecraft.options.getCameraType().isFirstPerson()
                && minecraft.player.getMainHandItem().getItem() == ModItems.BERETTA_92FS.get();
    }

    public static boolean isBerettaAimModelActive() {
        Minecraft minecraft = Minecraft.getInstance();
        return isBerettaMainHandFirstPerson(minecraft)
                && (aiming || berettaAimProgress > 0.0F);
    }

    public static float getBerettaAimModelProperty(net.minecraft.world.entity.LivingEntity entity) {
        Minecraft minecraft = Minecraft.getInstance();
        return entity != null && entity == minecraft.player && isBerettaAimModelActive()
                ? 1.0F : 0.0F;
    }

    private static boolean isNewWeaponAimItem(net.minecraft.world.item.Item item) {
        return item == ModItems.P90.get()
                || item == ModItems.SKS.get()
                || item == ModItems.VSS.get()
                || item == ModItems.AKSU_74U.get()
                || item == ModItems.MOSBERG_500.get()
                || item == ModItems.M1_CARBINE.get()
                || item == ModItems.GLOCK_17.get()
                || item == ModItems.MP5.get()
                || item == ModItems.APS.get();
    }

    private static boolean isNewWeaponAimMainHandFirstPerson(Minecraft minecraft) {
        return minecraft.player != null
                && minecraft.options.getCameraType().isFirstPerson()
                && isNewWeaponAimItem(minecraft.player.getMainHandItem().getItem());
    }

    private static boolean isNewWeaponAimModelActive(Minecraft minecraft,
                                                       net.minecraft.world.item.Item item) {
        return isNewWeaponAimMainHandFirstPerson(minecraft)
                && minecraft.player.getMainHandItem().getItem() == item
                && (aiming || newWeaponAimProgress > 0.0F);
    }

    public static float getNewWeaponAimModelProperty(
            net.minecraft.world.entity.LivingEntity entity,
            net.minecraft.world.item.Item weaponItem) {
        Minecraft minecraft = Minecraft.getInstance();
        return entity != null && entity == minecraft.player
                && entity.getMainHandItem().getItem() == weaponItem
                && isNewWeaponAimItem(weaponItem)
                && minecraft.options.getCameraType().isFirstPerson()
                && (aiming || newWeaponAimProgress > 0.0F)
                ? 1.0F : 0.0F;
    }

    private static void advanceNewWeaponAimProgress(Minecraft minecraft) {
        newWeaponAimPreviousProgress = newWeaponAimProgress;
        float target = aiming && isNewWeaponAimMainHandFirstPerson(minecraft) ? 1.0F : 0.0F;
        if (target > newWeaponAimProgress) {
            newWeaponAimProgress = Math.min(target, newWeaponAimProgress + 0.2F);
        } else if (target < newWeaponAimProgress) {
            newWeaponAimProgress = Math.max(target, newWeaponAimProgress - 0.2F);
        }
    }

    private static float getNewWeaponAimProgress(float partialTick) {
        float partial = Math.max(0.0F, Math.min(1.0F, partialTick));
        float value = newWeaponAimPreviousProgress
                + (newWeaponAimProgress - newWeaponAimPreviousProgress) * partial;
        return value * value * (3.0F - 2.0F * value);
    }

    private static void advanceBerettaAimProgress(Minecraft minecraft) {
        berettaAimPreviousProgress = berettaAimProgress;
        float target = aiming && isBerettaMainHandFirstPerson(minecraft) ? 1.0F : 0.0F;
        if (target > berettaAimProgress) {
            berettaAimProgress = Math.min(target, berettaAimProgress + 0.2F);
        } else if (target < berettaAimProgress) {
            berettaAimProgress = Math.max(target, berettaAimProgress - 0.2F);
        }
    }

    private static float getBerettaAimProgress(float partialTick) {
        float partial = Math.max(0.0F, Math.min(1.0F, partialTick));
        float value = berettaAimPreviousProgress
                + (berettaAimProgress - berettaAimPreviousProgress) * partial;
        return value * value * (3.0F - 2.0F * value);
    }

    private PMClientEvents() {}

    /** Called only by the clientbound server packet on the client thread. */
    public static void setBleeding(boolean active) {
        bleeding = active;
        if (!active) bleedingAnimationTicks = 0;
    }

    /** Maps the existing 9-tick R-key cycle to the supplied pump model frames. */
    public static float getPumpFrameProperty() {
        if (pumpAnimationTicks <= 0) return 0.0F;
        int elapsedTicks = 9 - pumpAnimationTicks;
        if (elapsedTicks < 2) return 0.0F;
        if (elapsedTicks < 4) return 0.2F;
        if (elapsedTicks < 6) return 0.4F;
        if (elapsedTicks < 8) return 0.2F;
        return 0.0F;
    }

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
        if (minecraft.player == null) {
            setBleeding(false);
        } else if (bleeding) {
            bleedingAnimationTicks++;
        }
        if (reloadAnimationTicks > 0) reloadAnimationTicks--;
        if (pumpAnimationTicks > 0) pumpAnimationTicks--;
        if (recoilSuppressionTicks > 0) recoilSuppressionTicks--;
        if (!weapon(minecraft)) {
            aiming = false;
            previousCooldown = 0.0F;
            trackedWeapon = ItemStack.EMPTY;
            cameraRecoilPitch *= 0.55F;
            cameraRecoilYaw *= 0.55F;
            advanceBerettaAimProgress(minecraft);
            advanceNewWeaponAimProgress(minecraft);
            return;
        }
        advanceBerettaAimProgress(minecraft);
        advanceNewWeaponAimProgress(minecraft);

        ItemStack heldForRecoil = minecraft.player.getMainHandItem();
        if (trackedWeapon.getItem() != heldForRecoil.getItem()) {
            trackedWeapon = heldForRecoil.copy();
            previousCooldown = 0.0F;
        }
        float cooldownProgress = minecraft.player.getCooldowns()
                .getCooldownPercent(heldForRecoil.getItem(), 1.0F);
        if (recoilSuppressionTicks == 0 && cooldownProgress > previousCooldown + 0.35F) {
            float[] kick = recoilFor(heldForRecoil);
            cameraRecoilPitch = Math.min(6.0F, cameraRecoilPitch + kick[0]);
            cameraRecoilYaw = Math.max(-2.4F, Math.min(2.4F,
                    cameraRecoilYaw + (minecraft.player.getRandom().nextFloat() - 0.5F) * kick[1]));
        }
        previousCooldown = cooldownProgress;
        cameraRecoilPitch *= 0.72F;
        cameraRecoilYaw *= 0.68F;
        if (cameraRecoilPitch < 0.015F) cameraRecoilPitch = 0.0F;
        if (Math.abs(cameraRecoilYaw) < 0.015F) cameraRecoilYaw = 0.0F;
        while (PMClientModEvents.RELOAD.consumeClick()) {
            if (minecraft.player == null || minecraft.screen != null || !weapon(minecraft)) continue;
            ItemStack held = minecraft.player.getMainHandItem();
            if (held.getItem() instanceof AdditionalGunItem gun) {
                if (gun.getKind() == AdditionalGunItem.Kind.MOSBERG) {
                    pumpAnimationTicks = 9;
                    recoilSuppressionTicks = 12;
                } else {
                    reloadAnimationTicks = gun.getKind() == AdditionalGunItem.Kind.WINCHESTER ? 16 : 14;
                    recoilSuppressionTicks = 18;
                }
            } else {
                recoilSuppressionTicks = 14;
            }
            ModNetwork.CHANNEL.sendToServer(new ReloadPMPacket());
        }
        while (PMClientModEvents.SWITCH_MODE.consumeClick()) {
            if (minecraft.player != null && minecraft.screen == null
                    && minecraft.player.getMainHandItem().getItem() instanceof AdditionalGunItem gun
                    && gun.getKind() == AdditionalGunItem.Kind.GLOCK)
                ModNetwork.CHANNEL.sendToServer(new SwitchFireModePacket());
        }
        if (minecraft.player != null && minecraft.screen == null && minecraft.gameMode != null) {
            var item = minecraft.player.getMainHandItem().getItem();
            boolean automatic = item instanceof AK47Item
                    || (item instanceof AdditionalGunItem gun && (gun.getKind() == AdditionalGunItem.Kind.BIZON || gun.getKind() == AdditionalGunItem.Kind.MP5
                    || gun.getKind() == AdditionalGunItem.Kind.AKSU || gun.getKind() == AdditionalGunItem.Kind.P90
                    || gun.getKind() == AdditionalGunItem.Kind.APS));
            if (automatic && GLFW.glfwGetMouseButton(minecraft.getWindow().getWindow(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS)
                minecraft.gameMode.useItem(minecraft.player, InteractionHand.MAIN_HAND);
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
            if (event.getAction() == GLFW.GLFW_PRESS && minecraft.gameMode != null)
                minecraft.gameMode.useItem(minecraft.player, InteractionHand.MAIN_HAND);
        }
    }

    @SubscribeEvent
    public static void animateWeapon(RenderHandEvent event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) return;
        net.minecraft.world.item.Item heldItem = event.getItemStack().getItem();
        if (isNewWeaponAimModelActive(minecraft, heldItem)) {
            float aimProgress = getNewWeaponAimProgress(event.getPartialTick());
            var pose = event.getPoseStack();
            pose.last().pose().lerp(new org.joml.Matrix4f(), aimProgress);
            pose.last().normal().lerp(new org.joml.Matrix3f(), aimProgress);

            // Blend from each generated weapon's regular display position into its ADS position.
            float transitionOffset = 1.0F - aimProgress;
            float aimTranslationY = heldItem == ModItems.MP5.get() ? 5.68F : 5.8F;
            float baseTranslationZ = heldItem == ModItems.MP5.get() ? -2.0F : 0.0F;
            pose.translate(8.96F / 16.0F * transitionOffset,
                    (1.5F - aimTranslationY) / 16.0F * transitionOffset,
                    baseTranslationZ / 16.0F * transitionOffset);

            if (reloadAnimationTicks == 0) {
                float breath = 0.0012F * aimProgress;
                float time = minecraft.player.tickCount + event.getPartialTick();
                float kickNow = 0.0F;
                if (recoilSuppressionTicks == 0) {
                    float left = minecraft.player.getCooldowns()
                            .getCooldownPercent(heldItem, event.getPartialTick());
                    if (left > 0.0F) kickNow = left * left;
                }
                float back = heldItem == ModItems.MP5.get() ? 0.016F : 0.022F;
                pose.translate((float) Math.sin(time * 0.045F) * breath,
                        (float) Math.sin(time * 0.09F) * breath,
                        back * kickNow * aimProgress);
            }
            return;
        }
        if (event.getItemStack().getItem() == ModItems.BERETTA_92FS.get()
                && isBerettaAimModelActive()) {
            float aimProgress = getBerettaAimProgress(event.getPartialTick());
            var pose = event.getPoseStack();
            pose.last().pose().lerp(new org.joml.Matrix4f(), aimProgress);
            pose.last().normal().lerp(new org.joml.Matrix3f(), aimProgress);

            // Compensate for the difference between the generated base and ADS display translations.
            // This offset reaches zero at full ADS; beretta_aim.json already contains the final position.
            float transitionOffset = 1.0F - aimProgress;
            pose.translate(8.96F / 16.0F * transitionOffset,
                    (1.6F - 5.205F) / 16.0F * transitionOffset, 0.0F);

            if (reloadAnimationTicks == 0) {
                float breath = 0.0012F * aimProgress;
                float time = minecraft.player.tickCount + event.getPartialTick();
                float kickNow = 0.0F;
                if (recoilSuppressionTicks == 0) {
                    float left = minecraft.player.getCooldowns()
                            .getCooldownPercent(event.getItemStack().getItem(), event.getPartialTick());
                    if (left > 0.0F) kickNow = left * left;
                }
                pose.translate((float) Math.sin(time * 0.045F) * breath,
                        (float) Math.sin(time * 0.09F) * breath,
                        0.022F * kickNow * aimProgress);
            }
            return;
        }
        if (aiming && weapon(minecraft)) {
            event.getPoseStack().last().pose().identity();
            event.getPoseStack().last().normal().identity();
            if (reloadAnimationTicks == 0) {
                // сила эффектов: меняй эти числа
                float breath = 0.0012F;  // дыхание, 0 = выключить
                float kickPower = 1.0F;  // толчок от выстрела, 0 = выключить

                var aimPose = event.getPoseStack();
                var aimItem = event.getItemStack().getItem();
                float time = minecraft.player.tickCount + event.getPartialTick();
                float back = 0.025F;
                if (aimItem instanceof DoubleBarrelItem) back = 0.055F;
                if (aimItem instanceof AdditionalGunItem aimGun) {
                    back = switch (aimGun.getKind()) {
                        case BIZON, P90, MP5 -> 0.016F;
                        case APS, AKSU, GLOCK, BERETTA_92FS -> 0.022F;
                        case COLT_PYTHON, MOSBERG, SAIGA_12 -> 0.055F;
                        default -> 0.035F;
                    };
                }
                float kickNow = 0.0F;
                if (recoilSuppressionTicks == 0) {
                    float left = minecraft.player.getCooldowns().getCooldownPercent(aimItem, event.getPartialTick());
                    if (left > 0.0F) kickNow = left * left;  // резкий толчок и плавный возврат
                }
                // толчок только к себе, поэтому мушка остаётся в центре
                aimPose.translate((float) Math.sin(time * 0.045F) * breath,
                        (float) Math.sin(time * 0.09F) * breath,
                        back * kickPower * kickNow);
                return;
            }
        }
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof AdditionalGunItem gun)) return;
        var pose = event.getPoseStack();
        float partial = event.getPartialTick();
        if (gun.getKind() == AdditionalGunItem.Kind.MOSBERG && pumpAnimationTicks > 0) {
            // The JSON override animates only the pump; keep the rest of the shotgun steady.
            return;
        }
        if (reloadAnimationTicks > 0) {
            float duration = gun.getKind() == AdditionalGunItem.Kind.WINCHESTER ? 16.0F : 14.0F;
            float progress = Math.max(0.0F, Math.min(1.0F, 1.0F - (reloadAnimationTicks - partial) / duration));
            float dip = (float) Math.sin(progress * Math.PI);
            float side = (float) Math.sin(progress * Math.PI * 2.0F);
            pose.translate(0.10F * dip, -0.20F * dip, 0.12F * dip);
            pose.mulPose(Axis.ZP.rotationDegrees((gun.getKind() == AdditionalGunItem.Kind.WINCHESTER ? 30.0F : 23.0F) * dip));
            pose.mulPose(Axis.XP.rotationDegrees(-18.0F * dip));
            pose.mulPose(Axis.YP.rotationDegrees(7.0F * side));
            return;
        }
        float cooldown = minecraft.player.getCooldowns().getCooldownPercent(stack.getItem(), partial);
        float recoil = (float) Math.sin((1.0F - cooldown) * Math.PI);
        if (recoil <= 0.0F) return;
        if (gun.getKind() == AdditionalGunItem.Kind.WINCHESTER) {
            // Distinct, exaggerated lever-action cycle after every shot.
            float cycle = 1.0F - cooldown;
            float lever = (float) Math.sin(cycle * Math.PI);
            float rack = (float) Math.sin(cycle * Math.PI * 2.0F);
            pose.translate(0.015F * lever, -0.075F * lever, 0.16F * lever);
            pose.mulPose(Axis.XP.rotationDegrees(-12.0F * lever));
            pose.mulPose(Axis.ZP.rotationDegrees(13.0F * rack));
            pose.mulPose(Axis.YP.rotationDegrees(-9.0F * rack));
            return;
        }
        float back = gun.getKind() == AdditionalGunItem.Kind.MOSBERG ? 0.13F
                : gun.getKind() == AdditionalGunItem.Kind.MP5 ? 0.075F
                : gun.getKind() == AdditionalGunItem.Kind.SKS ? 0.095F
                : gun.getKind() == AdditionalGunItem.Kind.M1_CARBINE ? 0.085F
                : gun.getKind() == AdditionalGunItem.Kind.APS ? 0.085F : 0.055F;
        float kick = gun.getKind() == AdditionalGunItem.Kind.MOSBERG ? 9.0F
                : gun.getKind() == AdditionalGunItem.Kind.MP5 ? 5.5F
                : gun.getKind() == AdditionalGunItem.Kind.SKS ? 6.8F
                : gun.getKind() == AdditionalGunItem.Kind.M1_CARBINE ? 6.0F
                : gun.getKind() == AdditionalGunItem.Kind.APS ? 5.4F : 4.0F;
        pose.translate(0.0F, -0.025F * recoil, back * recoil);
        pose.mulPose(Axis.XP.rotationDegrees(-kick * recoil));
        pose.mulPose(Axis.ZP.rotationDegrees((gun.getKind() == AdditionalGunItem.Kind.MOSBERG ? -2.5F : -1.2F) * recoil));
    }

    private static float[] recoilFor(ItemStack stack) {
        var item = stack.getItem();
        if (item instanceof AK47Item) return new float[]{0.48F, 0.32F};
        if (item instanceof PMItem) return new float[]{0.48F, 0.28F};
        if (item instanceof DoubleBarrelItem) return new float[]{2.10F, 1.10F};
        if (item instanceof AdditionalGunItem gun) {
            return switch (gun.getKind()) {
                case MP5 -> new float[]{0.34F, 0.24F};
                case MOSBERG -> new float[]{2.25F, 1.15F};
                case GLOCK -> new float[]{0.62F, 0.42F};
                case AKSU -> new float[]{0.82F, 0.58F};
                case P90 -> new float[]{0.30F, 0.22F};
                case VSS -> new float[]{0.72F, 0.38F};
                case M1_CARBINE -> new float[]{0.78F, 0.48F};
                case SKS -> new float[]{0.92F, 0.56F};
                case WINCHESTER -> new float[]{1.12F, 0.62F};
                case NAGANT_M1895 -> new float[]{0.60F, 0.40F};
                case COLT_PYTHON -> new float[]{1.35F, 0.78F};
                case BERETTA_92FS -> new float[]{0.56F, 0.42F};
                case APS -> new float[]{0.78F, 0.52F};
                case BIZON -> new float[]{0.38F, 0.30F};
                case SAIGA_12 -> new float[]{1.75F, 0.92F};
            };
        }
        return new float[]{0.5F, 0.3F};
    }

    @SubscribeEvent
    public static void cameraRecoil(ViewportEvent.ComputeCameraAngles event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || aiming || !weapon(minecraft)) return;
        event.setPitch(event.getPitch() - cameraRecoilPitch);
        event.setYaw(event.getYaw() + cameraRecoilYaw);
    }

    @SubscribeEvent
    public static void crosshair(RenderGuiOverlayEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (aiming && weapon(minecraft) && event.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id()))
            event.setCanceled(true);
    }
    @SubscribeEvent
    public static void fov(ViewportEvent.ComputeFov event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (aiming && weapon(minecraft)) event.setFOV(event.getFOV() * 0.58D);
    }
    @SubscribeEvent
    public static void hideVanillaItemName(RenderGuiOverlayEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (weapon(minecraft) && event.getOverlay().id().equals(VanillaGuiOverlay.ITEM_NAME.id())) event.setCanceled(true);
    }
    /**
     * Draws animated pixel-art blood trails just below the vanilla heart row.
     * The overlay is shown only while the server confirms an active wound.
     */
    @SubscribeEvent
    public static void bleedingHud(RenderGuiOverlayEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!bleeding || minecraft.player == null
                || !event.getOverlay().id().equals(VanillaGuiOverlay.PLAYER_HEALTH.id())) {
            return;
        }

        int screenWidth = event.getWindow().getGuiScaledWidth();
        int screenHeight = event.getWindow().getGuiScaledHeight();
        int heartRowLeft = screenWidth / 2 - 91;
        int dripOriginY = screenHeight - 29;
        float time = bleedingAnimationTicks + event.getPartialTick();
        var graphics = event.getGuiGraphics();

        // Uneven spacing and different animation phases make the streams look organic.
        int[] offsets = {5, 16, 29, 41, 54, 66, 78};
        for (int i = 0; i < offsets.length; i++) {
            int phase = ((int) (time * 0.8F) + i * 5) % 18;
            int drift = phase / 6;
            int length = 2 + (phase % 4);
            int x = heartRowLeft + offsets[i];
            int y = dripOriginY + drift;

            // Dark edge and brighter center give each thin stream a pixel-art outline.
            graphics.fill(x, y, x + 2, y + length, 0xFF74121A);
            graphics.fill(x, y, x + 1, y + Math.max(1, length - 1), 0xFFD12632);
            // A small moving drop separates from the stream, then loops upward.
            if (phase > 8) {
                int dropY = y + length + (phase - 8) / 3;
                if (dropY < screenHeight - 22) {
                    graphics.fill(x, dropY, x + 2, dropY + 2, 0xFFB51D29);
                    graphics.fill(x, dropY + 1, x + 1, dropY + 2, 0xFFE13A42);
                }
            }
        }
    }

    @SubscribeEvent
    public static void overlay(RenderGuiOverlayEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!weapon(minecraft)) return;
        ItemStack stack = minecraft.player.getMainHandItem();
        String label;
        if (stack.getItem() instanceof PMItem) label = "ПМ | " + PMItem.getAmmo(stack) + "/5 | 82%" + (SilencerItem.isInstalled(stack) ? " | С ГЛУШИТЕЛЕМ" : "");
        else if (stack.getItem() instanceof AK47Item) label = "АК-47 | " + AK47Item.getAmmo(stack) + "/30 | 79%" + (SilencerItem.isInstalled(stack) ? " | С ГЛУШИТЕЛЕМ" : "");
        else if (stack.getItem() instanceof DoubleBarrelItem) label = "Двустволка | " + DoubleBarrelItem.getAmmo(stack) + "/2 | 75%";
        else if (stack.getItem() instanceof AdditionalGunItem gun) {
            String name = gun.getKind() == AdditionalGunItem.Kind.MP5 ? "MP5"
                    : gun.getKind() == AdditionalGunItem.Kind.MOSBERG ? "Mossberg 500"
                    : gun.getKind() == AdditionalGunItem.Kind.AKSU ? "АКС-74У"
                    : gun.getKind() == AdditionalGunItem.Kind.P90 ? "P90"
                    : gun.getKind() == AdditionalGunItem.Kind.VSS ? "ВСС Винторез"
                    : gun.getKind() == AdditionalGunItem.Kind.M1_CARBINE ? "Карабин M1"
                    : gun.getKind() == AdditionalGunItem.Kind.WINCHESTER ? "Winchester 1894"
                    : gun.getKind() == AdditionalGunItem.Kind.SKS ? "СКС"
                    : gun.getKind() == AdditionalGunItem.Kind.NAGANT_M1895 ? "Наган М1895"
                    : gun.getKind() == AdditionalGunItem.Kind.COLT_PYTHON ? "Colt Python"
                    : gun.getKind() == AdditionalGunItem.Kind.BERETTA_92FS ? "Beretta 92FS"
                    : gun.getKind() == AdditionalGunItem.Kind.APS ? "АПС"
                    : gun.getKind() == AdditionalGunItem.Kind.BIZON ? "ПП-19 «Бизон»"
                    : gun.getKind() == AdditionalGunItem.Kind.SAIGA_12 ? "Сайга-12" : "Glock 17";
            label = name + " | " + AdditionalGunItem.getAmmo(stack) + "/" + gun.capacity() + " | " + gun.accuracy() + "%";
            if (SilencerItem.isInstalled(stack)) label += " | С ГЛУШИТЕЛЕМ";
            if (gun.getKind() == AdditionalGunItem.Kind.GLOCK)
                label += AdditionalGunItem.isBurst(stack) ? " | ОЧЕРЕДЬ x3" : " | ОДИНОЧНЫЙ";
            if (gun.getKind() == AdditionalGunItem.Kind.APS) label += " | АВТОМАТИЧЕСКИЙ";
            if (gun.getKind() == AdditionalGunItem.Kind.MOSBERG && !AdditionalGunItem.isPumped(stack))
                label += " | ПЕРЕДЁРНИТЕ (R)";
        } else return;
        int width = event.getWindow().getGuiScaledWidth(), height = event.getWindow().getGuiScaledHeight();
        event.getGuiGraphics().drawString(minecraft.font, Component.literal(label),
                (width - minecraft.font.width(label)) / 2, height - 59, 0xFFFFFF, true);
    }
}