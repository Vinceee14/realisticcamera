package com.realisticcamera.client.compat;

import com.realisticcamera.config.RCConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;

/**
 * Facade over the optional integrations.
 *
 * <p>Mods that need no special handling because they all drive the vanilla {@code PlayerModel} that
 * Realistic Camera reads from: PlayerAnimator, Player Animation Library, Not Enough Animations,
 * Entity Model Features, Entity Texture Features, Mo' Bends. Armourer's Workshop skins attach to the same
 * model parts.</p>
 */
public final class Compat {
    private Compat() {
    }

    public static boolean isLoaded(String modId) {
        ModList list = ModList.get();
        return list != null && list.isLoaded(modId);
    }

    /** True while a Timeless and Classics Zero gun is in the player's main hand. */
    public static boolean isHoldingTaczGun(LocalPlayer player) {
        return isLoaded("tacz") && TaczCompat.isHoldingGun(player);
    }

    /** The id of a TACZ gun ({@code tacz:ak47}), or null if this is not one. */
    public static ResourceLocation taczGunId(ItemStack stack) {
        return isLoaded("tacz") ? TaczCompat.gunId(stack) : null;
    }

    public static boolean isTaczGun(ResourceLocation gunId) {
        return isLoaded("tacz") && TaczCompat.isGun(gunId);
    }

    /** Turns a plain TACZ gun item into the gun with this id. */
    public static boolean makeTaczGun(ItemStack stack, ResourceLocation gunId) {
        return isLoaded("tacz") && TaczCompat.makeGun(stack, gunId);
    }

    /** True while a shader pack is drawing the shadow map (your body must be complete there). */
    public static boolean isShadowPass() {
        return ShaderCompat.isShadowPass();
    }

    /** At a Hands-On station with the "show body" or the "first person" setting on: draw your body. */
    public static boolean showBodyAtStation() {
        return (RCConfig.BODY_AT_STATIONS.get() || RCConfig.FIRST_PERSON_AT_STATIONS.get())
                && CinematicCompat.isAtHandsOnStation() && !CinematicCompat.isBagOpen()
                && (RCConfig.BODY_AT_STATIONS.get() || !HandsOnCompat.isHeld());
    }

    /** At a Hands-On station with the "first person" setting on: look out of your own eyes. */
    public static boolean firstPersonAtStation() {
        return RCConfig.FIRST_PERSON_AT_STATIONS.get() && showBodyAtStation() && !HandsOnCompat.isHeld();
    }

    /** Middle of the Hands-On station you work at, or null. */
    public static Vec3 stationMiddle() {
        return HandsOnCompat.middle();
    }

    /** How far the view has come from your own to the station's, 0 to 1. */
    public static float stationArrival() {
        return HandsOnCompat.arrival();
    }

    /** True if some other mod wants to draw the first-person view itself right now. */
    public static boolean shouldSuspend(LocalPlayer player, float partialTick) {
        if (CinematicCompat.isPlaying()) {
            return true;
        }
        if (isLoaded("tacz") && TaczCompat.shouldSuspend(player, partialTick)) {
            return true;
        }
        return isLoaded("epicfight") && EpicFightCompat.shouldSuspend(player);
    }

    /**
     * True when the local player's body is drawn through Epic Fight's armature renderer, where cancelling
     * the vanilla helmet layer would corrupt Epic Fight's baked-armour cache.
     */
    public static boolean epicFightDrawsLocalPlayer() {
        if (!isLoaded("epicfight")) {
            return false;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && EpicFightCompat.isBattleMode(player);
    }
}
