package com.example.homemenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

public class MenuScreen extends Screen {
    private static final int BTN_W = 150;
    private static final int BTN_H = 20;
    private static final int GAP = 6;
    private static final String[] TABS = {
            "homemenu.tab.hud", "homemenu.tab.pvp", "homemenu.tab.visual", "homemenu.tab.commands"};

    private static int tab = 0;
    private int slot = 0;

    public MenuScreen() {
        super(Component.translatable("homemenu.title"));
    }

    private int colX(int s) {
        return s % 2 == 0 ? this.width / 2 - BTN_W - GAP / 2 : this.width / 2 + GAP / 2;
    }

    private int rowY(int s) {
        return 62 + (s / 2) * (BTN_H + GAP);
    }

    @Override
    protected void init() {
        slot = 0;

        int tw = 90, tg = 4;
        int tx = this.width / 2 - (TABS.length * tw + (TABS.length - 1) * tg) / 2;
        for (int i = 0; i < TABS.length; i++) {
            final int idx = i;
            Button b = Button.builder(Component.translatable(TABS[i]), btn -> {
                tab = idx;
                rebuildWidgets();
            }).bounds(tx + i * (tw + tg), 28, tw, BTN_H).build();
            b.active = (i != tab);
            addRenderableWidget(b);
        }

        switch (tab) {
            case 0:
                toggle("homemenu.fps", () -> ModState.showFps, v -> ModState.showFps = v);
                toggle("homemenu.ping", () -> ModState.showPing, v -> ModState.showPing = v);
                toggle("homemenu.coords", () -> ModState.showCoords, v -> ModState.showCoords = v);
                toggle("homemenu.clock", () -> ModState.showClock, v -> ModState.showClock = v);
                toggle("homemenu.background", () -> ModState.hudBackground, v -> ModState.hudBackground = v);
                break;
            case 1:
                toggle("homemenu.keystrokes", () -> ModState.showKeystrokes, v -> ModState.showKeystrokes = v);
                toggle("homemenu.cps", () -> ModState.showCps, v -> ModState.showCps = v);
                toggle("homemenu.armor", () -> ModState.showArmor, v -> ModState.showArmor = v);
                toggle("homemenu.effects", () -> ModState.showEffects, v -> ModState.showEffects = v);
                toggle("homemenu.autosprint", () -> ModState.autoSprint, v -> ModState.autoSprint = v);
                break;
            case 2:
                toggle("homemenu.fullbright", () -> ModState.fullbright, v -> ModState.fullbright = v);
                toggle("homemenu.crosshair", () -> ModState.customCrosshair, v -> ModState.customCrosshair = v);
                cycle("homemenu.xstyle", "homemenu.xstyle.", () -> ModState.crosshairStyle,
                        v -> ModState.crosshairStyle = v, 3);
                cycle("homemenu.accent", "homemenu.accent.", () -> ModState.accentIndex,
                        v -> ModState.accentIndex = v, ModState.ACCENTS.length);
                break;
            default:
                command("homemenu.day", "time set day");
                command("homemenu.night", "time set night");
                command("homemenu.clear", "weather clear");
                command("homemenu.rain", "weather rain");
                command("homemenu.survival", "gamemode survival");
                command("homemenu.creative", "gamemode creative");
                break;
        }

        addRenderableWidget(Button.builder(Component.translatable("homemenu.done"), b -> onClose())
                .bounds(this.width / 2 - 50, this.height - 30, 100, BTN_H).build());
    }

    private void toggle(String key, BooleanSupplier get, Consumer<Boolean> set) {
        int s = slot++;
        addRenderableWidget(Button.builder(label(key, get.getAsBoolean()), btn -> {
            boolean value = !get.getAsBoolean();
            set.accept(value);
            btn.setMessage(label(key, value));
        }).bounds(colX(s), rowY(s), BTN_W, BTN_H).build());
    }

    private void cycle(String key, String valuePrefix, IntSupplier get, IntConsumer set, int count) {
        int s = slot++;
        addRenderableWidget(Button.builder(cycleLabel(key, valuePrefix, get.getAsInt()), btn -> {
            int v = (get.getAsInt() + 1) % count;
            set.accept(v);
            btn.setMessage(cycleLabel(key, valuePrefix, v));
        }).bounds(colX(s), rowY(s), BTN_W, BTN_H).build());
    }

    private void command(String key, String cmd) {
        int s = slot++;
        addRenderableWidget(Button.builder(Component.translatable(key), btn -> {
            if (this.minecraft != null && this.minecraft.player != null) {
                this.minecraft.player.connection.sendCommand(cmd);
            }
        }).bounds(colX(s), rowY(s), BTN_W, BTN_H).build());
    }

    private static Component label(String key, boolean on) {
        return Component.translatable(key)
                .append(Component.literal(": "))
                .append(Component.translatable(on ? "homemenu.on" : "homemenu.off"));
    }

    private static Component cycleLabel(String key, String prefix, int v) {
        return Component.translatable(key)
                .append(Component.literal(": "))
                .append(Component.translatable(prefix + v));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 12, 0xFFFFFFFF);
        if (tab == 2) {
            graphics.drawCenteredString(this.font, Component.translatable("homemenu.hint.zoom"),
                    this.width / 2, rowY(4) + 4, 0xFF7FFFD4);
        }
        if (tab == 3) {
            graphics.drawCenteredString(this.font, Component.translatable("homemenu.hint.op"),
                    this.width / 2, rowY(6) + 4, 0xFF7FFFD4);
        }
    }

    @Override
    public void onClose() {
        ModState.save();
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
