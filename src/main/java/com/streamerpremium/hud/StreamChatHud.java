package com.streamerpremium.hud;

import com.streamerpremium.config.StreamerConfig;
import com.streamerpremium.data.ChatStore;
import com.streamerpremium.data.ChatStore.Message;
import com.streamerpremium.data.ChatStore.Platform;
import com.streamerpremium.data.ChatStore.ViewerCount;
import com.streamerpremium.net.StreamManager;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.List;

/** Draws the see-through "STREAM CHAT" panel with viewer counts, like a streaming overlay. */
public final class StreamChatHud {
    private static final int PAD = 5;
    private static final int LINE_H = 11;
    private static final int HEADER_H = 15;

    private static final int WHITE = 0xFFFFFFFF;
    private static final int TWITCH_PURPLE = 0xFF9146FF;
    private static final int YOUTUBE_RED = 0xFFFF0033;
    private static final int LIVE_RED = 0xFFFF3B3B;
    private static final int UP_GREEN = 0xFF3DDC84;
    private static final int DOWN_RED = 0xFFFF4D4D;
    private static final int SYSTEM_GRAY = 0xFFAAAAAA;

    private StreamChatHud() {}

    public static void extract(GuiGraphicsExtractor g, DeltaTracker delta) {
        StreamerConfig c = StreamerConfig.get();
        if (!c.enabled) return;
        Minecraft mc = Minecraft.getInstance();
     if (mc.gui.hud.isHidden()) return;
        Font font = mc.font;

        long now = System.currentTimeMillis();
        List<Message> msgs = ChatStore.latest(c.maxLines);
        if (c.fadeSeconds > 0) msgs.removeIf(m -> now - m.time() > c.fadeSeconds * 1000L);

        int w = c.width;
        int lines = Math.max(1, msgs.size());
        int h = PAD + (c.showHeader ? HEADER_H : 0) + lines * LINE_H + PAD - 2;

        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        int x = switch (c.corner) {
            case TOP_LEFT, BOTTOM_LEFT -> c.offsetX;
            case TOP_RIGHT, BOTTOM_RIGHT -> sw - w - c.offsetX;
        };
        int y = switch (c.corner) {
            case TOP_LEFT, TOP_RIGHT -> c.offsetY;
            case BOTTOM_LEFT, BOTTOM_RIGHT -> sh - h - c.offsetY;
        };

        // ---- see-through background (rounded corners) ----
        int alpha = Math.round(c.backgroundOpacity * 2.55f);
        int bg = (alpha << 24) | 0x0E0E12;
        roundedRect(g, x, y, w, h, bg);
        if (c.showBorder) roundedOutline(g, x, y, w, h, 0x38FFFFFF);

        int cy = y + PAD;

        // ---- header: red live dot, title, viewer counts ----
        if (c.showHeader) {
            boolean live = StreamManager.twitchActive() || StreamManager.youtubeActive();
            int dotColor = live ? pulse(LIVE_RED, now) : 0xFF777777;
            dot(g, x + PAD + 1, cy + 1, dotColor);
            text(g, font, "\u00a7l" + c.headerText, x + PAD + 10, cy, WHITE, c.textShadow);

            if (c.showViewerCount) {
                int rx = x + w - PAD;
                if (StreamManager.youtubeActive()) rx = viewerBadge(g, font, rx, cy, Platform.YOUTUBE, ChatStore.YOUTUBE_VIEWERS, c) - 6;
                if (StreamManager.twitchActive()) viewerBadge(g, font, rx, cy, Platform.TWITCH, ChatStore.TWITCH_VIEWERS, c);
            }
            cy += HEADER_H;
        }

        // ---- messages ----
        if (msgs.isEmpty()) {
            text(g, font, "Waiting for chat...", x + PAD, cy, SYSTEM_GRAY, c.textShadow);
            return;
        }
        int maxRight = x + w - PAD;
        for (Message m : msgs) {
            int fadeAlpha = 255;
            if (c.fadeSeconds > 0) {
                long left = c.fadeSeconds * 1000L - (now - m.time());
                if (left < 1000) fadeAlpha = (int) Math.max(0, left * 255 / 1000);
            }
            if (fadeAlpha < 10) { cy += LINE_H; continue; }

            int lx = x + PAD;
            if (c.showPlatformIcons && m.platform() != Platform.SYSTEM) {
                platformIcon(g, lx, cy, m.platform(), fadeAlpha);
                lx += 12;
            }
            int space = font.width(" ");
            String name = m.user();
            int nameMax = Math.max(30, (maxRight - lx) / 2);
            name = ellipsize(font, name, nameMax);
            int nameColor = withAlpha(m.platform() == Platform.SYSTEM ? 0xFF55FF55 : m.userColor(), fadeAlpha);
            text(g, font, name, lx, cy, nameColor, c.textShadow);
            lx += font.width(name) + space;

            String body = ellipsize(font, m.text(), maxRight - lx);
            int bodyColor = m.platform() == Platform.SYSTEM ? SYSTEM_GRAY : WHITE;
            text(g, font, body, lx, cy, withAlpha(bodyColor, fadeAlpha), c.textShadow);
            cy += LINE_H;
        }
    }

    // ------------------------------------------------------------------ pieces

    /** Draws [icon][count][arrow] ending at {@code right}; returns its left edge. */
    private static int viewerBadge(GuiGraphicsExtractor g, Font font, int right, int y, Platform p, ViewerCount vc, StreamerConfig c) {
        String count = vc.known() ? compact(vc.count()) : "-";
        int dir = vc.known() ? vc.visibleDirection(c.arrowSeconds) : 0;
        int arrowW = dir != 0 ? 7 : 0;
        int countColor = dir > 0 ? UP_GREEN : dir < 0 ? DOWN_RED : WHITE;

        int textW = font.width("\u00a7l" + count);
        int left = right - arrowW - textW - 12;
        platformIcon(g, left, y, p, 255);
        text(g, font, "\u00a7l" + count, left + 12, y, countColor, c.textShadow);
        if (dir > 0) upArrow(g, right - 5, y + 1, UP_GREEN);
        else if (dir < 0) downArrow(g, right - 5, y + 1, DOWN_RED);
        return left;
    }

    private static void platformIcon(GuiGraphicsExtractor g, int x, int y, Platform p, int alpha) {
        if (p == Platform.TWITCH) {
            int col = withAlpha(TWITCH_PURPLE, alpha);
            int white = withAlpha(WHITE, alpha);
            // speech-bubble glyph
            g.fill(x, y, x + 9, y + 7, col);
            g.fill(x + 1, y + 7, x + 4, y + 8, col);
            g.fill(x + 1, y + 8, x + 2, y + 9, col);
            g.fill(x + 3, y + 2, x + 4, y + 5, white);
            g.fill(x + 6, y + 2, x + 7, y + 5, white);
        } else if (p == Platform.YOUTUBE) {
            int col = withAlpha(YOUTUBE_RED, alpha);
            int white = withAlpha(WHITE, alpha);
            // rounded red box with a white play triangle
            g.fill(x + 1, y + 1, x + 9, y + 8, col);
            g.fill(x, y + 2, x + 10, y + 7, col);
            g.fill(x + 4, y + 2, x + 5, y + 7, white);
            g.fill(x + 5, y + 3, x + 6, y + 6, white);
            g.fill(x + 6, y + 4, x + 7, y + 5, white);
        }
    }

    private static void upArrow(GuiGraphicsExtractor g, int x, int y, int color) {
        g.fill(x + 2, y, x + 3, y + 1, color);
        g.fill(x + 1, y + 1, x + 4, y + 2, color);
        g.fill(x, y + 2, x + 5, y + 3, color);
        g.fill(x + 1, y + 3, x + 4, y + 7, color);
    }

    private static void downArrow(GuiGraphicsExtractor g, int x, int y, int color) {
        g.fill(x + 1, y, x + 4, y + 4, color);
        g.fill(x, y + 4, x + 5, y + 5, color);
        g.fill(x + 1, y + 5, x + 4, y + 6, color);
        g.fill(x + 2, y + 6, x + 3, y + 7, color);
    }

    private static void dot(GuiGraphicsExtractor g, int x, int y, int color) {
        g.fill(x + 1, y, x + 5, y + 6, color);
        g.fill(x, y + 1, x + 6, y + 5, color);
    }

    private static void roundedRect(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y, x + w - 2, y + 1, color);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, color);
        g.fill(x, y + 2, x + w, y + h - 2, color);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, color);
        g.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
    }

    private static void roundedOutline(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y - 1, x + w - 2, y, color);
        g.fill(x + 2, y + h, x + w - 2, y + h + 1, color);
        g.fill(x - 1, y + 2, x, y + h - 2, color);
        g.fill(x + w, y + 2, x + w + 1, y + h - 2, color);
        g.fill(x, y + 1, x + 1, y + 2, color);
        g.fill(x + w - 1, y + 1, x + w, y + 2, color);
        g.fill(x, y + h - 2, x + 1, y + h - 1, color);
        g.fill(x + w - 1, y + h - 2, x + w, y + h - 1, color);
    }

    private static void text(GuiGraphicsExtractor g, Font font, String s, int x, int y, int color, boolean shadow) {
        g.text(font, s, x, y, color, shadow);
    }

    private static String ellipsize(Font font, String s, int maxWidth) {
        if (maxWidth <= 0) return "";
        if (font.width(s) <= maxWidth) return s;
        String dots = "...";
        return font.plainSubstrByWidth(s, Math.max(0, maxWidth - font.width(dots))).stripTrailing() + dots;
    }

    private static String compact(int n) {
        if (n < 1000) return Integer.toString(n);
        if (n < 10_000) return String.format("%.1fK", n / 1000.0).replace(".0K", "K");
        if (n < 1_000_000) return (n / 1000) + "K";
        return String.format("%.1fM", n / 1_000_000.0).replace(".0M", "M");
    }

    private static int withAlpha(int argb, int alpha) {
        int a = ((argb >>> 24) * alpha) / 255;
        return (a << 24) | (argb & 0xFFFFFF);
    }

    private static int pulse(int color, long now) {
        double t = (Math.sin(now / 400.0) + 1) / 2; // 0..1
        return withAlpha(color, (int) (160 + 95 * t));
    }
}
