package com.realisticcamera.mixin;

import com.realisticcamera.client.CameraState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * EMF Compat Core (optional), the library behind Touch'n Motion and the other EMF Compat mods. They all ask this
 * method whether to skip your own body because it is not visible in first person. With Realistic Camera it is
 * visible, so the answer is "no" - the same answer the library gives for the First Person Model mod.
 */
@Pseudo
@Mixin(targets = "strm.emfcompat.core.EMFCompatCore", remap = false)
public abstract class EmfCompatCoreMixin {
    @Inject(method = "isLocalPlayerInFirstPerson", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void realisticcamera$bodyIsVisible(CallbackInfoReturnable<Boolean> cir) {
        if (CameraState.isBodyDrawn()) {
            cir.setReturnValue(false);
        }
    }
}
