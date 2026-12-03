package com.deshbangla.keyboard;

import android.Manifest;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.List;

public class SetupActivity extends Activity {

    private static final int C_MINT = Color.parseColor("#0B1B2B");
    private static final int C_PAGE = Color.parseColor("#070B19");
    private static final int C_GREEN = Color.parseColor("#18C28B");
    private static final int C_GREEN_DARK = Color.parseColor("#0B3B2E");
    private static final int C_TEXT = Color.parseColor("#F2F6FF");
    private static final int C_SUB = Color.parseColor("#B8C4D9");
    private static final int C_CARD = Color.argb(195, 16, 22, 42);
    private static final int C_CARD_BORDER = Color.argb(110, 120, 150, 220);

    private static final int S_SPLASH = 0;
    private static final int S_SETUP = 1;
    private static final int S_READY = 2;
    private static final int S_MAIN = 3;

    private static final int REQ_PICK_IMAGE = 77;

    private FrameLayout root;
    private FrameLayout contentHolder;
    private Handler handler;
    private int screen = S_SPLASH;
    private int currentStep = 1;

    private final Runnable poller = new Runnable() {
        @Override
        public void run() {
            if (screen == S_SETUP) {
                refreshSetup();
                handler.postDelayed(this, 600);
            }
        }
    };

    private TextView stepTitle;
    private TextView stepSub;
    private TextView stepBtn;

    private final View[] pages = new View[3];
    private final IconView[] navIcon = new IconView[3];
    private TextView heroStatus;
    private TextView heroBtn;
    private final View[] dots = new View[3];
    private final TextView[] navLabel = new TextView[3];
    private final LinearLayout[] navItem = new LinearLayout[3];
    private GlowingDockView navDock;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        handler = new Handler(Looper.getMainLooper());

        if (getActionBar() != null) {
            getActionBar().hide();
        }
        if (Build.VERSION.SDK_INT >= 23) {
            int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE;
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
        } else if (screen == S_MAIN) {
            updateHero();
            int savedKb = prefs().getInt("selected_kb", 0);
            selectKb(savedKb);
            refreshThemesPage();
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (!hasFocus) {
            return;
        }
        if (screen == S_SETUP) {
            refreshSetup();
        } else if (screen == S_MAIN) {
            updateHero();
            int savedKb = prefs().getInt("selected_kb", 0);
            selectKb(savedKb);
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
        Toast.makeText(this, ok ? "Anumoti dewa hoyeche" : "Anumoti dewa hoyni", Toast.LENGTH_LONG).show();
        if (screen == S_SETUP) {
            refreshSetup();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_IMAGE && resultCode == RESULT_OK
                && data != null && data.getData() != null) {
            saveBackgroundImage(data.getData());
        }
    }

    private void setScreen(View v, int bg, int id) {
        screen = id;
        root.removeAllViews();
        root.setBackgroundColor(bg);
        root.addView(v, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        if (Build.VERSION.SDK_INT >= 21) {
            getWindow().setStatusBarColor(bg);
            getWindow().setNavigationBarColor(bg);
        }
    }

    private void showSplash() {
        FrameLayout f = new FrameLayout(this);
        LogoView logo = new LogoView(this);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(120), dp(120));
        lp.gravity = Gravity.CENTER;
        f.addView(logo, lp);
        setScreen(f, C_PAGE, S_SPLASH);
    }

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
        LinearLayout dotRow = new LinearLayout(this);
        dotRow.setGravity(Gravity.CENTER);
        for (int i = 0; i < 3; i++) {
            View dv = new View(this);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(8), dp(8));
            dlp.setMargins(dp(4), 0, dp(4), 0);
            dotRow.addView(dv, dlp);
            dots[i] = dv;
        }
        LinearLayout.LayoutParams drp = matchWrap();
        drp.setMargins(0, 0, 0, dp(14));
        bottom.addView(dotRow, drp);
        stepTitle = tv("Dhap 1", 24, C_TEXT, true);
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
        elevate(stepBtn, 4);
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
        handler.removeCallbacks(poller);
        handler.postDelayed(poller, 600);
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
        updateDots(step);
        if (step == 1) {
            stepTitle.setText("Dhap 1");
            stepSub.setText("Voice typing-er jonno microphone-er anumoti din");
            stepBtn.setText("Microphone-er anumoti din");
        } else if (step == 2) {
            stepTitle.setText("Dhap 2");
            stepSub.setText("Settings-e Desh Bangla Keyboard chalu korun");
            stepBtn.setText("Keyboard chalu korun");
        } else {
            stepTitle.setText("Dhap 3");
            stepSub.setText("Ekhon theke ei keyboard bebohar korun");
            stepBtn.setText("Keyboard bechhe nin");
        }
    }

    private void updateDots(int step) {
        for (int i = 0; i < 3; i++) {
            if (dots[i] == null) {
                continue;
            }
            boolean cur = (i + 1) == step;
            boolean done = (i + 1) < step;
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) dots[i].getLayoutParams();
            lp.width = cur ? dp(24) : dp(8);
            dots[i].setLayoutParams(lp);
            dots[i].setBackground(rounded((cur || done) ? C_GREEN : Color.parseColor("#2A4A42"), 4));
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
        TextView t = tv("Keyboard prostut!", 20, C_GREEN, true);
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

    private FrameLayout wrapWithDjLight(View pageView) {
        FrameLayout wrap = new FrameLayout(this);
        wrap.addView(new DjLightView(this), new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        wrap.addView(pageView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        return wrap;
    }

    private void showMain() {
        LinearLayout main = new LinearLayout(this);
        main.setOrientation(LinearLayout.VERTICAL);

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setBackgroundColor(Color.argb(215, 11, 16, 34));
        head.setPadding(dp(16), dp(14), dp(12), dp(12));
        head.addView(new LogoView(this), new LinearLayout.LayoutParams(dp(38), dp(38)));

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        tp.setMargins(dp(12), 0, dp(8), 0);
        TextView title = tv("Desh Bangla Keyboard", 18, C_TEXT, true);
        TextView sub = tv("Easy and Fast Bangla Typing", 12, C_SUB, false);
        titleCol.addView(title);
        titleCol.addView(sub);
        head.addView(titleCol, tp);

        TextView help = tv("?", 14, C_TEXT, true);
        help.setGravity(Gravity.CENTER);
        help.setBackground(strokedCircle(Color.argb(170, 28, 36, 66), C_CARD_BORDER, 1, 16));
        help.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAbout();
            }
        });
        head.addView(help, new LinearLayout.LayoutParams(dp(34), dp(34)));

        final TextView more = tv("⋮", 22, C_TEXT, true);
        more.setGravity(Gravity.CENTER);
        more.setBackground(strokedCircle(Color.argb(170, 28, 36, 66), C_CARD_BORDER, 1, 16));
        more.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showMenu(more);
            }
        });
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(dp(34), dp(34));
        mp.setMargins(dp(6), 0, 0, 0);
        head.addView(more, mp);
        main.addView(head, matchWrap());

        FrameLayout content = new FrameLayout(this);
        contentHolder = content;
        content.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        pages[0] = wrapWithDjLight(buildLayoutsPage());
        pages[1] = wrapWithDjLight(buildThemesPage());
        pages[2] = wrapWithDjLight(buildSettingsPage());
        for (int i = 0; i < 3; i++) {
            content.addView(pages[i]);
        }
        main.addView(content);

        main.addView(buildNav());
        setScreen(main, C_PAGE, S_MAIN);
        selectTab(0, false);
    }

    private View buildNav() {
        FrameLayout outer = new FrameLayout(this);
        outer.setBackgroundColor(Color.argb(215, 11, 16, 34));
        outer.setPadding(dp(16), dp(6), dp(16), dp(12));

        navDock = new GlowingDockView(this);
        FrameLayout.LayoutParams dockLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, dp(74));
        navDock.setLayoutParams(dockLp);
        elevate(navDock, 8);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        String[] names = {"Home", "Theme", "Settings"};
        for (int i = 0; i < 3; i++) {
            final int k = i;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            item.setPadding(dp(4), dp(10), dp(4), dp(10));
            LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
            item.setLayoutParams(ip);

            IconView ic = new IconView(this, i);
            ic.setColor(Color.parseColor("#C9D3D0"));
            TextView lb = tv(names[i], 12, Color.parseColor("#C9D3D0"), false);
            lb.setGravity(Gravity.CENTER);

            LinearLayout.LayoutParams icp = new LinearLayout.LayoutParams(dp(22), dp(22));
            icp.gravity = Gravity.CENTER_HORIZONTAL;
            item.addView(ic, icp);

            LinearLayout.LayoutParams lbp = wrapWrap();
            lbp.gravity = Gravity.CENTER_HORIZONTAL;
            lbp.setMargins(0, dp(7), 0, 0);
            item.addView(lb, lbp);

            item.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectTab(k, true);
                }
            });

            navItem[i] = item;
            navIcon[i] = ic;
            navLabel[i] = lb;
            bar.addView(item);
        }

        navDock.addView(bar);
        outer.addView(navDock);
        return outer;
    }

    private void selectTab(int index, boolean animate) {
        for (int i = 0; i < 3; i++) {
            pages[i].setVisibility(i == index ? View.VISIBLE : View.GONE);
            navItem[i].setBackground(null);
            if (i == index) {
                navIcon[i].setColor(Color.WHITE);
                navLabel[i].setTextColor(Color.WHITE);
                navLabel[i].setTypeface(null, Typeface.BOLD);
            } else {
                navIcon[i].setColor(Color.parseColor("#C9D3D0"));
                navLabel[i].setTextColor(Color.parseColor("#C9D3D0"));
                navLabel[i].setTypeface(null, Typeface.NORMAL);
            }
        }
        if (navDock != null) {
            navDock.setActiveIndex(index, animate);
        }
    }

    private static class GlowingDockView extends FrameLayout {
        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bottomBarPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF pillRect = new RectF();
        private final RectF bumpOval = new RectF();
        private final Path bumpPath = new Path();
        private final Path bumpFill = new Path();
        private final Path linePath = new Path();
        private final Path clipPath = new Path();

        private float animatedIndex = 0f;
        private ValueAnimator animator;

        GlowingDockView(Context context) {
            super(context);
            setWillNotDraw(false);
            bgPaint.setStyle(Paint.Style.FILL);
            borderPaint.setStyle(Paint.Style.STROKE);
            glowPaint.setStyle(Paint.Style.FILL);
            bottomBarPaint.setStyle(Paint.Style.STROKE);
            dotPaint.setStyle(Paint.Style.FILL);
            dotPaint.setColor(Color.parseColor("#7CFFDC"));
        }

        void setActiveIndex(int index, boolean animate) {
            if (animator != null) {
                animator.cancel();
            }
            if (!animate || getWidth() == 0) {
                animatedIndex = index;
                invalidate();
                return;
            }
            animator = ValueAnimator.ofFloat(animatedIndex, index);
            animator.setDuration(280);
            animator.setInterpolator(new DecelerateInterpolator(1.6f));
            animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator va) {
                    animatedIndex = (Float) va.getAnimatedValue();
                    invalidate();
                }
            });
            animator.start();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) {
                super.onDraw(canvas);
                return;
            }
            float d = getResources().getDisplayMetrics().density;
            float radius = h * 0.5f;
            pillRect.set(d, d, w - d, h - d);

            bgPaint.setShader(new LinearGradient(
                    0, 0, 0, h,
                    new int[]{Color.parseColor("#2A2523"), Color.parseColor("#171313")},
                    null, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(pillRect, radius, radius, bgPaint);

            borderPaint.setStrokeWidth(1.2f * d);
            borderPaint.setShader(new LinearGradient(
                    0, 0, 0, h,
                    new int[]{
                            Color.argb(110, 235, 240, 238),
                            Color.argb(55, 200, 210, 206),
                            Color.argb(90, 200, 215, 210)
                    },
                    new float[]{0f, 0.5f, 1f},
                    Shader.TileMode.CLAMP));
            canvas.drawRoundRect(pillRect, radius, radius, borderPaint);

            float innerPad = 6f * d;
            float tabW = (w - innerPad * 2f) / 3f;
            float cx = innerPad + (animatedIndex + 0.5f) * tabW;

            float yb = h - 1.6f * d;
            float yt = 5f * d;
            float bw = tabW * 0.52f;
            float tw = tabW * 0.25f;
            final float riseK = 0.6f;
            float midY = yt + tw;

            bumpPath.reset();
            bumpPath.moveTo(cx - bw, yb);
            bumpPath.cubicTo(cx - bw + (bw - tw) * riseK, yb,
                    cx - tw, midY + (yb - midY) * riseK,
                    cx - tw, midY);
            bumpOval.set(cx - tw, yt, cx + tw, yt + tw * 2f);
            bumpPath.arcTo(bumpOval, 180f, 180f, false);
            bumpPath.cubicTo(cx + tw, midY + (yb - midY) * riseK,
                    cx + bw - (bw - tw) * riseK, yb,
                    cx + bw, yb);

            clipPath.reset();
            clipPath.addRoundRect(pillRect, radius, radius, Path.Direction.CW);
            canvas.save();
            canvas.clipPath(clipPath);

            bumpFill.set(bumpPath);
            bumpFill.lineTo(cx - bw, yb);
            bumpFill.close();
            glowPaint.setShader(new RadialGradient(
                    cx, yb, bw * 1.5f,
                    new int[]{
                            Color.argb(95, 110, 255, 215),
                            Color.argb(35, 60, 210, 175),
                            Color.argb(0, 60, 210, 175)
                    },
                    new float[]{0f, 0.55f, 1f},
                    Shader.TileMode.CLAMP));
            canvas.drawPath(bumpFill, glowPaint);

            float startX = radius * 0.5f;
            float endX = w - radius * 0.5f;
            linePath.reset();
            linePath.moveTo(startX, yb);
            linePath.lineTo(cx - bw, yb);
            linePath.cubicTo(cx - bw + (bw - tw) * riseK, yb,
                    cx - tw, midY + (yb - midY) * riseK,
                    cx - tw, midY);
            linePath.arcTo(bumpOval, 180f, 180f, false);
            linePath.cubicTo(cx + tw, midY + (yb - midY) * riseK,
                    cx + bw - (bw - tw) * riseK, yb,
                    cx + bw, yb);
            linePath.lineTo(endX, yb);

            bottomBarPaint.setStyle(Paint.Style.STROKE);
            bottomBarPaint.setStrokeCap(Paint.Cap.ROUND);
            bottomBarPaint.setStrokeJoin(Paint.Join.ROUND);
            bottomBarPaint.setShader(new LinearGradient(
                    startX, 0, endX, 0,
                    new int[]{
                            Color.argb(0, 100, 255, 210),
                            Color.argb(255, 100, 255, 210),
                            Color.argb(255, 100, 255, 210),
                            Color.argb(0, 100, 255, 210)
                    },
                    new float[]{0f, 0.14f, 0.86f, 1f},
                    Shader.TileMode.CLAMP));

            bottomBarPaint.setAlpha(255);
            bottomBarPaint.setStrokeWidth(11f * d);
            bottomBarPaint.setAlpha(22);
            canvas.drawPath(linePath, bottomBarPaint);
            bottomBarPaint.setStrokeWidth(7f * d);
            bottomBarPaint.setAlpha(45);
            canvas.drawPath(linePath, bottomBarPaint);
            bottomBarPaint.setStrokeWidth(4f * d);
            bottomBarPaint.setAlpha(90);
            canvas.drawPath(linePath, bottomBarPaint);
            bottomBarPaint.setStrokeWidth(2.4f * d);
            bottomBarPaint.setAlpha(255);
            canvas.drawPath(linePath, bottomBarPaint);

            canvas.restore();

            canvas.drawCircle(cx, h * 0.555f, 2.2f * d, dotPaint);

            super.onDraw(canvas);
        }
    }

    private final LinearLayout[] kbCards = new LinearLayout[2];
    private final TextView[] kbLabels = new TextView[2];
    private final TextView[] kbChecks = new TextView[2];

    private View buildLayoutsPage() {
        FrameLayout page = new FrameLayout(this);
        page.addView(new DjLightView(this), new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        col.setPadding(dp(36), dp(10), dp(36), dp(10));
        for (int i = 0; i < 2; i++) {
            LinearLayout.LayoutParams lp = matchWrap();
            lp.setMargins(0, 0, 0, dp(14));
            col.addView(buildKbCard(i), lp);
        }
        page.addView(col, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER));
        int savedKb = prefs().getInt("selected_kb", 0);
        selectKb(savedKb);
        return page;
    }

    private LinearLayout keyRow(String[] keys, int sp) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        for (int k = 0; k < keys.length; k++) {
            TextView t = tv(keys[k], sp, C_TEXT, false);
            t.setGravity(Gravity.CENTER);
            t.setBackground(stroked(Color.argb(210, 32, 42, 74), 8, C_CARD_BORDER, 1));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(34), 1f);
            lp.setMargins(dp(2), dp(2), dp(2), dp(2));
            r.addView(t, lp);
        }
        return r;
    }

    private View buildKbCard(final int i) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(10), dp(10), dp(10), dp(8));

        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setBackground(stroked(Color.argb(185, 18, 25, 48), 14, C_CARD_BORDER, 1));
        inner.setPadding(dp(6), dp(6), dp(6), dp(6));

        if (i == 0) {
            LinearLayout sug = new LinearLayout(this);
            sug.setOrientation(LinearLayout.HORIZONTAL);
            sug.setGravity(Gravity.CENTER_VERTICAL);
            String[] words = {"Beauty", "beautiful", "beauty's"};
            for (int k = 0; k < 3; k++) {
                if (k > 0) {
                    View dv = new View(this);
                    dv.setBackgroundColor(Color.argb(120, 140, 165, 220));
                    sug.addView(dv, new LinearLayout.LayoutParams(dp(1), dp(16)));
                }
                TextView w = tv(words[k], 13, C_TEXT, false);
                w.setGravity(Gravity.CENTER);
                sug.addView(w, new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            }
            LinearLayout.LayoutParams sp = matchWrap();
            sp.setMargins(0, 0, 0, dp(4));
            inner.addView(sug, sp);
            inner.addView(keyRow(new String[]{"q", "w", "e", "r", "t", "y", "u"}, 16),
                    matchWrap());
        } else {
            inner.addView(keyRow(new String[]{"o", "a", "i", "ee", "u", "oo"}, 16), matchWrap());
            inner.addView(keyRow(new String[]{"ka", "kha", "ga", "gha", "nga", "cha"}, 16), matchWrap());
        }
        card.addView(inner, matchWrap());

        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        bottom.setPadding(dp(6), dp(10), dp(4), dp(2));
        TextView label = tv(i == 0 ? "English" : "Bangla", 20, C_TEXT, true);
        bottom.addView(label, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView check = tv("✓", 16, Color.WHITE, true);
        check.setGravity(Gravity.CENTER);
        check.setBackground(rounded(C_GREEN, 15));
        bottom.addView(check, new LinearLayout.LayoutParams(dp(30), dp(30)));
        card.addView(bottom, matchWrap());

        kbCards[i] = card;
        kbLabels[i] = label;
        kbChecks[i] = check;
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                prefs().edit()
                        .putInt("selected_kb", i)
                        .putString("default_kb_lang", i == 0 ? "en" : "bn")
                        .apply();
                selectKb(i);
            }
        });
        return card;
    }

    private void selectKb(int sel) {
        for (int i = 0; i < 2; i++) {
            if (kbCards[i] == null) {
                continue;
            }
            if (i == sel) {
                kbCards[i].setBackground(stroked(Color.argb(210, 14, 54, 46), 22,
                        Color.parseColor("#1B9A6B"), 2));
                kbLabels[i].setTextColor(Color.parseColor("#5CFFD0"));
                kbChecks[i].setVisibility(View.VISIBLE);
            } else {
                kbCards[i].setBackground(stroked(C_CARD, 22,
                        C_CARD_BORDER, 1));
                kbLabels[i].setTextColor(C_TEXT);
                kbChecks[i].setVisibility(View.INVISIBLE);
            }
        }
    }

    private static class DjLightView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int[] cols = {0xFFFF2D55, 0xFFFFC400, 0xFF2D7DFF, 0xFFB028FF};
        private float t = 0f;
        private ValueAnimator anim;

        DjLightView(Context c) {
            super(c);
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            anim = ValueAnimator.ofFloat(0f, 1f);
            anim.setDuration(9000);
            anim.setRepeatCount(ValueAnimator.INFINITE);
            anim.setInterpolator(new android.view.animation.LinearInterpolator());
            anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator a) {
                    t = (Float) a.getAnimatedValue();
                    invalidate();
                }
            });
            anim.start();
        }

        @Override
        protected void onDetachedFromWindow() {
            if (anim != null) {
                anim.cancel();
            }
            super.onDetachedFromWindow();
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth();
            int h = getHeight();
            if (w == 0 || h == 0) {
                return;
            }
            p.setShader(new LinearGradient(0, 0, 0, h,
                    new int[]{0xFF050B24, 0xFF0A1E5A, 0xFF050B24}, null, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, p);

            double ang = t * 2 * Math.PI;
            for (int i = 0; i < 4; i++) {
                double a = ang + i * Math.PI / 2;
                float cx = (float) (w * (0.5 + 0.55 * Math.cos(a)));
                float cy = (float) (h * (0.5 + 0.38 * Math.sin(a + i)));
                float r = Math.max(w, h) * 0.42f;
                int base = cols[i] & 0x00FFFFFF;
                p.setShader(new RadialGradient(cx, cy, r, base | 0x66000000, base,
                        Shader.TileMode.CLAMP));
                c.drawCircle(cx, cy, r, p);
            }

            float pulse = 0.5f + 0.5f * (float) Math.sin(ang * 3);
            int side = cols[((int) (t * 4)) % 4] & 0x00FFFFFF;
            int strong = side | (((int) (150 * pulse + 50)) << 24);
            p.setShader(new LinearGradient(0, 0, w * 0.12f, 0, strong, side,
                    Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w * 0.12f, h, p);
            p.setShader(new LinearGradient(w, 0, w * 0.88f, 0, strong, side,
                    Shader.TileMode.CLAMP));
            c.drawRect(w * 0.88f, 0, w, h, p);
            p.setShader(null);
        }
    }

    private void updateHero() {
        if (heroStatus == null || heroBtn == null) {
            return;
        }
        boolean ready = currentStepNow() == 0;
        heroStatus.setText(ready ? "✓ Keyboard chalu o prostut" : "Setup ekhono baki ache");
        heroBtn.setText(ready ? "Type kore dekhun" : "Setup shesh korun");
    }

    private android.content.SharedPreferences prefs() {
        return getSharedPreferences("desh_settings", MODE_PRIVATE);
    }

    private ScrollView findScrollView(View v) {
        if (v instanceof ScrollView) {
            return (ScrollView) v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) v;
            for (int i = 0; i < vg.getChildCount(); i++) {
                ScrollView found = findScrollView(vg.getChildAt(i));
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private void refreshThemesPage() {
        if (contentHolder == null || pages[1] == null) {
            return;
        }
        boolean visible = pages[1].getVisibility() == View.VISIBLE;
        ScrollView oldSv = findScrollView(pages[1]);
        final int sy = (oldSv != null) ? oldSv.getScrollY() : 0;
        contentHolder.removeView(pages[1]);
        final View innerPage = buildThemesPage();
        final FrameLayout np = wrapWithDjLight(innerPage);
        pages[1] = np;
        contentHolder.addView(np, 1);
        np.setVisibility(visible ? View.VISIBLE : View.GONE);
        np.post(new Runnable() {
            @Override
            public void run() {
                ScrollView newSv = findScrollView(innerPage);
                if (newSv != null) {
                    newSv.scrollTo(0, sy);
                }
            }
        });
    }

    private View buildThemesPage() {
        final android.content.SharedPreferences sp = prefs();
        int sel = sp.getInt("theme", 1);

        ScrollView sv = new ScrollView(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(14), dp(10), dp(14), dp(16));

        TextView h = tv("Theme", 22, C_TEXT, true);
        LinearLayout.LayoutParams hp = matchWrap();
        hp.setMargins(dp(4), dp(4), 0, dp(10));
        col.addView(h, hp);

        LinearLayout.LayoutParams pvp = matchWrap();
        pvp.setMargins(dp(4), 0, dp(4), dp(8));
        col.addView(buildThemePreview(), pvp);

        col.addView(sectionTitle("Default"));
        LinearLayout r1 = new LinearLayout(this);
        r1.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < 3; i++) {
            r1.addView(themeTile(i, sel == i), tileParams());
        }
        col.addView(r1, matchWrap());

        col.addView(sectionTitle("Rong"));
        for (int row = 0; row < 2; row++) {
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            for (int c = 0; c < 3; c++) {
                int id = 3 + row * 3 + c;
                r.addView(themeTile(id, sel == id), tileParams());
            }
            col.addView(r, matchWrap());
        }

        col.addView(sectionTitle("Nijer Chhobi"));
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(stroked(C_CARD, 18, C_CARD_BORDER, 1));
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        elevate(card, 2);

        boolean hasImg = sp.getBoolean("bg_image", false) && KbTheme.bgFile(this).exists();
        card.addView(tv(hasImg ? "Apnar chhobi keyboard-e set ache" : "Phoner gallery theke pochhonder chhobi keyboard-er background-e din",
                13, C_SUB, false), matchWrap());

        TextView pick = tv(hasImg ? "Onno chhobi bachhun" : "Gallery theke chhobi bachhun", 15, Color.WHITE, true);
        pick.setGravity(Gravity.CENTER);
        pick.setBackground(rounded(C_GREEN, 14));
        pick.setPadding(0, dp(13), 0, dp(13));
        pick.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickImage();
            }
        });
        LinearLayout.LayoutParams pkp = matchWrap();
        pkp.setMargins(0, dp(12), 0, 0);
        card.addView(pick, pkp);

        if (hasImg) {
            TextView rm = tv("Chhobi soriye din", 15, Color.parseColor("#FF7A7A"), true);
            rm.setGravity(Gravity.CENTER);
            rm.setBackground(stroked(Color.argb(180, 48, 18, 28), 14, Color.parseColor("#A84858"), 1));
            rm.setPadding(0, dp(12), 0, dp(12));
            rm.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    removeBackgroundImage();
                }
            });
            LinearLayout.LayoutParams rmp = matchWrap();
            rmp.setMargins(0, dp(8), 0, 0);
            card.addView(rm, rmp);

            String[] dimNames = {"Halka", "Majhari", "Garho"};
            View dimRow = settingRow("Chhobir opor dhakna", "Ekhon: " + dimNames[sp.getInt("bg_dim", 1)]
                    + " (Garho hole lekha beshi porishkar)", false, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showDimDialog();
                }
            });
            card.addView(dimRow, matchWrap());
        }
        col.addView(card, matchWrap());

        col.addView(sectionTitle("Key-er Border"));
        LinearLayout bcard = new LinearLayout(this);
        bcard.setOrientation(LinearLayout.VERTICAL);
        bcard.setBackground(stroked(C_CARD, 18, C_CARD_BORDER, 1));
        elevate(bcard, 2);
        bcard.addView(borderRow(), matchWrap());
        LinearLayout.LayoutParams bcp = matchWrap();
        bcp.setMargins(0, 0, 0, dp(8));
        col.addView(bcard, bcp);

        sv.addView(col);
        return sv;
    }

    private View borderRow() {
        final android.content.SharedPreferences sp = prefs();
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(18), dp(12), dp(14), dp(12));

        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.addView(tv("Key-er charpashe border", 16, C_TEXT, false));
        tx.addView(tv("Chalu korle protiti key-te shoru rekha dekha jabe", 12, C_SUB, false));
        row.addView(tx, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Switch sw = new Switch(this);
        sw.setChecked(sp.getBoolean("key_border", false));
        sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton b, boolean checked) {
                sp.edit().putBoolean("key_border", checked).apply();
                refreshThemesPage();
            }
        });
        row.addView(sw, wrapWrap());
        return row;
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

    private View themeTile(final int id, boolean selected) {
        String[] c = KbTheme.colors(this, id);
        int fg = Color.parseColor(c[9]);
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setGravity(Gravity.CENTER);
        t.setBackground(stroked(Color.parseColor(c[0]), 14,
                selected ? C_GREEN : C_CARD_BORDER, selected ? 3 : 1));
        t.setPadding(dp(6), dp(14), dp(6), dp(14));
        TextView aa = tv("Aa", 18, fg, true);
        aa.setGravity(Gravity.CENTER);
        TextView nm = tv(selected ? "✓ " + KbTheme.NAMES[id] : KbTheme.NAMES[id], 12, fg, false);
        nm.setGravity(Gravity.CENTER);
        View bar = new View(this);
        bar.setBackground(rounded(Color.parseColor(c[7]), 3));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(dp(26), dp(5));
        bp.setMargins(0, dp(6), 0, 0);
        t.addView(aa);
        t.addView(nm);
        t.addView(bar, bp);
        t.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                prefs().edit().putInt("theme", id).apply();
                refreshThemesPage();
            }
        });
        return t;
    }

    private View buildThemePreview() {
        android.content.SharedPreferences sp = prefs();
        String[] c = KbTheme.colors(this, sp.getInt("theme", 1));
        Bitmap bmp = null;
        if (sp.getBoolean("bg_image", false)) {
            bmp = KbTheme.loadBg(this);
        }
        boolean img = bmp != null;
        boolean border = sp.getBoolean("key_border", false);

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(8), dp(10), dp(8), dp(8));
        if (img) {
            panel.setBackground(new KbTheme.CropDrawable(bmp, KbTheme.dimPercent(sp.getInt("bg_dim", 1))));
        } else {
            panel.setBackground(stroked(Color.parseColor(c[0]), 16, C_CARD_BORDER, 1));
        }
        panel.addView(previewRow(new String[]{"q", "w", "e", "r", "t", "y", "u", "i", "o", "p"}, 0, c, img, border));
        panel.addView(previewRow(new String[]{"a", "s", "d", "f", "g", "h", "j", "k", "l"}, 10, c, img, border));
        panel.addView(previewRow(new String[]{"z", "x", "c", "v", "b", "n", "m"}, 22, c, img, border));

        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.addView(themedKey("?123", 1.4f, c[3], c[9], c, img, border));
        bottom.addView(themedKey("Desh Keyboard", 4f, c[1], c[8], c, img, border));
        bottom.addView(themedKey("↵", 1.4f, c[5], "#FFFFFF", c, img, border));
        panel.addView(bottom, matchWrap());
        return panel;
    }

    private View previewRow(String[] keys, int sidePad, String[] c, boolean img, boolean border) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setPadding(dp(sidePad), 0, dp(sidePad), 0);
        for (int i = 0; i < keys.length; i++) {
            r.addView(themedKey(keys[i], 1f, c[1], c[9], c, img, border));
        }
        LinearLayout.LayoutParams rp = matchWrap();
        rp.setMargins(0, 0, 0, dp(4));
        r.setLayoutParams(rp);
        return r;
    }

    private View themedKey(String label, float weight, String bg, String fg, String[] c,
                           boolean img, boolean border) {
        TextView k = tv(label, 12, Color.parseColor(fg), false);
        k.setGravity(Gravity.CENTER);
        k.setSingleLine(true);
        int fill = Color.parseColor(bg);
        if (img) {
            fill = KbTheme.withAlpha(fill, 190);
            k.setShadowLayer(3f, 0f, 1f, Color.argb(170, 0, 0, 0));
        }
        GradientDrawable g = rounded(fill, 6);
        if (border) {
            g.setStroke(dp(1), KbTheme.withAlpha(Color.parseColor(c[7]), 170));
        }
        k.setBackground(g);
        LinearLayout.LayoutParams kp = new LinearLayout.LayoutParams(0, dp(32), weight);
        kp.setMargins(dp(2), 0, dp(2), 0);
        k.setLayoutParams(kp);
        return k;
    }

    private void pickImage() {
        try {
            Intent i = new Intent(Intent.ACTION_GET_CONTENT);
            i.setType("image/*");
            i.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(Intent.createChooser(i, "Chhobi bachhun"), REQ_PICK_IMAGE);
        } catch (Throwable e) {
            Toast.makeText(this, "Gallery khola jayni", Toast.LENGTH_LONG).show();
        }
    }

    private void saveBackgroundImage(Uri uri) {
        try {
            InputStream in = getContentResolver().openInputStream(uri);
            if (in == null) {
                throw new Exception("no stream");
            }
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeStream(in, null, o);
            in.close();

            int big = Math.max(o.outWidth, o.outHeight);
            int sample = 1;
            while (big / sample > 1600) {
                sample *= 2;
            }
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = sample;
            InputStream in2 = getContentResolver().openInputStream(uri);
            Bitmap bmp = BitmapFactory.decodeStream(in2, null, o2);
            if (in2 != null) {
                in2.close();
            }
            if (bmp == null) {
                throw new Exception("decode failed");
            }

            if (Build.VERSION.SDK_INT >= 24) {
                try {
                    InputStream in3 = getContentResolver().openInputStream(uri);
                    if (in3 != null) {
                        ExifInterface ex = new ExifInterface(in3);
                        int ori = ex.getAttributeInt(ExifInterface.TAG_ORIENTATION,
                                ExifInterface.ORIENTATION_NORMAL);
                        in3.close();
                        int deg = 0;
                        if (ori == ExifInterface.ORIENTATION_ROTATE_90) {
                            deg = 90;
                        } else if (ori == ExifInterface.ORIENTATION_ROTATE_180) {
                            deg = 180;
                        } else if (ori == ExifInterface.ORIENTATION_ROTATE_270) {
                            deg = 270;
                        }
                        if (deg != 0) {
                            Matrix m = new Matrix();
                            m.postRotate(deg);
                            bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), m, true);
                        }
                    }
                } catch (Throwable ignore) {
                }
            }

            FileOutputStream fo = new FileOutputStream(KbTheme.bgFile(this));
            bmp.compress(Bitmap.CompressFormat.JPEG, 90, fo);
            fo.close();

            prefs().edit().putBoolean("bg_image", true).apply();
            Toast.makeText(this, "Chhobi save hoyeche. Keyboard abar khulle dekhben.", Toast.LENGTH_LONG).show();
            refreshThemesPage();
        } catch (Throwable e) {
            Toast.makeText(this, "Chhobiti newa jayni, onno chhobi chesta korun", Toast.LENGTH_LONG).show();
        }
    }

    private void removeBackgroundImage() {
        prefs().edit().putBoolean("bg_image", false).apply();
        try {
            KbTheme.bgFile(this).delete();
        } catch (Throwable ignore) {
        }
        Toast.makeText(this, "Chhobi sorano hoyeche", Toast.LENGTH_SHORT).show();
        refreshThemesPage();
    }

    private void showDimDialog() {
        final android.content.SharedPreferences sp = prefs();
        final String[] names = {"Halka (chhobi beshi ujjwol)", "Majhari", "Garho (lekha beshi sposto)"};
        new AlertDialog.Builder(this)
                .setTitle("Chhobir opor dhakna")
                .setSingleChoiceItems(names, sp.getInt("bg_dim", 1), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        sp.edit().putInt("bg_dim", which).apply();
                        d.dismiss();
                        refreshThemesPage();
                    }
                })
                .setNegativeButton("Bondho korun", null)
                .show();
    }

    private void openThemeStudio() {
        try {
            startActivity(new Intent(this, ThemeStudio.class));
        } catch (Throwable t) {
            Toast.makeText(this, "Theme Studio khola jayni", Toast.LENGTH_SHORT).show();
        }
    }

    private void openShortcutsManager() {
        final android.content.SharedPreferences sp = getSharedPreferences("desh_snippets", MODE_PRIVATE);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundColor(Color.parseColor("#161D36"));
        box.setPadding(dp(16), dp(14), dp(16), dp(14));

        TextView hint = tv("Shortcut code (/addr) ar tar purono lekha likhun. Type korar por Space dilei bose jabe.",
                12, C_SUB, false);
        LinearLayout.LayoutParams hp = matchWrap();
        hp.setMargins(0, 0, 0, dp(10));
        box.addView(hint, hp);

        final EditText trigEt = new EditText(this);
        trigEt.setHint("Code (jemn: /addr, /ph, /myname)");
        trigEt.setHintTextColor(C_SUB);
        trigEt.setTextColor(C_TEXT);
        trigEt.setSingleLine(true);
        trigEt.setBackground(stroked(Color.parseColor("#11172B"), 10, C_CARD_BORDER, 1));
        trigEt.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams tp = matchWrap();
        tp.setMargins(0, 0, 0, dp(8));
        box.addView(trigEt, tp);

        final EditText expEt = new EditText(this);
        expEt.setHint("Full text / lekha");
        expEt.setHintTextColor(C_SUB);
        expEt.setTextColor(C_TEXT);
        expEt.setMinLines(2);
        expEt.setGravity(Gravity.TOP | Gravity.START);
        expEt.setBackground(stroked(Color.parseColor("#11172B"), 10, C_CARD_BORDER, 1));
        expEt.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams ep = matchWrap();
        ep.setMargins(0, 0, 0, dp(10));
        box.addView(expEt, ep);

        TextView saveBtn = tv("Save Shortcut", 14, Color.WHITE, true);
        saveBtn.setGravity(Gravity.CENTER);
        saveBtn.setBackground(rounded(C_GREEN, 12));
        saveBtn.setPadding(0, dp(11), 0, dp(11));
        LinearLayout.LayoutParams spLp = matchWrap();
        spLp.setMargins(0, 0, 0, dp(12));
        box.addView(saveBtn, spLp);

        ScrollView listSv = new ScrollView(this);
        listSv.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(190)));
        final LinearLayout listCol = new LinearLayout(this);
        listCol.setOrientation(LinearLayout.VERTICAL);
        listSv.addView(listCol);
        box.addView(listSv);

        final Runnable rebuildList = new Runnable() {
            @Override
            public void run() {
                listCol.removeAllViews();
                java.util.ArrayList<QuickSnippetManager.SnippetItem> items =
                        QuickSnippetManager.loadAll(SetupActivity.this);
                if (items.isEmpty()) {
                    TextView empty = tv("Ekhono kono shortcut save kora hoyni.", 13, C_SUB, false);
                    empty.setGravity(Gravity.CENTER);
                    empty.setPadding(0, dp(16), 0, dp(16));
                    listCol.addView(empty, matchWrap());
                    return;
                }
                for (int i = 0; i < items.size(); i++) {
                    final QuickSnippetManager.SnippetItem it = items.get(i);
                    LinearLayout row = new LinearLayout(SetupActivity.this);
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    row.setGravity(Gravity.CENTER_VERTICAL);
                    row.setBackground(stroked(Color.parseColor("#11172B"), 10, C_CARD_BORDER, 1));
                    row.setPadding(dp(10), dp(8), dp(8), dp(8));
                    LinearLayout.LayoutParams rlp = matchWrap();
                    rlp.setMargins(0, 0, 0, dp(6));
                    row.setLayoutParams(rlp);

                    LinearLayout info = new LinearLayout(SetupActivity.this);
                    info.setOrientation(LinearLayout.VERTICAL);
                    info.setLayoutParams(new LinearLayout.LayoutParams(
                            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                    info.addView(tv(it.trigger, 14, Color.parseColor("#5CFFD0"), true));
                    info.addView(tv(it.expansion, 12, C_TEXT, false));
                    row.addView(info);

                    TextView del = tv("✕", 15, Color.parseColor("#FF7A7A"), true);
                    del.setGravity(Gravity.CENTER);
                    del.setPadding(dp(8), dp(4), dp(8), dp(4));
                    del.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            QuickSnippetManager.deleteSnippet(SetupActivity.this, it.trigger);
                            run();
                        }
                    });
                    row.addView(del, wrapWrap());
                    listCol.addView(row);
                }
            }
        };

        saveBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean ok = QuickSnippetManager.saveSnippet(
                        SetupActivity.this,
                        trigEt.getText().toString(),
                        expEt.getText().toString());
                if (ok) {
                    trigEt.setText("");
                    expEt.setText("");
                    Toast.makeText(SetupActivity.this, "Shortcut save hoyeche", Toast.LENGTH_SHORT).show();
                    rebuildList.run();
                } else {
                    Toast.makeText(SetupActivity.this, "Code ar lekha dutoi din", Toast.LENGTH_SHORT).show();
                }
            }
        });

        rebuildList.run();

        AlertDialog d = new AlertDialog.Builder(this)
                .setTitle("Text Shortcuts")
                .setView(box)
                .setPositiveButton("Thik ache", null)
                .create();
        d.show();
        if (d.getWindow() != null) {
            d.getWindow().setBackgroundDrawable(stroked(Color.parseColor("#161D36"), 18, C_CARD_BORDER, 1));
        }
    }

    private View buildSettingsPage() {
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), dp(10), dp(16), dp(20));

        TextView h = tv("Settings", 28, C_TEXT, true);
        LinearLayout.LayoutParams hp = matchWrap();
        hp.setMargins(dp(4), dp(6), 0, 0);
        col.addView(h, hp);

        TextView hs = tv("Keyboard-ke nijer moto shajiye nin", 13, C_SUB, false);
        LinearLayout.LayoutParams hsp = matchWrap();
        hsp.setMargins(dp(4), dp(2), 0, dp(6));
        col.addView(hs, hsp);

        col.addView(settingGroup("SETUP", new View[]{
                modernRow(0, "Keyboard Chalu Korun", "Phoner settings-e keyboard chalu korun",
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                openKeyboardSettings();
                            }
                        }),
                modernRow(1, "Keyboard Bechhe Nin", "Ei keyboard-ke bortoman keyboard korun",
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                pickKeyboard();
                            }
                        }),
                modernRow(2, "Microphone Permission", "Voice typing-er jonno dorkar",
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                askMic();
                            }
                        })
        }));

        col.addView(settingGroup("PREFERENCES", new View[]{
                modernRow(7, "Theme Studio", "Rong, glow, border, corner radius o live preview",
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                openThemeStudio();
                            }
                        }),
                modernRow(3, "Text Shortcuts", "Chhoto code diye boro lekha auto-type korun",
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                openShortcutsManager();
                            }
                        }),
                modernRow(3, "Type Kore Dekhun", "Keyboard porikkha korun",
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                openTest("Test");
                            }
                        }),
                modernRow(4, "Keyboard Height", "Keyboard chhoto-boro korun",
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                showHeightDialog();
                            }
                        }),
                modernRow(5, "Sound & Vibration", "Key tiple sound ba kapuni",
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                showFeedbackDialog();
                            }
                        })
        }));

        col.addView(settingGroup("ABOUT", new View[]{
                modernRow(6, "About", "Desh Bangla Keyboard",
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                showAbout();
                            }
                        })
        }));

        sv.addView(col);
        return sv;
    }

    private View settingGroup(String label, View[] rows) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);

        TextView t = tv(label, 11, Color.parseColor("#67F5C2"), true);
        if (Build.VERSION.SDK_INT >= 21) {
            t.setLetterSpacing(0.14f);
        }
        LinearLayout.LayoutParams tp = matchWrap();
        tp.setMargins(dp(6), dp(18), 0, dp(8));
        wrap.addView(t, tp);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(stroked(C_CARD, 20, C_CARD_BORDER, 1));
        elevate(card, 2);
        for (int i = 0; i < rows.length; i++) {
            if (i > 0) {
                View line = new View(this);
                line.setBackgroundColor(Color.argb(95, 130, 155, 210));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, dp(1));
                lp.setMargins(dp(74), 0, dp(16), 0);
                card.addView(line, lp);
            }
            card.addView(rows[i]);
        }
        wrap.addView(card, matchWrap());
        return wrap;
    }

    private View modernRow(int iconType, String title, String sub, View.OnClickListener click) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(13), dp(14), dp(13));

        SettingIcon ic = new SettingIcon(this, iconType);
        ic.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Color.parseColor("#133834"), Color.parseColor("#0D272B")}));
        ((GradientDrawable) ic.getBackground()).setCornerRadius(dp(14));
        ic.setPadding(dp(11), dp(11), dp(11), dp(11));
        LinearLayout.LayoutParams icp = new LinearLayout.LayoutParams(dp(46), dp(46));
        icp.setMargins(0, 0, dp(14), 0);
        row.addView(ic, icp);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(tv(title, 16, C_TEXT, true));
        LinearLayout.LayoutParams sp2 = matchWrap();
        sp2.setMargins(0, dp(2), 0, 0);
        col.addView(tv(sub, 12, C_SUB, false), sp2);
        row.addView(col, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView arrow = tv("\u203A", 24, Color.parseColor("#9BB0C8"), false);
        row.addView(arrow, wrapWrap());
        row.setOnClickListener(click);
        return row;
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
            TextView b = tv("Shigroi", 11, Color.parseColor("#FFE28A"), true);
            b.setBackground(rounded(Color.parseColor("#3A2E0E"), 8));
            b.setPadding(dp(8), dp(3), dp(8), dp(3));
            row.addView(b, wrapWrap());
            row.setAlpha(0.75f);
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

    private void showHeightDialog() {
        final android.content.SharedPreferences sp = getSharedPreferences("desh_settings", MODE_PRIVATE);
        final String[] names = {"Chhoto", "Majhari (ager moto)", "Boro"};
        int cur = sp.getInt("height", 1);
        new AlertDialog.Builder(this)
                .setTitle("Keyboard Height")
                .setSingleChoiceItems(names, cur, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        sp.edit().putInt("height", which).apply();
                        Toast.makeText(SetupActivity.this,
                                "Save hoyeche. Keyboard abar khulle notun maap dekhben.",
                                Toast.LENGTH_SHORT).show();
                        d.dismiss();
                    }
                })
                .setNegativeButton("Bondho korun", null)
                .show();
    }

    private void showFeedbackDialog() {
        final android.content.SharedPreferences sp = getSharedPreferences("desh_settings", MODE_PRIVATE);
        final String[] names = {"Key tiple sound", "Key tiple vibration"};
        final boolean[] on = {sp.getBoolean("sound", false), sp.getBoolean("vibrate", true)};
        new AlertDialog.Builder(this)
                .setTitle("Sound & Vibration")
                .setMultiChoiceItems(names, on, new DialogInterface.OnMultiChoiceClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which, boolean checked) {
                        on[which] = checked;
                        sp.edit().putBoolean(which == 0 ? "sound" : "vibrate", checked).apply();
                    }
                })
                .setPositiveButton("Thik ache", null)
                .show();
    }

    private void toastSoon() {
        Toast.makeText(this, "Ei shubidha shigroi ashche", Toast.LENGTH_SHORT).show();
    }

    private void showMenu(View anchor) {
        PopupMenu pm = new PopupMenu(this, anchor);
        pm.getMenu().add(0, 1, 0, "Keyboard Chalu Korun");
        pm.getMenu().add(0, 2, 1, "Keyboard Bechhe Nin");
        pm.getMenu().add(0, 3, 2, "About");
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
                .setMessage("Ja ja ache:\n\n• English keyboard\n• Banglish translate (Banglish -> Bangla)\n"
                        + "• Voice typing (kotha bole lekha)\n• Clipboard history\n• Text shortcuts")
                .setPositiveButton("Thik ache", null)
                .show();
    }

    private void openTest(String title) {
        final EditText et = new EditText(this);
        et.setHint("Ekhane likhun...");
        et.setHintTextColor(C_SUB);
        et.setTextColor(C_TEXT);
        et.setMinLines(4);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        et.setGravity(Gravity.TOP | Gravity.START);
        et.setBackground(stroked(Color.parseColor("#11172B"), 12, C_CARD_BORDER, 1));
        et.setPadding(dp(12), dp(12), dp(12), dp(12));
        FrameLayout holder = new FrameLayout(this);
        holder.setBackgroundColor(Color.parseColor("#161D36"));
        holder.setPadding(dp(20), dp(14), dp(20), dp(14));
        holder.addView(et);
        AlertDialog d = new AlertDialog.Builder(this)
                .setTitle(title + " — Type kore dekhun")
                .setView(holder)
                .setPositiveButton("Thik ache", null)
                .create();
        d.show();
        if (d.getWindow() != null) {
            d.getWindow().setBackgroundDrawable(stroked(Color.parseColor("#161D36"), 18, C_CARD_BORDER, 1));
            d.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    | WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
            d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        }
        et.requestFocus();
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

    private void elevate(View v, int dpv) {
        if (Build.VERSION.SDK_INT >= 21) {
            v.setElevation(dp(dpv));
        }
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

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
            c.drawText("B", s * 0.5f, y, p);
        }
    }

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
            p.setColor(Color.parseColor("#1A3548"));
            c.drawCircle(w * 0.5f, h * 0.38f, w * 0.55f, p);
            c.drawCircle(w * 0.15f, h * 0.2f, w * 0.3f, p);
            c.drawCircle(w * 0.95f, h * 0.6f, w * 0.4f, p);
            c.drawLine(0, h * 0.22f, w, h * 0.22f, p);
            c.drawLine(0, h * 0.62f, w, h * 0.62f, p);
            c.drawLine(w * 0.28f, 0, w * 0.28f, h * 0.7f, p);
            c.drawLine(w * 0.74f, h * 0.1f, w * 0.74f, h, p);
        }
    }

    private static class IconView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private final int type;
        private int color = Color.BLACK;

        IconView(Context c, int type) {
            super(c);
            this.type = type;
        }

        void setColor(int c) {
            color = c;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas cv) {
            float s = Math.min(getWidth(), getHeight());
            p.setColor(color);
            p.setStrokeWidth(s * 0.08f);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStyle(Paint.Style.STROKE);
            if (type == 0) {
                r.set(s * 0.08f, s * 0.22f, s * 0.92f, s * 0.78f);
                cv.drawRoundRect(r, s * 0.12f, s * 0.12f, p);
                p.setStyle(Paint.Style.FILL);
                for (int i = 0; i < 4; i++) {
                    cv.drawCircle(s * (0.26f + i * 0.16f), s * 0.38f, s * 0.04f, p);
                    cv.drawCircle(s * (0.26f + i * 0.16f), s * 0.52f, s * 0.04f, p);
                }
                p.setStyle(Paint.Style.STROKE);
                cv.drawLine(s * 0.30f, s * 0.66f, s * 0.70f, s * 0.66f, p);
            } else if (type == 1) {
                r.set(s * 0.12f, s * 0.12f, s * 0.88f, s * 0.88f);
                cv.drawOval(r, p);
                p.setStyle(Paint.Style.FILL);
                cv.drawArc(r, 90f, 180f, true, p);
            } else {
                float cx = s / 2f;
                float cy = s / 2f;
                cv.drawCircle(cx, cy, s * 0.28f, p);
                cv.drawCircle(cx, cy, s * 0.10f, p);
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI * i / 4.0;
                    float x1 = (float) (cx + Math.cos(a) * s * 0.28f);
                    float y1 = (float) (cy + Math.sin(a) * s * 0.28f);
                    float x2 = (float) (cx + Math.cos(a) * s * 0.42f);
                    float y2 = (float) (cy + Math.sin(a) * s * 0.42f);
                    cv.drawLine(x1, y1, x2, y2, p);
                }
            }
        }
    }

    private static class SettingIcon extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private final Path path = new Path();
        private final int type;

        SettingIcon(Context c, int type) {
            super(c);
            this.type = type;
        }

        @Override
        protected void onDraw(Canvas cv) {
            float w = getWidth() - getPaddingLeft() - getPaddingRight();
            float h = getHeight() - getPaddingTop() - getPaddingBottom();
            float s = Math.min(w, h);
            if (s <= 0) {
                return;
            }
            cv.save();
            cv.translate(getPaddingLeft() + (w - s) / 2f, getPaddingTop() + (h - s) / 2f);
            p.setColor(Color.parseColor("#42E8B0"));
            p.setStrokeWidth(s * 0.095f);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setStyle(Paint.Style.STROKE);
            if (type == 0) {
                r.set(s * 0.05f, s * 0.22f, s * 0.95f, s * 0.78f);
                cv.drawRoundRect(r, s * 0.14f, s * 0.14f, p);
                p.setStyle(Paint.Style.FILL);
                for (int i = 0; i < 4; i++) {
                    cv.drawCircle(s * (0.25f + i * 0.17f), s * 0.38f, s * 0.045f, p);
                    cv.drawCircle(s * (0.25f + i * 0.17f), s * 0.54f, s * 0.045f, p);
                }
                p.setStyle(Paint.Style.STROKE);
                cv.drawLine(s * 0.30f, s * 0.67f, s * 0.70f, s * 0.67f, p);
            } else if (type == 1) {
                cv.drawCircle(s * 0.5f, s * 0.5f, s * 0.42f, p);
                path.reset();
                path.moveTo(s * 0.30f, s * 0.52f);
                path.lineTo(s * 0.45f, s * 0.67f);
                path.lineTo(s * 0.72f, s * 0.36f);
                cv.drawPath(path, p);
            } else if (type == 2) {
                r.set(s * 0.36f, s * 0.06f, s * 0.64f, s * 0.58f);
                cv.drawRoundRect(r, s * 0.14f, s * 0.14f, p);
                r.set(s * 0.20f, s * 0.30f, s * 0.80f, s * 0.78f);
                cv.drawArc(r, 0f, 180f, false, p);
                cv.drawLine(s * 0.5f, s * 0.78f, s * 0.5f, s * 0.94f, p);
                cv.drawLine(s * 0.34f, s * 0.94f, s * 0.66f, s * 0.94f, p);
            } else if (type == 3) {
                p.setStyle(Paint.Style.FILL);
                p.setTypeface(Typeface.DEFAULT_BOLD);
                p.setTextSize(s * 0.78f);
                p.setTextAlign(Paint.Align.CENTER);
                cv.drawText("Aa", s * 0.5f, s * 0.76f, p);
                p.setTypeface(Typeface.DEFAULT);
            } else if (type == 4) {
                cv.drawLine(s * 0.5f, s * 0.12f, s * 0.5f, s * 0.88f, p);
                path.reset();
                path.moveTo(s * 0.30f, s * 0.32f);
                path.lineTo(s * 0.5f, s * 0.12f);
                path.lineTo(s * 0.70f, s * 0.32f);
                cv.drawPath(path, p);
                path.reset();
                path.moveTo(s * 0.30f, s * 0.68f);
                path.lineTo(s * 0.5f, s * 0.88f);
                path.lineTo(s * 0.70f, s * 0.68f);
                cv.drawPath(path, p);
            } else if (type == 5) {
                path.reset();
                path.moveTo(s * 0.08f, s * 0.38f);
                path.lineTo(s * 0.28f, s * 0.38f);
                path.lineTo(s * 0.50f, s * 0.18f);
                path.lineTo(s * 0.50f, s * 0.82f);
                path.lineTo(s * 0.28f, s * 0.62f);
                path.lineTo(s * 0.08f, s * 0.62f);
                path.close();
                cv.drawPath(path, p);
                r.set(s * 0.46f, s * 0.34f, s * 0.78f, s * 0.66f);
                cv.drawArc(r, -50f, 100f, false, p);
                r.set(s * 0.42f, s * 0.18f, s * 0.98f, s * 0.82f);
                cv.drawArc(r, -50f, 100f, false, p);
            } else if (type == 6) {
                cv.drawCircle(s * 0.5f, s * 0.5f, s * 0.42f, p);
                cv.drawLine(s * 0.5f, s * 0.46f, s * 0.5f, s * 0.72f, p);
                p.setStyle(Paint.Style.FILL);
                cv.drawCircle(s * 0.5f, s * 0.29f, s * 0.05f, p);
            } else {
                r.set(s * 0.14f, s * 0.14f, s * 0.86f, s * 0.86f);
                cv.drawRoundRect(r, s * 0.22f, s * 0.22f, p);
                p.setStyle(Paint.Style.FILL);
                cv.drawCircle(s * 0.38f, s * 0.38f, s * 0.07f, p);
                cv.drawCircle(s * 0.62f, s * 0.38f, s * 0.07f, p);
                cv.drawCircle(s * 0.38f, s * 0.62f, s * 0.07f, p);
                cv.drawCircle(s * 0.62f, s * 0.62f, s * 0.07f, p);
            }
            cv.restore();
        }
    }
}
