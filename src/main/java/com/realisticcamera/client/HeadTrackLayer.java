package com.realisticcamera.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.player.Player;

/**
 * An invisible render layer on the player renderers. It draws nothing - it only reads where the animated head
 * bone is at the moment layers run, which is after every animation mod has finished posing the model.
 *
 * <p>Epic Fight draws its own armature mesh but copies the pose from / back into the vanilla {@code PlayerModel}
 * and still runs vanilla layers, so this layer works for it as well. Epic Fight additionally "bakes" layers it
 * does not know once with a throw-away PoseStack; {@link CameraState#isAwaitingCapture} rejects those because
 * it only accepts the exact PoseStack that {@code RenderLivingEvent.Pre} handed us.</p>
 */
public final class HeadTrackLayer extends RenderLayer<Player, EntityModel<Player>> {
    public HeadTrackLayer(RenderLayerParent<Player, EntityModel<Player>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, Player player,
                       float limbSwing, float limbSwingAmount, float partialTick,
                       float ageInTicks, float netHeadYaw, float headPitch) {
        if (!(player instanceof LocalPlayer) || !CameraState.isAwaitingCapture(poseStack)) {
            return;
        }
        if (getParentModel() instanceof HumanoidModel<?> humanoid) {
            CameraState.capture(poseStack, humanoid.head, player, partialTick);
        }
    }
}
