package com.deshbangla.keyboard;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

import java.io.File;

public final class KbTheme {

    private KbTheme() {
    }

    public static final String[] NAMES = {
        "সিস্টেম", "ডার্ক", "লাইট", "নীল", "সবুজ", "লাল", "বেগুনি", "কমলা", "টিল"
    };

    private static final String[][] COLORS = {
        {"#0D1B1C", "#26302F", "#3C4D4A", "#1C2928", "#33423F", "#4F8478", "#6AA394", "#7FCBBE", "#9AA5A3", "#FFFFFF"},
        {"#0D1B1C", "#26302F", "#3C4D4A", "#1C2928", "#33423F", "#4F8478", "#6AA394", "#7FCBBE", "#9AA5A3", "#FFFFFF"},
        {"#E9EDEC", "#FFFFFF", "#CFD8D5", "#D3DAD8", "#BCC6C3", "#0B7A55", "#0E9468", "#0B7A55", "#5E6B66", "#14201C"},
        {"#0B1626", "#1B2A44", "#2C4470", "#142238", "#243A5E", "#1E6FEA", "#4B8DF0", "#7FB2FF", "#9AA9C0", "#FFFFFF"},
        {"#0B1F16", "#1A3226", "#2B4D3B", "#13261D", "#234233", "#0B7A55", "#12A073", "#7FE0B5", "#9DB5A8", "#FFFFFF"},
        {"#1E0D0D", "#331A1A", "#502B2B", "#271313", "#432424", "#D93A3A", "#E85F5F", "#FF9A9A", "#B59D9D", "#FFFFFF"},
        {"#170F26", "#2A1F44", "#43326B", "#20173A", "#382A5C", "#7B3FE4", "#9565EE", "#C3A3FF", "#A99DC0", "#FFFFFF"},
        {"#221506", "#3A2810", "#594019", "#2D1E0B", "#4A3414", "#D9800B", "#EE9A2E", "#FFCB7A", "#BDAA8B", "#FFFFFF"},
        {"#07201F", "#123433", "#1E524F", "#0E2A29", "#194644", "#14A5A5", "#3CBFBF", "#7FE6E0", "#94B5B3", "#FFFFFF"}
    };

    public static boolean isNight(Context c) {
        int m = c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return m == Configuration.UI_MODE_NIGHT_YES;
    }

    public static String[] colors(Context c, int id) {
        if (id < 0 || id >= COLORS.length) {
            id = 1;
        }
        if (id == 0) {
            id = isNight(c) ? 1 : 2;
        }
        return COLORS[id];
    }

    public static int withAlpha(int color, int alpha) {
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    public static File bgFile(Context c) {
        return new File(c.getFilesDir(), "kb_bg.jpg");
    }

    public static Bitmap loadBg(Context c) {
        try {
            File f = bgFile(c);
            if (!f.exists()) {
                return null;
            }
            return BitmapFactory.decodeFile(f.getAbsolutePath());
        } catch (Throwable e) {
            return null;
        }
    }

    public static int dimPercent(int level) {
        if (level == 0) {
            return 15;
        }
        if (level == 2) {
            return 50;
        }
        return 30;
    }

    public static class CropDrawable extends Drawable {
        private final Bitmap bmp;
        private final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        private final Paint dimPaint = new Paint();
        private final Rect src = new Rect();

        public CropDrawable(Bitmap b, int dimPercent) {
            bmp = b;
            dimPaint.setColor(Color.argb(dimPercent * 255 / 100, 0, 0, 0));
        }

        @Override
        public void draw(Canvas c) {
            Rect r = getBounds();
            int w = r.width();
            int h = r.height();
            if (w <= 0 || h <= 0 || bmp == null) {
                return;
            }
            float bw = bmp.getWidth();
            float bh = bmp.getHeight();
            float scale = Math.max(w / bw, h / bh);
            float sw = w / scale;
            float sh = h / scale;
            int left = (int) ((bw - sw) / 2f);
            int top = (int) ((bh - sh) / 2f);
            src.set(left, top, (int) (left + sw), (int) (top + sh));
            c.drawBitmap(bmp, src, r, p);
            c.drawRect(r, dimPaint);
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(ColorFilter cf) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.OPAQUE;
        }
    }
}
