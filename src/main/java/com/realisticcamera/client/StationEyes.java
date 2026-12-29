package com.realisticcamera.client;

import com.realisticcamera.client.compat.Compat;
import com.realisticcamera.config.RCConfig;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * First person at a Hands-On station (optional): the camera stays at the face of your animated model, which the station walks
 * up to its work and bends over it, and looks at what the station's own camera looks at. The mouse is a cursor there, so
 * the view leans a little towards the edge it is near. The station finds what is under the cursor from the camera that was
 * really used, so clicking keeps working.
 */
public final class StationEyes {
    /** Widest vertical field of view used to keep the whole work in sight from this close. */
    private static final double MAX_FOV = 90.0D;
    /** Blocks between the eyes and what they look at (inside the block, so its surface is nearer). */
    private static final double NEAREST = 1.0D;
    /** A head bent over its work tips less than the view does; its face would end up in the table otherwise. */
    private static final double MOST_TIPPED = 30.0D;
    /** The view follows the cursor from this far off the middle of the screen (0..1), up to these angles at the edge. */
    private static final double LEAN_FROM = 0.5D;
    private static final double LEAN_YAW = 14.0D;
    private static final double LEAN_PITCH = 10.0D;
    /** Seconds; how lazily the view follows the head and the cursor. The model moves with every reach, the eyes should not. */
    private static final double CALM = 0.18D;

    /** Where to put the camera. */
    public record View(Vec3 position, float yaw, float pitch) {
    }

    private static boolean on;
    /** The camera is at the face in this frame. */
    private static boolean placed;
    private static boolean fresh = true;
    private static long lastMs;

    // Your own view, before the station moved the camera.
    private static Vec3 eye = Vec3.ZERO;
    private static float ownYaw;
    private static float ownPitch;
    /** Where the model is drawn (the station moves it away from you), from {@link #eye}. */
    private static Vec3 modelFromEye;

    private static Vec3 neck = Vec3.ZERO;
    private static double lookYaw;
    private static double lookPitch;
    private static double leanX;
    private static double leanY;
    private static double zoom = 1.0D;

    private StationEyes() {
    }

    /** Each frame, before the station places its camera. */
    static void begin(boolean wanted, Camera camera) {
        on = wanted;
        placed = false;
        eye = camera.getPosition();
        ownYaw = camera.getYRot();
        ownPitch = camera.getXRot();
        if (!on) {
            fresh = true;
            zoom = 1.0D;
        }
    }

    static boolean isPlaced() {
        return placed;
    }

    /**
     * The model is about to be drawn with this pose.
     *
     * @param turn what rotates the entity's frame against the world (nothing, except on a turned Sable ship)
     */
    static void recordModel(Matrix4f pose, Quaternionf turn) {
        // Backwards through the pose: where the camera is, seen from the model. That holds with and without the view rotation in it.
        Vector3f toModel = turn.transform(new Matrix4f(pose).invertAffine().transformPosition(new Vector3f()).negate());
        if (toModel.isFinite()) {
            modelFromEye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()
                    .add(toModel.x, toModel.y, toModel.z).subtract(eye);
        }
    }

    /** After the station placed its camera: the view from the face instead, or null to leave the station's. */
    public static View place(Camera camera) {
        if (!on) {
            return null;
        }
        Vec3 middle = Compat.stationMiddle();
        Vector3f neckNow = CameraState.neckFromModel();
        if (middle == null || neckNow == null || modelFromEye == null) {
            zoom = 1.0D;
            fresh = true;
            return null;
        }
        double arrival = Mth.clamp(Compat.stationArrival(), 0.0F, 1.0F);
        long now = Util.getMillis();
        double dt = Math.min(0.1D, Math.max(0L, now - lastMs) / 1000.0D);
        lastMs = now;
        double follow = fresh ? 1.0D : 1.0D - Math.exp(-dt / Math.max(1.0E-3D, CALM * arrival));

        // What the station's camera looks at: the point of its line of sight nearest to the middle of the station.
        Vec3 from = camera.getPosition();
        Vec3 look = direction(camera.getYRot(), camera.getXRot());
        double depth = Math.max(0.5D, middle.subtract(from).dot(look));
        Vec3 target = from.add(look.scale(depth));

        Vec3 neckGoal = modelFromEye.add(neckNow.x, neckNow.y, neckNow.z);
        neck = neck.add(neckGoal.subtract(neck).scale(follow));
        Vec3 pivot = eye.add(neck);

        // Twice: the face is in front of the neck, and which way that is depends on where it looks.
        double yaw = camera.getYRot();
        double pitch = camera.getXRot();
        for (int i = 0; i < 2; i++) {
            Vec3 way = target.subtract(i == 0 ? pivot : backed(face(pivot, yaw, tipped(pitch, 1.0D)), target, look, 1.0D));
            double level = Math.sqrt(way.x * way.x + way.z * way.z);
            if (level > 0.15D) {
                yaw = Math.toDegrees(Math.atan2(-way.x, way.z));
            }
            pitch = Mth.clamp(-Math.toDegrees(Math.atan2(way.y, level)), -85.0D, 85.0D);
        }
        lookYaw = fresh ? yaw : lookYaw + Mth.wrapDegrees(yaw - lookYaw) * follow;
        lookPitch = fresh ? pitch : lookPitch + (pitch - lookPitch) * follow;
        lean(follow);
        fresh = false;

        double viewYaw = ownYaw + Mth.wrapDegrees(lookYaw + leanX * LEAN_YAW - ownYaw) * arrival;
        double viewPitch = Mth.clamp(ownPitch + (lookPitch + leanY * LEAN_PITCH - ownPitch) * arrival, -89.0D, 89.0D);
        Vec3 position = backed(face(pivot, viewYaw, tipped(viewPitch, arrival)), target, look, arrival);
        // As much of the work as the station shows from farther away.
        zoom = 1.0D + (depth / Math.max(0.3D, position.distanceTo(target)) - 1.0D) * arrival;
        placed = true;
        return new View(position, (float) viewYaw, (float) viewPitch);
    }

    /** Backs away from the work along the station camera's line of sight, which is free of the block and what stands on it. */
    private static Vec3 backed(Vec3 face, Vec3 target, Vec3 look, double share) {
        double missing = NEAREST - target.subtract(face).dot(look);
        return missing > 0.0D ? face.subtract(look.scale(missing * share)) : face;
    }

    private static double tipped(double pitch, double share) {
        return pitch + (Mth.clamp(pitch, -MOST_TIPPED, MOST_TIPPED) - pitch) * share;
    }

    /** @param fov the vertical field of view the station asks for, in degrees */
    public static double fov(double fov) {
        return on ? widened(fov, zoom) : fov;
    }

    static double widened(double fov, double by) {
        double wide = 2.0D * Math.toDegrees(Math.atan(Math.tan(Math.toRadians(fov) * 0.5D) * by));
        return Mth.clamp(wide, fov, Math.max(fov, MAX_FOV));
    }

    private static void lean(double follow) {
        Minecraft mc = Minecraft.getInstance();
        double x = 0.0D;
        double y = 0.0D;
        if (!mc.mouseHandler.isMouseGrabbed()) {
            x = towardsEdge(mc.mouseHandler.xpos() / Math.max(1, mc.getWindow().getScreenWidth()) * 2.0D - 1.0D);
            y = towardsEdge(mc.mouseHandler.ypos() / Math.max(1, mc.getWindow().getScreenHeight()) * 2.0D - 1.0D);
        }
        leanX += (x - leanX) * follow;
        leanY += (y - leanY) * follow;
    }

    /** 0 around the middle of the screen, rising to 1 (or -1) at its edge. */
    static double towardsEdge(double at) {
        double far = Mth.clamp((Math.abs(at) - LEAN_FROM) / (1.0D - LEAN_FROM), 0.0D, 1.0D);
        return Math.copySign(far * far * (3.0D - 2.0D * far), at);
    }

    /** The camera's place in front of the neck, from the same settings as everywhere else. */
    private static Vec3 face(Vec3 pivot, double yaw, double pitch) {
        double unit = CameraState.modelScale() / 16.0D;
        double forward = RCConfig.FORWARD.get() * unit;
        if (!Minecraft.getInstance().player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
            forward += RCConfig.HEADGEAR_FORWARD.get() * unit;
        }
        double turn = Math.toRadians(yaw);
        return pivot.add(direction(yaw, pitch).scale(forward))
                .add(direction(yaw, pitch - 90.0D).scale(RCConfig.EYE_UP.get() * unit))
                .add(new Vec3(-Math.cos(turn), 0.0D, -Math.sin(turn)).scale(RCConfig.EYE_SIDE.get() * unit));
    }

    private static Vec3 direction(double yaw, double pitch) {
        double y = Math.toRadians(yaw);
        double p = Math.toRadians(pitch);
        return new Vec3(-Math.sin(y) * Math.cos(p), -Math.sin(p), Math.cos(y) * Math.cos(p));
    }
}
