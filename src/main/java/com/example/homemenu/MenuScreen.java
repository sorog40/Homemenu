package com.example.homemenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public class MenuScreen extends Screen {
    private static final int BTN_W = 150;
    private static final int BTN_H = 20;
    private static final int GAP = 6;

    public MenuScreen() {
        super(Component.translatable("homemenu.title"));
    }

    @Override
    protected void init() {
        int left = this.width / 2 - BTN_W - GAP / 2;
        int right = this.width / 2 + GAP / 2;
        int step = BTN_H + GAP;

        // --- Client features ---
        int y = 52;
        toggle(left, y, "homemenu.fullbright", () -> ModState.fullbright, v -> ModState.fullbright = v);
        toggle(right, y, "homemenu.autosprint", () -> ModState.autoSprint, v -> ModState.autoSprint = v);
        y += step;
        toggle(left, y, "homemenu.coords", () -> ModState.showCoords, v -> ModState.showCoords = v);
        toggle(right, y, "homemenu.fps", () -> ModState.showFps, v -> ModState.showFps = v);

        // --- Quick commands ---
        y += step + 32;
        command(left, y, "homemenu.day", "time set day");
        command(right, y, "homemenu.night", "time set night");
        y += step;
        command(left, y, "homemenu.clear", "weather clear");
        command(right, y, "homemenu.rain", "weather rain");
        y += step;
        command(left, y, "homemenu.survival", "gamemode survival");
        command(right, y, "homemenu.creative", "gamemode creative");

        // --- Close ---
        addRenderableWidget(Button.builder(Component.translatable("homemenu.done"), b -> onClose())
                .bounds(this.width / 2 - 50, this.height - 30, 100, BTN_H).build());
    }

    private void toggle(int x, int y, String key, BooleanSupplier get, Consumer<Boolean> set) {
        addRenderableWidget(Button.builder(label(key, get.getAsBoolean()), btn -> {
            boolean value = !get.getAsBoolean();
            set.accept(value);
            btn.setMessage(label(key, value));
        }).bounds(x, y, BTN_W, BTN_H).build());
    }

    private void command(int x, int y, String key, String cmd) {
        addRenderableWidget(Button.builder(Component.translatable(key), btn -> {
            if (this.minecraft != null && this.minecraft.player != null) {
                this.minecraft.player.connection.sendCommand(cmd);
            }
        }).bounds(x, y, BTN_W, BTN_H).build());
    }

    private static Component label(String key, boolean on) {
        return Component.translatable(key)
                .append(Component.literal(": "))
                .append(Component.translatable(on ? "homemenu.on" : "homemenu.off"));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 20, 0xFFFFFFFF);
        graphics.drawCenteredString(this.font, Component.translatable("homemenu.section.client"),
                this.width / 2, 40, 0xFF7FFFD4);
        graphics.drawCenteredString(this.font, Component.translatable("homemenu.section.commands"),
                this.width / 2, 52 + (BTN_H + GAP) * 2 + 16, 0xFF7FFFD4);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
