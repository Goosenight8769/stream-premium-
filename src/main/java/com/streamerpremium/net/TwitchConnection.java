package com.streamerpremium.net;

import com.streamerpremium.StreamerPremiumClient;
import com.streamerpremium.config.StreamerConfig;
import com.streamerpremium.data.ChatStore;
import com.streamerpremium.data.ChatStore.Platform;

import javax.net.ssl.SSLSocketFactory;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Reads Twitch chat anonymously (read-only, no login or token needed) over Twitch IRC,
 * and polls the live viewer count from the public decapi.me endpoint.
 */
public final class TwitchConnection {
    private final String channel;
    private volatile boolean running = true;
    private volatile Socket socket;
    private final Thread chatThread;
    private final Thread viewerThread;

    public TwitchConnection(String channel) {
        this.channel = channel.trim().toLowerCase().replace("#", "");
        chatThread = new Thread(this::chatLoop, "StreamerPremium-TwitchChat");
        viewerThread = new Thread(this::viewerLoop, "StreamerPremium-TwitchViewers");
        chatThread.setDaemon(true);
        viewerThread.setDaemon(true);
    }

    public void start() {
        chatThread.start();
        viewerThread.start();
    }

    public void stop() {
        running = false;
        try { if (socket != null) socket.close(); } catch (Exception ignored) {}
        chatThread.interrupt();
        viewerThread.interrupt();
    }

    // ------------------------------------------------------------------ chat
    private void chatLoop() {
        boolean announced = false;
        while (running) {
            try (Socket s = SSLSocketFactory.getDefault().createSocket("irc.chat.twitch.tv", 6697)) {
                socket = s;
                s.setSoTimeout(6 * 60 * 1000); // Twitch PINGs about every 5 minutes
                BufferedWriter out = new BufferedWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8));
                BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));

                send(out, "CAP REQ :twitch.tv/tags twitch.tv/commands");
                send(out, "NICK justinfan" + ThreadLocalRandom.current().nextInt(10000, 99999));
                send(out, "JOIN #" + channel);

                String line;
                while (running && (line = in.readLine()) != null) {
                    if (line.startsWith("PING")) {
                        send(out, "PONG" + line.substring(4));
                        continue;
                    }
                    if (!announced && line.contains(" JOIN #" + channel)) {
                        ChatStore.system("Connected to Twitch chat: " + channel);
                        announced = true;
                    }
                    handle(line);
                }
            } catch (Exception e) {
                if (running) StreamerPremiumClient.LOG.info("[Streamer Premium] Twitch chat disconnected: {}", e.toString());
            }
            sleep(5000);
        }
    }

    private void handle(String raw) {
        Map<String, String> tags = new HashMap<>();
        String line = raw;
        if (line.startsWith("@")) {
            int sp = line.indexOf(' ');
            if (sp < 0) return;
            for (String kv : line.substring(1, sp).split(";")) {
                int eq = kv.indexOf('=');
                if (eq > 0) tags.put(kv.substring(0, eq), kv.substring(eq + 1));
            }
            line = line.substring(sp + 1);
        }
        int idx = line.indexOf(" PRIVMSG #");
        if (idx < 0 || !line.startsWith(":")) return;
        String prefix = line.substring(1, idx);
        int bang = prefix.indexOf('!');
        String nick = bang > 0 ? prefix.substring(0, bang) : prefix;
        int colon = line.indexOf(" :", idx);
        if (colon < 0) return;
        String msg = line.substring(colon + 2);
        if (msg.startsWith("\u0001ACTION ") && msg.endsWith("\u0001")) msg = msg.substring(8, msg.length() - 1);

        String display = tags.getOrDefault("display-name", "");
        if (display.isEmpty()) display = nick;

        int color = ChatStore.colorFor(display);
        String hex = tags.get("color");
        if (StreamerConfig.get().useTwitchNameColors && hex != null && hex.length() == 7 && hex.startsWith("#")) {
            try { color = 0xFF000000 | Integer.parseInt(hex.substring(1), 16); } catch (NumberFormatException ignored) {}
        }
        ChatStore.add(Platform.TWITCH, display, color, msg);
    }

    private static void send(BufferedWriter out, String s) throws java.io.IOException {
        out.write(s);
        out.write("\r\n");
        out.flush();
    }

    // --------------------------------------------------------------- viewers
    private void viewerLoop() {
        while (running) {
            try {
                Http.Response r = Http.get("https://decapi.me/twitch/viewercount/" + Http.enc(channel));
                String body = r.body().trim();
                if (r.status() == 200) {
                    if (body.matches("\\d+")) ChatStore.TWITCH_VIEWERS.set(Integer.parseInt(body));
                    else if (body.toLowerCase().contains("offline")) ChatStore.TWITCH_VIEWERS.set(0);
                }
            } catch (InterruptedException e) {
                return;
            } catch (Exception e) {
                StreamerPremiumClient.LOG.debug("[Streamer Premium] Twitch viewer poll failed", e);
            }
            sleep(30_000);
        }
    }

    private void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
}
