package com.realisticcamera.mixin;

import com.realisticcamera.client.CameraState;
import net.minecraft.client.CameraType;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The opt-in "report third person" setting: only while your own body is being drawn, never for the rest of the game. */
@Mixin(Options.class)
public abstract class OptionsMixin {
    @Inject(method = "getCameraType", at = @At("HEAD"), cancellable = true, require = 0)
    private void realisticcamera$reportThirdPerson(CallbackInfoReturnable<CameraType> cir) {
        if (CameraState.reportingThirdPerson) {
            cir.setReturnValue(CameraType.THIRD_PERSON_BACK);
        }
    }
}
