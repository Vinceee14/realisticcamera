package com.realisticcamera.client.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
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

    /** True while a shader pack is drawing the shadow map (your body must be complete there). */
    public static boolean isShadowPass() {
        return ShaderCompat.isShadowPass();
    }

    /** True if some other mod wants to draw the first-person view itself right now. */
    public static boolean shouldSuspend(LocalPlayer player, float partialTick) {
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
