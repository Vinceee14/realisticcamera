package com.realisticcamera.mixin;

import com.realisticcamera.client.CameraState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The same for taking the gun out: TaCZ First to Third keeps that animation from starting twice, but only in third person. */
@Pseudo
@Mixin(targets = "com.tacz.guns.client.renderer.item.AnimateGeoItemRenderer$1", remap = false)
public abstract class TaczDrawMixin {
    @Inject(method = "triggerDraw()V", at = @At("HEAD"), require = 0, remap = false)
    private void realisticcamera$begin(CallbackInfo ci) {
        CameraState.beginBodyGun();
    }

    @Inject(method = "triggerDraw()V", at = @At("RETURN"), require = 0, remap = false)
    private void realisticcamera$end(CallbackInfo ci) {
        CameraState.endBodyGun();
    }
}
