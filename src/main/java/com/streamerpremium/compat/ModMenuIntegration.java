package com.streamerpremium.compat;

import com.streamerpremium.gui.StreamerConfigScreen;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/** Adds the "Config" button for Streamer Premium in Mod Menu. */
public final class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> new StreamerConfigScreen(parent, 0);
    }
}
