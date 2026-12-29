package com.realisticcamera.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.realisticcamera.client.CameraState;
import com.realisticcamera.client.StationEyes;
import com.realisticcamera.config.RCConfig;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    /** The camera already follows the animated body, so vanilla's view bobbing would be applied on top of it. */
    @Inject(method = "bobView", at = @At("HEAD"), cancellable = true, require = 0)
    private void realisticcamera$noBob(PoseStack poseStack, float partialTick, CallbackInfo ci) {
        if (CameraState.active && RCConfig.DISABLE_VIEW_BOB.get()) {
            ci.cancel();
        }
    }

    /** First person at a Hands-On station: a wider view than the station's, as the camera is much closer to the work. */
    @ModifyVariable(method = "getProjectionMatrix(D)Lorg/joml/Matrix4f;", at = @At("HEAD"), argsOnly = true, require = 0)
    private double realisticcamera$stationFov(double fov) {
        return StationEyes.fov(fov);
    }

    /** Block / entity targeting: start at the camera, so the crosshair selects what it covers. */
    @Inject(method = "pick(F)V", at = @At("HEAD"), require = 0)
    private void realisticcamera$beginAim(float partialTick, CallbackInfo ci) {
        CameraState.beginAim();
    }

    @Inject(method = "pick(F)V", at = @At("RETURN"), require = 0)
    private void realisticcamera$endAim(float partialTick, CallbackInfo ci) {
        CameraState.endAim(partialTick);
    }
}
