package com.streamerpremium.net;

import com.streamerpremium.data.ChatStore;
import com.streamerpremium.data.ChatStore.Platform;

import java.util.concurrent.ThreadLocalRandom;

/** Fake chat and viewer changes, for testing the look without being live. */
public final class DemoFeed {
    private static final String[] USERS = {
            "pixelpanda42", "creeperkid09", "blockqueen", "diamondhands77", "netherwalker",
            "lavasurfer", "endermanfan", "redstone_rex", "cozybuilder", "speedrunsam"
    };
    private static final String[] LINES = {
            "w", "can you rate base atleast", "LETS GOOO", "check back", "why am i ignored bruh",
            "that was so close", "build a farm next", "first time here, love the stream!",
            "go to the nether", "gg", "how many diamonds do you have", "the 3 20ms",
            "i'm lagging lol", "nice shot", "what seed is this"
    };

    private volatile boolean running = true;
    private final Thread thread = new Thread(this::loop, "StreamerPremium-Demo");

    public void start() {
        thread.setDaemon(true);
        thread.start();
    }

    public void stop() {
        running = false;
        thread.interrupt();
    }

    private void loop() {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        int twitch = 23, yt = 5;
        ChatStore.TWITCH_VIEWERS.set(twitch);
        ChatStore.YOUTUBE_VIEWERS.set(yt);
        int tick = 0;
        while (running) {
            String user = USERS[r.nextInt(USERS.length)];
            Platform p = r.nextBoolean() ? Platform.TWITCH : Platform.YOUTUBE;
            ChatStore.add(p, user, ChatStore.colorFor(user), LINES[r.nextInt(LINES.length)]);
            if (++tick % 4 == 0) {
                twitch = Math.max(0, twitch + r.nextInt(-3, 4));
                yt = Math.max(0, yt + r.nextInt(-2, 3));
                ChatStore.TWITCH_VIEWERS.set(twitch);
                ChatStore.YOUTUBE_VIEWERS.set(yt);
            }
            try {
                Thread.sleep(r.nextLong(1200, 3200));
            } catch (InterruptedException e) {
                return;
            }
        }
    }
}
