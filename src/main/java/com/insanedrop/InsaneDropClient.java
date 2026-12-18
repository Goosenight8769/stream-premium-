package com.insanedrop;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class InsaneDropClient implements ClientModInitializer {
    public static final Logger LOG = LoggerFactory.getLogger("Insane Drop");

    @Override
    public void onInitializeClient() {
        Config.load();
        LOG.info("Insane Drop loaded");
    }

    /** Settings, saved to config/insanedrop.json. */
    public static final class Config {
        /** Items lie flat / blocks sit on the ground. */
        public boolean enabled = true;
        /** Items still spin while they are falling through the air. */
        public boolean spinWhileFalling = true;
        /** Each item on the ground faces a random direction (otherwise all face the same way). */
        public boolean randomRotation = true;
        /** Blocks also lie down flat like items instead of standing as a cube. */
        public boolean flattenBlocks = false;

        private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
        private static Config instance = new Config();

        public static Config get() { return instance; }

        private static Path file() {
            return FabricLoader.getInstance().getConfigDir().resolve("insanedrop.json");
        }

        public static void load() {
            try {
                if (Files.exists(file())) {
                    Config c = GSON.fromJson(Files.readString(file(), StandardCharsets.UTF_8), Config.class);
                    if (c != null) instance = c;
                }
            } catch (Exception e) {
                LOG.warn("Could not read config, using defaults", e);
            }
            save();
        }

        public static void save() {
            try {
                Files.createDirectories(file().getParent());
                Files.writeString(file(), GSON.toJson(instance), StandardCharsets.UTF_8);
            } catch (Exception e) {
                LOG.warn("Could not save config", e);
            }
        }
    }
}
