package com.realisticcamera;

import com.mojang.logging.LogUtils;
import com.realisticcamera.config.RCConfig;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

/**
 * Realistic Camera - client-side only.
 *
 * <p>All client logic lives in {@code com.realisticcamera.client} and is only ever touched from
 * Dist.CLIENT-only event subscribers and Mixins, so this class is safe to load on a dedicated server.</p>
 */
@Mod(RealisticCamera.MOD_ID)
public class RealisticCamera {
    public static final String MOD_ID = "realisticcamera";
    public static final Logger LOGGER = LogUtils.getLogger();

    public RealisticCamera() {
        // CLIENT configs are never loaded on a dedicated server, so this is harmless there.
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, RCConfig.SPEC);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            // Kept in a separate client-only class so the server never loads GUI code.
            com.realisticcamera.client.ClientSetup.registerConfigScreen();
        }
    }
}
