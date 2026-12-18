package com.streamerpremium.gui;

import com.streamerpremium.config.StreamerConfig;
import com.streamerpremium.net.StreamManager;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/** Settings screen opened from Mod Menu. Two tabs: Connections and Look. */
public final class StreamerConfigScreen extends Screen {
    private static final int COL_W = 150;
    private static final int ROW = 22;

    private final Screen parent;
    private final int page;

    public StreamerConfigScreen(Screen parent, int page) {
        super(Component.literal("Streamer Premium"));
        this.parent = parent;
        this.page = page;
    }

    @Override
    protected void init() {
        StreamerConfig c = StreamerConfig.get();
        int left = this.width / 2 - COL_W - 5;
        int right = this.width / 2 + 5;
        int top = 34;

        // ---- tabs ----
        addRenderableWidget(Button.builder(Component.literal(page == 0 ? "\u00a7a\u00a7l> Connections <" : "Connections"),
                b -> switchTo(0)).bounds(left, 8, COL_W, 20).build());
        addRenderableWidget(Button.builder(Component.literal(page == 1 ? "\u00a7a\u00a7l> Look <" : "Look"),
                b -> switchTo(1)).bounds(right, 8, COL_W, 20).build());

        if (page == 0) {
            int y = top;
            y = textField(left, y, "Twitch channel name", c.twitchChannel, 64, v -> c.twitchChannel = v);
            y = textField(left, y, "YouTube API key", c.youtubeApiKey, 128, v -> c.youtubeApiKey = v);
            y = textField(left, y, "YouTube channel ID (UC...)", c.youtubeChannelId, 64, v -> c.youtubeChannelId = v);
            textField(left, y, "YouTube video ID or link (optional)", c.youtubeVideoId, 200, v -> c.youtubeVideoId = v);

            int ry = top + 10;
            addRenderableWidget(new IntSlider(right, ry, COL_W, 5, 60, () -> c.youtubePollSeconds, v -> c.youtubePollSeconds = v,
                    v -> "YouTube check: " + v + "s"));
            ry += ROW;
            addRenderableWidget(toggle(right, ry, "Demo mode", () -> c.demoMode, v -> c.demoMode = v));
            ry += ROW;
            addRenderableWidget(toggle(right, ry, "Twitch name colors", () -> c.useTwitchNameColors, v -> c.useTwitchNameColors = v));
            ry += ROW;
            addRenderableWidget(Button.builder(Component.literal("\u00a7eReconnect now"), b -> {
                StreamerConfig.save();
                StreamManager.applyConfig(true);
            }).bounds(right, ry, COL_W, 20).build());
        } else {
            int y = top;
            addRenderableWidget(toggle(left, y, "Overlay", () -> c.enabled, v -> c.enabled = v));
            y += ROW;
            addRenderableWidget(Button.builder(Component.literal("Position: " + c.corner.label), b -> {
                c.corner = c.corner.next();
                b.setMessage(Component.literal("Position: " + c.corner.label));
            }).bounds(left, y, COL_W, 20).build());
            y += ROW;
            addRenderableWidget(new IntSlider(left, y, COL_W, 0, 300, () -> c.offsetX, v -> c.offsetX = v, v -> "Offset X: " + v));
            y += ROW;
            addRenderableWidget(new IntSlider(left, y, COL_W, 0, 300, () -> c.offsetY, v -> c.offsetY = v, v -> "Offset Y: " + v));
            y += ROW;
            addRenderableWidget(new IntSlider(left, y, COL_W, 120, 400, () -> c.width, v -> c.width = v, v -> "Width: " + v));
            y += ROW;
            addRenderableWidget(new IntSlider(left, y, COL_W, 1, 30, () -> c.maxLines, v -> c.maxLines = v, v -> "Messages shown: " + v));
            y += ROW;
            textField(left, y, "Header text", c.headerText, 32, v -> c.headerText = v);

            int ry = top;
            addRenderableWidget(new IntSlider(right, ry, COL_W, 0, 100, () -> c.backgroundOpacity, v -> c.backgroundOpacity = v,
                    v -> "Background: " + v + "%"));
            ry += ROW;
            addRenderableWidget(new IntSlider(right, ry, COL_W, 0, 120, () -> c.fadeSeconds, v -> c.fadeSeconds = v,
                    v -> v == 0 ? "Fade messages: Never" : "Fade messages: " + v + "s"));
            ry += ROW;
            addRenderableWidget(new IntSlider(right, ry, COL_W, 0, 60, () -> c.arrowSeconds, v -> c.arrowSeconds = v,
                    v -> v == 0 ? "Viewer arrow: Always" : "Viewer arrow: " + v + "s"));
            ry += ROW;
            addRenderableWidget(toggle(right, ry, "Header", () -> c.showHeader, v -> c.showHeader = v));
            ry += ROW;
            addRenderableWidget(toggle(right, ry, "Viewer count", () -> c.showViewerCount, v -> c.showViewerCount = v));
            ry += ROW;
            addRenderableWidget(toggle(right, ry, "Platform icons", () -> c.showPlatformIcons, v -> c.showPlatformIcons = v));
            ry += ROW;
            addRenderableWidget(toggle(right, ry, "Text shadow", () -> c.textShadow, v -> c.textShadow = v));
            ry += ROW;
            addRenderableWidget(toggle(right, ry, "Border", () -> c.showBorder, v -> c.showBorder = v));
        }

        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(this.width / 2 - 100, this.height - 26, 200, 20).build());
    }

    @Override
    public void onClose() {
        StreamerConfig.save();
        StreamManager.applyConfig(false);
        this.minecraft.gui.setScreen(parent);
    }

    private void switchTo(int newPage) {
        if (newPage != page) this.minecraft.gui.setScreen(new StreamerConfigScreen(parent, newPage));
    }

    /** Label + text box. Returns the next free y. */
    private int textField(int x, int y, String label, String value, int maxLen, Consumer<String> onChange) {
        addRenderableWidget(new StringWidget(x, y, COL_W, 10, Component.literal(label), this.font));
        EditBox box = new EditBox(this.font, x, y + 11, COL_W, 18, Component.literal(label));
        box.setMaxLength(maxLen);
        box.setValue(value);
        box.setResponder(onChange);
        addRenderableWidget(box);
        return y + 11 + 18 + 6;
    }

    private static Button toggle(int x, int y, String label, Supplier<Boolean> get, Consumer<Boolean> set) {
        return Button.builder(toggleText(label, get.get()), b -> {
            set.accept(!get.get());
            b.setMessage(toggleText(label, get.get()));
        }).bounds(x, y, COL_W, 20).build();
    }

    private static Component toggleText(String label, boolean on) {
        return Component.literal(label + ": " + (on ? "\u00a7aON" : "\u00a7cOFF"));
    }

    /** Integer slider bound to a config value. */
    private static final class IntSlider extends AbstractSliderButton {
        private final int min, max;
        private final IntConsumer set;
        private final IntFunction<String> label;

        IntSlider(int x, int y, int w, int min, int max, IntSupplier get, IntConsumer set, IntFunction<String> label) {
            super(x, y, w, 20, Component.empty(), (StreamerConfig.clamp(get.getAsInt(), min, max) - min) / (double) (max - min));
            this.min = min;
            this.max = max;
            this.set = set;
            this.label = label;
            updateMessage();
        }

        private int current() { return min + (int) Math.round(this.value * (max - min)); }

        @Override
        protected void updateMessage() { setMessage(Component.literal(label.apply(current()))); }

        @Override
        protected void applyValue() { set.accept(current()); }
    }
}
