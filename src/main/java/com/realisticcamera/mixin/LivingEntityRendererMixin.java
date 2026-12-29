package com.realisticcamera.mixin;

import com.realisticcamera.client.StationBody;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Draws your own body see-through while the cursor reaches behind it at a Hands-On station (see StationBody). */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @Unique
    private static final String REALISTICCAMERA$RENDER = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/MultiBufferSource;I)V";

    @ModifyArg(method = REALISTICCAMERA$RENDER, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;renderToBuffer("
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V"), index = 4, require = 0)
    private int realisticcamera$fadeBody(int color) {
        float fade = StationBody.drawnFade();
        return fade >= 1.0F ? color : (Math.round((color >>> 24) * fade) << 24) | (color & 0xFFFFFF);
    }

    /** This render type blends and leaves the depth buffer alone, so what is drawn later behind the body still shows. */
    @Inject(method = "getRenderType(Lnet/minecraft/world/entity/LivingEntity;ZZZ)Lnet/minecraft/client/renderer/RenderType;",
            at = @At("RETURN"), cancellable = true, require = 0)
    @SuppressWarnings("unchecked")
    private void realisticcamera$fadedType(LivingEntity entity, boolean visible, boolean translucent, boolean glowing,
                                           CallbackInfoReturnable<RenderType> cir) {
        if (cir.getReturnValue() != null && StationBody.isFaded(entity)) {
            cir.setReturnValue(RenderType.entityNoOutline(((EntityRenderer<Entity>) (Object) this).getTextureLocation(entity)));
        }
    }

    /** Armour, capes and other layers cannot fade, so they are left out: the game skips them for spectators. */
    @Redirect(method = REALISTICCAMERA$RENDER, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;isSpectator()Z"), require = 0)
    private boolean realisticcamera$skipLayers(LivingEntity entity) {
        return StationBody.isFaded(entity) || entity.isSpectator();
    }
}
