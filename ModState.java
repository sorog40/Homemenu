package com.example.homemenu;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Settings, saved to config/homemenu.properties. */
public final class ModState {
    public static boolean fullbright = false;
    public static boolean autoSprint = false;

    public static boolean showFps = true;
    public static boolean showPing = true;
    public static boolean showCoords = true;
    public static boolean showClock = false;
    public static boolean showCps = true;
    public static boolean showKeystrokes = true;
    public static boolean showArmor = true;
    public static boolean showEffects = true;
    public static boolean hudBackground = true;

    public static boolean customCrosshair = true;
    public static int crosshairStyle = 2; // 0 dot, 1 cross, 2 gap-cross
    public static int accentIndex = 0;

    public static final int[] ACCENTS = {
            0xFF40E0D0, // cyan
            0xFFFF5FA2, // pink
            0xFF7CFF6B, // green
            0xFFFFA63D, // orange
            0xFFFFFFFF  // white
    };

    private ModState() {}

    public static int accent() {
        return ACCENTS[Math.floorMod(accentIndex, ACCENTS.length)];
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("homemenu.properties");
    }

    public static void load() {
        Path f = file();
        if (!Files.exists(f)) return;
        try (InputStream in = Files.newInputStream(f)) {
            Properties p = new Properties();
            p.load(in);
            fullbright = b(p, "fullbright", fullbright);
            autoSprint = b(p, "autoSprint", autoSprint);
            showFps = b(p, "showFps", showFps);
            showPing = b(p, "showPing", showPing);
            showCoords = b(p, "showCoords", showCoords);
            showClock = b(p, "showClock", showClock);
            showCps = b(p, "showCps", showCps);
            showKeystrokes = b(p, "showKeystrokes", showKeystrokes);
            showArmor = b(p, "showArmor", showArmor);
            showEffects = b(p, "showEffects", showEffects);
            hudBackground = b(p, "hudBackground", hudBackground);
            customCrosshair = b(p, "customCrosshair", customCrosshair);
            crosshairStyle = i(p, "crosshairStyle", crosshairStyle);
            accentIndex = i(p, "accentIndex", accentIndex);
        } catch (IOException ignored) {
        }
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("fullbright", String.valueOf(fullbright));
        p.setProperty("autoSprint", String.valueOf(autoSprint));
        p.setProperty("showFps", String.valueOf(showFps));
        p.setProperty("showPing", String.valueOf(showPing));
        p.setProperty("showCoords", String.valueOf(showCoords));
        p.setProperty("showClock", String.valueOf(showClock));
        p.setProperty("showCps", String.valueOf(showCps));
        p.setProperty("showKeystrokes", String.valueOf(showKeystrokes));
        p.setProperty("showArmor", String.valueOf(showArmor));
        p.setProperty("showEffects", String.valueOf(showEffects));
        p.setProperty("hudBackground", String.valueOf(hudBackground));
        p.setProperty("customCrosshair", String.valueOf(customCrosshair));
        p.setProperty("crosshairStyle", String.valueOf(crosshairStyle));
        p.setProperty("accentIndex", String.valueOf(accentIndex));
        try (OutputStream out = Files.newOutputStream(file())) {
            p.store(out, "Home Menu settings");
        } catch (IOException ignored) {
        }
    }

    private static boolean b(Properties p, String k, boolean d) {
        String v = p.getProperty(k);
        return v == null ? d : Boolean.parseBoolean(v);
    }

    private static int i(Properties p, String k, int d) {
        try {
            String v = p.getProperty(k);
            return v == null ? d : Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            return d;
        }
    }
}
