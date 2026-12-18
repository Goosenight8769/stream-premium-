package com.extremesaturation;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ExtremeSaturationClient implements ClientModInitializer {
    public static final String MOD_ID = "extremesaturation";
    public static final Logger LOG = LoggerFactory.getLogger("Extreme Saturation");

    /** Strength presets that ship as screen effects: 100% to 300% in steps of 5. */
    public static final int MIN_PERCENT = 100;
    public static final int MAX_PERCENT = 300;
    public static final int STEP = 5;

    @Override
    public void onInitializeClient() {
        Config.load();
        LOG.info("Extreme Saturation loaded ({}%)", Config.get().percent);
    }

    /** The screen effect to apply right now, or null when it should be off. */
    public static Identifier currentEffect() {
        Config c = Config.get();
        if (!c.enabled || c.percent <= MIN_PERCENT) return null;
        return Identifier.fromNamespaceAndPath(MOD_ID, "saturation_" + c.percent);
    }

    /** Settings, saved to config/extremesaturation.json. */
    public static final class Config {
        public boolean enabled = true;
        public int percent = 180;

        private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
        private static Config instance = new Config();

        public static Config get() { return instance; }

        private static Path file() {
            return FabricLoader.getInstance().getConfigDir().resolve("extremesaturation.json");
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
            instance.percent = snap(instance.percent);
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

        public static int snap(int p) {
            p = Math.max(MIN_PERCENT, Math.min(MAX_PERCENT, p));
            return Math.round(p / (float) STEP) * STEP;
        }
    }
}
