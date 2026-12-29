package com.realisticcamera.client.compat;

import com.realisticcamera.RealisticCamera;
import com.realisticcamera.config.RCConfig;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Method;
import java.util.Optional;

/**
 * Timeless and Classics Zero (mod id {@code tacz}) integration, done purely by reflection against its
 * public API ({@code com.tacz.guns.api.*}), so TACZ is never a compile-time dependency.
 *
 * <p>Checked against the official NeoForge 1.21.1 build {@code tacz-neoforge-1.21.1-1.2.0-hotfix2}: the four
 * members bound below ({@code IGun.mainhandHoldGun(LivingEntity)},
 * {@code IClientPlayerGunOperator.fromLocalPlayer(LocalPlayer)}, {@code isAim()} and
 * {@code getClientAimingProgress(float)}) exist with exactly these signatures. If a future build renames
 * something, the binding fails once, logs a warning and the TACZ-specific features switch themselves off
 * instead of crashing.</p>
 *
 * <p>How the two mods interact:</p>
 * <ul>
 *   <li>TACZ poses the third-person model (gun hold pose, aim tilt, crawl ...) in a
 *       {@code HumanoidModel#setupAnim} mixin. Realistic Camera reads the head pose AFTER that, so the
 *       camera follows TACZ's posed neck/body with no extra work.</li>
 *   <li>TACZ draws its first-person gun (animations, hands, scopes) from its own {@code RenderHandEvent}
 *       handler ({@code FirstPersonRenderEvent}), which also initialises the gun's animation state. TACZ's
 *       other camera checks use {@code CameraType#isFirstPerson}, which Realistic Camera never changes, so
 *       TACZ keeps treating the view as first person. While a gun is held, Realistic Camera therefore stops cancelling the hand render, hides both
 *       body arms and the third-person gun, and lets TACZ draw its first-person model on top of the full body.</li>
 *   <li>Optionally (off by default) the whole mod steps aside while aiming / holding a gun, giving complete
 *       vanilla first person.</li>
 * </ul>
 */
final class TaczCompat {
    private static boolean initialised;
    private static boolean available;

    private static Method mainhandHoldGun;   // static boolean IGun.mainhandHoldGun(LivingEntity)
    private static Method fromLocalPlayer;   // static IClientPlayerGunOperator IClientPlayerGunOperator.fromLocalPlayer(LocalPlayer)
    private static Method isAim;             // boolean IClientPlayerGunOperator#isAim()
    private static Method aimingProgress;    // float IClientPlayerGunOperator#getClientAimingProgress(float)

    private TaczCompat() {
    }

    private static void init() {
        if (initialised) {
            return;
        }
        initialised = true;
        try {
            Class<?> gunApi = Class.forName("com.tacz.guns.api.item.IGun");
            Class<?> operator = Class.forName("com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator");
            mainhandHoldGun = gunApi.getMethod("mainhandHoldGun", LivingEntity.class);
            fromLocalPlayer = operator.getMethod("fromLocalPlayer", LocalPlayer.class);
            isAim = operator.getMethod("isAim");
            aimingProgress = operator.getMethod("getClientAimingProgress", float.class);
            available = true;
        } catch (Throwable t) {
            available = false;
            RealisticCamera.LOGGER.warn("[RealisticCamera] TACZ is installed but its API could not be bound ({}). "
                    + "TACZ-specific behaviour is disabled.", t.toString());
        }
    }

    // Telling guns apart is bound on its own, so a change in there never takes the features above down with it.
    private static boolean idsLookedUp;
    private static Method getIGunOrNull;     // static IGun IGun.getIGunOrNull(ItemStack)
    private static Method getGunId;          // ResourceLocation IGun#getGunId(ItemStack)
    private static Method setGunId;          // void IGun#setGunId(ItemStack, ResourceLocation)
    private static Method getCommonGunIndex; // static Optional<CommonGunIndex> TimelessAPI.getCommonGunIndex(ResourceLocation)

    private static boolean canTellGuns() {
        if (!idsLookedUp) {
            idsLookedUp = true;
            try {
                Class<?> gun = Class.forName("com.tacz.guns.api.item.IGun");
                getGunId = gun.getMethod("getGunId", ItemStack.class);
                setGunId = gun.getMethod("setGunId", ItemStack.class, ResourceLocation.class);
                getCommonGunIndex = Class.forName("com.tacz.guns.api.TimelessAPI").getMethod("getCommonGunIndex", ResourceLocation.class);
                getIGunOrNull = gun.getMethod("getIGunOrNull", ItemStack.class);
            } catch (Throwable t) {
                noGunIds(t);
            }
        }
        return getIGunOrNull != null;
    }

    private static void noGunIds(Throwable t) {
        getIGunOrNull = null;
        RealisticCamera.LOGGER.warn("[RealisticCamera] TACZ guns could not be told apart, so entries for single guns on the "
                + "Held list have no effect: {}", t.toString());
    }

    /** Which gun this is ({@code tacz:ak47}; all of them are the same item), or null if it is none. */
    static ResourceLocation gunId(ItemStack stack) {
        if (stack.isEmpty() || !canTellGuns()) {
            return null;
        }
        try {
            Object gun = getIGunOrNull.invoke(null, stack);
            return gun == null ? null : (ResourceLocation) getGunId.invoke(gun, stack);
        } catch (Throwable t) {
            noGunIds(t);
            return null;
        }
    }

    static boolean isGun(ResourceLocation id) {
        if (!canTellGuns()) {
            return false;
        }
        try {
            return ((Optional<?>) getCommonGunIndex.invoke(null, id)).isPresent();
        } catch (Throwable t) {
            noGunIds(t);
            return false;
        }
    }

    /** Turns a plain TACZ gun item into this gun, for its icon. */
    static boolean makeGun(ItemStack stack, ResourceLocation id) {
        if (stack.isEmpty() || !canTellGuns()) {
            return false;
        }
        try {
            Object gun = getIGunOrNull.invoke(null, stack);
            if (gun == null) {
                return false;
            }
            setGunId.invoke(gun, stack, id);
            return true;
        } catch (Throwable t) {
            noGunIds(t);
            return false;
        }
    }

    /** @return true while a TACZ gun is in the player's main hand. */
    static boolean isHoldingGun(LocalPlayer player) {
        init();
        if (!available) {
            return false;
        }
        try {
            return (Boolean) mainhandHoldGun.invoke(null, player);
        } catch (Throwable t) {
            available = false;
            RealisticCamera.LOGGER.warn("[RealisticCamera] TACZ API call failed, disabling TACZ integration: {}", t.toString());
            return false;
        }
    }

    /** @return true when Realistic Camera should hand the view back to vanilla first person (TACZ draws it). */
    static boolean shouldSuspend(LocalPlayer player, float partialTick) {
        boolean whileAiming = RCConfig.TACZ_SUSPEND_AIMING.get();
        boolean whileHolding = RCConfig.TACZ_SUSPEND_HOLDING.get();
        if (!whileAiming && !whileHolding) {
            return false;
        }
        init();
        if (!available) {
            return false;
        }
        try {
            if (!(Boolean) mainhandHoldGun.invoke(null, player)) {
                return false;
            }
            if (whileHolding) {
                return true;
            }
            Object op = fromLocalPlayer.invoke(null, player);
            if ((Boolean) isAim.invoke(op)) {
                return true;
            }
            // Keep the vanilla view until the sight has fully lowered again.
            return ((Float) aimingProgress.invoke(op, partialTick)) > 0.01F;
        } catch (Throwable t) {
            available = false;
            RealisticCamera.LOGGER.warn("[RealisticCamera] TACZ API call failed, disabling TACZ integration: {}", t.toString());
            return false;
        }
    }
}
