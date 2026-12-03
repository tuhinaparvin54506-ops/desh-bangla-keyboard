package com.deshbangla.keyboard;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

/**
 * Theme Studio: a full screen editor with a live preview on top.
 * Open it with ThemeStudio.show(activity).
 */
public final class ThemeStudio {

    private interface IntCb {
        void on(int value);
    }

    private interface BoolCb {
        void on(boolean value);
    }

    private static final String[] COLOR_NAMES = {"Background", "Keys", "Text", "Border / Glow"};
    private static final int[] PALETTE = {
            0xFF0D1B1C, 0xFF111827, 0xFF1F2937, 0xFF2D1B3D, 0xFF3B0A0A, 0xFF0A2A1F,
            0xFFFFFFFF, 0xFFFF2D55, 0xFFFFC400, 0xFF2D7DFF, 0xFF00E5A8, 0xFFB028FF
    };

    private final Activity act;
    private final CustomThemePrefs t;
    private final float density;
    private Dialog dialog;

    private LinearLayout previewPanel;
    private final View[] swatches = new View[4];
    private final EditText[] hexFields = new EditText[4];
    private Switch enableSwitch;
    private SeekBar glowBar;
    private TextView glowLabel;
    private boolean busy = false;

    public static void show(Activity a) {
        new ThemeStudio(a).open();
    }

    private ThemeStudio(Activity a) {
        act = a;
        density = a.getResources().getDisplayMetrics().density;
        t = CustomThemePrefs.load(a);
    }

    private int dp(int v) {
        return Math.round(v * density);
    }

    private void open() {
        dialog = new Dialog(act, android.R.style.Theme_Material_Light_NoActionBar);
        dialog.setContentView(build());
        dialog.show();
    }

    // ---------------------------------------------------------------- screen

    private View build() {
        LinearLayout page = new LinearLayout(act);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(Color.parseColor("#F4F7F6"));

        LinearLayout top = new LinearLayout(act);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(18), dp(14), dp(18), dp(8));
        TextView title = label("Theme Studio", 22, "#14201C", true);
        top.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView done = label("Done", 16, "#0B7A55", true);
        done.setPadding(dp(12), dp(6), dp(4), dp(6));
        done.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });
        top.addView(done);
        page.addView(top, matchWrap());

        previewPanel = new LinearLayout(act);
        previewPanel.setOrientation(LinearLayout.VERTICAL);
        previewPanel.setPadding(dp(8), dp(8), dp(8), dp(8));
        LinearLayout.LayoutParams pp = matchWrap();
        pp.setMargins(dp(14), dp(4), dp(14), dp(8));
        page.addView(previewPanel, pp);
        refreshPreview();

        ScrollView sv = new ScrollView(act);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(14), dp(4), dp(14), dp(24));

        col.addView(switchRow("Custom theme chalu", "Chalu thakle ei rong keyboard-e dekhabe",
                t.enabled, new BoolCb() {
                    @Override
                    public void on(boolean v) {
                        if (busy) {
                            return;
                        }
                        t.enabled = v;
                        t.save(act);
                    }
                }, true));

        col.addView(sectionTitle("COLORS"));
        LinearLayout colors = card();
        for (int i = 0; i < 4; i++) {
            colors.addView(colorRow(i));
        }
        col.addView(colors, cardParams());

        col.addView(sectionTitle("STYLE"));
        LinearLayout style = card();
        style.addView(switchRow("Key border", "Prottek key-r charpashe rekha", t.borderOn,
                new BoolCb() {
                    @Override
                    public void on(boolean v) {
                        t.borderOn = v;
                        changed();
                    }
                }, false));
        style.addView(switchRow("Glow / neon border", "Key-r charpashe jhilmil alo", t.glowOn,
                new BoolCb() {
                    @Override
                    public void on(boolean v) {
                        t.glowOn = v;
                        updateGlowBar();
                        changed();
                    }
                }, false));
        glowLabel = label("", 13, "#14201C", false);
        glowBar = new SeekBar(act);
        glowBar.setMax(100);
        glowBar.setProgress(t.glowIntensity);
        glowBar.setOnSeekBarChangeListener(new Seek() {
            @Override
            void moved(int value) {
                t.glowIntensity = value;
                updateGlowBar();
                changed();
            }
        });
        style.addView(sliderBlock(glowLabel, glowBar));
        updateGlowBar();

        style.addView(slider("Corner roundness", CustomThemePrefs.MAX_RADIUS, t.radiusDp, " dp",
                new IntCb() {
                    @Override
                    public void on(int v) {
                        t.radiusDp = v;
                        changed();
                    }
                }));
        style.addView(slider("Key gap", CustomThemePrefs.MAX_GAP, t.gapDp, " dp", new IntCb() {
            @Override
            public void on(int v) {
                t.gapDp = v;
                changed();
            }
        }));
        col.addView(style, cardParams());

        LinearLayout buttons = new LinearLayout(act);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        Button random = button("Random theme", true);
        random.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                t.randomize();
                t.save(act);
                dialog.setContentView(build());
            }
        });
        Button reset = button("Reset to default", false);
        reset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                t.reset();
                t.save(act);
                dialog.setContentView(build());
            }
        });
        LinearLayout.LayoutParams b1 = new LinearLayout.LayoutParams(0, dp(48), 1f);
        b1.setMargins(0, dp(18), dp(6), 0);
        LinearLayout.LayoutParams b2 = new LinearLayout.LayoutParams(0, dp(48), 1f);
        b2.setMargins(dp(6), dp(18), 0, 0);
        buttons.addView(random, b1);
        buttons.addView(reset, b2);
        col.addView(buttons, matchWrap());

        TextView tip = label("Bodlano rong porer bar keyboard khulle dekhabe.", 12, "#6B7C75", false);
        tip.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tp = matchWrap();
        tp.setMargins(0, dp(14), 0, 0);
        col.addView(tip, tp);

        sv.addView(col);
        page.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }

    /** Called after every edit: turns custom theme on, saves, redraws the preview. */
    private void changed() {
        if (!t.enabled) {
            t.enabled = true;
            if (enableSwitch != null) {
                busy = true;
                enableSwitch.setChecked(true);
                busy = false;
            }
        }
        t.save(act);
        refreshPreview();
    }

    // --------------------------------------------------------------- preview

    private void refreshPreview() {
        previewPanel.removeAllViews();
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(t.bgColor);
        bg.setCornerRadius(dp(16));
        previewPanel.setBackground(bg);

        String[][] rows = {
                {"q", "w", "e", "r", "t", "y", "u"},
                {"a", "s", "d", "f", "g", "h"},
                {"\u0985", "\u0986", "\u0987", "\u0995", "\u0996", "\u0997"}
        };
        for (int r = 0; r < rows.length; r++) {
            LinearLayout row = new LinearLayout(act);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int i = 0; i < rows[r].length; i++) {
                row.addView(previewKey(rows[r][i], 1f, t.keyColor, t.textColor));
            }
            previewPanel.addView(row, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        LinearLayout last = new LinearLayout(act);
        last.setOrientation(LinearLayout.HORIZONTAL);
        int special = ThemeDrawables.blend(t.keyColor, t.bgColor, 0.55f);
        int hint = ThemeDrawables.blend(t.textColor, t.bgColor, 0.45f);
        last.addView(previewKey("?123", 1.4f, special, t.textColor));
        last.addView(previewKey("Desh Keyboard", 4f, t.keyColor, hint));
        last.addView(previewKey("\u21B5", 1.4f, t.borderColor, Color.WHITE));
        previewPanel.addView(last, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private View previewKey(String text, float weight, int fill, int textColor) {
        TextView k = new TextView(act);
        k.setText(text);
        k.setGravity(Gravity.CENTER);
        k.setTextSize(14);
        k.setTextColor(textColor);
        k.setBackground(ThemeDrawables.key(density, t, fill));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(40), weight);
        int m = Math.round(dp(1) * t.gapDp / 2f);
        lp.setMargins(m, m, m, m);
        k.setLayoutParams(lp);
        return k;
    }

    // ---------------------------------------------------------------- colors

    private int getColor(int i) {
        if (i == 0) {
            return t.bgColor;
        }
        if (i == 1) {
            return t.keyColor;
        }
        if (i == 2) {
            return t.textColor;
        }
        return t.borderColor;
    }

    private void setColor(int i, int c) {
        if (i == 0) {
            t.bgColor = c;
        } else if (i == 1) {
            t.keyColor = c;
        } else if (i == 2) {
            t.textColor = c;
        } else {
            t.borderColor = c;
        }
    }

    private View colorRow(final int i) {
        LinearLayout row = new LinearLayout(act);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(10), dp(14), dp(10));

        TextView name = label(COLOR_NAMES[i], 15, "#14201C", true);
        row.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final EditText hex = new EditText(act);
        hex.setSingleLine(true);
        hex.setTextSize(14);
        hex.setTypeface(Typeface.MONOSPACE);
        hex.setText(CustomThemePrefs.toHex(getColor(i)));
        hex.setFilters(new InputFilter[]{new InputFilter.LengthFilter(7)});
        hexFields[i] = hex;
        hex.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable e) {
                if (busy) {
                    return;
                }
                String s = e.toString().trim();
                if (s.length() == 7 && s.charAt(0) == '#') {
                    int c = CustomThemePrefs.parseHex(s, getColor(i));
                    setColor(i, c);
                    setSwatch(i, c);
                    changed();
                }
            }
        });
        row.addView(hex, new LinearLayout.LayoutParams(dp(104), ViewGroup.LayoutParams.WRAP_CONTENT));

        View sw = new View(act);
        swatches[i] = sw;
        setSwatch(i, getColor(i));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(dp(38), dp(38));
        sp.setMargins(dp(10), 0, 0, 0);
        sw.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickColor(COLOR_NAMES[i], getColor(i), new IntCb() {
                    @Override
                    public void on(int c) {
                        setColor(i, c);
                        setSwatch(i, c);
                        busy = true;
                        hexFields[i].setText(CustomThemePrefs.toHex(c));
                        busy = false;
                        changed();
                    }
                });
            }
        });
        row.addView(sw, sp);
        return row;
    }

    private void setSwatch(int i, int c) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(c);
        g.setCornerRadius(dp(10));
        g.setStroke(dp(1), Color.parseColor("#C9D3CF"));
        swatches[i].setBackground(g);
    }

    private void pickColor(String title, int initial, final IntCb cb) {
        final int[] rgb = {Color.red(initial), Color.green(initial), Color.blue(initial)};
        final boolean[] lock = {false};

        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(22), dp(14), dp(22), dp(4));

        final View preview = new View(act);
        col.addView(preview, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(46)));

        final EditText hex = new EditText(act);
        hex.setSingleLine(true);
        hex.setTypeface(Typeface.MONOSPACE);
        hex.setFilters(new InputFilter[]{new InputFilter.LengthFilter(7)});
        col.addView(hex, matchWrap());

        final SeekBar[] bars = new SeekBar[3];
        String[] names = {"R", "G", "B"};
        for (int k = 0; k < 3; k++) {
            final int idx = k;
            LinearLayout line = new LinearLayout(act);
            line.setOrientation(LinearLayout.HORIZONTAL);
            line.setGravity(Gravity.CENTER_VERTICAL);
            line.addView(label(names[k], 14, "#14201C", true), new LinearLayout.LayoutParams(
                    dp(22), ViewGroup.LayoutParams.WRAP_CONTENT));
            SeekBar b = new SeekBar(act);
            b.setMax(255);
            b.setProgress(rgb[k]);
            bars[k] = b;
            line.addView(b, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            col.addView(line, matchWrap());
            b.setOnSeekBarChangeListener(new Seek() {
                @Override
                void moved(int value) {
                    rgb[idx] = value;
                    int c = Color.rgb(rgb[0], rgb[1], rgb[2]);
                    preview.setBackground(round(c, 10));
                    lock[0] = true;
                    hex.setText(CustomThemePrefs.toHex(c));
                    lock[0] = false;
                }
            });
        }

        LinearLayout pal = new LinearLayout(act);
        pal.setOrientation(LinearLayout.HORIZONTAL);
        for (int k = 0; k < 6; k++) {
            pal.addView(paletteDot(PALETTE[k], rgb, bars, preview, hex, lock));
        }
        LinearLayout pal2 = new LinearLayout(act);
        pal2.setOrientation(LinearLayout.HORIZONTAL);
        for (int k = 6; k < 12; k++) {
            pal2.addView(paletteDot(PALETTE[k], rgb, bars, preview, hex, lock));
        }
        LinearLayout.LayoutParams pl = matchWrap();
        pl.setMargins(0, dp(10), 0, 0);
        col.addView(pal, pl);
        col.addView(pal2, matchWrap());

        preview.setBackground(round(initial, 10));
        hex.setText(CustomThemePrefs.toHex(initial));
        hex.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable e) {
                if (lock[0]) {
                    return;
                }
                String s = e.toString().trim();
                if (s.length() == 7 && s.charAt(0) == '#') {
                    int c = CustomThemePrefs.parseHex(s, Color.rgb(rgb[0], rgb[1], rgb[2]));
                    rgb[0] = Color.red(c);
                    rgb[1] = Color.green(c);
                    rgb[2] = Color.blue(c);
                    for (int k = 0; k < 3; k++) {
                        bars[k].setProgress(rgb[k]);
                    }
                    preview.setBackground(round(c, 10));
                }
            }
        });

        new AlertDialog.Builder(act)
                .setTitle(title)
                .setView(col)
                .setPositiveButton("OK", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        cb.on(Color.rgb(rgb[0], rgb[1], rgb[2]));
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private View paletteDot(final int color, final int[] rgb, final SeekBar[] bars,
                            final View preview, final EditText hex, final boolean[] lock) {
        View v = new View(act);
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setShape(GradientDrawable.OVAL);
        g.setStroke(dp(1), Color.parseColor("#C9D3CF"));
        v.setBackground(g);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(34), 1f);
        lp.setMargins(dp(4), dp(4), dp(4), dp(4));
        v.setLayoutParams(lp);
        v.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                rgb[0] = Color.red(color);
                rgb[1] = Color.green(color);
                rgb[2] = Color.blue(color);
                for (int k = 0; k < 3; k++) {
                    bars[k].setProgress(rgb[k]);
                }
                preview.setBackground(round(color, 10));
                lock[0] = true;
                hex.setText(CustomThemePrefs.toHex(color));
                lock[0] = false;
            }
        });
        return v;
    }

    // --------------------------------------------------------- small widgets

    private abstract static class Seek implements SeekBar.OnSeekBarChangeListener {
        abstract void moved(int value);

        @Override
        public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
            if (fromUser) {
                moved(p);
            }
        }

        @Override
        public void onStartTrackingTouch(SeekBar s) {
        }

        @Override
        public void onStopTrackingTouch(SeekBar s) {
        }
    }

    private void updateGlowBar() {
        if (glowBar == null || glowLabel == null) {
            return;
        }
        glowLabel.setText("Glow intensity: " + t.glowIntensity + "%");
        glowBar.setEnabled(t.glowOn);
        glowBar.setAlpha(t.glowOn ? 1f : 0.4f);
        glowLabel.setAlpha(t.glowOn ? 1f : 0.4f);
    }

    private View slider(String name, int max, int value, final String unit, final IntCb cb) {
        final TextView lab = label(name + ": " + value + unit, 13, "#14201C", false);
        SeekBar bar = new SeekBar(act);
        bar.setMax(max);
        bar.setProgress(value);
        final String base = name;
        bar.setOnSeekBarChangeListener(new Seek() {
            @Override
            void moved(int v) {
                lab.setText(base + ": " + v + unit);
                cb.on(v);
            }
        });
        return sliderBlock(lab, bar);
    }

    private View sliderBlock(TextView lab, SeekBar bar) {
        LinearLayout b = new LinearLayout(act);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setPadding(dp(16), dp(8), dp(16), dp(8));
        b.addView(lab, matchWrap());
        b.addView(bar, matchWrap());
        return b;
    }

    private View switchRow(String title, String sub, boolean checked, final BoolCb cb,
                           boolean isMain) {
        LinearLayout row = new LinearLayout(act);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(12), dp(14), dp(12));
        LinearLayout txt = new LinearLayout(act);
        txt.setOrientation(LinearLayout.VERTICAL);
        txt.addView(label(title, 15, "#14201C", true));
        txt.addView(label(sub, 12, "#6B7C75", false));
        row.addView(txt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Switch sw = new Switch(act);
        sw.setChecked(checked);
        sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton b, boolean v) {
                cb.on(v);
            }
        });
        row.addView(sw);
        if (isMain) {
            enableSwitch = sw;
            row.setBackground(roundStroke(Color.WHITE, 16, "#E3EAE7"));
            LinearLayout.LayoutParams lp = matchWrap();
            lp.setMargins(0, dp(4), 0, 0);
            row.setLayoutParams(lp);
        }
        return row;
    }

    private View sectionTitle(String text) {
        TextView tv = label(text, 11, "#0B7A55", true);
        tv.setLetterSpacing(0.14f);
        tv.setPadding(dp(6), dp(18), 0, dp(8));
        return tv;
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(act);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(roundStroke(Color.WHITE, 16, "#E3EAE7"));
        return c;
    }

    private LinearLayout.LayoutParams cardParams() {
        return matchWrap();
    }

    private Button button(String text, boolean filled) {
        Button b = new Button(act);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(14);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        if (filled) {
            b.setTextColor(Color.WHITE);
            b.setBackground(round(Color.parseColor("#0B7A55"), 14));
        } else {
            b.setTextColor(Color.parseColor("#0B7A55"));
            b.setBackground(roundStroke(Color.WHITE, 14, "#0B7A55"));
        }
        return b;
    }

    private TextView label(String text, int sp, String color, boolean bold) {
        TextView tv = new TextView(act);
        tv.setText(text);
        tv.setTextSize(sp);
        tv.setTextColor(Color.parseColor(color));
        if (bold) {
            tv.setTypeface(Typeface.DEFAULT_BOLD);
        }
        return tv;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private GradientDrawable round(int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    private GradientDrawable roundStroke(int fill, int radiusDp, String strokeHex) {
        GradientDrawable g = round(fill, radiusDp);
        g.setStroke(dp(1), Color.parseColor(strokeHex));
        return g;
    }
}
