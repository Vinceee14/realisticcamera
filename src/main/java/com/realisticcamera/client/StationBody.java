package com.realisticcamera.client;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.vertex.PoseStack;
import com.realisticcamera.client.compat.Compat;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Your own body at a Hands-On station (optional). The station keeps its camera. It shows no hands of its own, but it
 * does animate your model's arms at the work; here your body is drawn so they can be seen, and it turns see-through while
 * the cursor points at something behind it. The head is only left out while the camera is inside it.
 */
public final class StationBody {
    /** Opacity while the cursor is on the body. */
    private static final float FADED = 0.25F;
    private static final float FADE_MS = 150.0F;
    /** Stay faded this long after the cursor left, so the body does not flicker along its edge. */
    private static final long HOLD_MS = 200L;

    // Chest and legs, in blocks: a little wider than the model, which may lean over its work. The arms do not count, as
    // they follow the cursor and would keep the body faded all the time.
    private static final float HALF_WIDTH = 0.30F;
    private static final float HALF_DEPTH = 0.22F;
    private static final float HEIGHT = 1.45F;
    /** Half the size of the head with its hat layer. */
    private static final float HEAD = 0.28F;
    /** A camera nearer to the middle of the head than this would look at its inside. */
    private static final float HEAD_CLEAR = 0.5F;

    /** Drawn in this frame. */
    static boolean shown;

    private static final Matrix4f bodyMatrix = new Matrix4f();
    private static final Matrix4f entityMatrix = new Matrix4f();
    /** Middle of the head, from the entity's origin. Kept while faded, as the layer that measures it is skipped then. */
    private static final Vector3f headAt = new Vector3f();
    private static boolean haveHead;
    private static boolean headHidden = true;
    private static boolean haveMatrix;
    private static float fade = 1.0F;
    private static long lastMs;
    private static long lastHitMs;
    private static boolean drawing;

    private StationBody() {
    }

    static void setShown(boolean value) {
        shown = value;
        haveMatrix = false;
        drawing = false;
        if (!value) {
            fade = 1.0F;
            headHidden = true;
        }
    }

    static void setHead(Vector3f middle) {
        headAt.set(middle);
        haveHead = true;
    }

    /** The camera is inside the head, or too close to it. */
    static boolean hidesHead() {
        return headHidden || StationEyes.isPlaced();
    }

    /** Your body is about to be drawn: remember where. */
    static void beginDraw(PoseStack stack, LivingEntity player, float partialTick) {
        if (!shown) {
            return;
        }
        float yaw = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
        entityMatrix.set(stack.last().pose());
        // The camera is the origin here. A little slack, so the head does not flicker at the limit.
        headHidden = !haveHead || entityMatrix.transformPosition(new Vector3f(headAt)).length() < (headHidden ? HEAD_CLEAR + 0.05F : HEAD_CLEAR);
        bodyMatrix.set(stack.last().pose()).rotateY((float) Math.toRadians(180.0F - yaw));
        haveMatrix = true;
        drawing = true;
    }

    static void endDraw() {
        drawing = false;
    }

    public static boolean isFaded(Entity entity) {
        return drawing && fade < 0.98F && entity == Minecraft.getInstance().player && !Compat.isShadowPass();
    }

    /** Opacity of the model being drawn right now; 1 for everything but your own faded body. */
    public static float drawnFade() {
        return drawing && isFaded(Minecraft.getInstance().player) ? fade : 1.0F;
    }

    /** @param toScreen projection (and view, where the PoseStack does not hold it already) of this frame */
    static void update(Matrix4f toScreen) {
        if (!shown || !haveMatrix) {
            return;
        }
        if (StationEyes.isPlaced()) {
            fade = 1.0F; // seen from your own eyes, the body is not in the way
            return;
        }
        long now = Util.getMillis();
        Minecraft mc = Minecraft.getInstance();
        Window window = mc.getWindow();
        float x = 0.0F;
        float y = 0.0F;
        if (!mc.mouseHandler.isMouseGrabbed()) {
            x = (float) (mc.mouseHandler.xpos() / Math.max(1, window.getScreenWidth()) * 2.0D - 1.0D);
            y = (float) (1.0D - mc.mouseHandler.ypos() / Math.max(1, window.getScreenHeight()) * 2.0D);
        }
        if (cursorOnBody(new Matrix4f(toScreen).mul(bodyMatrix), x, y)
                || !headHidden && cursorOnHead(new Matrix4f(toScreen).mul(entityMatrix), headAt, x, y)) {
            lastHitMs = now;
        }
        float target = now - lastHitMs < HOLD_MS ? FADED : 1.0F;
        float step = Math.min(100L, Math.max(0L, now - lastMs)) / FADE_MS;
        lastMs = now;
        fade = target < fade ? Math.max(target, fade - step) : Math.min(target, fade + step);
    }

    static boolean cursorOnBody(Matrix4f bodyToScreen, float x, float y) {
        return cursorOnBox(bodyToScreen, x, y, new float[] {-HALF_WIDTH, 0.0F, -HALF_DEPTH}, new float[] {HALF_WIDTH, HEIGHT, HALF_DEPTH});
    }

    static boolean cursorOnHead(Matrix4f entityToScreen, Vector3f head, float x, float y) {
        return cursorOnBox(entityToScreen, x, y, new float[] {head.x - HEAD, head.y - HEAD, head.z - HEAD},
                new float[] {head.x + HEAD, head.y + HEAD, head.z + HEAD});
    }

    /** Whether the line of sight through a screen point (-1..1) meets the box. */
    private static boolean cursorOnBox(Matrix4f toScreen, float x, float y, float[] min, float[] max) {
        Matrix4f inverse = new Matrix4f(toScreen).invert();
        Vector3f from = inverse.transformProject(new Vector3f(x, y, -1.0F));
        Vector3f to = inverse.transformProject(new Vector3f(x, y, 1.0F));
        if (!from.isFinite() || !to.isFinite()) {
            return false;
        }
        float[] a = {from.x, from.y, from.z};
        float[] b = {to.x, to.y, to.z};
        float enter = 0.0F;
        float leave = 1.0F;
        for (int i = 0; i < 3; i++) {
            float way = b[i] - a[i];
            if (Math.abs(way) < 1.0E-6F) {
                if (a[i] < min[i] || a[i] > max[i]) {
                    return false;
                }
                continue;
            }
            float t0 = (min[i] - a[i]) / way;
            float t1 = (max[i] - a[i]) / way;
            enter = Math.max(enter, Math.min(t0, t1));
            leave = Math.min(leave, Math.max(t0, t1));
        }
        return enter <= leave;
    }
}
