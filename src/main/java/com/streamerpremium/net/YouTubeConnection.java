package com.streamerpremium.net;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.streamerpremium.StreamerPremiumClient;
import com.streamerpremium.data.ChatStore;
import com.streamerpremium.data.ChatStore.Platform;

/**
 * Reads YouTube live chat and the concurrent viewer count with the YouTube Data API v3.
 * Needs a free API key. Finds your live stream from your channel ID, or uses a video ID you give it.
 */
public final class YouTubeConnection {
    private static final String API = "https://www.googleapis.com/youtube/v3/";

    private final String apiKey;
    private final String channelId;
    private final String fixedVideoId;
    private final int minPollMs;
    private volatile boolean running = true;
    private final Thread thread;

    public YouTubeConnection(String apiKey, String channelId, String videoId, int pollSeconds) {
        this.apiKey = apiKey.trim();
        this.channelId = channelId.trim();
        this.fixedVideoId = extractVideoId(videoId.trim());
        this.minPollMs = pollSeconds * 1000;
        thread = new Thread(this::loop, "StreamerPremium-YouTube");
        thread.setDaemon(true);
    }

    public void start() { thread.start(); }

    public void stop() {
        running = false;
        thread.interrupt();
    }

    private void loop() {
        String lastError = "";
        while (running) {
            try {
                String videoId = fixedVideoId.isEmpty() ? findLiveVideo() : fixedVideoId;
                if (videoId == null) {
                    if (!pause(120_000)) return; // not live yet; searching costs quota so don't spam it
                    continue;
                }
                JsonObject details = liveDetails(videoId);
                String chatId = details == null ? null : str(details, "activeLiveChatId");
                if (chatId == null) {
                    report("YouTube: no live chat found for that stream yet. Retrying in 1 min.");
                    if (!pause(60_000)) return;
                    continue;
                }
                updateViewers(details);
                ChatStore.system("Connected to YouTube live chat");
                readChat(videoId, chatId);
                lastError = "";
            } catch (InterruptedException e) {
                return;
            } catch (ApiException e) {
                if (!e.getMessage().equals(lastError)) {
                    ChatStore.system("YouTube error: " + e.getMessage());
                    lastError = e.getMessage();
                }
                if (!pause(e.status == 403 ? 300_000 : 60_000)) return;
            } catch (Exception e) {
                StreamerPremiumClient.LOG.info("[Streamer Premium] YouTube connection problem: {}", e.toString());
                if (!pause(30_000)) return;
            }
        }
    }

    /** Sleep that returns false if we were stopped. */
    private boolean pause(long ms) {
        try {
            sleep(ms);
            return true;
        } catch (InterruptedException e) {
            return false;
        }
    }

    private void readChat(String videoId, String chatId) throws Exception {
        String pageToken = null;
        boolean first = true;
        long lastViewerPoll = System.currentTimeMillis();
        while (running) {
            String url = API + "liveChat/messages?part=snippet,authorDetails&maxResults=200&liveChatId=" + Http.enc(chatId)
                    + "&key=" + Http.enc(apiKey) + (pageToken != null ? "&pageToken=" + Http.enc(pageToken) : "");
            JsonObject res = call(url);
            pageToken = str(res, "nextPageToken");
            JsonArray items = res.has("items") ? res.getAsJsonArray("items") : new JsonArray();

            // On first connect only show the last few messages, not the whole backlog.
            int start = first ? Math.max(0, items.size() - 8) : 0;
            for (int i = start; i < items.size(); i++) {
                JsonObject item = items.get(i).getAsJsonObject();
                JsonObject snip = item.getAsJsonObject("snippet");
                JsonObject author = item.getAsJsonObject("authorDetails");
                if (snip == null || author == null) continue;
                String text = str(snip, "displayMessage");
                if (text == null && snip.has("textMessageDetails")) text = str(snip.getAsJsonObject("textMessageDetails"), "messageText");
                if (text == null || text.isEmpty()) continue;
                String name = str(author, "displayName");
                if (name == null) name = "YouTube user";
                if (name.startsWith("@")) name = name.substring(1);
                ChatStore.add(Platform.YOUTUBE, name, ChatStore.colorFor(name), text);
            }
            first = false;

            if (res.has("offlineAt")) {
                ChatStore.system("YouTube stream ended");
                ChatStore.YOUTUBE_VIEWERS.set(0);
                return;
            }
            if (System.currentTimeMillis() - lastViewerPoll > 30_000) {
                JsonObject d = liveDetails(videoId);
                if (d != null) updateViewers(d);
                lastViewerPoll = System.currentTimeMillis();
            }
            long wait = res.has("pollingIntervalMillis") ? res.get("pollingIntervalMillis").getAsLong() : minPollMs;
            sleep(Math.max(wait, minPollMs));
        }
    }

    private String findLiveVideo() throws Exception {
        if (channelId.isEmpty()) {
            report("YouTube: set your Channel ID (or a Video ID) in Streamer Premium settings.");
            return null;
        }
        JsonObject res = call(API + "search?part=id&eventType=live&type=video&maxResults=1&channelId="
                + Http.enc(channelId) + "&key=" + Http.enc(apiKey));
        JsonArray items = res.getAsJsonArray("items");
        if (items == null || items.isEmpty()) {
            report("YouTube: channel isn't live right now. Checking again every 2 min.");
            ChatStore.YOUTUBE_VIEWERS.set(0);
            return null;
        }
        JsonObject id = items.get(0).getAsJsonObject().getAsJsonObject("id");
        return id == null ? null : str(id, "videoId");
    }

    private JsonObject liveDetails(String videoId) throws Exception {
        JsonObject res = call(API + "videos?part=liveStreamingDetails&id=" + Http.enc(videoId) + "&key=" + Http.enc(apiKey));
        JsonArray items = res.getAsJsonArray("items");
        if (items == null || items.isEmpty()) return null;
        return items.get(0).getAsJsonObject().getAsJsonObject("liveStreamingDetails");
    }

    private void updateViewers(JsonObject details) {
        String v = str(details, "concurrentViewers");
        if (v != null && v.matches("\\d+")) ChatStore.YOUTUBE_VIEWERS.set(Integer.parseInt(v));
    }

    private JsonObject call(String url) throws Exception {
        Http.Response r = Http.get(url);
        JsonObject json;
        try {
            json = JsonParser.parseString(r.body()).getAsJsonObject();
        } catch (Exception e) {
            throw new ApiException(r.status(), "HTTP " + r.status());
        }
        if (r.status() != 200) {
            String msg = "HTTP " + r.status();
            if (json.has("error")) {
                JsonObject err = json.getAsJsonObject("error");
                String m = str(err, "message");
                if (m != null) msg = m.replaceAll("<[^>]+>", "");
            }
            throw new ApiException(r.status(), msg);
        }
        return json;
    }

    private String lastReport = "";
    private void report(String msg) {
        if (!msg.equals(lastReport)) {
            ChatStore.system(msg);
            lastReport = msg;
        }
    }

    private static String str(JsonObject o, String key) {
        JsonElement e = o.get(key);
        return e == null || e.isJsonNull() ? null : e.getAsString();
    }

    /** Accepts a bare video ID or a youtube.com / youtu.be link. */
    static String extractVideoId(String s) {
        if (s.isEmpty()) return s;
        String[] markers = {"v=", "youtu.be/", "/live/", "/shorts/"};
        for (String m : markers) {
            int i = s.indexOf(m);
            if (i >= 0) {
                String rest = s.substring(i + m.length());
                int end = 0;
                while (end < rest.length() && (Character.isLetterOrDigit(rest.charAt(end)) || rest.charAt(end) == '-' || rest.charAt(end) == '_')) end++;
                return rest.substring(0, end);
            }
        }
        return s;
    }

    private void sleep(long ms) throws InterruptedException {
        if (!running) throw new InterruptedException();
        Thread.sleep(ms);
    }

    private static final class ApiException extends Exception {
        final int status;
        ApiException(int status, String msg) { super(msg); this.status = status; }
    }
}
