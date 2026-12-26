package com.realisticcamera.mixin;

import com.realisticcamera.client.CameraState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Iris / Oculus (optional). With a shader pack on they draw the first-person hand themselves, but only if
 * {@code Camera#isDetached()} is false - and Realistic Camera reports true so that your body is drawn. Without this,
 * TACZ guns and items on the Held list are invisible with shaders. During this one check the real value is reported.
 */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.pathways.HandRenderer", remap = false)
public abstract class IrisHandRendererMixin {
    @Inject(method = "canRender", at = @At("HEAD"), require = 0, remap = false)
    private void realisticcamera$beginHandCheck(CallbackInfoReturnable<Boolean> cir) {
        CameraState.shaderHandCheck = true;
    }

    @Inject(method = "canRender", at = @At("RETURN"), require = 0, remap = false)
    private void realisticcamera$endHandCheck(CallbackInfoReturnable<Boolean> cir) {
        CameraState.shaderHandCheck = false;
    }
}
