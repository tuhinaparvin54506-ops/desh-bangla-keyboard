package com.deshbangla.keyboard;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

public class SetupActivity extends Activity {

    private static final int C_MINT = Color.parseColor("#EAF8F2");
    private static final int C_PAGE = Color.parseColor("#F4F5F7");
    private static final int C_GREEN = Color.parseColor("#0B7A55");
    private static final int C_GREEN_DARK = Color.parseColor("#0B3B2E");
    private static final int C_GREEN_LIGHT = Color.parseColor("#CDEBDD");
    private static final int C_TEXT = Color.parseColor("#14201C");
    private static final int C_SUB = Color.parseColor("#5E6B66");

    private static final int S_SPLASH = 0;
    private static final int S_SETUP = 1;
    private static final int S_READY = 2;
    private static final int S_MAIN = 3;

    private FrameLayout root;
    private Handler handler;
    private int screen = S_SPLASH;
    private int currentStep = 1;

    private TextView stepTitle;
    private TextView stepSub;
    private TextView stepBtn;

    private final View[] pages = new View[3];
    private final TextView[] navIcon = new TextView[3];
    private final TextView[] navLabel = new TextView[3];
    private final LinearLayout[] navItem = new LinearLayout[3];

    // ================= Lifecycle =================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        handler = new Handler(Looper.getMainLooper());

        if (getActionBar() != null) {
            getActionBar().hide();
        }
        if (Build.VERSION.SDK_INT >= 23) {
            int flags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (Build.VERSION.SDK_INT >= 26) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
            getWindow().getDecorView().setSystemUiVisibility(flags);
        }

        root = new FrameLayout(this);
        if (Build.VERSION.SDK_INT >= 35 && getApplicationInfo().targetSdkVersion >= 35) {
            root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                @Override
                public WindowInsets onApplyWindowInsets(View v, WindowInsets in) {
                    v.setPadding(0, in.getSystemWindowInsetTop(), 0, in.getSystemWindowInsetBottom());
                    return in;
                }
            });
        }
        setContentView(root);

        showSplash();
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (screen != S_SPLASH) {
                    return;
                }
                if (currentStepNow() == 0) {
                    showMain();
                } else {
                    showSetup();
                }
            }
        }, 1300);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (screen == S_SETUP) {
            refreshSetup();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        boolean ok = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
        Toast.makeText(this, ok ? "অনুমতি দেওয়া হয়েছে" : "অনুমতি দেওয়া হয়নি", Toast.LENGTH_LONG).show();
        if (screen == S_SETUP) {
            refreshSetup();
        }
    }

    // ================= Screen switching =================

    private void setScreen(View v, int bg, int id) {
        screen = id;
        root.removeAllViews();
        root.setBackgroundColor(bg);
        root.addView(v, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        if (Build.VERSION.SDK_INT >= 21) {
            getWindow().setStatusBarColor(bg);
            getWindow().setNavigationBarColor(id == S_MAIN ? Color.WHITE : bg);
        }
    }

    private void showSplash() {
        FrameLayout f = new FrameLayout(this);
        LogoView logo = new LogoView(this);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(120), dp(120));
        lp.gravity = Gravity.CENTER;
        f.addView(logo, lp);
        setScreen(f, Color.WHITE, S_SPLASH);
    }

    // ================= Setup (steps) =================

    private void showSetup() {
        FrameLayout f = new FrameLayout(this);
        f.addView(new PatternView(this), new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout center = new LinearLayout(this);
        center.setOrientation(LinearLayout.VERTICAL);
        center.setGravity(Gravity.CENTER_HORIZONTAL);
        LogoView logo = new LogoView(this);
        center.addView(logo, new LinearLayout.LayoutParams(dp(100), dp(100)));
        TextView name = tv("Desh Bangla Keyboard", 18, C_TEXT, false);
        LinearLayout.LayoutParams np = wrapWrap();
        np.setMargins(0, dp(14), 0, 0);
        name.setLayoutParams(np);
        center.addView(name);
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        cp.gravity = Gravity.CENTER;
        f.addView(center, cp);

        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.VERTICAL);
        bottom.setPadding(dp(20), 0, dp(20), dp(28));
        stepTitle = tv("ধাপ ১", 24, C_TEXT, true);
        stepTitle.setGravity(Gravity.CENTER);
        bottom.addView(stepTitle, matchWrap());
        stepSub = tv("", 14, C_SUB, false);
        stepSub.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams sp = matchWrap();
        sp.setMargins(0, dp(4), 0, dp(16));
        bottom.addView(stepSub, sp);

        stepBtn = tv("", 18, Color.WHITE, true);
        stepBtn.setGravity(Gravity.CENTER);
        stepBtn.setBackground(rounded(C_GREEN, 16));
        stepBtn.setPadding(0, dp(16), 0, dp(16));
        stepBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                doStepAction();
            }
        });
        bottom.addView(stepBtn, matchWrap());

        FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        bp.gravity = Gravity.BOTTOM;
        f.addView(bottom, bp);

        setScreen(f, C_MINT, S_SETUP);
        refreshSetup();
    }

    private int currentStepNow() {
        if (!micGranted()) {
            return 1;
        }
        if (!kbEnabled()) {
            return 2;
        }
        if (!kbSelected()) {
            return 3;
        }
        return 0;
    }

    private void refreshSetup() {
        int step = currentStepNow();
        if (step == 0) {
            showReady();
            return;
        }
        currentStep = step;
        if (step == 1) {
            stepTitle.setText("ধাপ ১");
            stepSub.setText("ভয়েস টাইপের জন্য মাইক্রোফোনের অনুমতি দিন");
            stepBtn.setText("মাইক্রোফোনের অনুমতি দিন");
        } else if (step == 2) {
            stepTitle.setText("ধাপ ২");
            stepSub.setText("সেটিংসে Desh Bangla Keyboard চালু করুন");
            stepBtn.setText("কিবোর্ড চালু করুন");
        } else {
            stepTitle.setText("ধাপ ৩");
            stepSub.setText("এখন থেকে এই কিবোর্ড ব্যবহার করুন");
            stepBtn.setText("কিবোর্ড বেছে নিন");
        }
    }

    private void doStepAction() {
        if (currentStep == 1) {
            askMic();
        } else if (currentStep == 2) {
            openKeyboardSettings();
        } else {
            pickKeyboard();
        }
    }

    private void showReady() {
        FrameLayout f = new FrameLayout(this);
        f.addView(new PatternView(this), new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView badge = tv("✓", 40, Color.WHITE, true);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(rounded(C_GREEN, 40));
        col.addView(badge, new LinearLayout.LayoutParams(dp(80), dp(80)));
        TextView t = tv("কিবোর্ড প্রস্তুত!", 20, C_GREEN, true);
        LinearLayout.LayoutParams tp = wrapWrap();
        tp.setMargins(0, dp(16), 0, 0);
        t.setLayoutParams(tp);
        col.addView(t);
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        cp.gravity = Gravity.CENTER;
        f.addView(col, cp);
        setScreen(f, C_MINT, S_READY);
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (screen == S_READY) {
                    showMain();
                }
            }
        }, 1500);
    }

    // ================= Main screen =================

    private void showMain() {
        LinearLayout main = new LinearLayout(this);
        main.setOrientation(LinearLayout.VERTICAL);

        // header
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(16), dp(14), dp(12), dp(10));
        head.addView(new LogoView(this), new LinearLayout.LayoutParams(dp(36), dp(36)));
        TextView title = tv("Desh Bangla Keyboard", 18, C_TEXT, true);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        tp.setMargins(dp(12), 0, dp(8), 0);
        head.addView(title, tp);

        TextView help = tv("?", 15, C_TEXT, true);
        help.setGravity(Gravity.CENTER);
        help.setBackground(strokedCircle(Color.TRANSPARENT, C_TEXT, 2, 16));
        help.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAbout();
            }
        });
        head.addView(help, new LinearLayout.LayoutParams(dp(32), dp(32)));

        final TextView more = tv("⋮", 24, C_TEXT, true);
        more.setGravity(Gravity.CENTER);
        more.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showMenu(more);
            }
        });
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(dp(36), dp(36));
        mp.setMargins(dp(4), 0, 0, 0);
        head.addView(more, mp);
        main.addView(head, matchWrap());

        // content
        FrameLayout content = new FrameLayout(this);
        content.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        pages[0] = buildLayoutsPage();
        pages[1] = buildThemesPage();
        pages[2] = buildSettingsPage();
        for (int i = 0; i < 3; i++) {
            content.addView(pages[i]);
        }
        main.addView(content);

        main.addView(buildNav());
        setScreen(main, C_PAGE, S_MAIN);
        selectTab(0);
    }

    private View buildNav() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setBackgroundColor(Color.WHITE);
        bar.setPadding(dp(8), dp(8), dp(8), dp(8));
        String[] icons = {"⌨\uFE0E", "◐", "⚙\uFE0E"};
        String[] names = {"স্টাইল", "থিম", "সেটিংস"};
        for (int i = 0; i < 3; i++) {
            final int k = i;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            item.setPadding(dp(6), dp(8), dp(6), dp(8));
            LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            ip.setMargins(dp(4), 0, dp(4), 0);
            item.setLayoutParams(ip);
            TextView ic = tv(icons[i], 20, C_TEXT, false);
            ic.setGravity(Gravity.CENTER);
            TextView lb = tv(names[i], 13, C_TEXT, false);
            lb.setGravity(Gravity.CENTER);
            item.addView(ic);
            item.addView(lb);
            item.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectTab(k);
                }
            });
            navItem[i] = item;
            navIcon[i] = ic;
            navLabel[i] = lb;
            bar.addView(item);
        }
        return bar;
    }

    private void selectTab(int index) {
        for (int i = 0; i < 3; i++) {
            pages[i].setVisibility(i == index ? View.VISIBLE : View.GONE);
            if (i == index) {
                navItem[i].setBackground(rounded(C_GREEN_LIGHT, 22));
                navIcon[i].setTextColor(C_GREEN);
                navLabel[i].setTextColor(C_GREEN);
                navLabel[i].setTypeface(null, Typeface.BOLD);
            } else {
                navItem[i].setBackground(null);
                navIcon[i].setTextColor(C_TEXT);
                navLabel[i].setTextColor(C_TEXT);
                navLabel[i].setTypeface(null, Typeface.NORMAL);
            }
        }
    }

    // ---------- Tab 1: Layouts ----------

    private View buildLayoutsPage() {
        ScrollView sv = new ScrollView(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(14), dp(10), dp(14), dp(16));

        TextView h = tv("আপনার টাইপিং স্টাইল", 22, C_TEXT, true);
        LinearLayout.LayoutParams hp = matchWrap();
        hp.setMargins(dp(4), dp(4), 0, dp(10));
        col.addView(h, hp);

        col.addView(gridRow(
                layoutCard("abc → বাংলা", "আমার  |  amar  |  আমারো",
                        new String[]{"q", "w", "e", "r", "t", "y", "u"}, null, 0, false),
                layoutCard("English", "Beauty  |  beautiful  |  beauty's",
                        new String[]{"q", "w", "e", "r", "t", "y", "u"}, null, 0, false)));
        col.addView(gridRow(
                layoutCard("হাতের লেখা", null, null, null, 1, true),
                layoutCard("অক্ষর", null,
                        new String[]{"অ", "আ", "ই", "ঈ", "উ", "ঊ"},
                        new String[]{"ক", "খ", "গ", "ঘ", "ঙ", "চ"}, 0, false)));
        col.addView(gridRow(
                layoutCard("প্রভাত", null,
                        new String[]{"দ", "ূ", "ী", "র", "ট", "এ"},
                        new String[]{"া", "স", "ড", "ত", "গ", "হ"}, 0, true),
                layoutCard("ভয়েস টাইপ", null, null, null, 2, false)));

        sv.addView(col);
        return sv;
    }

    private View layoutCard(final String label, String strip, String[] row1, String[] row2,
                            int type, final boolean soon) {
        FrameLayout wrap = new FrameLayout(this);
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(rounded(Color.WHITE, 16));
        card.setPadding(dp(10), dp(10), dp(10), dp(10));

        View preview;
        if (type == 1) {
            TextView hw = tv("আমার", 28, Color.parseColor("#B4BCC2"), false);
            hw.setTypeface(null, Typeface.ITALIC);
            hw.setGravity(Gravity.CENTER);
            hw.setBackground(rounded(Color.parseColor("#EEF1F3"), 10));
            preview = hw;
        } else if (type == 2) {
            LinearLayout v = new LinearLayout(this);
            v.setOrientation(LinearLayout.HORIZONTAL);
            v.setGravity(Gravity.CENTER);
            v.setBackground(rounded(Color.parseColor("#E3E7EA"), 10));
            TextView mic = tv("●", 14, Color.WHITE, false);
            mic.setGravity(Gravity.CENTER);
            mic.setBackground(rounded(C_GREEN_DARK, 15));
            v.addView(mic, new LinearLayout.LayoutParams(dp(30), dp(30)));
            TextView sp = tv("বলুন…", 12, C_TEXT, true);
            LinearLayout.LayoutParams spp = wrapWrap();
            spp.setMargins(dp(8), 0, 0, 0);
            v.addView(sp, spp);
            preview = v;
        } else {
            LinearLayout v = new LinearLayout(this);
            v.setOrientation(LinearLayout.VERTICAL);
            v.setGravity(Gravity.CENTER_VERTICAL);
            v.setBackground(rounded(Color.parseColor("#F1F3F5"), 10));
            v.setPadding(dp(6), dp(6), dp(6), dp(6));
            if (strip != null) {
                TextView s = tv(strip, 9, C_SUB, false);
                s.setGravity(Gravity.CENTER);
                s.setSingleLine(true);
                LinearLayout.LayoutParams sp2 = matchWrap();
                sp2.setMargins(0, 0, 0, dp(5));
                v.addView(s, sp2);
            }
            if (row1 != null) {
                v.addView(miniRow(row1), matchWrap());
            }
            if (row2 != null) {
                LinearLayout.LayoutParams r2 = matchWrap();
                r2.setMargins(0, dp(4), 0, 0);
                v.addView(miniRow(row2), r2);
            }
            preview = v;
        }
        card.addView(preview, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(84)));

        TextView lb = tv(label, 14, C_TEXT, true);
        LinearLayout.LayoutParams lp = wrapWrap();
        lp.setMargins(dp(2), dp(8), 0, 0);
        lb.setLayoutParams(lp);
        card.addView(lb);

        wrap.addView(card, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));

        if (soon) {
            card.setAlpha(0.55f);
            TextView badge = tv("শীঘ্রই", 10, Color.parseColor("#7A5B00"), true);
            badge.setBackground(rounded(Color.parseColor("#FFE9A8"), 8));
            badge.setPadding(dp(8), dp(3), dp(8), dp(3));
            FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
            bp.gravity = Gravity.TOP | Gravity.END;
            bp.setMargins(0, dp(6), dp(6), 0);
            wrap.addView(badge, bp);
        }

        wrap.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (soon) {
                    toastSoon();
                } else {
                    openTest(label);
                }
            }
        });
        return wrap;
    }

    private View miniRow(String[] keys) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < keys.length; i++) {
            TextView k = tv(keys[i], 11, C_TEXT, false);
            k.setGravity(Gravity.CENTER);
            k.setBackground(stroked(Color.WHITE, 5, Color.parseColor("#D5DADD"), 1));
            LinearLayout.LayoutParams kp = new LinearLayout.LayoutParams(
                    0, dp(22), 1f);
            kp.setMargins(dp(1), 0, dp(1), 0);
            r.addView(k, kp);
        }
        return r;
    }

    private LinearLayout gridRow(View a, View b) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams pa = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        pa.setMargins(dp(5), dp(5), dp(5), dp(5));
        LinearLayout.LayoutParams pb = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        pb.setMargins(dp(5), dp(5), dp(5), dp(5));
        row.addView(a, pa);
        row.addView(b, pb);
        return row;
    }

    // ---------- Tab 2: Themes ----------

    private View buildThemesPage() {
        ScrollView sv = new ScrollView(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(14), dp(10), dp(14), dp(16));

        TextView h = tv("থিম", 22, C_TEXT, true);
        LinearLayout.LayoutParams hp = matchWrap();
        hp.setMargins(dp(4), dp(4), 0, dp(10));
        col.addView(h, hp);

        TextView note = tv("থিম বদলানোর সুবিধা কিবোর্ডে যুক্ত হলে এখানেই কাজ করবে। আপাতত ডিজাইন দেখুন।",
                13, Color.parseColor("#7A5B00"), false);
        note.setBackground(rounded(Color.parseColor("#FFF4CC"), 14));
        note.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams np = matchWrap();
        np.setMargins(dp(4), 0, dp(4), dp(12));
        col.addView(note, np);

        col.addView(sectionTitle("ডিফল্ট"));
        LinearLayout r1 = new LinearLayout(this);
        r1.setOrientation(LinearLayout.HORIZONTAL);
        r1.addView(themeTile("সিস্টেম", "#CFD8DC", "#14201C"), tileParams());
        r1.addView(themeTile("ডার্ক", "#101C1A", "#FFFFFF"), tileParams());
        r1.addView(themeTile("লাইট", "#FFFFFF", "#14201C"), tileParams());
        col.addView(r1, matchWrap());

        col.addView(sectionTitle("রঙ"));
        String[][] colors = {
                {"নীল", "#1E6FEA"}, {"সবুজ", "#0B7A55"}, {"লাল", "#D93A3A"},
                {"বেগুনি", "#7B3FE4"}, {"কমলা", "#F29D1B"}, {"টিল", "#14A5A5"}
        };
        for (int row = 0; row < 2; row++) {
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            for (int c = 0; c < 3; c++) {
                String[] cc = colors[row * 3 + c];
                r.addView(themeTile(cc[0], cc[1], "#FFFFFF"), tileParams());
            }
            col.addView(r, matchWrap());
        }

        sv.addView(col);
        return sv;
    }

    private TextView sectionTitle(String s) {
        TextView t = tv(s, 15, C_SUB, true);
        LinearLayout.LayoutParams p = matchWrap();
        p.setMargins(dp(6), dp(8), 0, dp(4));
        t.setLayoutParams(p);
        return t;
    }

    private LinearLayout.LayoutParams tileParams() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        p.setMargins(dp(5), dp(5), dp(5), dp(5));
        return p;
    }

    private View themeTile(String name, String bg, String fg) {
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setGravity(Gravity.CENTER);
        t.setBackground(stroked(Color.parseColor(bg), 14, Color.parseColor("#D5DADD"), 1));
        t.setPadding(dp(6), dp(14), dp(6), dp(14));
        TextView aa = tv("Aa", 18, Color.parseColor(fg), true);
        aa.setGravity(Gravity.CENTER);
        TextView nm = tv(name, 12, Color.parseColor(fg), false);
        nm.setGravity(Gravity.CENTER);
        t.addView(aa);
        t.addView(nm);
        t.setAlpha(0.75f);
        t.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toastSoon();
            }
        });
        return t;
    }

    // ---------- Tab 3: Settings ----------

    private View buildSettingsPage() {
        ScrollView sv = new ScrollView(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(14), dp(10), dp(14), dp(16));

        TextView h = tv("সেটিংস", 22, C_TEXT, true);
        LinearLayout.LayoutParams hp = matchWrap();
        hp.setMargins(dp(4), dp(4), 0, dp(10));
        col.addView(h, hp);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(rounded(Color.WHITE, 18));

        card.addView(settingRow("কিবোর্ড চালু করুন", "ফোনের সেটিংসে কিবোর্ড চালু করুন", false,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        openKeyboardSettings();
                    }
                }));
        card.addView(settingRow("কিবোর্ড বেছে নিন", "এই কিবোর্ডকে বর্তমান কিবোর্ড করুন", false,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        pickKeyboard();
                    }
                }));
        card.addView(settingRow("মাইক্রোফোনের অনুমতি", "ভয়েস টাইপের জন্য দরকার", false,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        askMic();
                    }
                }));
        card.addView(settingRow("টাইপ করে দেখুন", "কিবোর্ড পরীক্ষা করুন", false,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        openTest("পরীক্ষা");
                    }
                }));
        card.addView(settingRow("কিবোর্ডের উচ্চতা", "কিবোর্ড ছোট-বড় করুন", true, null));
        card.addView(settingRow("শব্দ ও ভাইব্রেশন", "কী টিপলে শব্দ বা কাঁপুনি", true, null));
        card.addView(settingRow("সম্পর্কে", "Desh Bangla Keyboard", false,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showAbout();
                    }
                }));

        col.addView(card, matchWrap());
        sv.addView(col);
        return sv;
    }

    private View settingRow(String title, String sub, final boolean soon, View.OnClickListener click) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(18), dp(14), dp(14), dp(14));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(tv(title, 16, C_TEXT, false));
        col.addView(tv(sub, 12, C_SUB, false));
        row.addView(col, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        if (soon) {
            TextView b = tv("শীঘ্রই", 11, Color.parseColor("#7A5B00"), true);
            b.setBackground(rounded(Color.parseColor("#FFE9A8"), 8));
            b.setPadding(dp(8), dp(3), dp(8), dp(3));
            row.addView(b, wrapWrap());
            row.setAlpha(0.7f);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    toastSoon();
                }
            });
        } else {
            row.addView(tv("›", 22, C_SUB, false), wrapWrap());
            row.setOnClickListener(click);
        }
        return row;
    }

    // ================= Actions =================

    private void askMic() {
        if (Build.VERSION.SDK_INT >= 23) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 1);
        }
    }

    private void openKeyboardSettings() {
        startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS));
    }

    private void pickKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        imm.showInputMethodPicker();
    }

    private void toastSoon() {
        Toast.makeText(this, "এই সুবিধা শীঘ্রই আসছে", Toast.LENGTH_SHORT).show();
    }

    private void showMenu(View anchor) {
        PopupMenu pm = new PopupMenu(this, anchor);
        pm.getMenu().add(0, 1, 0, "কিবোর্ড চালু করুন");
        pm.getMenu().add(0, 2, 1, "কিবোর্ড বেছে নিন");
        pm.getMenu().add(0, 3, 2, "সম্পর্কে");
        pm.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
            @Override
            public boolean onMenuItemClick(MenuItem item) {
                if (item.getItemId() == 1) {
                    openKeyboardSettings();
                } else if (item.getItemId() == 2) {
                    pickKeyboard();
                } else {
                    showAbout();
                }
                return true;
            }
        });
        pm.show();
    }

    private void showAbout() {
        new AlertDialog.Builder(this)
                .setTitle("Desh Bangla Keyboard")
                .setMessage("যা যা আছে:\n\n• বাংলা ও ইংরেজি কিবোর্ড\n• Banglish লিখলে বাংলা হয়ে যাবে\n"
                        + "• ভয়েস টাইপ (কথা বলে লেখা)\n• ইমোজি\n• ক্লিপবোর্ড হিস্ট্রি")
                .setPositiveButton("ঠিক আছে", null)
                .show();
    }

    private void openTest(String title) {
        final EditText et = new EditText(this);
        et.setHint("এখানে লিখুন…");
        et.setMinLines(4);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        et.setGravity(Gravity.TOP | Gravity.START);
        FrameLayout holder = new FrameLayout(this);
        holder.setPadding(dp(20), dp(8), dp(20), 0);
        holder.addView(et);
        AlertDialog d = new AlertDialog.Builder(this)
                .setTitle(title + " — টাইপ করে দেখুন")
                .setView(holder)
                .setPositiveButton("ঠিক আছে", null)
                .create();
        d.show();
        if (d.getWindow() != null) {
            d.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    | WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
            d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        }
        et.requestFocus();
    }

    // ================= Status checks =================

    private boolean micGranted() {
        if (Build.VERSION.SDK_INT < 23) {
            return true;
        }
        return checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED;
    }

    private boolean kbEnabled() {
        try {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            List<InputMethodInfo> list = imm.getEnabledInputMethodList();
            for (int i = 0; i < list.size(); i++) {
                if (getPackageName().equals(list.get(i).getPackageName())) {
                    return true;
                }
            }
        } catch (Throwable e) {
        }
        return false;
    }

    private boolean kbSelected() {
        try {
            String d = Settings.Secure.getString(getContentResolver(),
                    Settings.Secure.DEFAULT_INPUT_METHOD);
            return d != null && d.startsWith(getPackageName() + "/");
        } catch (Throwable e) {
            return false;
        }
    }

    // ================= Helpers =================

    private TextView tv(String text, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        if (bold) {
            t.setTypeface(null, Typeface.BOLD);
        }
        return t;
    }

    private GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    private GradientDrawable stroked(int fill, int radiusDp, int strokeColor, int strokeDp) {
        GradientDrawable g = rounded(fill, radiusDp);
        g.setStroke(dp(strokeDp), strokeColor);
        return g;
    }

    private GradientDrawable strokedCircle(int fill, int strokeColor, int strokeDp, int radiusDp) {
        return stroked(fill, radiusDp, strokeColor, strokeDp);
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private LinearLayout.LayoutParams wrapWrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    // ================= Custom views =================

    /** অ্যাপের লোগো (কোড দিয়ে আঁকা: গাঢ় সবুজ বর্গ, সাদা পিন, "ব"). */
    private static class LogoView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private final Path path = new Path();

        LogoView(Context c) {
            super(c);
        }

        @Override
        protected void onDraw(Canvas c) {
            float s = Math.min(getWidth(), getHeight());
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.parseColor("#0B3B2E"));
            r.set(0, 0, s, s);
            c.drawRoundRect(r, s * 0.24f, s * 0.24f, p);

            p.setColor(Color.parseColor("#5C8F7E"));
            r.set(s * 0.14f, s * 0.36f, s * 0.30f, s * 0.50f);
            c.drawRoundRect(r, s * 0.05f, s * 0.05f, p);
            r.set(s * 0.70f, s * 0.36f, s * 0.86f, s * 0.50f);
            c.drawRoundRect(r, s * 0.05f, s * 0.05f, p);
            r.set(s * 0.34f, s * 0.80f, s * 0.66f, s * 0.87f);
            c.drawRoundRect(r, s * 0.035f, s * 0.035f, p);

            p.setColor(Color.WHITE);
            r.set(s * 0.28f, s * 0.18f, s * 0.72f, s * 0.62f);
            c.drawRoundRect(r, s * 0.14f, s * 0.14f, p);
            path.reset();
            path.moveTo(s * 0.33f, s * 0.54f);
            path.lineTo(s * 0.5f, s * 0.76f);
            path.lineTo(s * 0.67f, s * 0.54f);
            path.close();
            c.drawPath(path, p);

            p.setColor(Color.parseColor("#0B3B2E"));
            p.setTextSize(s * 0.34f);
            p.setTextAlign(Paint.Align.CENTER);
            p.setFakeBoldText(true);
            Paint.FontMetrics fm = p.getFontMetrics();
            float y = s * 0.40f - (fm.ascent + fm.descent) / 2f;
            c.drawText("ব", s * 0.5f, y, p);
        }
    }

    /** সেটআপ স্ক্রিনের হালকা লাইনের নকশা. */
    private static class PatternView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        PatternView(Context c) {
            super(c);
        }

        @Override
        protected void onDraw(Canvas c) {
            float d = getResources().getDisplayMetrics().density;
            int w = getWidth();
            int h = getHeight();
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2f * d);
            p.setColor(Color.parseColor("#D7F0E5"));
            c.drawCircle(w * 0.5f, h * 0.38f, w * 0.55f, p);
            c.drawCircle(w * 0.15f, h * 0.2f, w * 0.3f, p);
            c.drawCircle(w * 0.95f, h * 0.6f, w * 0.4f, p);
            c.drawLine(0, h * 0.22f, w, h * 0.22f, p);
            c.drawLine(0, h * 0.62f, w, h * 0.62f, p);
            c.drawLine(w * 0.28f, 0, w * 0.28f, h * 0.7f, p);
            c.drawLine(w * 0.74f, h * 0.1f, w * 0.74f, h, p);
        }
    }
}
