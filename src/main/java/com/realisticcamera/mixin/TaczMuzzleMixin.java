package com.realisticcamera.mixin;

import com.realisticcamera.client.CameraState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The same for the muzzle flash: it belongs to the gun in your body's hands, not to a first-person gun nobody sees. */
@Pseudo
@Mixin(targets = {"com.tacz.guns.client.particle.ThirdPersonMuzzleParticleManager",
        "com.tacz.guns.client.particle.MuzzleParticleManager"}, remap = false)
public abstract class TaczMuzzleMixin {
    @Inject(method = "onShoot", at = @At("HEAD"), require = 0, remap = false)
    private static void realisticcamera$begin(CallbackInfo ci) {
        CameraState.beginBodyGun();
    }

    @Inject(method = "onShoot", at = @At("RETURN"), require = 0, remap = false)
    private static void realisticcamera$end(CallbackInfo ci) {
        CameraState.endBodyGun();
    }
}
