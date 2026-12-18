package com.extremesaturation.gui;

import com.extremesaturation.ExtremeSaturationClient;
import com.extremesaturation.ExtremeSaturationClient.Config;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Settings screen opened from Mod Menu. Changes show up live in the world behind it. */
public final class SaturationScreen extends Screen {
    private static final int W = 200;
    private final Screen parent;

    public SaturationScreen(Screen parent) {
        super(Component.literal("Extreme Saturation"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        Config c = Config.get();
        int x = this.width / 2 - W / 2;
        int y = this.height / 2 - 60;

        addRenderableWidget(new StringWidget(x, y, W, 12, Component.literal("\u00a7a\u00a7lExtreme Saturation"), this.font));
        y += 20;

        addRenderableWidget(Button.builder(onOff(c.enabled), b -> {
            c.enabled = !c.enabled;
            b.setMessage(onOff(c.enabled));
        }).bounds(x, y, W, 20).build());
        y += 24;

        PercentSlider slider = new PercentSlider(x, y, W);
        addRenderableWidget(slider);
        y += 24;

        // Quick presets
        int pw = (W - 9) / 4;
        String[] names = {"Subtle", "Vivid", "Extreme", "Insane"};
        int[] values = {130, 160, 200, 300};
        for (int i = 0; i < 4; i++) {
            int v = values[i];
            addRenderableWidget(Button.builder(Component.literal(names[i]), b -> {
                c.percent = v;
                c.enabled = true;
                this.rebuildScreen();
            }).bounds(x + i * (pw + 3), y, pw, 20).build());
        }
        y += 30;

        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(x, y, W, 20).build());
    }

    private void rebuildScreen() {
        this.minecraft.gui.setScreen(new SaturationScreen(parent));
    }

    @Override
    public void onClose() {
        Config.save();
        this.minecraft.gui.setScreen(parent);
    }

    private static Component onOff(boolean on) {
        return Component.literal("Saturation: " + (on ? "\u00a7aON" : "\u00a7cOFF"));
    }

    private static final class PercentSlider extends AbstractSliderButton {
        private static final int MIN = ExtremeSaturationClient.MIN_PERCENT;
        private static final int MAX = ExtremeSaturationClient.MAX_PERCENT;

        PercentSlider(int x, int y, int w) {
            super(x, y, w, 20, Component.empty(), (Config.get().percent - MIN) / (double) (MAX - MIN));
            updateMessage();
        }

        private int current() { return Config.snap(MIN + (int) Math.round(this.value * (MAX - MIN))); }

        @Override
        protected void updateMessage() {
            int p = current();
            String word = p <= 100 ? "Normal" : p < 150 ? "Subtle" : p < 190 ? "Vivid" : p < 250 ? "Extreme" : "INSANE";
            setMessage(Component.literal("Strength: " + p + "% (" + word + ")"));
        }

        @Override
        protected void applyValue() { Config.get().percent = current(); }
    }
}
