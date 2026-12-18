package com.streamerpremium.net;

import com.streamerpremium.config.StreamerConfig;
import com.streamerpremium.data.ChatStore;

/** Starts/stops the Twitch, YouTube and demo feeds based on the config. */
public final class StreamManager {
    private static TwitchConnection twitch;
    private static YouTubeConnection youtube;
    private static DemoFeed demo;
    private static String activeKey = null;

    public static synchronized void applyConfig(boolean force) {
        StreamerConfig c = StreamerConfig.get();
        String key = c.connectionKey();
        if (!force && key.equals(activeKey)) return;
        stopAll();
        ChatStore.clear();
        activeKey = key;

        if (c.demoMode) {
            demo = new DemoFeed();
            demo.start();
            return;
        }
        if (!c.twitchChannel.isBlank()) {
            twitch = new TwitchConnection(c.twitchChannel);
            twitch.start();
        }
        if (!c.youtubeApiKey.isBlank() && (!c.youtubeChannelId.isBlank() || !c.youtubeVideoId.isBlank())) {
            youtube = new YouTubeConnection(c.youtubeApiKey, c.youtubeChannelId, c.youtubeVideoId, c.youtubePollSeconds);
            youtube.start();
        }
        if (twitch == null && youtube == null) {
            ChatStore.system("Open Mod Menu > Streamer Premium to add your Twitch channel / YouTube.");
        }
    }

    public static synchronized boolean twitchActive() { return twitch != null || demo != null; }
    public static synchronized boolean youtubeActive() { return youtube != null || demo != null; }

    private static void stopAll() {
        if (twitch != null) twitch.stop();
        if (youtube != null) youtube.stop();
        if (demo != null) demo.stop();
        twitch = null;
        youtube = null;
        demo = null;
    }

    private StreamManager() {}
}
