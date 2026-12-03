package com.deshbangla.keyboard;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;

import java.util.Random;

/**
 * Step 1: the data holder for the user's custom keyboard look.
 * No screen code here. It only loads, saves, resets and randomizes the values.
 */
public final class CustomThemePrefs {

    private static final String FILE = "desh_custom_theme";

    public static final int DEF_BG = 0xFF0D1B1C;
    public static final int DEF_KEY = 0xFF26302F;
    public static final int DEF_TEXT = 0xFFFFFFFF;
    public static final int DEF_BORDER = 0xFF7FCBBE;
    public static final int DEF_RADIUS = 8;
    public static final int DEF_GAP = 4;

    public static final int MAX_RADIUS = 24;
    public static final int MAX_GAP = 12;

    /** true = use these values instead of the built-in theme. */
    public boolean enabled;

    public int bgColor;
    public int keyColor;
    public int textColor;
    public int borderColor;

    public boolean borderOn;
    public boolean glowOn;
    /** 0 to 100 */
    public int glowIntensity;
    /** 0 to MAX_RADIUS, in dp */
    public int radiusDp;
    /** 0 to MAX_GAP, total space between two keys, in dp */
    public int gapDp;

    public CustomThemePrefs() {
        reset();
    }

    public void reset() {
        enabled = false;
        bgColor = DEF_BG;
        keyColor = DEF_KEY;
        textColor = DEF_TEXT;
        borderColor = DEF_BORDER;
        borderOn = false;
        glowOn = false;
        glowIntensity = 50;
        radiusDp = DEF_RADIUS;
        gapDp = DEF_GAP;
    }

    public static CustomThemePrefs load(Context c) {
        CustomThemePrefs t = new CustomThemePrefs();
        SharedPreferences sp = c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
        t.enabled = sp.getBoolean("enabled", false);
        t.bgColor = sp.getInt("bg", DEF_BG);
        t.keyColor = sp.getInt("key", DEF_KEY);
        t.textColor = sp.getInt("text", DEF_TEXT);
        t.borderColor = sp.getInt("border", DEF_BORDER);
        t.borderOn = sp.getBoolean("border_on", false);
        t.glowOn = sp.getBoolean("glow_on", false);
        t.glowIntensity = clamp(sp.getInt("glow_level", 50), 0, 100);
        t.radiusDp = clamp(sp.getInt("radius", DEF_RADIUS), 0, MAX_RADIUS);
        t.gapDp = clamp(sp.getInt("gap", DEF_GAP), 0, MAX_GAP);
        return t;
    }

    public void save(Context c) {
        c.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
                .putBoolean("enabled", enabled)
                .putInt("bg", bgColor)
                .putInt("key", keyColor)
                .putInt("text", textColor)
                .putInt("border", borderColor)
                .putBoolean("border_on", borderOn)
                .putBoolean("glow_on", glowOn)
                .putInt("glow_level", glowIntensity)
                .putInt("radius", radiusDp)
                .putInt("gap", gapDp)
                .apply();
    }

    /** Makes a nice dark theme with a bright accent. Turns custom look on. */
    public void randomize() {
        Random r = new Random();
        float hue = r.nextInt(360);
        bgColor = Color.HSVToColor(new float[]{hue, 0.55f, 0.12f});
        keyColor = Color.HSVToColor(new float[]{hue, 0.45f, 0.28f});
        textColor = Color.WHITE;
        float accentHue = (hue + 40 + r.nextInt(140)) % 360;
        borderColor = Color.HSVToColor(new float[]{accentHue, 0.70f, 1.0f});
        borderOn = true;
        glowOn = r.nextBoolean();
        glowIntensity = 40 + r.nextInt(41);
        radiusDp = 4 + r.nextInt(17);
        gapDp = 3 + r.nextInt(5);
        enabled = true;
    }

    /** Color to text like #RRGGBB. */
    public static String toHex(int color) {
        return String.format("#%06X", 0xFFFFFF & color);
    }

    /** Text like #RRGGBB or RRGGBB to a color. Wrong text gives the fallback. */
    public static int parseHex(String text, int fallback) {
        if (text == null) {
            return fallback;
        }
        String s = text.trim();
        if (s.length() == 0) {
            return fallback;
        }
        if (s.charAt(0) != '#') {
            s = "#" + s;
        }
        try {
            int col = Color.parseColor(s);
            return 0xFF000000 | col;
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
