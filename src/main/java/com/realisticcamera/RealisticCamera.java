package com.realisticcamera;

import com.mojang.logging.LogUtils;
import com.realisticcamera.client.ClientEvents;
import com.realisticcamera.client.ClientSetup;
import com.realisticcamera.client.gui.RCConfigScreen;
import com.realisticcamera.config.RCConfig;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

/**
 * Realistic Camera - client-side only.
 *
 * <p>{@code dist = Dist.CLIENT} means this class (and everything it references) is never loaded on a dedicated
 * server, so all client code can be used here freely.</p>
 */
@Mod(value = RealisticCamera.MOD_ID, dist = Dist.CLIENT)
public class RealisticCamera {
    public static final String MOD_ID = "realisticcamera";
    public static final Logger LOGGER = LogUtils.getLogger();

    public RealisticCamera(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, RCConfig.SPEC);
        // The "Config" button in the mod list (the in-game menu is also on a key, F8 by default).
        container.registerExtensionPoint(IConfigScreenFactory.class,
                (IConfigScreenFactory) (modContainer, parent) -> new RCConfigScreen(parent));

        // Registered by hand (instead of @EventBusSubscriber) so the bus is explicit on every NeoForge 21.1.x.
        modBus.addListener(ClientSetup::registerKeys);
        modBus.addListener(ClientSetup::addLayers);
        NeoForge.EVENT_BUS.register(ClientEvents.class);
    }
}
