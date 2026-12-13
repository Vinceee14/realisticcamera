package com.realisticcamera.client.compat;

import com.realisticcamera.RealisticCamera;
import com.realisticcamera.config.RCConfig;
import net.minecraft.client.player.LocalPlayer;

import java.lang.reflect.Method;

/**
 * Epic Fight (mod id {@code epicfight}) integration, by reflection.
 *
 * <p>Facts about Epic Fight 21.x for NeoForge 1.21.1 this relies on (checked against the {@code 1.21.1} branch of its
 * source):</p>
 * <ul>
 *   <li>In battle mode Epic Fight draws the player itself ({@code PPlayerRenderer}) and cancels the vanilla render
 *       from its own {@code RenderLivingEvent.Pre} listener (normal priority). Realistic Camera's listener runs at
 *       HIGH priority, so it has already hidden the vanilla body parts by then.</li>
 *   <li>{@code PPlayerRenderer#prepareModel} copies the vanilla head/hat/body/arm/leg {@code visible} flags into its
 *       mesh, so hiding the vanilla parts hides Epic Fight's mesh parts too.</li>
 *   <li>Vanilla layers that Epic Fight has no special version of (this mod's {@code HeadTrackLayer} is one) are run
 *       through its {@code RenderOriginalModelLayer}: same PoseStack object as in {@code Pre}, moved to the armature's
 *       {@code Root} joint. The camera therefore follows Epic Fight's whole-body motion (lunges, rolls, dodges), but
 *       the head position comes from the vanilla model, not from individual armature bones. If that feels off in a
 *       particular animation, turn on "Epic Fight: vanilla view in battle mode" in the Mods tab.</li>
 *   <li>Epic Fight armour is baked into skinned meshes and cached per worn item. Cancelling the helmet layer
 *       while that bake runs would poison the cache, so helmet hiding is skipped in battle mode and
 *       {@code headgearForwardOffset} is relied on instead.</li>
 * </ul>
 */
final class EpicFightCompat {
    private static boolean initialised;
    private static boolean available;
    private static Method getLocalPlayerPatch;  // static LocalPlayerPatch EpicFightCapabilities.getLocalPlayerPatch(LocalPlayer)
    private static Method isEpicFightMode;      // boolean PlayerPatch#isEpicFightMode()

    private EpicFightCompat() {
    }

    private static void init() {
        if (initialised) {
            return;
        }
        initialised = true;
        try {
            Class<?> caps = Class.forName("yesman.epicfight.world.capabilities.EpicFightCapabilities");
            getLocalPlayerPatch = caps.getMethod("getLocalPlayerPatch", LocalPlayer.class);
            available = true;
        } catch (Throwable t) {
            available = false;
            RealisticCamera.LOGGER.warn("[RealisticCamera] Epic Fight is installed but its API could not be bound ({}). "
                    + "Epic Fight-specific behaviour is disabled.", t.toString());
        }
    }

    /** @return true while the local player is in Epic Fight's "battle mode" (rendered by Epic Fight's own renderer). */
    static boolean isBattleMode(LocalPlayer player) {
        init();
        if (!available) {
            return false;
        }
        try {
            Object patch = getLocalPlayerPatch.invoke(null, player);
            if (patch == null) {
                return false;
            }
            if (isEpicFightMode == null) {
                isEpicFightMode = patch.getClass().getMethod("isEpicFightMode");
            }
            return (Boolean) isEpicFightMode.invoke(patch);
        } catch (Throwable t) {
            available = false;
            RealisticCamera.LOGGER.warn("[RealisticCamera] Epic Fight API call failed, disabling Epic Fight integration: {}", t.toString());
            return false;
        }
    }

    static boolean shouldSuspend(LocalPlayer player) {
        return RCConfig.EPICFIGHT_SUSPEND_BATTLE.get() && isBattleMode(player);
    }
}
