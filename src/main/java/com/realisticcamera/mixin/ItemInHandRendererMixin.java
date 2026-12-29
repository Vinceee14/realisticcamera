package com.realisticcamera.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.realisticcamera.client.CameraState;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Second line of defence behind ItemInHandLayerMixin: a mod that replaces the vanilla held-item layer still draws the item
 * through this method, and a gun (or an item on the Held list) must not be in the body's hand and in first person at once.
 */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
    @Inject(method = "renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void realisticcamera$notInBothHands(LivingEntity entity, ItemStack stack, ItemDisplayContext context, boolean leftHand,
                                                PoseStack poseStack, MultiBufferSource buffer, int packedLight, CallbackInfo ci) {
        boolean onBody = context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        if (onBody && CameraState.hideThirdPersonItem(entity, leftHand ? HumanoidArm.LEFT : HumanoidArm.RIGHT)) {
            ci.cancel();
        }
    }
}
