package com.realisticcamera.mixin;

import com.realisticcamera.client.StationEyes;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** First person at Hands-On stations. The priority puts this behind Diegesis (2000), which places its camera at the same point. */
@Mixin(value = Camera.class, priority = 2100)
public abstract class StationCameraMixin {
    @Shadow
    protected abstract void setPosition(Vec3 pos);

    @Shadow
    protected abstract void setRotation(float yRot, float xRot);

    @Inject(method = "setup", at = @At("TAIL"))
    private void realisticcamera$stationEyes(BlockGetter level, Entity entity, boolean detached, boolean mirrored,
                                             float partialTick, CallbackInfo ci) {
        StationEyes.View view = StationEyes.place((Camera) (Object) this);
        if (view != null) {
            this.setRotation(view.yaw(), view.pitch());
            this.setPosition(view.position());
        }
    }
}
