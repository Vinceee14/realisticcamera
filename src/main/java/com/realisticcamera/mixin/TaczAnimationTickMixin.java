package com.realisticcamera.mixin;

import com.realisticcamera.client.CameraState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** TACZ moves a gun's animation along either while drawing its first-person gun or, in third person, here. With the gun in
 * your body's hands neither happened, so the gun stood still (and TaCZ First to Third ran out of poses to show). */
@Pseudo
@Mixin(targets = "com.tacz.guns.client.event.TickAnimationEvent", remap = false)
public abstract class TaczAnimationTickMixin {
    @Inject(method = "tickAnimation(Lnet/neoforged/neoforge/client/event/RenderFrameEvent$Post;)V", at = @At("HEAD"), require = 0, remap = false)
    private static void realisticcamera$begin(CallbackInfo ci) {
        CameraState.beginBodyGun();
    }

    @Inject(method = "tickAnimation(Lnet/neoforged/neoforge/client/event/RenderFrameEvent$Post;)V", at = @At("RETURN"), require = 0, remap = false)
    private static void realisticcamera$end(CallbackInfo ci) {
        CameraState.endBodyGun();
    }
}
