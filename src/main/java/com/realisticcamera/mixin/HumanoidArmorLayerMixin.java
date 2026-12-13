package com.realisticcamera.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.realisticcamera.client.CameraState;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidArmorLayer.class)
public abstract class HumanoidArmorLayerMixin {
    /**
     * NeoForge adds six animation floats to {@code renderArmorPiece} and keeps the old six-argument method as a
     * deprecated forwarding overload. The long one is what {@code render} calls, so that is the one targeted
     * (by full descriptor, so the short overload is never matched).
     *
     * <p>Your own helmet would sit around the camera, so it is skipped (unless "show headgear" is on).
     * Otherwise remember that this piece belongs to the local player, so armour on hidden body parts can follow them.</p>
     */
    @Inject(method = "renderArmorPiece(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;"
            + "Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;I"
            + "Lnet/minecraft/client/model/HumanoidModel;FFFFFF)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void realisticcamera$begin(PoseStack poseStack, MultiBufferSource buffer, LivingEntity entity,
                                       EquipmentSlot slot, int packedLight, HumanoidModel<?> model,
                                       float limbSwing, float limbSwingAmount, float partialTick,
                                       float ageInTicks, float netHeadYaw, float headPitch,
                                       CallbackInfo ci) {
        if (slot == EquipmentSlot.HEAD && CameraState.shouldHideHeadgear(entity)) {
            ci.cancel();
            return;
        }
        CameraState.beginArmor(entity);
    }

    @Inject(method = "renderArmorPiece(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;"
            + "Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;I"
            + "Lnet/minecraft/client/model/HumanoidModel;FFFFFF)V", at = @At("RETURN"), require = 0)
    private void realisticcamera$end(PoseStack poseStack, MultiBufferSource buffer, LivingEntity entity,
                                     EquipmentSlot slot, int packedLight, HumanoidModel<?> model,
                                     float limbSwing, float limbSwingAmount, float partialTick,
                                     float ageInTicks, float netHeadYaw, float headPitch,
                                     CallbackInfo ci) {
        CameraState.endArmor();
    }

    /** Vanilla has just chosen which armour-model parts belong to this slot; drop the ones whose body part is hidden. */
    @Inject(method = "setPartVisibility", at = @At("TAIL"), require = 0)
    private void realisticcamera$partVisibility(HumanoidModel<?> model, EquipmentSlot slot, CallbackInfo ci) {
        CameraState.applyArmorVisibility(model);
    }
}
