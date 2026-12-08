package com.example.homemenu;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;

public class HomeMenuClient implements ClientModInitializer {
    public static final String MOD_ID = "homemenu";

    private static KeyMapping openKey;
    private static KeyMapping zoomKey;

    private int savedFov = -1;
    private boolean nightVisionApplied = false;
    private boolean sprintForced = false;

    private final Deque<Long> leftClicks = new ArrayDeque<>();
    private final Deque<Long> rightClicks = new ArrayDeque<>();
    private boolean lastLeft = false;
    private boolean lastRight = false;

    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");

    @Override
    public void onInitializeClient() {
        ModState.load();

        // If this line fails to compile, see README (key Category API changed in 1.21.9+).
        KeyMapping.Category category =
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));

        openKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.homemenu.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_HOME, category));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.homemenu.zoom", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, category));

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);

        HudElementRegistry.attachElementAfter(
                VanillaHudElements.MISC_OVERLAYS,
                Identifier.fromNamespaceAndPath(MOD_ID, "info"),
                (graphics, tickCounter) -> renderHud(graphics));

        // Custom crosshair replaces the vanilla one when enabled
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR,
                original -> (graphics, tickCounter) -> {
                    if (ModState.customCrosshair) {
                        renderCrosshair(graphics);
                    } else {
                        original.render(graphics, tickCounter);
                    }
                });
    }

    // ------------------------------------------------------------------ tick

    private void onTick(Minecraft mc) {
        while (openKey.consumeClick()) {
            mc.setScreen(new MenuScreen());
        }

        LocalPlayer player = mc.player;
        if (player == null) {
            nightVisionApplied = false;
            sprintForced = false;
            return;
        }

        if (ModState.fullbright) {
            player.addEffect(new MobEffectInstance(
                    MobEffects.NIGHT_VISION, MobEffectInstance.INFINITE_DURATION, 0, false, false, false));
            nightVisionApplied = true;
        } else if (nightVisionApplied) {
            player.removeEffect(MobEffects.NIGHT_VISION);
            nightVisionApplied = false;
        }

        if (ModState.autoSprint && mc.options.keyUp.isDown()) {
            mc.options.keySprint.setDown(true);
            sprintForced = true;
        } else if (sprintForced) {
            mc.options.keySprint.setDown(false);
            sprintForced = false;
        }

        if (zoomKey.isDown() && savedFov == -1) {
            savedFov = mc.options.fov().get();
            mc.options.fov().set(30);
        } else if (!zoomKey.isDown() && savedFov != -1) {
            mc.options.fov().set(savedFov);
            savedFov = -1;
        }
    }

    // ------------------------------------------------------------------- HUD

    private void trackClicks(Minecraft mc) {
        long now = System.currentTimeMillis();
        boolean left = mc.options.keyAttack.isDown();
        boolean right = mc.options.keyUse.isDown();
        if (left && !lastLeft) leftClicks.addLast(now);
        if (right && !lastRight) rightClicks.addLast(now);
        lastLeft = left;
        lastRight = right;
        while (!leftClicks.isEmpty() && now - leftClicks.peekFirst() > 1000) leftClicks.pollFirst();
        while (!rightClicks.isEmpty() && now - rightClicks.peekFirst() > 1000) rightClicks.pollFirst();
    }

    private void renderHud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null) return;
        trackClicks(mc);
        if (mc.options.hideGui) return;

        int accent = ModState.accent();
        int y = 4;

        if (ModState.showFps) y = line(g, mc, mc.getFps() + " FPS", 4, y, 0xFFFFFFFF);
        if (ModState.showPing) {
            int ping = 0;
            if (mc.getConnection() != null) {
                PlayerInfo info = mc.getConnection().getPlayerInfo(p.getUUID());
                if (info != null) ping = info.getLatency();
            }
            y = line(g, mc, ping + " ms", 4, y, 0xFFFFFFFF);
        }
        if (ModState.showCps) {
            y = line(g, mc, "CPS: " + leftClicks.size() + " | " + rightClicks.size(), 4, y, accent);
        }
        if (ModState.showClock) y = line(g, mc, LocalTime.now().format(CLOCK), 4, y, 0xFFFFFFFF);
        if (ModState.showCoords) {
            y = line(g, mc, String.format(Locale.ROOT, "XYZ: %.1f / %.1f / %.1f",
                    p.getX(), p.getY(), p.getZ()), 4, y, accent);
            line(g, mc, "Facing: " + p.getDirection().getName(), 4, y, accent);
        }

        if (ModState.showKeystrokes) renderKeystrokes(g, mc, accent);
        if (ModState.showArmor) renderArmor(g, mc, p);
        if (ModState.showEffects) renderEffects(g, mc, p, accent);
    }

    private int line(GuiGraphics g, Minecraft mc, String text, int x, int y, int color) {
        if (ModState.hudBackground) {
            g.fill(x - 2, y - 2, x + mc.font.width(text) + 2, y + 10, 0x80000000);
        }
        g.drawString(mc.font, text, x, y, color, true);
        return y + 13;
    }

    private void keyBox(GuiGraphics g, Minecraft mc, int x, int y, int w, int h, String label,
                        boolean down, int accent) {
        int bg = down ? ((accent & 0x00FFFFFF) | 0xB0000000) : 0x80000000;
        g.fill(x, y, x + w, y + h, bg);
        g.drawCenteredString(mc.font, label, x + w / 2, y + (h - 8) / 2, down ? 0xFF000000 : 0xFFFFFFFF);
    }

    private void renderKeystrokes(GuiGraphics g, Minecraft mc, int accent) {
        int x = 6;
        int y = g.guiHeight() - 96;
        int s = 22;
        keyBox(g, mc, x + s + 2, y, s, s, "W", mc.options.keyUp.isDown(), accent);
        keyBox(g, mc, x, y + s + 2, s, s, "A", mc.options.keyLeft.isDown(), accent);
        keyBox(g, mc, x + s + 2, y + s + 2, s, s, "S", mc.options.keyDown.isDown(), accent);
        keyBox(g, mc, x + 2 * (s + 2), y + s + 2, s, s, "D", mc.options.keyRight.isDown(), accent);
        int w = (3 * s + 4 - 2) / 2;
        keyBox(g, mc, x, y + 2 * (s + 2), w, 18, "LMB", mc.options.keyAttack.isDown(), accent);
        keyBox(g, mc, x + w + 2, y + 2 * (s + 2), w, 18, "RMB", mc.options.keyUse.isDown(), accent);
    }

    private void renderArmor(GuiGraphics g, Minecraft mc, LocalPlayer p) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        int x = 6;
        int y = g.guiHeight() / 2 - 36;
        for (EquipmentSlot slot : slots) {
            ItemStack stack = p.getItemBySlot(slot);
            if (stack.isEmpty()) continue;
            g.renderItem(stack, x, y);
            g.renderItemDecorations(mc.font, stack, x, y);
            if (stack.isDamageableItem()) {
                int left = stack.getMaxDamage() - stack.getDamageValue();
                float ratio = left / (float) stack.getMaxDamage();
                int color = ratio > 0.5f ? 0xFF7CFF6B : ratio > 0.2f ? 0xFFFFD23F : 0xFFFF5555;
                g.drawString(mc.font, String.valueOf(left), x + 20, y + 4, color, true);
            }
            y += 18;
        }
    }

    private void renderEffects(GuiGraphics g, Minecraft mc, LocalPlayer p, int accent) {
        int y = g.guiHeight() / 2 - 30;
        for (MobEffectInstance effect : p.getActiveEffects()) {
            String name = effect.getEffect().value().getDisplayName().getString()
                    + " " + (effect.getAmplifier() + 1);
            String time;
            if (effect.isInfiniteDuration()) {
                time = "inf";
            } else {
                int sec = effect.getDuration() / 20;
                time = String.format(Locale.ROOT, "%d:%02d", sec / 60, sec % 60);
            }
            String text = name + "  " + time;
            int x = g.guiWidth() - mc.font.width(text) - 6;
            if (ModState.hudBackground) {
                g.fill(x - 2, y - 2, x + mc.font.width(text) + 2, y + 10, 0x80000000);
            }
            g.drawString(mc.font, text, x, y, accent, true);
            y += 13;
        }
    }

    private void renderCrosshair(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || !mc.options.getCameraType().isFirstPerson()) return;
        int cx = g.guiWidth() / 2;
        int cy = g.guiHeight() / 2;
        int c = ModState.accent();
        switch (ModState.crosshairStyle) {
            case 0 -> g.fill(cx - 1, cy - 1, cx + 1, cy + 1, c);
            case 1 -> {
                g.fill(cx - 4, cy - 1, cx + 4, cy, c);
                g.fill(cx - 1, cy - 4, cx, cy + 4, c);
            }
            default -> {
                g.fill(cx - 7, cy - 1, cx - 2, cy, c);
                g.fill(cx + 2, cy - 1, cx + 7, cy, c);
                g.fill(cx - 1, cy - 7, cx, cy - 2, c);
                g.fill(cx - 1, cy + 2, cx, cy + 7, c);
            }
        }
    }
}
