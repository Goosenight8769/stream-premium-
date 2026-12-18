package com.insanedrop.gui;

import com.insanedrop.InsaneDropClient.Config;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;
import java.util.function.Supplier;

/** Settings screen opened from Mod Menu. */
public final class InsaneDropScreen extends Screen {
    private static final int W = 220;
    private final Screen parent;

    public InsaneDropScreen(Screen parent) {
        super(Component.literal("Insane Drop"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        Config c = Config.get();
        int x = this.width / 2 - W / 2;
        int y = this.height / 2 - 70;

        addRenderableWidget(new StringWidget(x, y, W, 12, Component.literal("\u00a76\u00a7lInsane Drop"), this.font));
        y += 20;
        addRenderableWidget(toggle(x, y, "Items lie on the ground", () -> c.enabled, v -> c.enabled = v));
        y += 24;
        addRenderableWidget(toggle(x, y, "Spin while falling", () -> c.spinWhileFalling, v -> c.spinWhileFalling = v));
        y += 24;
        addRenderableWidget(toggle(x, y, "Random direction", () -> c.randomRotation, v -> c.randomRotation = v));
        y += 24;
        addRenderableWidget(toggle(x, y, "Blocks lie flat too", () -> c.flattenBlocks, v -> c.flattenBlocks = v));
        y += 30;
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose()).bounds(x, y, W, 20).build());
    }

    @Override
    public void onClose() {
        Config.save();
        this.minecraft.gui.setScreen(parent);
    }

    private static Button toggle(int x, int y, String label, Supplier<Boolean> get, Consumer<Boolean> set) {
        return Button.builder(text(label, get.get()), b -> {
            set.accept(!get.get());
            b.setMessage(text(label, get.get()));
        }).bounds(x, y, W, 20).build();
    }

    private static Component text(String label, boolean on) {
        return Component.literal(label + ": " + (on ? "\u00a7aON" : "\u00a7cOFF"));
    }
}
