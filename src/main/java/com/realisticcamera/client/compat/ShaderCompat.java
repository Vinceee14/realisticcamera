package com.realisticcamera.client.compat;

import com.realisticcamera.RealisticCamera;

import java.lang.reflect.Method;

/**
 * Iris / Oculus, by reflection against their public API ({@code net.irisshaders.iris.api.v0.IrisApi}, the same in
 * both). Shader packs draw your body an extra time to make its shadow; nothing may be hidden in that pass.
 */
final class ShaderCompat {
    private static boolean initialised;
    private static Object api;
    private static Method isRenderingShadowPass;

    private ShaderCompat() {
    }

    static boolean isShadowPass() {
        if (!initialised) {
            initialised = true;
            try {
                Class<?> type = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                isRenderingShadowPass = type.getMethod("isRenderingShadowPass");
                api = type.getMethod("getInstance").invoke(null);
            } catch (ClassNotFoundException e) {
                api = null; // no shader mod installed
            } catch (Throwable t) {
                disable(t);
            }
        }
        if (api == null) {
            return false;
        }
        try {
            return (Boolean) isRenderingShadowPass.invoke(api);
        } catch (Throwable t) {
            disable(t);
            return false;
        }
    }

    private static void disable(Throwable t) {
        api = null;
        RealisticCamera.LOGGER.warn("[RealisticCamera] The Iris/Oculus API could not be used, so hidden body parts "
                + "will also be missing from your shader shadow: {}", t.toString());
    }
}
