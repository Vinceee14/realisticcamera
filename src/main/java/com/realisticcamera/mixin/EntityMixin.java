package com.realisticcamera.mixin;

import com.realisticcamera.client.CameraState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** While the game works out what the crosshair points at, your eyes are where the camera is (see GameRendererMixin). */
@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "getEyePosition(F)Lnet/minecraft/world/phys/Vec3;", at = @At("RETURN"), cancellable = true, require = 0)
    private void realisticcamera$aimFromCamera(float partialTick, CallbackInfoReturnable<Vec3> cir) {
        if (CameraState.isAiming((Entity) (Object) this)) {
            cir.setReturnValue(cir.getReturnValue().add(CameraState.aimOffset()));
        }
    }
}
