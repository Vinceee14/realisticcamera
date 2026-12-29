package com.realisticcamera.mixin;

import com.realisticcamera.client.CameraState;
import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    private float eyeHeight;
    @Shadow
    private float eyeHeightOld;

    /**
     * Vanilla's own position setter. The Vec3 overload is used on purpose: mods that move the camera between
     * coordinate spaces (Sable's sub-levels) hook that one, and a position that is already in world space
     * passes through it untouched.
     */
    @Shadow
    protected abstract void setPosition(Vec3 pos);

    /** After vanilla (and Sable) placed the camera: move it to the face of the animated head. */
    @Inject(method = "setup", at = @At("TAIL"))
    private void realisticcamera$afterSetup(BlockGetter level, Entity entity, boolean detached, boolean mirrored,
                                            float partialTick, CallbackInfo ci) {
        float eye = Mth.lerp(partialTick, this.eyeHeightOld, this.eyeHeight);
        Vec3 pos = CameraState.onCameraSetup((Camera) (Object) this, entity, detached, partialTick, eye);
        if (pos != null) {
            this.setPosition(pos);
        }
    }

    /**
     * Vanilla skips the camera entity in the entity pass unless the camera is "detached" (third person).
     * Reporting detached while we drive the camera makes the local player get rendered.
     */
    @Inject(method = "isDetached", at = @At("HEAD"), cancellable = true)
    private void realisticcamera$detached(CallbackInfoReturnable<Boolean> cir) {
        if (CameraState.isBodyDrawn() && !CameraState.shaderHandCheck) {
            cir.setReturnValue(true);
        }
    }
}
