package com.realisticcamera.client.compat;

import com.realisticcamera.RealisticCamera;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Method;
import java.util.Optional;

/** Diegesis, the library of the Hands-On mods: the station you work at, through its public API by reflection. */
final class HandsOnCompat {
    private static boolean looked;
    private static Method focusedStation; // static Optional<StationView> DiegesisClient.focusedStation()
    private static Method arrival;        // static float DiegesisClient.arrival()
    private static Method toWorld;        // Vec3 StationView.toWorld(float, float, float), in pixels of the station's block

    private HandsOnCompat() {
    }

    /** Middle of the station's block in the world, or null. */
    static Vec3 middle() {
        Object station = station();
        if (station == null) {
            return null;
        }
        try {
            return (Vec3) toWorld.invoke(station, 8.0F, 8.0F, 8.0F);
        } catch (Throwable t) {
            giveUp(t);
            return null;
        }
    }

    /** 0 at your own view, 1 at the station. */
    static float arrival() {
        if (station() == null) {
            return 0.0F;
        }
        try {
            return (Float) arrival.invoke(null);
        } catch (Throwable t) {
            giveUp(t);
            return 0.0F;
        }
    }

    /** A station that opens in your hand is already seen through your own eyes. */
    static boolean isHeld() {
        Object station = station();
        if (station == null) {
            return false;
        }
        try {
            return (Boolean) station.getClass().getMethod("isHeld").invoke(station);
        } catch (Throwable t) {
            return false; // not part of the public API
        }
    }

    private static Object station() {
        if (!looked) {
            looked = true;
            try {
                Class<?> client = Class.forName("com.pockyl.diegesis.api.client.DiegesisClient");
                arrival = client.getMethod("arrival");
                toWorld = Class.forName("com.pockyl.diegesis.api.client.StationView")
                        .getMethod("toWorld", float.class, float.class, float.class);
                focusedStation = client.getMethod("focusedStation");
            } catch (ClassNotFoundException e) {
                focusedStation = null; // not installed
            } catch (Throwable t) {
                giveUp(t);
            }
        }
        if (focusedStation == null) {
            return null;
        }
        try {
            return ((Optional<?>) focusedStation.invoke(null)).orElse(null);
        } catch (Throwable t) {
            giveUp(t);
            return null;
        }
    }

    private static void giveUp(Throwable t) {
        focusedStation = null;
        RealisticCamera.LOGGER.warn("[RealisticCamera] Diegesis was found but could not be read, so its stations keep "
                + "their own camera: {}", t.toString());
    }
}
