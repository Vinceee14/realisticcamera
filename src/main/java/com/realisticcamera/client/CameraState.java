package com.realisticcamera.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.realisticcamera.RealisticCamera;
import com.realisticcamera.client.compat.Compat;
import com.realisticcamera.config.HeldArmMode;
import com.realisticcamera.config.HeldItemRules;
import com.realisticcamera.config.RCConfig;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

/**
 * All of Realistic Camera's per-frame state and maths. Client thread only.
 *
 * <h2>How a frame flows</h2>
 * <ol>
 *   <li>{@code Camera#setup} (mixin tail) calls {@link #onCameraSetup}. It decides whether the realistic
 *       camera drives this frame ({@link #active}) and, if a fresh head pose is known, returns the camera
 *       position at the face.</li>
 *   <li>Because {@link #active} makes {@code Camera#isDetached} return true, vanilla now draws the local
 *       player in the entity pass.</li>
 *   <li>{@code RenderLivingEvent.Pre} ({@link ClientEvents}) records the PoseStack the entity render starts
 *       from (matrix <b>A</b>) and hides the head/hat model parts.</li>
 *   <li>{@link HeadTrackLayer} is a normal {@code RenderLayer} on the player renderer. Layers run with the
 *       PoseStack in model space (matrix <b>B</b>) after the model has been posed - by vanilla, or by
 *       PlayerAnimator / Not Enough Animations / TACZ / Mo' Bends / EMF (all via the PlayerModel), or by Epic
 *       Fight (which re-syncs the PlayerModel from its armature and still runs vanilla layers).</li>
 *   <li>{@code A^-1 * B} is the pure model-to-entity transform, i.e. it contains no camera/view data, so the neck
 *       pivot expressed relative to the entity origin can be reused on the next frame's
 *       {@code Camera#setup}.</li>
 * </ol>
 *
 * <p>Only the neck pivot is taken from the (one frame old) capture. The eye/face offset is applied along the
 * <i>current</i> look vector, so turning the mouse has no lag at all.</p>
 *
 * <h2>Sable (physics sub-levels) and other mods that move or rotate the player render</h2>
 * <p>Nothing here assumes the world axes are the entity's axes. The camera is built from the eye position that
 * {@code Camera#setup} already produced (Sable's smoothed position on a moving ship included) plus the neck
 * pivot, and the pivot is rotated by whatever rotation sat on the PoseStack when the entity render began
 * ({@link #frameRot}, which is Sable's sub-level orientation when you ride a ship). The look / up / left vectors
 * come from the {@code Camera} itself, which Sable has already rotated.</p>
 */
public final class CameraState {
    /** A capture older than this many world frames is treated as missing. */
    private static final int STALE_FRAMES = 3;
    /** Farther than any reach: such a hit is not in world coordinates (Sable keeps its objects' blocks far away). */
    private static final double OTHER_SPACE = 256.0D;
    /** Half the size of the box the camera moves as. Covers the near plane up to a very wide field of view. */
    private static final double CLEARANCE = 0.15D;
    /** Give up (and retry later) if no head pose has arrived after this many active frames. */
    private static final int GIVE_UP_FRAMES = 40;
    private static final long RETRY_AFTER_MS = 5000L;

    /** The realistic camera drives the current frame. Valid from Camera#setup until the next Camera#setup. */
    public static boolean active;
    /** The entity pass of a frame that the realistic camera drives (Camera#setup .. RenderLevelStage AFTER_LEVEL). */
    public static boolean worldPass;
    /** Iris / Oculus is deciding whether to draw the first-person hand: report the real camera state meanwhile. */
    public static boolean shaderHandCheck;
    /** Your own body is being drawn and the "report third person" setting is on (see OptionsMixin). */
    public static boolean reportingThirdPerson;

    // ---- aiming from the camera instead of the vanilla eye position ----
    private static boolean aiming;
    /** Camera position minus vanilla eye position on the last frame, or null to leave aiming alone. */
    private static Vec3 aimOffset;

    private static long frame;
    /** Active frames in a row without a fresh head pose. */
    private static int framesMissing;
    /** Blocks keep the camera far from the face, so it is inside the body: chest and arms are not drawn. */
    private static boolean pushedBack;
    private static long retryAtMs;
    private static boolean loggedGiveUp;

    // ---- captured head data, relative to the entity origin, world-axis aligned ----
    private static boolean haveCapture;
    private static long captureFrame;
    private static final Vector3f neck = new Vector3f();
    /** Rotation of the entity frame in world axes (identity normally; a sub-level's orientation on Sable ships). */
    private static final Quaternionf frameRot = new Quaternionf();
    private static float modelScale = 0.9375F;
    private static float deltaYaw;
    private static float deltaPitch;
    private static float deltaRoll;

    // ---- capture in progress ----
    private static PoseStack pendingStack;
    private static final Matrix4f pendingInverse = new Matrix4f();
    private static final Quaternionf pendingRot = new Quaternionf();

    // ---- items held "the vanilla way" (valid for the whole frame, set in onCameraSetup) ----
    /** A TACZ gun is in the main hand and its own first-person model is used: both arms + all body-held items hidden. */
    private static boolean fpGun;
    /** A TACZ gun is in the main hand and stays in your body's hands (its first-person model is turned off). */
    private static boolean bodyGun;
    /** The Held list's arms setting for that gun; both arms are hidden without one. */
    private static HeldArmMode gunArms = HeldArmMode.BOTH_ARMS;
    /** The main-hand / off-hand item is on the vanilla-held list: drawn by vanilla's first-person hand, its arm hidden. */
    private static HeldArmMode heldMain;
    private static HeldArmMode heldOff;

    // ---- body parts we hid for the current render ----
    /** Bit flags for {@link #hiddenMask}. Each also covers the matching overlay layer (hat, jacket, sleeve, pants). */
    private static final int P_HEAD = 1, P_BODY = 2, P_RARM = 4, P_LARM = 8, P_RLEG = 16, P_LLEG = 32;
    /** Mask bit for each entry of {@link #partsOf}. */
    private static final int[] PART_BIT = {P_HEAD, P_HEAD, P_BODY, P_RARM, P_LARM, P_RLEG, P_LLEG, P_BODY, P_RARM, P_LARM, P_RLEG, P_LLEG};
    private static int hiddenMask;
    private static ModelPart[] hiddenParts;
    private static final boolean[] savedVisible = new boolean[PART_BIT.length];
    /** Armour layers are currently drawing armour for the local player in a realistic-camera frame. */
    private static boolean armorForLocalPlayer;

    private CameraState() {
    }

    // =====================================================================================
    // Activation + camera position (called from CameraMixin)
    // =====================================================================================

    /**
     * @return the camera position to use, or {@code null} to keep vanilla's.
     */
    public static Vec3 onCameraSetup(Camera camera, Entity entity, boolean detached, float partialTick, float eyeHeight) {
        frame++;
        shaderHandCheck = false;
        aiming = false;
        aimOffset = null;
        reportingThirdPerson = false;
        Minecraft mc = Minecraft.getInstance();

        boolean wanted = !detached && shouldBeActive(mc, entity, partialTick);
        if (wanted) {
            framesMissing = hasFreshCapture() ? 0 : framesMissing + 1;
            if (framesMissing > GIVE_UP_FRAMES) {
                retryAtMs = System.currentTimeMillis() + RETRY_AFTER_MS;
                framesMissing = 0;
                wanted = false;
                if (RCConfig.LOG_PROBLEMS.get() && !loggedGiveUp) {
                    loggedGiveUp = true;
                    RealisticCamera.LOGGER.warn("[RealisticCamera] The local player's head pose was never captured, so the camera "
                            + "falls back to vanilla first person (retrying every {} s). Another mod is probably replacing the "
                            + "player renderer without running vanilla render layers.", RETRY_AFTER_MS / 1000L);
                }
            }
        } else {
            framesMissing = 0;
        }

        active = wanted;
        boolean stationBody = !wanted && !detached && canShowBody(mc, entity) && Compat.showBodyAtStation();
        StationBody.setShown(stationBody);
        StationEyes.begin(stationBody && Compat.firstPersonAtStation(), camera);
        worldPass = wanted || stationBody;
        updateHeldModes(wanted ? mc.player : null);
        // A few frames without a new pose are bridged with the last one instead of jumping to the vanilla eyes.
        if (!wanted || !haveCapture || frame - captureFrame > GIVE_UP_FRAMES) {
            return null;
        }
        Vec3 position = computePosition(camera, entity, partialTick, eyeHeight);
        // On a rotated Sable ship the aim is left to Sable.
        if (Math.abs(frameRot.w) > 0.9999F && RCConfig.AIM_FROM_CAMERA.get()) {
            aimOffset = position.subtract(entity.getEyePosition(partialTick));
        }
        return position;
    }

    // =====================================================================================
    // Aiming (called from GameRendererMixin + EntityMixin)
    // =====================================================================================

    public static void beginAim() {
        aiming = active && aimOffset != null;
    }

    public static boolean isAiming(Entity entity) {
        return aiming && entity == Minecraft.getInstance().player;
    }

    public static Vec3 aimOffset() {
        return aimOffset;
    }

    /** Reach is still measured from your real eyes, as the server does, so moving the camera never extends it. */
    public static void endAim(float partialTick) {
        if (!aiming) {
            return;
        }
        aiming = false;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        HitResult hit = mc.hitResult;
        if (player == null || hit == null || hit.getType() == HitResult.Type.MISS) {
            return;
        }
        double reach = hit.getType() == HitResult.Type.ENTITY ? player.entityInteractionRange() : player.blockInteractionRange();
        Vec3 at = hit.getLocation();
        double distance = at.distanceTo(player.getEyePosition(partialTick));
        // A hit on a Sable object is given in the object's own coordinates; Sable has already checked its reach.
        if (distance > reach && distance < OTHER_SPACE) {
            mc.hitResult = BlockHitResult.miss(at, Direction.UP, BlockPos.containing(at));
            mc.crosshairPickEntity = null;
        }
    }

    // =====================================================================================
    // Items held the vanilla way (TACZ guns and the user's list)
    // =====================================================================================

    private static void updateHeldModes(LocalPlayer player) {
        fpGun = false;
        bodyGun = false;
        heldMain = null;
        heldOff = null;
        if (player == null || Compat.epicFightDrawsLocalPlayer()) {
            return; // Epic Fight battle mode draws hands and items through its own renderer
        }
        if (Compat.isHoldingTaczGun(player)) {
            ItemStack gun = player.getMainHandItem();
            HeldArmMode listed = HeldItemRules.matchGun(gun, Compat.taczGunId(gun));
            fpGun = listed != null || RCConfig.TACZ_FIRST_PERSON_GUN.get();
            bodyGun = !fpGun;
            // Default means both here: TACZ draws two hands of its own.
            gunArms = listed == null || listed == HeldArmMode.DEFAULT ? HeldArmMode.BOTH_ARMS : listed;
        }
        if (!fpGun) {
            heldMain = HeldItemRules.match(player.getMainHandItem());
            heldOff = HeldItemRules.match(player.getOffhandItem());
        }
    }

    /** A gun in your body's hands has to be treated like in third person, by TACZ and by mods that build on its animations. */
    public static boolean isBodyGun() {
        return active && bodyGun;
    }

    /** TACZ is about to do something for the held gun that depends on the camera. */
    public static void beginBodyGun() {
        if (isBodyGun()) {
            reportingThirdPerson = true;
        }
    }

    public static void endBodyGun() {
        if (isBodyGun()) {
            reportingThirdPerson = false;
        }
    }

    /** True if vanilla's first-person renderer (and TACZ's gun model) should draw this hand this frame. */
    public static boolean drawsVanillaHand(InteractionHand hand) {
        return active && (fpGun || (hand == InteractionHand.MAIN_HAND ? heldMain : heldOff) != null);
    }

    /** Body arms whose hand is shown by the first-person renderer instead. */
    private static int heldArmMask() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return 0;
        }
        if (fpGun) {
            return armMask(gunArms, player.getMainArm());
        }
        int mask = 0;
        if (heldMain != null) mask |= armMask(heldMain, player.getMainArm());
        if (heldOff != null) mask |= armMask(heldOff, player.getMainArm().getOpposite());
        return mask;
    }

    /** The body arms hidden for one held item, from its (or the global) arms setting. */
    private static int armMask(HeldArmMode mode, HumanoidArm holdingArm) {
        if (mode == HeldArmMode.DEFAULT) {
            mode = RCConfig.HELD_ARM_MODE.get();
        }
        switch (mode) {
            case LEFT_ARM:
                return P_LARM;
            case RIGHT_ARM:
                return P_RARM;
            case BOTH_ARMS:
                return P_LARM | P_RARM;
            case NONE:
                return 0;
            default: // HOLDING_ARM (and an unexpected DEFAULT in the global setting)
                return armBit(holdingArm);
        }
    }

    private static int armBit(HumanoidArm arm) {
        return arm == HumanoidArm.LEFT ? P_LARM : P_RARM;
    }

    /** ItemInHandLayer#render: a first-person TACZ gun also removes the third-person offhand drawing of TACZ. */
    public static boolean hideAllThirdPersonItems(LivingEntity entity) {
        return worldPass && fpGun && entity == Minecraft.getInstance().player && !Compat.isShadowPass();
    }

    /** ItemInHandLayer#renderArmWithItem: the item in this arm's hand is drawn in first person instead. */
    public static boolean hideThirdPersonItem(LivingEntity entity, HumanoidArm arm) {
        if (!worldPass || entity != Minecraft.getInstance().player || Compat.isShadowPass()) {
            return false;
        }
        if (fpGun) {
            return true;
        }
        return (arm == ((LocalPlayer) entity).getMainArm() ? heldMain : heldOff) != null;
    }

    /** Your body has to be drawn although this is first person. */
    public static boolean isBodyDrawn() {
        return active || StationBody.shown;
    }

    private static boolean shouldBeActive(Minecraft mc, Entity entity, float partialTick) {
        return canShowBody(mc, entity)
                && System.currentTimeMillis() >= retryAtMs
                && !Compat.shouldSuspend(mc.player, partialTick);
    }

    private static boolean canShowBody(Minecraft mc, Entity entity) {
        if (!RCConfig.ENABLED.get()) {
            return false;
        }
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || entity != player) {
            return false;
        }
        if (player.isSpectator() || player.isSleeping() || !player.isAlive() || player.isScoping()) {
            return false;
        }
        return true;
    }

    /** The neck of the animated model from where the model is drawn, in world axes; null if it is not known. */
    static Vector3f neckFromModel() {
        if (!haveCapture || frame - captureFrame > GIVE_UP_FRAMES) {
            return null;
        }
        return frameRot.transform(new Vector3f(neck));
    }

    static float modelScale() {
        return modelScale;
    }

    private static boolean hasFreshCapture() {
        return haveCapture && frame - captureFrame <= STALE_FRAMES;
    }

    private static Vec3 computePosition(Camera camera, Entity entity, float partialTick, float eyeHeight) {
        Minecraft mc = Minecraft.getInstance();

        // Start from the eye position Camera#setup produced (vanilla: interpolated position + eye height;
        // Sable: the same, smoothed and carried along by the ship you stand on or ride).
        Vec3 eye = camera.getPosition();

        // The renderer's own offset (vanilla uses it to lower a sneaking player by 0.125). The entity render
        // applies it after any rotation on the PoseStack, so it lives in the entity frame as well.
        Vec3 renderOffset = mc.getEntityRenderDispatcher().getRenderer(entity).getRenderOffset(entity, partialTick);

        // Neck pivot relative to the eye point, in the entity's own frame -> rotated into world axes.
        Vector3f toNeck = new Vector3f(
                neck.x + (float) renderOffset.x,
                neck.y + (float) renderOffset.y - eyeHeight,
                neck.z + (float) renderOffset.z);
        frameRot.transform(toNeck);

        // Current view basis, straight from the Camera (it already contains Sable's rotation and any roll).
        Vector3f look = camera.getLookVector();
        Vector3f upAxis = camera.getUpVector();
        Vector3f left = camera.getLeftVector();

        float forward = (float) (RCConfig.FORWARD.get() / 16.0D) * modelScale;
        float up = (float) (RCConfig.EYE_UP.get() / 16.0D) * modelScale;
        if (entity instanceof LivingEntity living && !living.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
            forward += (float) (RCConfig.HEADGEAR_FORWARD.get() / 16.0D) * modelScale;
        }
        // Positive = to your right, and "right" is the opposite of the camera's left vector.
        float side = (float) (RCConfig.EYE_SIDE.get() / 16.0D) * modelScale;

        Vec3 target = new Vec3(
                eye.x + toNeck.x + look.x * forward + upAxis.x * up - left.x * side,
                eye.y + toNeck.y + look.y * forward + upAxis.y * up - left.y * side,
                eye.z + toNeck.z + look.z * forward + upAxis.z * up - left.z * side);

        if (RCConfig.COLLISION.get()) {
            Vec3 free = collide(eye, target, entity);
            // Crawling at a wall, for example: the face is inside it, and the camera ends up inside your chest instead.
            pushedBack = free.distanceTo(target) > (pushedBack ? 0.18D : 0.24D);
            target = free;
        } else {
            pushedBack = false;
        }
        return target;
    }

    /**
     * Moves from the eyes to {@code to} like a small box instead of a point: it slides along walls, floors and ceilings
     * and always keeps enough distance that the view does not cut into the block (the near plane has a size).
     */
    private static Vec3 collide(Vec3 from, Vec3 to, Entity entity) {
        AABB box = new AABB(from, from).inflate(CLEARANCE);
        Vec3 moved = Entity.collideBoundingBox(entity, to.subtract(from), box, entity.level(), List.of());
        return clipToObjects(from, from.add(moved), entity);
    }

    /**
     * Sable objects (ships, ragdolls) are not among the level's own blocks, so they are found with a ray. Their hits come in
     * their own far-away coordinates; the distance says nothing, so the way is halved until the free part is known.
     */
    private static Vec3 clipToObjects(Vec3 from, Vec3 to, Entity entity) {
        double full = from.distanceTo(to);
        if (full < 1.0E-4D) {
            return to;
        }
        Level level = entity.level();
        HitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, entity));
        if (hit.getType() == HitResult.Type.MISS || from.distanceTo(hit.getLocation()) <= full + 0.01D) {
            return to; // nothing, or an ordinary block that the box has dealt with
        }
        double free = 0.0D;
        double blocked = 1.0D;
        for (int i = 0; i < 6; i++) {
            double middle = (free + blocked) * 0.5D;
            Vec3 end = from.add(to.subtract(from).scale(middle));
            if (level.clip(new ClipContext(from, end, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, entity)).getType()
                    == HitResult.Type.MISS) {
                free = middle;
            } else {
                blocked = middle;
            }
        }
        double allowed = Math.max(0.0D, free * full - CLEARANCE);
        return from.add(to.subtract(from).scale(allowed / full));
    }

    // =====================================================================================
    // Optional rotation influence (ViewportEvent.ComputeCameraAngles)
    // =====================================================================================

    public static boolean hasRotationDelta() {
        return active && hasFreshCapture() && RCConfig.ROTATION_INFLUENCE.get() > 0.0D;
    }

    public static float deltaYaw() {
        return deltaYaw;
    }

    public static float deltaPitch() {
        return deltaPitch;
    }

    public static float deltaRoll() {
        return deltaRoll;
    }

    // =====================================================================================
    // Head pose capture (called from ClientEvents + HeadTrackLayer)
    // =====================================================================================

    /** Called from RenderLivingEvent.Pre for the local player: remember matrix A and which PoseStack we expect. */
    public static void beginPlayerRender(PoseStack stack) {
        pendingStack = stack;
        pendingInverse.set(stack.last().pose()).invertAffine();
        // Any rotation already on the stack (Sable's sub-level orientation) turns the whole entity frame.
        stack.last().pose().getNormalizedRotation(pendingRot);
        if (!Float.isFinite(pendingRot.x) || !Float.isFinite(pendingRot.y)
                || !Float.isFinite(pendingRot.z) || !Float.isFinite(pendingRot.w)) {
            pendingRot.identity();
        }
        StationEyes.recordModel(stack.last().pose(), pendingRot);
    }

    /**
     * Layers may be invoked with other PoseStacks (Epic Fight "bakes" unknown layers once with a throw-away
     * stack). Only the stack that RenderLivingEvent.Pre saw is the real one.
     */
    public static boolean isAwaitingCapture(PoseStack stack) {
        return worldPass && pendingStack != null && stack == pendingStack;
    }

    /**
     * @param stack the PoseStack handed to the layer (model space, matrix B)
     * @param head  the posed head part of the player model
     */
    public static void capture(PoseStack stack, ModelPart head, LivingEntity player, float partialTick) {
        // L = A^-1 * B : model space -> entity space (entity origin, axes of the entity frame - world axes
        // unless something rotated the PoseStack first). No camera data is left in it.
        Matrix4f local = new Matrix4f(pendingInverse).mul(stack.last().pose());

        PoseStack scratch = new PoseStack();
        scratch.last().pose().set(local);
        head.translateAndRotate(scratch);
        Matrix4f headMatrix = scratch.last().pose();

        Vector3f pivot = headMatrix.getTranslation(new Vector3f());
        if (!Float.isFinite(pivot.x) || !Float.isFinite(pivot.y) || !Float.isFinite(pivot.z) || pivot.lengthSquared() > 16.0F) {
            return; // nonsense (e.g. a layer called with an unrelated stack) - keep the previous capture
        }

        float scale = local.getScale(new Vector3f()).x;
        neck.set(pivot);
        StationBody.setHead(headMatrix.transformPosition(new Vector3f(0.0F, -0.25F, 0.0F)));
        frameRot.set(pendingRot);
        modelScale = scale > 0.05F && scale < 20.0F ? scale : 0.9375F;

        if (RCConfig.ROTATION_INFLUENCE.get() > 0.0D) {
            computeRotationDelta(headMatrix, player, partialTick);
        } else {
            deltaYaw = 0.0F;
            deltaPitch = 0.0F;
            deltaRoll = 0.0F;
        }

        captureFrame = frame;
        haveCapture = true;
        pendingStack = null;
    }

    /** How far the animated head is rotated away from where the mouse looks (degrees). */
    private static void computeRotationDelta(Matrix4f headMatrix, LivingEntity player, float partialTick) {
        // Model space: the face is on -Z and "up" is -Y.
        Vector3f forward = headMatrix.transformDirection(new Vector3f(0.0F, 0.0F, -1.0F)).normalize();
        Vector3f up = headMatrix.transformDirection(new Vector3f(0.0F, -1.0F, 0.0F)).normalize();

        float yaw = (float) Math.toDegrees(Math.atan2(-forward.x, forward.z));
        float pitch = (float) Math.toDegrees(-Math.asin(Mth.clamp(forward.y, -1.0F, 1.0F)));

        // Roll = signed angle (about the look direction) between the up vector of a roll-free camera looking the
        // same way and the head's actual up vector. Positive = head tilted clockwise as seen by the player, which
        // is also the sign ViewportEvent.ComputeCameraAngles expects for roll.
        float yawRad = yaw * Mth.DEG_TO_RAD;
        float pitchRad = pitch * Mth.DEG_TO_RAD;
        Vector3f expectedUp = new Vector3f(
                -Mth.sin(yawRad) * Mth.sin(pitchRad),
                Mth.cos(pitchRad),
                Mth.cos(yawRad) * Mth.sin(pitchRad));
        Vector3f cross = new Vector3f(expectedUp).cross(up);
        float roll = (float) Math.toDegrees(Math.atan2(cross.dot(forward), expectedUp.dot(up)));

        deltaYaw = Mth.wrapDegrees(yaw - player.getViewYRot(partialTick));
        deltaPitch = pitch - player.getViewXRot(partialTick);
        deltaRoll = roll;
    }

    // =====================================================================================
    // Hiding head parts / headgear
    // =====================================================================================

    /**
     * Hides the body parts the player turned off (head by default, plus both arms while holding a TACZ gun if
     * that option is on). Epic Fight copies exactly these flags into its own mesh, so they work for it too.
     * Parts are only ever hidden, never forced visible, so vanilla skin-layer settings keep working.
     */
    public static void hideParts(EntityModel<?> model) {
        restoreParts();
        hiddenMask = computeHiddenMask();
        if (hiddenMask == 0 || !(model instanceof HumanoidModel<?> humanoid)) {
            hiddenMask = 0;
            return;
        }
        ModelPart[] parts = partsOf(humanoid);
        hiddenParts = parts;
        for (int i = 0; i < parts.length; i++) {
            savedVisible[i] = parts[i].visible;
            if ((hiddenMask & PART_BIT[i]) != 0) {
                parts[i].visible = false;
            }
        }
    }

    public static void restoreParts() {
        reportingThirdPerson = false;
        if (hiddenParts != null) {
            for (int i = 0; i < hiddenParts.length; i++) {
                hiddenParts[i].visible = savedVisible[i];
            }
            hiddenParts = null;
        }
        hiddenMask = 0;
        armorForLocalPlayer = false;
    }

    private static int computeHiddenMask() {
        int mask = 0;
        if (!RCConfig.SHOW_HEAD.get()) mask |= P_HEAD;
        if (!RCConfig.SHOW_BODY.get()) mask |= P_BODY;
        if (!RCConfig.SHOW_LEFT_ARM.get()) mask |= P_LARM;
        if (!RCConfig.SHOW_RIGHT_ARM.get()) mask |= P_RARM;
        if (!RCConfig.SHOW_LEFT_LEG.get()) mask |= P_LLEG;
        if (!RCConfig.SHOW_RIGHT_LEG.get()) mask |= P_RLEG;
        mask |= heldArmMask();
        if (pushedBack && active) mask |= P_HEAD | P_BODY | P_LARM | P_RARM; // the camera is inside them
        if (StationBody.shown) {
            // Seen from the station's own camera, so the head belongs there unless that camera is inside it.
            mask = StationBody.hidesHead() ? mask | P_HEAD : mask & ~P_HEAD;
        }
        return mask;
    }

    /** Order must match {@link #PART_BIT}. */
    private static ModelPart[] partsOf(HumanoidModel<?> m) {
        if (m instanceof PlayerModel<?> p) {
            return new ModelPart[]{m.head, m.hat, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg,
                    p.jacket, p.rightSleeve, p.leftSleeve, p.rightPants, p.leftPants};
        }
        return new ModelPart[]{m.head, m.hat, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg};
    }

    // ---- armour worn on hidden parts (HumanoidArmorLayerMixin) ----

    /** Armour layer is about to draw a piece for {@code entity}. */
    public static void beginArmor(LivingEntity entity) {
        armorForLocalPlayer = worldPass
                && hiddenMask != 0
                && entity == Minecraft.getInstance().player
                && !Compat.epicFightDrawsLocalPlayer();
    }

    public static void endArmor() {
        armorForLocalPlayer = false;
    }

    /**
     * Called after vanilla decided which parts of an armour model are visible for a slot. The head is not touched
     * here: helmets are governed only by the headgear option.
     */
    public static void applyArmorVisibility(HumanoidModel<?> armor) {
        if (!armorForLocalPlayer) {
            return;
        }
        if ((hiddenMask & P_BODY) != 0) armor.body.visible = false;
        if ((hiddenMask & P_RARM) != 0) armor.rightArm.visible = false;
        if ((hiddenMask & P_LARM) != 0) armor.leftArm.visible = false;
        if ((hiddenMask & P_RLEG) != 0) armor.rightLeg.visible = false;
        if ((hiddenMask & P_LLEG) != 0) armor.leftLeg.visible = false;
    }

    /** Used by the armour-layer / custom-head-layer mixins. */
    public static boolean shouldHideHeadgear(LivingEntity entity) {
        return worldPass
                && (StationBody.shown ? StationBody.hidesHead() : !RCConfig.SHOW_HEADGEAR.get())
                && entity == Minecraft.getInstance().player
                && !Compat.isShadowPass()
                && !Compat.epicFightDrawsLocalPlayer();
    }

    /** Called when the level has been rendered (RenderLevelStageEvent AFTER_LEVEL). */
    public static void onLevelRenderEnd() {
        worldPass = false;
        pendingStack = null;
        restoreParts();
    }
}
