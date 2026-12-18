package com.streamerpremium.data;

import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;

/** Thread-safe store for chat messages and viewer counts. Network threads write, the HUD reads. */
public final class ChatStore {
    public enum Platform { TWITCH, YOUTUBE, SYSTEM }

    public record Message(Platform platform, String user, int userColor, String text, long time) {}

    private static final int KEEP = 100;
    private static final Deque<Message> MESSAGES = new ConcurrentLinkedDeque<>();

    public static final ViewerCount TWITCH_VIEWERS = new ViewerCount();
    public static final ViewerCount YOUTUBE_VIEWERS = new ViewerCount();

    private ChatStore() {}

    public static void add(Platform platform, String user, int userColor, String text) {
        MESSAGES.addLast(new Message(platform, clean(user), userColor, clean(text), System.currentTimeMillis()));
        while (MESSAGES.size() > KEEP) MESSAGES.pollFirst();
    }

    public static void system(String text) {
        add(Platform.SYSTEM, "Streamer Premium", 0xFF55FF55, text);
    }

    /** Newest {@code n} messages, oldest first. */
    public static List<Message> latest(int n) {
        List<Message> out = new ArrayList<>(n);
        Iterator<Message> it = MESSAGES.descendingIterator();
        while (it.hasNext() && out.size() < n) out.add(0, it.next());
        return out;
    }

    public static void clear() {
        MESSAGES.clear();
        TWITCH_VIEWERS.reset();
        YOUTUBE_VIEWERS.reset();
    }

    /** Strip Minecraft formatting codes and control characters from untrusted chat text. */
    private static String clean(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\u00a7' || Character.isISOControl(c)) continue;
            b.append(c);
        }
        return b.toString().trim();
    }

    /** A pleasant, stable color per username (like Twitch's default name colors). */
    private static final int[] PALETTE = {
            0xFF2ECC71, 0xFFFF7F50, 0xFF1E90FF, 0xFFFF69B4, 0xFF9ACD32, 0xFFDAA520,
            0xFF00CED1, 0xFFFF4500, 0xFFB98CFF, 0xFF5FD35F, 0xFFFF6B6B, 0xFF4FC3F7
    };

    public static int colorFor(String user) {
        return PALETTE[Math.floorMod(user.toLowerCase().hashCode(), PALETTE.length)];
    }

    /** Viewer count that remembers whether it last went up or down. */
    public static final class ViewerCount {
        private volatile int count = -1;
        private volatile int direction = 0; // 1 up, -1 down, 0 none
        private volatile long changedAt = 0;

        public synchronized void set(int value) {
            if (count >= 0 && value != count) {
                direction = value > count ? 1 : -1;
                changedAt = System.currentTimeMillis();
            }
            count = value;
        }

        public synchronized void reset() { count = -1; direction = 0; changedAt = 0; }

        public int count() { return count; }
        public boolean known() { return count >= 0; }

        /** Direction to show right now, honoring how long the arrow should stay (0 = until next change). */
        public int visibleDirection(int arrowSeconds) {
            if (direction == 0) return 0;
            if (arrowSeconds > 0 && System.currentTimeMillis() - changedAt > arrowSeconds * 1000L) return 0;
            return direction;
        }
    }
}
