package com.realisticcamera.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.realisticcamera.client.CameraState;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The items in your hands are drawn here in third person. When an item is shown by vanilla's first-person hand
 * instead (TACZ guns, items on the vanilla-held list), the body must not draw it a second time.
 */
// The lowest priority runs first at HEAD. TaCZ First to Third (900) draws its own gun there and then cancels the rest, so at the
// default 1000 this never got its turn and the gun was in the body's hand as well as in first person.
@Mixin(value = ItemInHandLayer.class, priority = 500)
public abstract class ItemInHandLayerMixin {
    /** TACZ first-person gun: nothing at all is held in the body's hands (this also skips TACZ's own offhand gun drawing). */
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void realisticcamera$noHeldItems(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                                             LivingEntity entity, float limbSwing, float limbSwingAmount,
                                             float partialTick, float ageInTicks, float netHeadYaw, float headPitch,
                                             CallbackInfo ci) {
        if (CameraState.hideAllThirdPersonItems(entity)) {
            ci.cancel();
        }
    }

    /** Vanilla-held list: only the item in the hand that is shown in first person. */
    @Inject(method = "renderArmWithItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void realisticcamera$noHeldItem(LivingEntity entity, ItemStack stack, ItemDisplayContext context,
                                            HumanoidArm arm, PoseStack poseStack, MultiBufferSource buffer,
                                            int packedLight, CallbackInfo ci) {
        if (CameraState.hideThirdPersonItem(entity, arm)) {
            ci.cancel();
        }
    }
}
