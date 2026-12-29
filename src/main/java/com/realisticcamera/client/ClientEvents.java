package com.realisticcamera.client;

import com.realisticcamera.client.compat.Compat;
import com.realisticcamera.client.gui.RCConfigScreen;
import com.realisticcamera.config.RCConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;

/** Game-bus (gameplay / render) events; registered with {@code NeoForge.EVENT_BUS.register(ClientEvents.class)}. */
public final class ClientEvents {
    private ClientEvents() {
    }

    /**
     * HIGH priority so we run before Epic Fight (which renders its own player mesh from this event and reads the
     * vanilla model's part visibility while doing so).
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRenderLivingPre(RenderLivingEvent.Pre<?, ?> event) {
        StationBody.endDraw();
        CameraState.reportingThirdPerson = false; // in case our own render was cancelled and never reached Post
        if (!CameraState.worldPass || event.getEntity() != Minecraft.getInstance().player) {
            return;
        }
        if (Compat.isShadowPass()) {
            CameraState.restoreParts(); // your shadow shows the whole body, head included
        } else {
            CameraState.beginPlayerRender(event.getPoseStack());
            StationBody.beginDraw(event.getPoseStack(), event.getEntity(), event.getPartialTick());
            CameraState.hideParts(event.getRenderer().getModel());
        }
        CameraState.reportingThirdPerson = RCConfig.REPORT_THIRD_PERSON.get() || CameraState.isBodyGun();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderLivingPost(RenderLivingEvent.Post<?, ?> event) {
        if (event.getEntity() == Minecraft.getInstance().player) {
            StationBody.endDraw();
            CameraState.restoreParts();
        }
    }

    /**
     * Your own hands would float in front of the face; the arms are already part of the body model.
     * Exceptions: a TACZ gun (its first-person model) and items on the "held the vanilla way" list are left to
     * vanilla's first-person renderer, and the matching body arm / third-person item is hidden instead.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderHand(RenderHandEvent event) {
        CameraState.reportingThirdPerson = false;
        if (CameraState.active && !CameraState.drawsVanillaHand(event.getHand())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (!CameraState.hasRotationDelta()) {
            return;
        }
        float k = RCConfig.ROTATION_INFLUENCE.get().floatValue();
        event.setYaw(event.getYaw() + CameraState.deltaYaw() * k);
        event.setPitch(event.getPitch() + CameraState.deltaPitch() * k);
        event.setRoll(event.getRoll() + CameraState.deltaRoll() * k);
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            // Entities are drawn without the view rotation on their PoseStack in this version.
            StationBody.update(new Matrix4f(event.getProjectionMatrix()).mul(event.getModelViewMatrix()));
            CameraState.onLevelRenderEnd();
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        while (ClientSetup.OPEN_MENU.consumeClick()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen == null) {
                mc.setScreen(new RCConfigScreen(null));
            }
        }
        while (ClientSetup.TOGGLE.consumeClick()) {
            boolean enabled = !RCConfig.ENABLED.get();
            RCConfig.ENABLED.set(enabled);
            RCConfig.ENABLED.save();
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null) {
                player.displayClientMessage(Component.translatable(
                        enabled ? "message.realisticcamera.enabled" : "message.realisticcamera.disabled"), true);
            }
        }
    }
}
