package com.example.homemenu;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

public class HomeMenuClient implements ClientModInitializer {
    public static final String MOD_ID = "homemenu";

    private static KeyMapping openKey;
    private static KeyMapping zoomKey;

    private int savedFov = -1;
    private boolean nightVisionApplied = false;
    private boolean sprintForced = false;

    @Override
    public void onInitializeClient() {
        // If this line fails to compile, see the note in README (Category API changed in 1.21.9+).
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
    }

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

        // Fullbright via a client-side night vision effect
        if (ModState.fullbright) {
            player.addEffect(new MobEffectInstance(
                    MobEffects.NIGHT_VISION, MobEffectInstance.INFINITE_DURATION, 0, false, false, false));
            nightVisionApplied = true;
        } else if (nightVisionApplied) {
            player.removeEffect(MobEffects.NIGHT_VISION);
            nightVisionApplied = false;
        }

        // Auto-sprint: hold sprint while moving forward
        if (ModState.autoSprint && mc.options.keyUp.isDown()) {
            mc.options.keySprint.setDown(true);
            sprintForced = true;
        } else if (sprintForced) {
            mc.options.keySprint.setDown(false);
            sprintForced = false;
        }

        // Zoom: hold the key to drop FOV to 30
        if (zoomKey.isDown() && savedFov == -1) {
            savedFov = mc.options.fov().get();
            mc.options.fov().set(30);
        } else if (!zoomKey.isDown() && savedFov != -1) {
            mc.options.fov().set(savedFov);
            savedFov = -1;
        }
    }

    private void renderHud(net.minecraft.client.gui.GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        int y = 4;
        if (ModState.showFps) {
            graphics.drawString(mc.font, mc.getFps() + " FPS", 4, y, 0xFFFFFFFF, true);
            y += 11;
        }
        if (ModState.showCoords) {
            String xyz = String.format(Locale.ROOT, "XYZ: %.1f / %.1f / %.1f",
                    mc.player.getX(), mc.player.getY(), mc.player.getZ());
            graphics.drawString(mc.font, xyz, 4, y, 0xFF7FFFD4, true);
            y += 11;
            graphics.drawString(mc.font, "Facing: " + mc.player.getDirection().getName(),
                    4, y, 0xFF7FFFD4, true);
        }
    }
}
