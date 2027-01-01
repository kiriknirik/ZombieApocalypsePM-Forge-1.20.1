package com.kiriknirik.zombieapocalypsepm.client;

import com.kiriknirik.zombieapocalypsepm.ZombieApocalypsePM;
import com.kiriknirik.zombieapocalypsepm.registry.ModEntities;
import com.kiriknirik.zombieapocalypsepm.registry.ModMenus;
import com.kiriknirik.zombieapocalypsepm.registry.ModItems;
import com.kiriknirik.zombieapocalypsepm.client.screen.RepairWorkbenchScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = ZombieApocalypsePM.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PMClientModEvents {
    public static final KeyMapping RELOAD = new KeyMapping(
            "key.zombieapocalypsepm.reload", GLFW.GLFW_KEY_R, "key.categories.zombieapocalypsepm");
    public static final KeyMapping SWITCH_MODE = new KeyMapping(
            "key.zombieapocalypsepm.switch_mode", GLFW.GLFW_KEY_I, "key.categories.zombieapocalypsepm");

    private PMClientModEvents() {}

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(RELOAD);
        event.register(SWITCH_MODE);
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(ModMenus.REPAIR_WORKBENCH.get(), RepairWorkbenchScreen::new);
            ItemProperties.register(
                    ModItems.MOSBERG_500.get(),
                    new ResourceLocation(ZombieApocalypsePM.MOD_ID, "pump_frame"),
                    (stack, level, entity, seed) -> PMClientEvents.getPumpFrameProperty());
            ItemProperties.register(
                    ModItems.WINCHESTER_1894.get(),
                    new ResourceLocation(ZombieApocalypsePM.MOD_ID, "aiming"),
                    (stack, level, entity, seed) -> PMClientEvents.isAiming()
                            && Minecraft.getInstance().options.getCameraType().isFirstPerson()
                            ? 1.0F : 0.0F);
            ItemProperties.register(
                    ModItems.AK47.get(),
                    new ResourceLocation(ZombieApocalypsePM.MOD_ID, "aiming"),
                    (stack, level, entity, seed) -> PMClientEvents.isAiming()
                            && Minecraft.getInstance().options.getCameraType().isFirstPerson()
                            ? 1.0F : 0.0F);

            ItemProperties.register(
                    ModItems.PM.get(),
                    new ResourceLocation(ZombieApocalypsePM.MOD_ID, "aiming"),
                    (stack, level, entity, seed) -> entity != null
                            && entity == Minecraft.getInstance().player
                            && entity.getMainHandItem().getItem() == ModItems.PM.get()
                            && PMClientEvents.isAiming()
                            && Minecraft.getInstance().options.getCameraType().isFirstPerson()
                            ? 1.0F : 0.0F);

            ItemProperties.register(
                    ModItems.SAIGA_12.get(),
                    new ResourceLocation(ZombieApocalypsePM.MOD_ID, "aiming"),
                    (stack, level, entity, seed) -> entity != null
                            && entity == Minecraft.getInstance().player
                            && entity.getMainHandItem().getItem() == ModItems.SAIGA_12.get()
                            && PMClientEvents.isAiming()
                            && Minecraft.getInstance().options.getCameraType().isFirstPerson()
                            ? 1.0F : 0.0F);
            
            ItemProperties.register(
                    ModItems.NAGANT_M1895.get(),
                    new ResourceLocation(ZombieApocalypsePM.MOD_ID, "aiming"),
                    (stack, level, entity, seed) -> entity != null
                            && entity == Minecraft.getInstance().player
                            && entity.getMainHandItem().getItem() == ModItems.NAGANT_M1895.get()
                            && PMClientEvents.isAiming()
                            && Minecraft.getInstance().options.getCameraType().isFirstPerson()
                            ? 1.0F : 0.0F);

            ItemProperties.register(
                    ModItems.BERETTA_92FS.get(),
                    new ResourceLocation(ZombieApocalypsePM.MOD_ID, "aiming"),
                    (stack, level, entity, seed) -> PMClientEvents.getBerettaAimModelProperty(entity));

            ItemProperties.register(
                    ModItems.GLOCK_17.get(),
                    new ResourceLocation(ZombieApocalypsePM.MOD_ID, "aiming"),
                    (stack, level, entity, seed) ->
                            PMClientEvents.getNewWeaponAimModelProperty(entity, ModItems.GLOCK_17.get()));

            ItemProperties.register(
                    ModItems.MP5.get(),
                    new ResourceLocation(ZombieApocalypsePM.MOD_ID, "aiming"),
                    (stack, level, entity, seed) ->
                            PMClientEvents.getNewWeaponAimModelProperty(entity, ModItems.MP5.get()));

            ItemProperties.register(
                    ModItems.APS.get(),
                    new ResourceLocation(ZombieApocalypsePM.MOD_ID, "aiming"),
                    (stack, level, entity, seed) ->
                            PMClientEvents.getNewWeaponAimModelProperty(entity, ModItems.APS.get()));

            ItemProperties.register(
                    ModItems.P90.get(),
                    new ResourceLocation(ZombieApocalypsePM.MOD_ID, "aiming"),
                    (stack, level, entity, seed) ->
                            PMClientEvents.getNewWeaponAimModelProperty(entity, ModItems.P90.get()));

            ItemProperties.register(
                    ModItems.SKS.get(),
                    new ResourceLocation(ZombieApocalypsePM.MOD_ID, "aiming"),
                    (stack, level, entity, seed) ->
                            PMClientEvents.getNewWeaponAimModelProperty(entity, ModItems.SKS.get()));

            ItemProperties.register(
                    ModItems.VSS.get(),
                    new ResourceLocation(ZombieApocalypsePM.MOD_ID, "aiming"),
                    (stack, level, entity, seed) ->
                            PMClientEvents.getNewWeaponAimModelProperty(entity, ModItems.VSS.get()));

            ItemProperties.register(
                    ModItems.AKSU_74U.get(),
                    new ResourceLocation(ZombieApocalypsePM.MOD_ID, "aiming"),
                    (stack, level, entity, seed) ->
                            PMClientEvents.getNewWeaponAimModelProperty(entity, ModItems.AKSU_74U.get()));

            ItemProperties.register(
                    ModItems.M1_CARBINE.get(),
                    new ResourceLocation(ZombieApocalypsePM.MOD_ID, "aiming"),
                    (stack, level, entity, seed) ->
                            PMClientEvents.getNewWeaponAimModelProperty(entity, ModItems.M1_CARBINE.get()));

            ItemProperties.register(
                    ModItems.MOSBERG_500.get(),
                    new ResourceLocation(ZombieApocalypsePM.MOD_ID, "aiming"),
                    (stack, level, entity, seed) ->
                            PMClientEvents.getNewWeaponAimModelProperty(entity, ModItems.MOSBERG_500.get()));

            ItemProperties.register(
                    ModItems.PP19_BIZON.get(),
                    new ResourceLocation(ZombieApocalypsePM.MOD_ID, "aiming"),
                    (stack, level, entity, seed) -> entity != null
                            && entity == Minecraft.getInstance().player
                            && entity.getMainHandItem().getItem() == stack.getItem()
                            && PMClientEvents.isAiming()
                            && Minecraft.getInstance().options.getCameraType().isFirstPerson()
                            ? 1.0F : 0.0F);

            ItemProperties.register(
                    ModItems.COLT_PYTHON.get(),
                    new ResourceLocation(ZombieApocalypsePM.MOD_ID, "aiming"),
                    (stack, level, entity, seed) -> entity != null
                            && entity == Minecraft.getInstance().player
                            && entity.getMainHandItem().getItem() == ModItems.COLT_PYTHON.get()
                            && PMClientEvents.isAiming()
                            && Minecraft.getInstance().options.getCameraType().isFirstPerson()
                            ? 1.0F : 0.0F);
        });
    }

    @SubscribeEvent
    public static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.THROWN_UTILITY.get(), ThrownItemRenderer::new);
    }
}
