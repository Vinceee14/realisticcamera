package com.realisticcamera.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.realisticcamera.client.CameraState;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CustomHeadLayer.class)
public abstract class CustomHeadLayerMixin {
    /** Pumpkins, skulls, banners... worn on the head are drawn by this layer. */
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void realisticcamera$hideHeadItem(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                                              LivingEntity entity, float limbSwing, float limbSwingAmount,
                                              float partialTick, float ageInTicks, float netHeadYaw, float headPitch,
                                              CallbackInfo ci) {
        if (CameraState.shouldHideHeadgear(entity)) {
            ci.cancel();
        }
    }
}
