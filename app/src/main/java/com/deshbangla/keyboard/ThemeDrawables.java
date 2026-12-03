package com.deshbangla.keyboard;

import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;

/**
 * Builds the key background (round corners, border, neon glow) from CustomThemePrefs.
 * Used by both the keyboard and the live preview, so they always look the same.
 */
public final class ThemeDrawables {

    private ThemeDrawables() {
    }

    public static int withAlpha(int color, int alpha) {
        return ((alpha & 0xFF) << 24) | (color & 0x00FFFFFF);
    }

    /** t = 0 gives a, t = 1 gives b. */
    public static int blend(int a, int b, float t) {
        float u = 1f - t;
        int r = Math.round(Color.red(a) * u + Color.red(b) * t);
        int g = Math.round(Color.green(a) * u + Color.green(b) * t);
        int bl = Math.round(Color.blue(a) * u + Color.blue(b) * t);
        return Color.rgb(r, g, bl);
    }

    public static int lighten(int color, float amount) {
        return blend(color, Color.WHITE, amount);
    }

    public static Drawable key(float density, CustomThemePrefs t, int fillColor) {
        float radius = t.radiusDp * density;
        GradientDrawable base = new GradientDrawable();
        base.setColor(fillColor);
        base.setCornerRadius(radius);
        if (t.borderOn) {
            base.setStroke(Math.max(1, Math.round(density)), withAlpha(t.borderColor, 210));
        }
        if (!t.glowOn || t.glowIntensity <= 0) {
            return base;
        }
        float k = t.glowIntensity / 100f;
        return new LayerDrawable(new Drawable[]{
                base,
                ring(radius, 6f * density, 0.22f * k, t.borderColor),
                ring(radius, 3.5f * density, 0.50f * k, t.borderColor),
                ring(radius, 1.5f * density, 0.60f + 0.40f * k, t.borderColor)
        });
    }

    private static GradientDrawable ring(float radius, float width, float alpha01, int color) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.TRANSPARENT);
        g.setCornerRadius(radius);
        g.setStroke(Math.max(1, Math.round(width)), withAlpha(color, Math.round(255 * alpha01)));
        return g;
    }
}
