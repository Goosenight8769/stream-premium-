package com.streamerpremium.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.streamerpremium.StreamerPremiumClient;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** All the settings. Saved to config/streamerpremium.json. */
public final class StreamerConfig {
    public enum Corner {
        TOP_LEFT("Top Left"), TOP_RIGHT("Top Right"), BOTTOM_LEFT("Bottom Left"), BOTTOM_RIGHT("Bottom Right");
        public final String label;
        Corner(String label) { this.label = label; }
        public Corner next() { return values()[(ordinal() + 1) % values().length]; }
    }

    // ---- Connections ----
    public String twitchChannel = "";
    public String youtubeApiKey = "";
    public String youtubeChannelId = "";
    /** Optional. If set, skips the live-stream search (saves a lot of YouTube quota). */
    public String youtubeVideoId = "";
    public int youtubePollSeconds = 10;
    public boolean demoMode = false;

    // ---- Look ----
    public boolean enabled = true;
    public String headerText = "STREAM CHAT";
    public Corner corner = Corner.TOP_LEFT;
    public int offsetX = 4;
    public int offsetY = 4;
    public int width = 210;
    public int maxLines = 8;
    /** 0-100. How dark the see-through background is. */
    public int backgroundOpacity = 55;
    /** Seconds before a message fades away. 0 = never. */
    public int fadeSeconds = 0;
    public boolean showHeader = true;
    public boolean showViewerCount = true;
    public boolean showPlatformIcons = true;
    public boolean useTwitchNameColors = true;
    public boolean textShadow = true;
    public boolean showBorder = true;
    /** Seconds the green/red arrow stays after viewers change. 0 = until the next change. */
    public int arrowSeconds = 0;

    // -------------------------------------------------------------
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static StreamerConfig instance = new StreamerConfig();

    public static StreamerConfig get() { return instance; }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("streamerpremium.json");
    }

    public static void load() {
        Path f = file();
        if (Files.exists(f)) {
            try {
                StreamerConfig c = GSON.fromJson(Files.readString(f, StandardCharsets.UTF_8), StreamerConfig.class);
                if (c != null) instance = c;
            } catch (Exception e) {
                StreamerPremiumClient.LOG.warn("[Streamer Premium] Could not read config, using defaults", e);
            }
        }
        instance.sanitize();
        save();
    }

    public static void save() {
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), GSON.toJson(instance), StandardCharsets.UTF_8);
        } catch (IOException e) {
            StreamerPremiumClient.LOG.warn("[Streamer Premium] Could not save config", e);
        }
    }

    private void sanitize() {
        if (corner == null) corner = Corner.TOP_LEFT;
        if (headerText == null) headerText = "STREAM CHAT";
        if (twitchChannel == null) twitchChannel = "";
        if (youtubeApiKey == null) youtubeApiKey = "";
        if (youtubeChannelId == null) youtubeChannelId = "";
        if (youtubeVideoId == null) youtubeVideoId = "";
        width = clamp(width, 120, 400);
        maxLines = clamp(maxLines, 1, 30);
        backgroundOpacity = clamp(backgroundOpacity, 0, 100);
        youtubePollSeconds = clamp(youtubePollSeconds, 5, 60);
    }

    /** A fingerprint of the connection settings, so we only reconnect when they change. */
    public String connectionKey() {
        return twitchChannel.trim().toLowerCase() + "|" + youtubeApiKey.trim() + "|" + youtubeChannelId.trim()
                + "|" + youtubeVideoId.trim() + "|" + youtubePollSeconds + "|" + demoMode;
    }

    public static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }
}
