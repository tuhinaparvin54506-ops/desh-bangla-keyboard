package com.deshbangla.keyboard;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

public class SetupActivity extends Activity {

    private static final int C_BG = Color.parseColor("#E9F7F0");
    private static final int C_GREEN = Color.parseColor("#0B7A55");
    private static final int C_GREEN_LIGHT = Color.parseColor("#CDEBDD");
    private static final int C_TEXT = Color.parseColor("#123C30");
    private static final int C_SUB = Color.parseColor("#5E7B70");
    private static final int C_HINT = Color.parseColor("#8FA79D");

    private final TextView[] stepStatus = new TextView[3];
    private final TextView[] stepBtn = new TextView[3];
    private final View[] pages = new View[3];
    private final TextView[] tabs = new TextView[3];
    private LinearLayout readyBanner;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActionBar() != null) {
            getActionBar().hide();
        }
        if (Build.VERSION.SDK_INT >= 21) {
            getWindow().setStatusBarColor(C_BG);
            getWindow().setNavigationBarColor(Color.WHITE);
        }
        if (Build.VERSION.SDK_INT >= 23) {
            int flags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (Build.VERSION.SDK_INT >= 26) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
            getWindow().getDecorView().setSystemUiVisibility(flags);
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(C_BG);

        if (Build.VERSION.SDK_INT >= 35 && getApplicationInfo().targetSdkVersion >= 35) {
            root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                @Override
                public WindowInsets onApplyWindowInsets(View v, WindowInsets in) {
                    v.setPadding(0, in.getSystemWindowInsetTop(), 0, in.getSystemWindowInsetBottom());
                    return in;
                }
            });
        }

        FrameLayout content = new FrameLayout(this);
        content.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        pages[0] = buildSetupPage();
        pages[1] = buildTypePage();
        pages[2] = buildAboutPage();
        for (int i = 0; i < 3; i++) {
            content.addView(pages[i]);
        }
        root.addView(content);
        root.addView(buildTabBar());

        setContentView(root);
        showTab(0);
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateStatus();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        boolean ok = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
        Toast.makeText(this, ok ? "অনুমতি দেওয়া হয়েছে" : "অনুমতি দেওয়া হয়নি", Toast.LENGTH_LONG).show();
        updateStatus();
    }

    // ---------- Pages ----------

    private View buildSetupPage() {
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(20), dp(28), dp(20), dp(20));

        col.addView(logoView());

        TextView title = tv("Desh Bangla Keyboard", 24, C_TEXT, true);
        title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tp = wrap();
        tp.setMargins(0, dp(14), 0, 0);
        title.setLayoutParams(tp);
        col.addView(title);

        TextView sub = tv("তিনটি সহজ ধাপে কিবোর্ড চালু করুন", 14, C_SUB, false);
        sub.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams sp = wrap();
        sp.setMargins(0, dp(4), 0, dp(8));
        sub.setLayoutParams(sp);
        col.addView(sub);

        readyBanner = new LinearLayout(this);
        readyBanner.setOrientation(LinearLayout.HORIZONTAL);
        readyBanner.setGravity(Gravity.CENTER);
        readyBanner.setBackground(rounded(C_GREEN, 18));
        readyBanner.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams rp = wrap();
        rp.setMargins(0, dp(8), 0, dp(4));
        readyBanner.setLayoutParams(rp);
        TextView rt = tv("✅  কিবোর্ড প্রস্তুত! এবার যেকোনো অ্যাপে বাংলা লিখুন", 15, Color.WHITE, true);
        rt.setGravity(Gravity.CENTER);
        readyBanner.addView(rt);
        readyBanner.setVisibility(View.GONE);
        col.addView(readyBanner);

        col.addView(stepCard(0, "১", "মাইক্রোফোনের অনুমতি", "ভয়েস টাইপের জন্য দরকার",
                "১. মাইক্রোফোনের অনুমতি দিন", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (Build.VERSION.SDK_INT >= 23) {
                            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 1);
                        }
                    }
                }));

        col.addView(stepCard(1, "২", "কিবোর্ড চালু করুন", "সেটিংসে Desh Bangla Keyboard চালু করুন",
                "২. কিবোর্ড চালু করুন", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS));
                    }
                }));

        col.addView(stepCard(2, "৩", "কিবোর্ড বেছে নিন", "এখন থেকে এই কিবোর্ড ব্যবহার করুন",
                "৩. কিবোর্ড বেছে নিন", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        InputMethodManager imm =
                                (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
                        imm.showInputMethodPicker();
                    }
                }));

        sv.addView(col);
        return sv;
    }

    private View buildTypePage() {
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(20), dp(28), dp(20), dp(20));

        col.addView(tv("টাইপ করে দেখুন", 22, C_TEXT, true));
        TextView sub = tv("নিচের বক্সে টিপে আপনার কিবোর্ড পরীক্ষা করুন", 14, C_SUB, false);
        LinearLayout.LayoutParams sp = wrap();
        sp.setMargins(0, dp(4), 0, dp(16));
        sub.setLayoutParams(sp);
        col.addView(sub);

        EditText et = new EditText(this);
        et.setHint("এখানে লিখুন…");
        et.setHintTextColor(C_HINT);
        et.setTextColor(C_TEXT);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        et.setGravity(Gravity.TOP | Gravity.START);
        et.setMinLines(6);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        et.setBackground(rounded(Color.WHITE, 20));
        et.setPadding(dp(16), dp(14), dp(16), dp(14));
        et.setLayoutParams(wrap());
        col.addView(et);

        TextView note = tv("কিবোর্ড না এলে \"সেটআপ\" ট্যাবের ২ ও ৩ নম্বর ধাপ শেষ করুন।", 13, C_SUB, false);
        LinearLayout.LayoutParams np = wrap();
        np.setMargins(0, dp(12), 0, 0);
        note.setLayoutParams(np);
        col.addView(note);

        sv.addView(col);
        return sv;
    }

    private View buildAboutPage() {
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(20), dp(28), dp(20), dp(20));

        col.addView(logoView());

        TextView title = tv("Desh Bangla Keyboard", 22, C_TEXT, true);
        title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tp = wrap();
        tp.setMargins(0, dp(14), 0, dp(16));
        title.setLayoutParams(tp);
        col.addView(title);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(rounded(Color.WHITE, 20));
        card.setPadding(dp(18), dp(16), dp(18), dp(16));
        card.setLayoutParams(wrap());
        card.addView(tv("যা যা আছে", 16, C_TEXT, true));
        String[] items = {
                "বাংলা ও ইংরেজি কিবোর্ড",
                "Banglish লিখলে বাংলা হয়ে যাবে",
                "ভয়েস টাইপ (কথা বলে লেখা)",
                "ইমোজি",
                "ক্লিপবোর্ড হিস্ট্রি"
        };
        for (int i = 0; i < items.length; i++) {
            TextView t = tv("•  " + items[i], 15, C_SUB, false);
            LinearLayout.LayoutParams p = wrap();
            p.setMargins(0, dp(10), 0, 0);
            t.setLayoutParams(p);
            card.addView(t);
        }
        col.addView(card);

        sv.addView(col);
        return sv;
    }

    // ---------- Bottom tabs ----------

    private View buildTabBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setBackgroundColor(Color.WHITE);
        bar.setPadding(dp(8), dp(8), dp(8), dp(8));
        bar.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        String[] names = {"সেটআপ", "টাইপ করুন", "সম্পর্কে"};
        for (int i = 0; i < 3; i++) {
            final int k = i;
            TextView t = tv(names[i], 14, C_SUB, false);
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(8), dp(11), dp(8), dp(11));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            p.setMargins(dp(4), 0, dp(4), 0);
            t.setLayoutParams(p);
            t.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showTab(k);
                }
            });
            tabs[i] = t;
            bar.addView(t);
        }
        return bar;
    }

    private void showTab(int index) {
        for (int i = 0; i < 3; i++) {
            pages[i].setVisibility(i == index ? View.VISIBLE : View.GONE);
            if (i == index) {
                tabs[i].setBackground(rounded(C_GREEN_LIGHT, 20));
                tabs[i].setTextColor(C_GREEN);
                tabs[i].setTypeface(null, android.graphics.Typeface.BOLD);
            } else {
                tabs[i].setBackground(null);
                tabs[i].setTextColor(C_SUB);
                tabs[i].setTypeface(null, android.graphics.Typeface.NORMAL);
            }
        }
        if (index == 0) {
            updateStatus();
        }
    }

    // ---------- Step cards ----------

    private View stepCard(int idx, String num, String title, String sub, String btnText,
                          View.OnClickListener click) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(rounded(Color.WHITE, 20));
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        LinearLayout.LayoutParams cp = wrap();
        cp.setMargins(0, dp(12), 0, 0);
        card.setLayoutParams(cp);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView n = tv(num, 16, Color.WHITE, true);
        n.setGravity(Gravity.CENTER);
        n.setBackground(rounded(C_GREEN, 18));
        n.setLayoutParams(new LinearLayout.LayoutParams(dp(36), dp(36)));
        row.addView(n);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams colp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        colp.setMargins(dp(12), 0, dp(8), 0);
        col.setLayoutParams(colp);
        col.addView(tv(title, 16, C_TEXT, true));
        col.addView(tv(sub, 13, C_SUB, false));
        row.addView(col);

        stepStatus[idx] = tv("", 20, C_GREEN, true);
        row.addView(stepStatus[idx]);
        card.addView(row);

        TextView b = tv(btnText, 16, Color.WHITE, true);
        b.setGravity(Gravity.CENTER);
        b.setBackground(rounded(C_GREEN, 14));
        b.setPadding(0, dp(13), 0, dp(13));
        LinearLayout.LayoutParams bp = wrap();
        bp.setMargins(0, dp(14), 0, 0);
        b.setLayoutParams(bp);
        b.setOnClickListener(click);
        stepBtn[idx] = b;
        card.addView(b);
        return card;
    }

    private void updateStatus() {
        if (stepBtn[0] == null) {
            return;
        }
        boolean mic = micGranted();
        boolean enabled = kbEnabled();
        boolean selected = kbSelected();
        setStep(0, mic, "মাইক্রোফোনের অনুমতি দেওয়া হয়েছে", "১. মাইক্রোফোনের অনুমতি দিন");
        setStep(1, enabled, "কিবোর্ড চালু আছে", "২. কিবোর্ড চালু করুন");
        setStep(2, selected, "এই কিবোর্ড বাছা আছে", "৩. কিবোর্ড বেছে নিন");
        if (readyBanner != null) {
            readyBanner.setVisibility((mic && enabled && selected) ? View.VISIBLE : View.GONE);
        }
    }

    private void setStep(int idx, boolean done, String doneText, String todoText) {
        stepStatus[idx].setText(done ? "✅" : "");
        stepBtn[idx].setText(done ? doneText : todoText);
        stepBtn[idx].setTextColor(done ? C_GREEN : Color.WHITE);
        stepBtn[idx].setBackground(rounded(done ? C_GREEN_LIGHT : C_GREEN, 14));
    }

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

    // ---------- Helpers ----------

    private View logoView() {
        ImageView iv = new ImageView(this);
        iv.setImageResource(R.drawable.ic_apple);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setBackground(rounded(Color.WHITE, 28));
        iv.setPadding(dp(14), dp(14), dp(14), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(96), dp(96));
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        iv.setLayoutParams(lp);
        return iv;
    }

    private TextView tv(String text, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        if (bold) {
            t.setTypeface(null, android.graphics.Typeface.BOLD);
        }
        return t;
    }

    private GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    private LinearLayout.LayoutParams wrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }
}
