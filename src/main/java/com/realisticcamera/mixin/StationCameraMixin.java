package com.realisticcamera.mixin;

import com.realisticcamera.client.StationEyes;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * First person at Hands-On stations. Diegesis puts its camera back at the very end of Forge's camera angles event;
 * {@code setAnglesInternal} is Forge's own method that takes over the result right after it, before the view is built.
 */
@Mixin(Camera.class)
public abstract class StationCameraMixin {
    @Shadow
    protected abstract void setPosition(double x, double y, double z);

    @Shadow
    protected abstract void setRotation(float yRot, float xRot);

    @Inject(method = "setAnglesInternal", at = @At("TAIL"), remap = false, require = 0)
    private void realisticcamera$stationEyes(float yaw, float pitch, CallbackInfo ci) {
        StationEyes.View view = StationEyes.place((Camera) (Object) this);
        if (view != null) {
            this.setRotation(view.yaw(), view.pitch());
            this.setPosition(view.position().x, view.position().y, view.position().z);
        }
    }
}
