package com.streamerpremium;

import com.streamerpremium.config.StreamerConfig;
import com.streamerpremium.hud.StreamChatHud;
import com.streamerpremium.net.StreamManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class StreamerPremiumClient implements ClientModInitializer {
    public static final String MOD_ID = "streamerpremium";
    public static final Logger LOG = LoggerFactory.getLogger("Streamer Premium");

    @Override
    public void onInitializeClient() {
        StreamerConfig.load();
        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath(MOD_ID, "stream_chat"),
                StreamChatHud::extract);
        StreamManager.applyConfig(true);
        LOG.info("Streamer Premium loaded");
    }
}
