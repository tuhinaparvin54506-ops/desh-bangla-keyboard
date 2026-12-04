// File: app/src/main/java/com/deshbangla/keyboard/BanglaIME.java
package com.deshbangla.keyboard;

import android.Manifest;
import android.content.ClipData;
import android.content.ClipDescription;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.inputmethodservice.InputMethodService;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class BanglaIME extends InputMethodService {

    private static final int BN = 0;
    private static final int EN = 1;
    private static final int SYM = 2;
    private static final int EMO = 3;
    private static final int NUMP = 4;

    private static final int VL_EN = 0;
    private static final int VL_BN = 1;
    private static final int VL_BANGLISH = 2;

    private static final String MSG_TAP = "Tap mic to speak";
    private static final String MSG_WAIT = "Please wait...";
    private static final String MSG_SPEAK = "এখন বলুন...";

    private String C_BG = "#0D1B1C";
    private String C_KEY = "#26302F";
    private String C_KEY_PRESSED = "#3C4D4A";
    private String C_SPECIAL = "#1C2928";
    private String C_SPECIAL_PRESSED = "#33423F";
    private String C_ENTER = "#4F8478";
    private String C_ENTER_PRESSED = "#6AA394";
    private String C_ACCENT = "#7FCBBE";
    private String C_HINT = "#9AA5A3";

    private int cTxt = Color.WHITE;
    private boolean imgOn = false;
    private boolean keyBorder = false;
    private int borderCol = Color.WHITE;

    private int mode = EN;
    private int prevMode = EN;
    private boolean shift = false;
    private boolean capsLock = false;
    private long lastShiftTap = 0;
    private int symPage = 0;
    private boolean listening = false;
    private boolean voiceBar = false;
    private int voiceLang = VL_BN;
    private String statusMsg = MSG_TAP;
    private boolean trOn = false;
    private int emoCat = 1;
    private StringBuilder bnBuf = new StringBuilder();
    private TextView trPreview;
    private GradientDrawable trPreviewBg;
    private LinearLayout trSpeakBtn;
    private TextView trSpeakLabel;
    private ImageView trSpeakMic;
    private String trVoiceText = "";
    private long lastNetToast = 0;
    private int trPrevMode = EN;

    private static final String NET_MSG = "Internet connection is required for this feature.";
    private int convSeq = 0;

    private interface Done {
        void ok(String banglish);
    }

    private boolean keepOn = false;
    private int failCount = 0;
    private long lastHeardAt = 0;
    private LinearLayout root;
    private SpeechRecognizer recognizer;
    private AudioManager audio;
    private boolean mutedMusic = false;
    private boolean mutedSystem = false;

    private View pulseView;
    private GradientDrawable pulseRing;
    private float pulseLevel = 0f;

    private boolean clipOpen = false;
    private boolean addingClip = false;
    private int clipTabMode = 0; // 0 = Clipboard, 1 = Snippets
    private ClipboardManager.OnPrimaryClipChangedListener clipListener;
    private ArrayList<ClipEntry> clipCache = null;
    private Boolean clipEnabledCache = null;
    private final ExecutorService ioPool = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private static class ClipEntry {
        final String text;
        final boolean pinned;

        ClipEntry(String text, boolean pinned) {
            this.text = text;
            this.pinned = pinned;
        }
    }

    private static class ClipGlyph extends View {
        private final int iconColor;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF boardRect = new RectF();
        private final RectF clipRect = new RectF();

        ClipGlyph(Context context, int iconColor) {
            super(context);
            this.iconColor = iconColor;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth();
            float h = getHeight();
            float stroke = Math.max(1.8f, Math.min(w, h) * 0.085f);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(stroke);
            paint.setColor(iconColor);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);

            float padX = w * 0.23f;
            float topY = h * 0.24f;
            float botY = h * 0.84f;
            boardRect.set(padX, topY, w - padX, botY);
            canvas.drawRoundRect(boardRect, stroke * 1.4f, stroke * 1.4f, paint);

            float clipW = (w - padX * 2f) * 0.44f;
            float cx = w * 0.5f;
            clipRect.set(cx - clipW * 0.5f, h * 0.14f, cx + clipW * 0.5f, topY + stroke * 1.3f);
            paint.setStyle(Paint.Style.FILL);
            canvas.drawRoundRect(clipRect, stroke, stroke, paint);

            paint.setStyle(Paint.Style.STROKE);
            float lineLeft = padX + (w - padX * 2f) * 0.24f;
            float lineRight = w - padX - (w - padX * 2f) * 0.24f;
            float y1 = h * 0.47f;
            float y2 = h * 0.63f;
            canvas.drawLine(lineLeft, y1, lineRight, y1, paint);
            canvas.drawLine(lineLeft, y2, lineRight, y2, paint);
        }
    }

    private static class TranslateGlyph extends View {
        private final int iconColor;
        private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF cardRect = new RectF();

        TranslateGlyph(Context context, int iconColor) {
            super(context);
            this.iconColor = iconColor;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth();
            float h = getHeight();
            float s = Math.min(w, h);
            float lw = Math.max(1.4f, s * 0.065f);

            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeWidth(lw);
            strokePaint.setColor(iconColor);
            strokePaint.setStrokeCap(Paint.Cap.ROUND);
            strokePaint.setStrokeJoin(Paint.Join.ROUND);

            textPaint.setStyle(Paint.Style.FILL);
            textPaint.setColor(iconColor);
            textPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setTextSize(s * 0.44f);
            canvas.drawText("A", w * 0.30f, h * 0.46f, textPaint);

            cardRect.set(w * 0.40f, h * 0.36f, w * 0.88f, h * 0.84f);
            canvas.drawRoundRect(cardRect, lw * 1.4f, lw * 1.4f, strokePaint);

            textPaint.setTextSize(s * 0.25f);
            textPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
            canvas.drawText("\u0985", w * 0.64f, h * 0.68f, textPaint);

            float ax1 = w * 0.54f;
            float ay1 = h * 0.20f;
            float ax2 = w * 0.72f;
            float ay2 = h * 0.20f;
            canvas.drawLine(ax1, ay1, ax2, ay2, strokePaint);
            canvas.drawLine(ax2 - lw * 1.6f, ay2 - lw * 1.4f, ax2, ay2, strokePaint);
            canvas.drawLine(ax2 - lw * 1.6f, ay2 + lw * 1.4f, ax2, ay2, strokePaint);
        }
    }

    private String[] sugs = new String[0];
    private String sugTyped = "";
    private String lastOrig = null;
    private String lastFixed = null;
    private String lastRejected = null;
    private final TextView[] slotViews = new TextView[3];
    private final View[] dividerViews = new View[2];
    private boolean menuOpen = false;
    private String menuCtx = "";
    private boolean swiping = false;
    private int enterAction = 0;

    private static final String[][] BN_ROWS = {
        {"অ", "আ", "ই", "ঈ", "উ", "ঊ", "ঋ", "এ", "ঐ", "ও", "ঔ"},
        {"\u09BE", "\u09BF", "\u09C0", "\u09C1", "\u09C2", "\u09C3", "\u09C7", "\u09C8", "\u09CB", "\u09CC", "\u09CD"},
        {"ক", "খ", "গ", "ঘ", "ঙ", "চ", "ছ", "জ", "ঝ", "ঞ"},
        {"ট", "ঠ", "ড", "ঢ", "ণ", "ত", "থ", "দ", "ধ", "ন"},
        {"প", "ফ", "ব", "ভ", "ম", "য", "র", "ল", "শ", "ষ"},
        {"স", "হ", "\u09DC", "\u09DD", "\u09DF", "\u09CE", "\u0982", "\u0983", "\u0981", "<DEL>"}
    };

    private static final String[][] EN_ROWS = {
        {"q", "w", "e", "r", "t", "y", "u", "i", "o", "p"},
        {"a", "s", "d", "f", "g", "h", "j", "k", "l"},
        {"<SHIFT>", "z", "x", "c", "v", "b", "n", "m", "<DEL>"}
    };

    private static final String[][] SYM_ROWS = {
        {"1", "2", "3", "4", "5", "6", "7", "8", "9", "0"},
        {"১", "২", "৩", "৪", "৫", "৬", "৭", "৮", "৯", "০"},
        {"@", "#", "$", "%", "&", "-", "+", "(", ")", "/"},
        {"<PAGE>", "*", "\"", "'", ":", ";", "!", "?", "\u09F3", "<DEL>"}
    };

    private static final String[][] SYM2_ROWS = {
        {"~", "`", "|", "\u2022", "\u221A", "\u03C0", "\u00F7", "\u00D7", "\u00B6", "\u0394"},
        {"\u00A3", "\u00A2", "\u20AC", "\u00A5", "^", "\u00B0", "=", "{", "}", "\\"},
        {"\u00A9", "\u00AE", "\u2122", "\u2713", "[", "]", "\u00AB", "\u00BB", "\u2260", "\u2248"},
        {"<PAGE>", "\u00A1", "\u00BF", "_", "\u2026", "\u00A7", "\u2116", "<DEL>"}
    };

    private static final String[][] NUM_ROWS = {
        {"1", "2", "3", "<BACK>"},
        {"4", "5", "6", ","},
        {"7", "8", "9", "<DEL>"},
        {".", "0", "<SPACE>", "<ENTER>"}
    };

    private static final String[] EMO_TABS = {
        "\uD83D\uDD52", "\uD83D\uDE00", "\uD83D\uDC4D", "\uD83D\uDC36", "\uD83C\uDF4E",
        "\u26BD", "\uD83D\uDE97", "\u2764", "\uD83C\uDFF3"
    };
    private static final String[] EMO_LISTS = {
        "",
        "😀 😃 😄 😁 😆 😅 😂 🤣 😊 😇 🙂 🙃 😉 😍 🥰 😘 😗 😋 😜 🤪 😎 🤩 🥳 😏 😒 😞 😔 😟 😕 🙁 😣 😖 😫 😩 🥺 😢 😭 😤 😠 😡 🤬 😱 😨 😰 😥 😓 🤗 🤔 🤭 🤫 😶 😐 😑 😬 🙄 😯 😴 🤤 😷 🤒 🤕 🤢 🥵 🥶 🤯 🥴 😵",
        "👍 👎 👌 ✌ 🤞 🤟 🤘 🤙 👈 👉 👆 👇 ☝ ✋ 🤚 🖐 👋 👏 🙌 👐 🤲 🤝 🙏 ✍ 💪 ❤ 🧡 💛 💚 💙 💜 🖤 🤍 🤎 💔 ❣ 💕 💞 💓 💗 💖 💘 💝 💯 ✨ 🔥 ⭐ 🌟 🎉 🎊",
        "🐶 🐱 🐭 🐹 🐰 🦊 🐻 🐼 🐨 🐯 🦁 🐮 🐷 🐸 🐵 🐔 🐧 🐦 🐤 🦆 🦅 🦉 🐺 🐴 🦄 🐝 🦋 🐌 🐞 🐢 🐍 🐙 🐠 🐬 🐳 🌸 🌹 🌻 🌼 🌷 🌱 🌴 🌳 🍀 🍁 🌈 ☀ 🌙 ☁ ⚡ ❄ 🌊",
        "🍎 🍊 🍌 🍉 🍇 🍓 🍒 🍑 🥭 🍍 🥥 🥝 🍅 🥕 🌽 🍞 🧀 🍗 🍔 🍟 🍕 🌭 🥪 🌮 🍜 🍛 🍣 🍦 🍩 🍪 🎂 🍫 🍬 ☕ 🍵 🥤 🍺 🍷 🥛 🍯 🥚 🥞 🍖 🍤 🍙 🍚 🍲 🥗 🍿 🍰 🧁 🍭",
        "⚽ 🏀 🏈 ⚾ 🎾 🏐 🏉 🎱 🏓 🏸 🏏 🏑 🥊 🥋 🎯 ⛳ 🎣 🎮 🎲 🎭 🎨 🎬 🎤 🎧 🎵 🎶 🎸 🎹 🥁 🎻 🏆 🥇 🥈 🥉 🏅 🎖 🎪 🎳 ♟ 🧩",
        "🚗 🚕 🚌 🚎 🏎 🚓 🚑 🚒 🚚 🚜 🏍 🛵 🚲 🛴 🚂 🚆 🚇 🚊 ✈ 🛫 🛬 🚀 🚁 ⛵ 🚤 🚢 ⚓ 🏠 🏡 🏢 🏥 🏦 🏫 🕌 ⛪ 🕍 🗼 🗽 🗻 🏖 🏝 🌋 ⛺ 🌍 🌏 🌃 🌆 🌉",
        "❤ 🧡 💛 💚 💙 💜 🖤 🤍 🤎 💔 ❣ 💕 💞 💓 💗 💖 💘 💝 💯 ✅ ❌ ❓ ❗ ‼ ⭕ ⚠ 🔞 ♻ ✔ ➕ ➖ ➗ ✖ 💲 ™ © ® 🔴 🔵 ⚫ ⚪ 🔶 🔷 ▶ ⏸ ⏹ 🔔 🔕 💤 ♀ ♂ ⚡ 🔥",
        "🇧🇩 🇮🇳 🇺🇸 🇬🇧 🇵🇰 🇳🇵 🇱🇰 🇧🇹 🇲🇻 🇦🇫 🇨🇳 🇯🇵 🇰🇷 🇸🇦 🇦🇪 🇶🇦 🇰🇼 🇴🇲 🇲🇾 🇸🇬 🇹🇭 🇮🇩 🇦🇺 🇨🇦 🇩🇪 🇫🇷 🇮🇹 🇪🇸 🇷🇺 🇧🇷 🇹🇷 🇪🇬 🇿🇦 🇳🇬 🇲🇽 🇦🇷 🇳🇱 🇸🇪 🇨🇭 🏳 🏴 🏁 🚩"
    };

    private static final String CONS = "কখগঘঙচছজঝঞটঠডঢণতথদধনপফবভমযরলশষসহ\u09DC\u09DD\u09DF\u09CE";
    private static final String[] CONS_R = {
        "k", "kh", "g", "gh", "ng", "ch", "chh", "j", "jh", "n",
        "t", "th", "d", "dh", "n", "t", "th", "d", "dh", "n",
        "p", "f", "b", "bh", "m", "j", "r", "l", "sh", "sh",
        "s", "h", "r", "rh", "y", "t"
    };
    private static final String VOW_I = "অআইঈউঊঋএঐওঔ";
    private static final String[] VOW_I_R = {"o", "a", "i", "i", "u", "u", "ri", "e", "oi", "o", "ou"};
    private static final String VOW_S = "\u09BE\u09BF\u09C0\u09C1\u09C2\u09C3\u09C7\u09C8\u09CB\u09CC";
    private static final String[] VOW_S_R = {"a", "i", "i", "u", "u", "ri", "e", "oi", "o", "ou"};
    private static final String DIG = "০১২৩৪৫৬৭৮৯";

    @Override
    public void onCreate() {
        super.onCreate();
        ioPool.execute(new Runnable() {
            @Override
            public void run() {
                final boolean en = getSharedPreferences("deshclip", MODE_PRIVATE).getBoolean("enabled", true);
                final ArrayList<ClipEntry> loaded = loadClipEntriesFromDisk();
                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        clipEnabledCache = en;
                        clipCache = loaded;
                    }
                });
            }
        });
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                clipListener = new ClipboardManager.OnPrimaryClipChangedListener() {
                    @Override
                    public void onPrimaryClipChanged() {
                        if (isClipboardEnabled()) {
                            captureClipFast();
                            if (clipOpen) {
                                render();
                            }
                        }
                    }
                };
                cm.addPrimaryClipChangedListener(clipListener);
            }
        } catch (Throwable e) {
        }
    }

    @Override
    public View onCreateInputView() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = dp(3);
        root.setPadding(p, p, p, p);
        applyTheme();
        render();
        return root;
    }

    @Override
    public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        bnBuf.setLength(0);
        shift = false;
        capsLock = false;
        voiceBar = false;
        clipOpen = false;
        addingClip = false;
        clipTabMode = 0;
        sugs = new String[0];
        sugTyped = "";
        lastOrig = null;
        menuOpen = false;
        swiping = false;
        enterAction = (info == null) ? 0 : (info.imeOptions & EditorInfo.IME_MASK_ACTION);
        statusMsg = MSG_TAP;
        if (root != null) {
            applyTheme();
            render();
        }
    }

    @Override
    public void onFinishInputView(boolean finishingInput) {
        super.onFinishInputView(finishingInput);
        keepOn = false;
        bnBuf.setLength(0);
        if (recognizer != null && listening) {
            recognizer.cancel();
        }
        listening = false;
        voiceBar = false;
        statusMsg = MSG_TAP;
        unmuteBeep();
    }

    @Override
    public void onDestroy() {
        keepOn = false;
        try {
            ClipboardManager cm0 = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm0 != null && clipListener != null) {
                cm0.removePrimaryClipChangedListener(clipListener);
            }
        } catch (Throwable e) {
        }
        unmuteBeep();
        if (recognizer != null) {
            recognizer.destroy();
            recognizer = null;
        }
        ioPool.shutdownNow();
        super.onDestroy();
    }

    private void render() {
        if (root == null) {
            return;
        }
        root.removeAllViews();
        if (clipOpen) {
            root.addView(clipPanel());
            return;
        }
        root.addView(voiceBar ? voiceTop() : (trOn ? translitPanel() : topBar()));
        if (mode == EMO) {
            root.addView(emojiPanel());
            addRow(new String[]{"<BACK>", "<SPACE>", "<DEL>", "<ENTER>"}, -1);
            return;
        }
        if (mode == NUMP) {
            for (int i = 0; i < NUM_ROWS.length; i++) {
                addRow(NUM_ROWS[i], i);
            }
            return;
        }
        String[][] rows;
        if (mode == BN) {
            rows = BN_ROWS;
        } else if (mode == EN) {
            rows = EN_ROWS;
        } else {
            rows = (symPage == 0) ? SYM_ROWS : SYM2_ROWS;
        }
        for (int i = 0; i < rows.length; i++) {
            addRow(rows[i], i);
        }
        addRow(bottomRow(), -1);
    }

    private ImageButton makeMic() {
        ImageButton mic = new ImageButton(this);
        mic.setImageResource(R.drawable.ic_mic);
        mic.setScaleType(ImageView.ScaleType.FIT_CENTER);
        mic.setColorFilter(cTxt);
        mic.setPadding(dp(9), dp(9), dp(9), dp(9));
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(kc(C_KEY));
        mic.setBackground(circle);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(40), dp(40));
        lp.setMargins(dp(4), dp(3), dp(6), dp(3));
        mic.setLayoutParams(lp);
        pulseView = mic;
        pulseRing = circle;
        return mic;
    }

    private View topBar() {
        if (smartBarOn()) {
            return smartBar();
        }
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(46)));

        View space = new View(this);
        space.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        bar.addView(space);
        bar.addView(makeClipBtn());
        bar.addView(makeLogo());
        bar.addView(makeTopMic());
        return bar;
    }

    private View emojiPanel() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(40)));
        for (int i = 0; i < EMO_TABS.length; i++) {
            TextView tv = new TextView(this);
            tv.setText(EMO_TABS[i]);
            tv.setGravity(Gravity.CENTER);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
            tp.setMargins(dp(3), dp(2), dp(3), dp(2));
            tv.setLayoutParams(tp);
            if (i == emoCat) {
                tv.setBackground(pill(C_KEY, 10));
            }
            final int idx = i;
            tv.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    emoCat = idx;
                    render();
                }
            });
            tabs.addView(tv);
        }
        box.addView(tabs);

        ScrollView sv = new ScrollView(this);
        sv.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(176)));
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        String[] list;
        if (emoCat == 0) {
            list = loadEmoRecent().toArray(new String[0]);
            if (list.length == 0) {
                TextView none = new TextView(this);
                none.setText("No recent emojis yet");
                none.setTextColor(Color.parseColor(C_HINT));
                none.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
                none.setGravity(Gravity.CENTER);
                none.setPadding(0, dp(30), 0, 0);
                col.addView(none);
            }
        } else {
            list = EMO_LISTS[emoCat].split(" ");
        }
        int perRow = 8;
        for (int i = 0; i < list.length; i += perRow) {
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(44)));
            for (int j = i; j < i + perRow; j++) {
                TextView e = new TextView(this);
                e.setGravity(Gravity.CENTER);
                e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
                e.setLayoutParams(new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
                if (j < list.length) {
                    final String em = list[j];
                    e.setText(em);
                    e.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            InputConnection ic = getCurrentInputConnection();
                            if (ic != null) {
                                ic.commitText(em, 1);
                                addEmoRecent(em);
                            }
                        }
                    });
                }
                r.addView(e);
            }
            col.addView(r);
        }
        sv.addView(col);
        box.addView(sv);
        return box;
    }

    private ArrayList<String> loadEmoRecent() {
        ArrayList<String> out = new ArrayList<String>();
        String raw = getSharedPreferences("desh_emoji", MODE_PRIVATE).getString("recent", "");
        if (raw.length() > 0) {
            String[] parts = raw.split(" ");
            for (int i = 0; i < parts.length; i++) {
                if (parts[i].length() > 0) {
                    out.add(parts[i]);
                }
            }
        }
        return out;
    }

    private void addEmoRecent(String em) {
        ArrayList<String> l = loadEmoRecent();
        l.remove(em);
        l.add(0, em);
        while (l.size() > 32) {
            l.remove(l.size() - 1);
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < l.size(); i++) {
            if (i > 0) {
                sb.append(' ');
            }
            sb.append(l.get(i));
        }
        getSharedPreferences("desh_emoji", MODE_PRIVATE).edit().putString("recent", sb.toString()).apply();
    }

    private GradientDrawable pill(String color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(kc(color));
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    private View voiceTop() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView st = new TextView(this);
        st.setText(statusMsg);
        st.setTextColor(Color.parseColor(C_ACCENT));
        st.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        st.setGravity(Gravity.CENTER);
        st.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(20)));
        box.addView(st);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(46)));

        TextView back = new TextView(this);
        back.setText("\u2190");
        back.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        back.setTextColor(cTxt);
        back.setGravity(Gravity.CENTER);
        back.setLayoutParams(new LinearLayout.LayoutParams(
                dp(44), LinearLayout.LayoutParams.MATCH_PARENT));
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeVoice();
            }
        });
        row.addView(back);

        LinearLayout seg = new LinearLayout(this);
        seg.setOrientation(LinearLayout.HORIZONTAL);
        seg.setBackground(pill(C_SPECIAL, 19));
        seg.setPadding(dp(3), dp(3), dp(3), dp(3));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0, dp(38), 1f);
        sp.setMargins(dp(6), 0, dp(6), 0);
        seg.setLayoutParams(sp);
        String[] names = {"English", "বাংলা", "Banglish"};
        for (int i = 0; i < names.length; i++) {
            TextView tv = new TextView(this);
            tv.setText(names[i]);
            tv.setGravity(Gravity.CENTER);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            tv.setLayoutParams(new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
            if (voiceLang == i) {
                tv.setBackground(pill(C_ACCENT, 16));
                tv.setTextColor(Color.parseColor(C_BG));
            } else {
                tv.setTextColor(cTxt);
            }
            final int idx = i;
            tv.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    setVoiceLang(idx);
                }
            });
            seg.addView(tv);
        }
        row.addView(seg);

        ImageButton mic = makeMic();
        mic.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleContinuous(voiceLang);
            }
        });
        row.addView(mic);

        box.addView(row);
        return box;
    }

    private View makeTopMic() {
        ImageButton mic = makeMic();
        mic.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                keyFeedback(v, "<TAP>");
                voiceLang = VL_BN;
                openVoice();
                if (voiceBar) {
                    render();
                }
            }
        });
        return mic;
    }

    private View makeLogo() {
        FrameLayout btn = new FrameLayout(this);
        btn.setClickable(true);
        btn.setBackgroundColor(Color.TRANSPARENT);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(38), dp(38));
        lp.setMargins(dp(2), dp(3), dp(2), dp(3));
        btn.setLayoutParams(lp);

        TranslateGlyph glyph = new TranslateGlyph(this, cTxt);
        if (imgOn) {
            glyph.setAlpha(0.95f);
        }
        btn.addView(glyph, new FrameLayout.LayoutParams(dp(26), dp(26), Gravity.CENTER));

        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                keyFeedback(v, "<TAP>");
                openTranslit();
            }
        });
        return btn;
    }

    private TextView trPill(String text, boolean strong) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tv.setPadding(dp(14), 0, dp(14), 0);
        if (strong) {
            tv.setBackground(pill(C_ACCENT, 18));
            tv.setTextColor(Color.parseColor(C_BG));
        } else {
            tv.setBackground(pill(C_SPECIAL, 18));
            tv.setTextColor(cTxt);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, dp(36));
        lp.setMargins(dp(3), 0, dp(3), 0);
        tv.setLayoutParams(lp);
        return tv;
    }

    private GradientDrawable circleBg(String color) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(kc(color));
        return g;
    }

    private View gridIcon() {
        LinearLayout g = new LinearLayout(this);
        g.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(dp(24), dp(24));
        gp.setMargins(dp(14), 0, 0, 0);
        g.setLayoutParams(gp);
        for (int r = 0; r < 2; r++) {
            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.HORIZONTAL);
            line.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
            for (int c = 0; c < 2; c++) {
                View sq = new View(this);
                GradientDrawable d = new GradientDrawable();
                d.setColor(Color.TRANSPARENT);
                d.setStroke(dp(2), Color.parseColor("#D5DBDA"));
                d.setCornerRadius(dp(4));
                sq.setBackground(d);
                LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
                sp.setMargins(dp(1), dp(1), dp(1), dp(1));
                sq.setLayoutParams(sp);
                line.addView(sq);
            }
            g.addView(line);
        }
        return g;
    }

    private View translitPanel() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        row1.setGravity(Gravity.CENTER_VERTICAL);
        row1.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(46)));

        View balance = new View(this);
        balance.setLayoutParams(new LinearLayout.LayoutParams(
                dp(48), LinearLayout.LayoutParams.MATCH_PARENT));
        row1.addView(balance);

        View spLeft = new View(this);
        spLeft.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        row1.addView(spLeft);

        TextView src = trPill("বাংলা", false);
        row1.addView(src);

        TextView swap = new TextView(this);
        swap.setText("\u21C4");
        swap.setTextColor(cTxt);
        swap.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        swap.setGravity(Gravity.CENTER);
        swap.setBackground(circleBg(C_SPECIAL));
        LinearLayout.LayoutParams swp = new LinearLayout.LayoutParams(dp(40), dp(40));
        swp.setMargins(dp(3), 0, dp(3), 0);
        swap.setLayoutParams(swp);
        row1.addView(swap);

        row1.addView(trPill("Banglish", false));

        View sp1 = new View(this);
        sp1.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        row1.addView(sp1);

        TextView close = new TextView(this);
        close.setText("\u2715");
        close.setTextColor(cTxt);
        close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        close.setGravity(Gravity.CENTER);
        close.setBackground(circleBg(C_SPECIAL));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(dp(40), dp(40));
        cp.setMargins(dp(2), 0, dp(6), 0);
        close.setLayoutParams(cp);
        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeTranslit();
            }
        });
        row1.addView(close);
        box.addView(row1);

        trPreview = new TextView(this);
        trPreview.setGravity(Gravity.CENTER_VERTICAL);
        trPreview.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        trPreview.setMaxLines(2);
        trPreview.setPadding(dp(16), 0, dp(16), 0);
        if (imgOn) {
            trPreview.setShadowLayer(4f, 0f, 1.5f, Color.argb(200, 0, 0, 0));
        }
        trPreviewBg = new GradientDrawable();
        trPreviewBg.setColor(kc(C_SPECIAL));
        trPreviewBg.setCornerRadius(dp(22));
        trPreviewBg.setStroke(dp(1), Color.parseColor("#3A4846"));
        trPreview.setBackground(trPreviewBg);
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(54));
        pp.setMargins(dp(4), dp(2), dp(4), dp(2));
        trPreview.setLayoutParams(pp);
        box.addView(trPreview);

        LinearLayout row3 = new LinearLayout(this);
        row3.setOrientation(LinearLayout.HORIZONTAL);
        row3.setGravity(Gravity.CENTER_VERTICAL);
        row3.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(46)));
        row3.addView(gridIcon());

        View sp3 = new View(this);
        sp3.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        row3.addView(sp3);

        trSpeakBtn = new LinearLayout(this);
        trSpeakBtn.setOrientation(LinearLayout.HORIZONTAL);
        trSpeakBtn.setGravity(Gravity.CENTER);
        trSpeakBtn.setPadding(dp(18), 0, dp(16), 0);
        LinearLayout.LayoutParams spk = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, dp(42));
        spk.setMargins(0, 0, dp(6), 0);
        trSpeakBtn.setLayoutParams(spk);

        trSpeakLabel = new TextView(this);
        trSpeakLabel.setText("Speak");
        trSpeakLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        trSpeakLabel.setTypeface(null, Typeface.BOLD);
        trSpeakBtn.addView(trSpeakLabel);

        trSpeakMic = new ImageView(this);
        trSpeakMic.setImageResource(R.drawable.ic_mic);
        trSpeakMic.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams mip = new LinearLayout.LayoutParams(dp(22), dp(22));
        mip.setMargins(dp(8), 0, 0, 0);
        trSpeakMic.setLayoutParams(mip);
        trSpeakBtn.addView(trSpeakMic);
        pulseView = trSpeakMic;
        pulseRing = null;

        trSpeakBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                keyFeedback(v, "<TAP>");
                toggleContinuous(VL_BN);
            }
        });
        row3.addView(trSpeakBtn);
        box.addView(row3);

        updatePreview();
        return box;
    }

    private void updatePreview() {
        boolean activeVoice = listening || keepOn;
        if (trPreview != null) {
            if (bnBuf.length() > 0) {
                trPreview.setText(bnBuf.toString());
                trPreview.setTextColor(cTxt);
                trPreview.setTypeface(null, Typeface.NORMAL);
            } else if (activeVoice) {
                String activeText = MSG_SPEAK;
                if (statusMsg != null && !statusMsg.isEmpty() && !MSG_TAP.equals(statusMsg)) {
                    activeText = statusMsg;
                }
                trPreview.setText(activeText);
                trPreview.setTextColor(Color.parseColor(C_ACCENT));
                trPreview.setTypeface(null, Typeface.BOLD);
            } else if (trVoiceText.length() > 0) {
                trPreview.setText(trVoiceText);
                trPreview.setTextColor(cTxt);
                trPreview.setTypeface(null, Typeface.NORMAL);
            } else if (!OnlineTranslit.hasInternet(this)) {
                trPreview.setText(NET_MSG);
                trPreview.setTextColor(Color.parseColor("#FF8A80"));
                trPreview.setTypeface(null, Typeface.NORMAL);
            } else {
                trPreview.setText("Tap Speak and say Bangla to type Banglish.");
                trPreview.setTextColor(Color.parseColor(C_HINT));
                trPreview.setTypeface(null, Typeface.NORMAL);
            }

            if (trPreviewBg != null) {
                if (activeVoice) {
                    trPreviewBg.setColor(kc(C_SPECIAL_PRESSED));
                    trPreviewBg.setStroke(dp(2), Color.parseColor(C_ACCENT));
                } else {
                    trPreviewBg.setColor(kc(C_SPECIAL));
                    trPreviewBg.setStroke(dp(1), Color.parseColor("#3A4846"));
                }
            }
        }

        if (trSpeakBtn != null && trSpeakLabel != null && trSpeakMic != null) {
            if (activeVoice) {
                trSpeakBtn.setBackground(pill(C_ACCENT, 22));
                trSpeakLabel.setText("Listening");
                trSpeakLabel.setTextColor(Color.parseColor(C_BG));
                trSpeakMic.setColorFilter(Color.parseColor(C_BG));
            } else {
                trSpeakBtn.setBackground(pill(C_KEY, 22));
                trSpeakLabel.setText("Speak");
                trSpeakLabel.setTextColor(cTxt);
                trSpeakMic.setColorFilter(cTxt);
                trSpeakMic.setScaleX(1f);
                trSpeakMic.setScaleY(1f);
            }
        }
    }

    private void openTranslit() {
        if (!OnlineTranslit.hasInternet(this)) {
            netMissing();
            return;
        }
        trOn = true;
        bnBuf.setLength(0);
        trVoiceText = "";
        if (mode == BN) {
            mode = EN;
            shift = false;
        }
        trPrevMode = EN;
        render();
    }

    private void closeTranslit() {
        keepOn = false;
        unmuteBeep();
        if (recognizer != null && listening) {
            recognizer.cancel();
            listening = false;
            unmuteBeep();
        }
        trVoiceText = "";
        InputConnection ic = getCurrentInputConnection();
        if (ic != null && bnBuf.length() > 0) {
            ic.finishComposingText();
        }
        bnBuf.setLength(0);
        trOn = false;
        if (mode == BN && trPrevMode != BN) {
            mode = trPrevMode;
            shift = false;
        }
        render();
    }

    private void netMissing() {
        toast(NET_MSG);
        if (trPreview != null) {
            trPreview.setText(NET_MSG);
            trPreview.setTextColor(Color.parseColor("#FF8A80"));
        }
    }

    private void banglishOnline(final String bn, final Done done) {
        String localSentence = BnDict.lookupSentence(bn);
        if (localSentence != null && !localSentence.isEmpty()) {
            done.ok(localSentence);
            return;
        }
        if (!OnlineTranslit.hasInternet(this)) {
            done.ok(toBanglish(bn));
            return;
        }
        OnlineTranslit.romanize(bn, new OnlineTranslit.Callback() {
            @Override
            public void onResult(String online) {
                if (online == null || online.trim().length() == 0) {
                    done.ok(toBanglish(bn));
                } else {
                    done.ok(OnlineTranslit.merge(bn, online));
                }
            }

            @Override
            public void onError() {
                done.ok(toBanglish(bn));
                long now = System.currentTimeMillis();
                if (now - lastNetToast > 8000) {
                    lastNetToast = now;
                    toast("Slow or no internet, used offline conversion.");
                }
            }
        });
    }

    private void refreshComposing() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) {
            return;
        }
        if (bnBuf.length() == 0) {
            convSeq++;
            ic.setComposingText("", 1);
            ic.finishComposingText();
            return;
        }
        final String snap = bnBuf.toString();
        final int my = ++convSeq;
        ic.setComposingText(snap, 1);
        banglishOnline(snap, new Done() {
            @Override
            public void ok(String r) {
                if (my == convSeq && bnBuf.toString().equals(snap)) {
                    InputConnection c2 = getCurrentInputConnection();
                    if (c2 != null) {
                        c2.setComposingText(r, 1);
                    }
                }
            }
        });
    }

    private boolean handleTranslit(InputConnection ic, String key) {
        if (key.length() == 1) {
            char c = key.charAt(0);
            if (c >= '\u0980' && c <= '\u09FF' && c != '\u0964') {
                trVoiceText = "";
                bnBuf.append(c);
                refreshComposing();
                updatePreview();
                return true;
            }
        }
        if (key.equals("<DEL>")) {
            if (bnBuf.length() > 0) {
                bnBuf.setLength(bnBuf.length() - 1);
                refreshComposing();
                updatePreview();
                return true;
            }
            return false;
        }
        if (bnBuf.length() > 0) {
            ic.finishComposingText();
            bnBuf.setLength(0);
            updatePreview();
        }
        if (key.equals("\u0964")) {
            ic.commitText(".", 1);
            return true;
        }
        return false;
    }

    private String[] bottomRow() {
        String first = (mode == SYM) ? "<BACK>" : "<SYM>";
        String punct = (mode == BN) ? "\u0964" : ".";
        if (mode == SYM) {
            return new String[]{first, ",", "<EMOJI>", "<SPACE>", "<NUM>", punct, "<ENTER>"};
        }
        return new String[]{first, "<EMOJI>", "<LANG>", "<SPACE>", punct, "<ENTER>"};
    }

    private int langTarget() {
        if (mode == BN) {
            return EN;
        }
        if (mode == EN) {
            return BN;
        }
        return (prevMode == BN) ? EN : BN;
    }

    private void addRow(String[] keys, int rowIndex) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        int h = (int) (((mode == BN) ? dp(42) : (mode == NUMP ? dp(54) : dp(48))) * heightScale());
        row.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, h));
        boolean halfPad = (mode == EN && rowIndex == 1);
        if (halfPad) {
            row.addView(spacer());
        }
        for (int i = 0; i < keys.length; i++) {
            String hint = null;
            if (mode == EN && rowIndex == 0) {
                hint = String.valueOf((i + 1) % 10);
            }
            boolean accent = (mode == BN && (rowIndex == 0 || rowIndex == 1));
            row.addView(makeKey(keys[i], accent, hint));
        }
        if (halfPad) {
            row.addView(spacer());
        }
        root.addView(row);
    }

    private View spacer() {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.MATCH_PARENT, 0.5f));
        return v;
    }

    private float weightOf(String k) {
        if (mode == NUMP) {
            return 1f;
        }
        if (mode == EN || mode == BN) {
            switch (k) {
                case "<SYM>":
                case "<ENTER>":
                    return 1.4f;
                case "<EMOJI>":
                case "<LANG>":
                    return 1f;
                case "<SPACE>":
                    return 4.2f;
            }
        }
        if (k.equals("<SPACE>")) {
            return 4f;
        }
        if (k.startsWith("<")) {
            return 1.5f;
        }
        return 1f;
    }

    private float textSizeOf(String key) {
        if (key.equals("<NUM>")) {
            return 12f;
        }
        if (mode == NUMP) {
            if (key.equals("<SPACE>") || !key.startsWith("<")) {
                return 26f;
            }
            if (key.equals("<DEL>") || key.equals("<ENTER>")) {
                return 22f;
            }
            return 16f;
        }
        if (key.equals("<SPACE>")) {
            return 14f;
        }
        if (key.equals("<EMOJI>")) {
            return 20f;
        }
        if (key.equals("<SHIFT>") || key.equals("<DEL>") || key.equals("<ENTER>")) {
            return 22f;
        }
        if (key.startsWith("<")) {
            return 16f;
        }
        if (mode == BN) {
            return 19f;
        }
        if (mode == EN) {
            return 22f;
        }
        return 20f;
    }

    private View makeKey(final String key, boolean accent, final String hint) {
        FrameLayout f = new FrameLayout(this);
        f.setClickable(true);
        boolean special = key.startsWith("<");
        if (key.equals("<ENTER>")) {
            f.setBackground(bg(C_ENTER, C_ENTER_PRESSED));
        } else if (key.equals("<SHIFT>") && shift) {
            f.setBackground(bg(C_ENTER, C_ENTER_PRESSED));
        } else if (special) {
            f.setBackground(bg(C_SPECIAL, C_SPECIAL_PRESSED));
        } else {
            f.setBackground(bg(C_KEY, C_KEY_PRESSED));
        }

        TextView t = new TextView(this);
        t.setText(labelOf(key));
        t.setGravity(Gravity.CENTER);
        t.setIncludeFontPadding(false);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSizeOf(key));
        if (key.equals("<SPACE>")) {
            t.setTextColor(Color.parseColor(C_HINT));
        } else if (accent) {
            t.setTextColor(Color.parseColor(C_ACCENT));
        } else if (key.equals("<ENTER>") || (key.equals("<SHIFT>") && shift)) {
            t.setTextColor(Color.WHITE);
        } else {
            t.setTextColor(cTxt);
        }
        if (imgOn) {
            t.setShadowLayer(4f, 0f, 1.5f, Color.argb(200, 0, 0, 0));
        }
        t.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        f.addView(t);

        if (hint != null) {
            TextView h = new TextView(this);
            h.setText(hint);
            h.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
            h.setTextColor(Color.parseColor(C_HINT));
            h.setIncludeFontPadding(false);
            FrameLayout.LayoutParams hp = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP | Gravity.END);
            hp.setMargins(0, dp(3), dp(5), 0);
            h.setLayoutParams(hp);
            f.addView(h);
        }

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.MATCH_PARENT, weightOf(key));
        int m = dp(2);
        lp.setMargins(m, m, m, m);
        f.setLayoutParams(lp);
        f.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                keyFeedback(v, key);
                handleKey(key);
            }
        });
        if (key.equals("<DEL>")) {
            final View fk = f;
            final Runnable repeat = new Runnable() {
                @Override
                public void run() {
                    handleKey("<DEL>");
                    fk.postDelayed(this, 45);
                }
            };
            f.setOnTouchListener(new View.OnTouchListener() {
                @Override
                public boolean onTouch(View v, MotionEvent ev) {
                    int a = ev.getActionMasked();
                    if (a == MotionEvent.ACTION_DOWN) {
                        v.setPressed(true);
                        keyFeedback(v, "<DEL>");
                        handleKey("<DEL>");
                        v.postDelayed(repeat, 320);
                    } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                        v.setPressed(false);
                        v.removeCallbacks(repeat);
                    }
                    return true;
                }
            });
        }
        if (key.equals("<SPACE>") && mode != NUMP) {
            attachSpaceSwipe(f);
        }
        if (hint != null) {
            f.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    InputConnection ic = getCurrentInputConnection();
                    if (ic != null) {
                        ic.commitText(hint, 1);
                    }
                    return true;
                }
            });
        }
        return f;
    }

    private String labelOf(String key) {
        switch (key) {
            case "<SHIFT>":
                return capsLock ? "\u21EA" : "\u21E7";
            case "<DEL>":
                return "\u232B";
            case "<ENTER>":
                return enterLabel();
            case "<SPACE>":
                return (mode == NUMP) ? "_" : "Desh Keyboard";
            case "<NUM>":
                return "12\n34";
            case "<PAGE>":
                return (symPage == 0) ? "1/2" : "2/2";
            case "<SYM>":
                return "?123";
            case "<EMOJI>":
                return "\uD83D\uDE0A";
            case "<BACK>":
                return (prevMode == BN) ? "অআ" : "ABC";
            case "<LANG>":
                return (langTarget() == EN) ? "EN" : "অ";
        }
        if (isMark(key)) {
            return "\u25CC" + key;
        }
        if (mode == EN && shift) {
            return key.toUpperCase();
        }
        return key;
    }

    private boolean isMark(String s) {
        if (s.length() != 1) {
            return false;
        }
        int t = Character.getType(s.charAt(0));
        return t == Character.NON_SPACING_MARK || t == Character.COMBINING_SPACING_MARK;
    }

    private boolean expandSnippetBeforeSep(InputConnection ic, String sepText) {
        if (ic == null || trOn || clipOpen || voiceBar) {
            return false;
        }
        CharSequence before = ic.getTextBeforeCursor(24, 0);
        if (before == null || before.length() == 0) {
            return false;
        }
        String s = before.toString();
        int idx = s.length();
        while (idx > 0 && !Character.isWhitespace(s.charAt(idx - 1))) {
            idx--;
        }
        String token = s.substring(idx);
        String expansion = QuickSnippetManager.matchExpansion(this, token);
        if (expansion == null || expansion.isEmpty()) {
            return false;
        }
        ic.beginBatchEdit();
        ic.deleteSurroundingText(token.length(), 0);
        ic.commitText(expansion + sepText, 1);
        ic.endBatchEdit();
        lastOrig = null;
        lastFixed = null;
        return true;
    }

    private void handleKey(String key) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) {
            return;
        }
        if (trOn && mode == BN && handleTranslit(ic, key)) {
            return;
        }
        switch (key) {
            case "<DEL>": {
                if (undoAutoCorrect(ic)) {
                    return;
                }
                CharSequence sel = ic.getSelectedText(0);
                if (sel != null && sel.length() > 0) {
                    ic.commitText("", 1);
                } else {
                    ic.deleteSurroundingText(1, 0);
                }
                return;
            }
            case "<ENTER>":
                if (expandSnippetBeforeSep(ic, "")) {
                    return;
                }
                if (!sendDefaultEditorAction(true)) {
                    ic.commitText("\n", 1);
                }
                return;
            case "<SPACE>":
                if (expandSnippetBeforeSep(ic, " ")) {
                    return;
                }
                autoCorrectBeforeSep(ic);
                ic.commitText(" ", 1);
                return;
            case "<SHIFT>": {
                long now = System.currentTimeMillis();
                if (capsLock) {
                    capsLock = false;
                    shift = false;
                } else if (shift && now - lastShiftTap < 450) {
                    capsLock = true;
                } else {
                    shift = !shift;
                }
                lastShiftTap = now;
                render();
                return;
            }
            case "<PAGE>":
                symPage = 1 - symPage;
                render();
                return;
            case "<SYM>":
                prevMode = mode;
                symPage = 0;
                mode = SYM;
                render();
                return;
            case "<NUM>":
                mode = NUMP;
                render();
                return;
            case "<EMOJI>":
                if (mode != EMO) {
                    prevMode = mode;
                }
                mode = EMO;
                render();
                return;
            case "<BACK>":
                mode = prevMode;
                render();
                return;
            case "<LANG>":
                mode = langTarget();
                shift = false;
                render();
                return;
        }
        if (key.length() == 1 && ".,!?;:".indexOf(key.charAt(0)) >= 0) {
            if (expandSnippetBeforeSep(ic, key)) {
                return;
            }
            autoCorrectBeforeSep(ic);
        }
        if (mode == EN && shift) {
            ic.commitText(key.toUpperCase(), 1);
            if (!capsLock) {
                shift = false;
                render();
            }
            return;
        }
        ic.commitText(key, 1);
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }

    private void shortToast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    private void muteBeep() {
        audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        try {
            if (!audio.isStreamMute(AudioManager.STREAM_MUSIC)) {
                audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_MUTE, 0);
                mutedMusic = true;
            }
        } catch (Throwable t) {
        }
        try {
            if (!audio.isStreamMute(AudioManager.STREAM_SYSTEM)) {
                audio.adjustStreamVolume(AudioManager.STREAM_SYSTEM, AudioManager.ADJUST_MUTE, 0);
                mutedSystem = true;
            }
        } catch (Throwable t) {
        }
    }

    private void unmuteBeep() {
        if (audio == null) {
            return;
        }
        if (mutedMusic) {
            try {
                audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, 0);
            } catch (Throwable t) {
            }
            mutedMusic = false;
        }
        if (mutedSystem) {
            try {
                audio.adjustStreamVolume(AudioManager.STREAM_SYSTEM, AudioManager.ADJUST_UNMUTE, 0);
            } catch (Throwable t) {
            }
            mutedSystem = false;
        }
    }

    private void applyPulse(float lvl) {
        if (pulseView == null) {
            return;
        }
        try {
            ViewParent par = pulseView.getParent();
            for (int i = 0; i < 3 && par != null; i++) {
                if (par instanceof ViewGroup) {
                    ((ViewGroup) par).setClipChildren(false);
                }
                par = par.getParent();
            }
            if (lvl <= 0f) {
                pulseView.setScaleX(1f);
                pulseView.setScaleY(1f);
                if (pulseRing != null) {
                    pulseRing.setStroke(0, Color.TRANSPARENT);
                }
                return;
            }
            float sc = 1f + 0.25f * lvl;
            pulseView.setScaleX(sc);
            pulseView.setScaleY(sc);
            if (pulseRing != null) {
                pulseRing.setStroke(dp(2) + (int) (dp(4) * lvl), Color.parseColor(C_ACCENT));
            }
        } catch (Throwable t) {
        }
    }

    private View makeClipBtn() {
        FrameLayout btn = new FrameLayout(this);
        btn.setClickable(true);
        btn.setBackground(softBg(0, 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(38), dp(38));
        lp.setMargins(dp(3), dp(3), dp(3), dp(3));
        btn.setLayoutParams(lp);

        ClipGlyph glyph = new ClipGlyph(this, cTxt);
        if (imgOn) {
            glyph.setAlpha(0.95f);
        }
        btn.addView(glyph, new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER));

        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                keyFeedback(v, "<TAP>");
                openClip();
            }
        });
        return btn;
    }

    private boolean isClipboardEnabled() {
        if (clipEnabledCache != null) {
            return clipEnabledCache.booleanValue();
        }
        boolean en = getSharedPreferences("deshclip", MODE_PRIVATE).getBoolean("enabled", true);
        clipEnabledCache = en;
        return en;
    }

    private void setClipboardEnabled(final boolean enabled) {
        clipEnabledCache = enabled;
        ioPool.execute(new Runnable() {
            @Override
            public void run() {
                getSharedPreferences("deshclip", MODE_PRIVATE).edit().putBoolean("enabled", enabled).apply();
            }
        });
        if (enabled) {
            captureClipFast();
            shortToast("Clipboard turned on");
        } else {
            shortToast("Clipboard turned off");
        }
        render();
    }

    private void openClip() {
        clipOpen = true;
        addingClip = false;
        render();
        if (isClipboardEnabled()) {
            ioPool.execute(new Runnable() {
                @Override
                public void run() {
                    if (clipCache == null) {
                        clipCache = loadClipEntriesFromDisk();
                    }
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            if (clipOpen) {
                                render();
                            }
                        }
                    });
                }
            });
        }
    }

    private void closeClip() {
        clipOpen = false;
        addingClip = false;
        render();
    }

    private void captureClip() {
        captureClipFast();
    }

    private void captureClipFast() {
        if (!isClipboardEnabled()) {
            return;
        }
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm == null || !cm.hasPrimaryClip()) {
                return;
            }
            ClipDescription desc = cm.getPrimaryClipDescription();
            if (Build.VERSION.SDK_INT >= 26 && desc != null && desc.getExtras() != null
                    && desc.getExtras().getBoolean("android.content.extra.IS_SENSITIVE", false)) {
                return;
            }
            if (desc != null && !desc.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN)
                    && !desc.hasMimeType(ClipDescription.MIMETYPE_TEXT_HTML)) {
                return;
            }
            ClipData cd = cm.getPrimaryClip();
            if (cd == null || cd.getItemCount() == 0) {
                return;
            }
            CharSequence t = cd.getItemAt(0).getText();
            if (t == null) {
                return;
            }
            String s = t.toString();
            if (s.length() > 4000) {
                s = s.substring(0, 4000);
            }
            if (s.trim().length() == 0) {
                return;
            }
            addClipHistory(s);
        } catch (Throwable e) {
        }
    }

    private ArrayList<ClipEntry> loadClipEntries() {
        if (clipCache != null) {
            return clipCache;
        }
        clipCache = loadClipEntriesFromDisk();
        return clipCache;
    }

    private ArrayList<ClipEntry> loadClipEntriesFromDisk() {
        ArrayList<ClipEntry> out = new ArrayList<ClipEntry>();
        try {
            String raw = getSharedPreferences("deshclip", MODE_PRIVATE).getString("entries", "");
            if (raw.length() > 0) {
                JSONArray arr = new JSONArray(raw);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject obj = arr.optJSONObject(i);
                    if (obj == null) {
                        continue;
                    }
                    String txt = obj.optString("text", "");
                    boolean pin = obj.optBoolean("pinned", false);
                    if (txt.trim().length() > 0) {
                        out.add(new ClipEntry(txt, pin));
                    }
                }
                return out;
            }
            String oldRaw = getSharedPreferences("deshclip", MODE_PRIVATE).getString("items", "[]");
            JSONArray oldArr = new JSONArray(oldRaw);
            for (int i = 0; i < oldArr.length(); i++) {
                String txt = oldArr.optString(i, "");
                if (txt.trim().length() > 0) {
                    out.add(new ClipEntry(txt, false));
                }
            }
            if (!out.isEmpty()) {
                saveClipEntries(out);
            }
        } catch (Throwable e) {
        }
        return out;
    }

    private void saveClipEntries(ArrayList<ClipEntry> list) {
        final ArrayList<ClipEntry> snap = new ArrayList<ClipEntry>(list);
        ioPool.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONArray arr = new JSONArray();
                    for (int i = 0; i < snap.size(); i++) {
                        ClipEntry e = snap.get(i);
                        JSONObject obj = new JSONObject();
                        obj.put("text", e.text);
                        obj.put("pinned", e.pinned);
                        arr.put(obj);
                    }
                    getSharedPreferences("deshclip", MODE_PRIVATE).edit()
                            .putString("entries", arr.toString()).apply();
                } catch (Throwable e) {
                }
            }
        });
    }

    private void addClipHistory(String s) {
        ArrayList<ClipEntry> list = loadClipEntries();
        boolean wasPinned = false;
        for (int i = list.size() - 1; i >= 0; i--) {
            if (list.get(i).text.equals(s)) {
                if (i == 0 && !list.get(i).pinned) {
                    return;
                }
                wasPinned = wasPinned || list.get(i).pinned;
                list.remove(i);
            }
        }
        int insertAt = 0;
        if (!wasPinned) {
            while (insertAt < list.size() && list.get(insertAt).pinned) {
                insertAt++;
            }
        }
        list.add(insertAt, new ClipEntry(s, wasPinned));
        while (list.size() > 24) {
            int lastIdx = list.size() - 1;
            if (!list.get(lastIdx).pinned) {
                list.remove(lastIdx);
            } else {
                break;
            }
        }
        clipCache = list;
        saveClipEntries(list);
    }

    private void addManualClip(String text) {
        if (text == null || text.trim().length() == 0) {
            return;
        }
        String clean = text.trim();
        addClipHistory(clean);
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("DeshClipboard", clean));
            }
        } catch (Throwable e) {
        }
        addingClip = false;
        shortToast("Added to Clipboard");
        render();
    }

    private void togglePinClip(String text) {
        ArrayList<ClipEntry> list = loadClipEntries();
        int targetIdx = -1;
        boolean newPin = false;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).text.equals(text)) {
                targetIdx = i;
                newPin = !list.get(i).pinned;
                break;
            }
        }
        if (targetIdx < 0) {
            return;
        }
        list.remove(targetIdx);
        if (newPin) {
            list.add(0, new ClipEntry(text, true));
            shortToast("Pinned");
        } else {
            int pos = 0;
            while (pos < list.size() && list.get(pos).pinned) {
                pos++;
            }
            list.add(pos, new ClipEntry(text, false));
            shortToast("Unpinned");
        }
        clipCache = list;
        saveClipEntries(list);
        render();
    }

    private void deleteClipItem(String text) {
        ArrayList<ClipEntry> list = loadClipEntries();
        for (int i = list.size() - 1; i >= 0; i--) {
            if (list.get(i).text.equals(text)) {
                list.remove(i);
                break;
            }
        }
        clipCache = list;
        saveClipEntries(list);
        render();
    }

    private void pasteClipText(String text) {
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) {
            ic.commitText(text, 1);
            shortToast("Pasted");
        }
        closeClip();
    }

    private GradientDrawable clipCardBg(boolean pinned) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(kc(C_SPECIAL));
        g.setCornerRadius(dp(12));
        g.setStroke(dp(1), pinned ? Color.parseColor(C_ACCENT) : tint(35));
        return g;
    }

    private View clipSectionHeader(String label) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(Color.parseColor(C_HINT));
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setPadding(dp(6), dp(6), dp(6), dp(2));
        if (imgOn) {
            tv.setShadowLayer(4f, 0f, 1.5f, Color.argb(200, 0, 0, 0));
        }
        return tv;
    }

    private View clipGridCard(final ClipEntry entry) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(clipCardBg(entry.pinned));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, dp(88), 1f);
        lp.setMargins(dp(3), dp(3), dp(3), dp(3));
        card.setLayoutParams(lp);
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pasteClipText(entry.text);
            }
        });

        TextView body = new TextView(this);
        String preview = entry.text.length() > 140 ? entry.text.substring(0, 140) : entry.text;
        body.setText(preview);
        body.setTextColor(cTxt);
        body.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        body.setMaxLines(3);
        body.setEllipsize(TextUtils.TruncateAt.END);
        body.setPadding(dp(10), dp(8), dp(10), dp(4));
        if (imgOn) {
            body.setShadowLayer(4f, 0f, 1.5f, Color.argb(200, 0, 0, 0));
        }
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        body.setLayoutParams(blp);
        card.addView(body);

        LinearLayout foot = new LinearLayout(this);
        foot.setOrientation(LinearLayout.HORIZONTAL);
        foot.setGravity(Gravity.CENTER_VERTICAL);
        foot.setPadding(dp(8), 0, dp(6), dp(6));

        TextView pin = new TextView(this);
        pin.setText(entry.pinned ? "\uD83D\uDCCC" : "\uD83D\uDCCE");
        pin.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        pin.setGravity(Gravity.CENTER);
        pin.setLayoutParams(new LinearLayout.LayoutParams(dp(26), dp(24)));
        pin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                togglePinClip(entry.text);
            }
        });
        foot.addView(pin);

        TextView del = new TextView(this);
        del.setText("\u2715");
        del.setTextColor(Color.parseColor(C_HINT));
        del.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        del.setGravity(Gravity.CENTER);
        del.setLayoutParams(new LinearLayout.LayoutParams(dp(26), dp(24)));
        del.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                deleteClipItem(entry.text);
            }
        });
        foot.addView(del);

        View sp = new View(this);
        sp.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
        foot.addView(sp);

        TextView pasteTag = new TextView(this);
        pasteTag.setText("Paste");
        pasteTag.setTextColor(Color.parseColor(C_ACCENT));
        pasteTag.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        pasteTag.setTypeface(null, Typeface.BOLD);
        foot.addView(pasteTag);

        card.addView(foot);
        return card;
    }

    private View snippetCard(final QuickSnippetManager.SnippetItem item) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(clipCardBg(false));
        card.setPadding(dp(12), dp(8), dp(10), dp(8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(4), dp(3), dp(4), dp(3));
        card.setLayoutParams(lp);
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pasteClipText(item.expansion);
            }
        });

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView trig = new TextView(this);
        trig.setText(item.trigger);
        trig.setTextColor(Color.parseColor(C_ACCENT));
        trig.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        trig.setTypeface(null, Typeface.BOLD);
        if (imgOn) {
            trig.setShadowLayer(4f, 0f, 1.5f, Color.argb(200, 0, 0, 0));
        }
        info.addView(trig);

        TextView exp = new TextView(this);
        exp.setText(item.expansion);
        exp.setTextColor(cTxt);
        exp.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        exp.setMaxLines(2);
        exp.setEllipsize(TextUtils.TruncateAt.END);
        if (imgOn) {
            exp.setShadowLayer(4f, 0f, 1.5f, Color.argb(200, 0, 0, 0));
        }
        info.addView(exp);

        card.addView(info);

        TextView del = new TextView(this);
        del.setText("\u2715");
        del.setTextColor(Color.parseColor(C_HINT));
        del.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        del.setGravity(Gravity.CENTER);
        del.setLayoutParams(new LinearLayout.LayoutParams(dp(30), dp(28)));
        del.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                QuickSnippetManager.deleteSnippet(BanglaIME.this, item.trigger);
                shortToast("Shortcut deleted");
                render();
            }
        });
        card.addView(del);
        return card;
    }

    private View clipPanel() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(44)));

        TextView back = new TextView(this);
        back.setText("\u2190");
        back.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        back.setTextColor(cTxt);
        back.setGravity(Gravity.CENTER);
        back.setBackground(softBg(0, 12));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(38), dp(36));
        blp.setMargins(dp(2), 0, dp(4), 0);
        back.setLayoutParams(blp);
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeClip();
            }
        });
        head.addView(back);

        TextView clipTab = new TextView(this);
        clipTab.setText("Clip");
        clipTab.setTextColor(clipTabMode == 0 ? Color.parseColor(C_BG) : cTxt);
        clipTab.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        clipTab.setTypeface(null, Typeface.BOLD);
        clipTab.setGravity(Gravity.CENTER);
        clipTab.setBackground(clipTabMode == 0 ? pill(C_ACCENT, 13) : softBg(24, 13));
        LinearLayout.LayoutParams ctp = new LinearLayout.LayoutParams(dp(52), dp(28));
        ctp.setMargins(0, 0, dp(4), 0);
        clipTab.setLayoutParams(ctp);
        clipTab.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                clipTabMode = 0;
                addingClip = false;
                render();
            }
        });
        head.addView(clipTab);

        TextView snipTab = new TextView(this);
        snipTab.setText("Shortcuts");
        snipTab.setTextColor(clipTabMode == 1 ? Color.parseColor(C_BG) : cTxt);
        snipTab.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        snipTab.setTypeface(null, Typeface.BOLD);
        snipTab.setGravity(Gravity.CENTER);
        snipTab.setBackground(clipTabMode == 1 ? pill(C_ACCENT, 13) : softBg(24, 13));
        snipTab.setPadding(dp(8), 0, dp(8), 0);
        LinearLayout.LayoutParams stp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, dp(28));
        stp.setMargins(0, 0, dp(4), 0);
        snipTab.setLayoutParams(stp);
        snipTab.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                clipTabMode = 1;
                addingClip = false;
                render();
            }
        });
        head.addView(snipTab);

        View titleGap = new View(this);
        titleGap.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
        head.addView(titleGap);

        boolean enabled = isClipboardEnabled();

        TextView addBtn = new TextView(this);
        addBtn.setText("+ Add");
        addBtn.setTextColor(cTxt);
        addBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        addBtn.setTypeface(null, Typeface.BOLD);
        addBtn.setGravity(Gravity.CENTER);
        addBtn.setBackground(softBg(28, 14));
        addBtn.setPadding(dp(10), 0, dp(10), 0);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, dp(30));
        alp.setMargins(0, 0, dp(4), 0);
        addBtn.setLayoutParams(alp);
        addBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                addingClip = !addingClip;
                render();
            }
        });
        head.addView(addBtn);

        if (clipTabMode == 0) {
            TextView toggle = new TextView(this);
            toggle.setText(enabled ? "ON" : "OFF");
            toggle.setTextColor(enabled ? Color.parseColor(C_BG) : cTxt);
            toggle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            toggle.setTypeface(null, Typeface.BOLD);
            toggle.setGravity(Gravity.CENTER);
            toggle.setBackground(enabled ? pill(C_ACCENT, 14) : softBg(30, 14));
            LinearLayout.LayoutParams tglp = new LinearLayout.LayoutParams(dp(42), dp(28));
            tglp.setMargins(0, 0, dp(4), 0);
            toggle.setLayoutParams(tglp);
            toggle.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    setClipboardEnabled(!isClipboardEnabled());
                }
            });
            head.addView(toggle);
        }
        box.addView(head);

        if (clipTabMode == 1) {
            if (addingClip) {
                LinearLayout addSnipBox = new LinearLayout(this);
                addSnipBox.setOrientation(LinearLayout.HORIZONTAL);
                addSnipBox.setGravity(Gravity.CENTER_VERTICAL);
                addSnipBox.setBackground(clipCardBg(false));
                addSnipBox.setPadding(dp(6), dp(4), dp(6), dp(4));
                LinearLayout.LayoutParams aslp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                aslp.setMargins(dp(4), dp(2), dp(4), dp(4));
                addSnipBox.setLayoutParams(aslp);

                final EditText trigInput = new EditText(this);
                trigInput.setHint("Code (/addr)");
                trigInput.setHintTextColor(Color.parseColor(C_HINT));
                trigInput.setTextColor(cTxt);
                trigInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                trigInput.setSingleLine(true);
                trigInput.setBackgroundColor(Color.TRANSPARENT);
                trigInput.setLayoutParams(new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.42f));
                addSnipBox.addView(trigInput);

                View vDiv = new View(this);
                vDiv.setBackgroundColor(tint(60));
                LinearLayout.LayoutParams vdp = new LinearLayout.LayoutParams(dp(1), dp(20));
                vdp.setMargins(dp(4), 0, dp(4), 0);
                addSnipBox.addView(vDiv, vdp);

                final EditText expInput = new EditText(this);
                expInput.setHint("Full text...");
                expInput.setHintTextColor(Color.parseColor(C_HINT));
                expInput.setTextColor(cTxt);
                expInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                expInput.setSingleLine(true);
                expInput.setBackgroundColor(Color.TRANSPARENT);
                expInput.setLayoutParams(new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.58f));
                addSnipBox.addView(expInput);

                TextView saveSnip = new TextView(this);
                saveSnip.setText("Save");
                saveSnip.setTextColor(Color.parseColor(C_BG));
                saveSnip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                saveSnip.setTypeface(null, Typeface.BOLD);
                saveSnip.setGravity(Gravity.CENTER);
                saveSnip.setBackground(pill(C_ACCENT, 12));
                saveSnip.setPadding(dp(10), 0, dp(10), 0);
                saveSnip.setLayoutParams(new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, dp(28)));
                saveSnip.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        boolean ok = QuickSnippetManager.saveSnippet(
                                BanglaIME.this,
                                trigInput.getText().toString(),
                                expInput.getText().toString());
                        if (ok) {
                            addingClip = false;
                            shortToast("Shortcut saved");
                            render();
                        } else {
                            shortToast("Enter code and text");
                        }
                    }
                });
                addSnipBox.addView(saveSnip);
                box.addView(addSnipBox);
            }

            ScrollView ssv = new ScrollView(this);
            ssv.setOverScrollMode(View.OVER_SCROLL_NEVER);
            ssv.setNestedScrollingEnabled(true);
            ssv.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(196)));
            LinearLayout scol = new LinearLayout(this);
            scol.setOrientation(LinearLayout.VERTICAL);

            ArrayList<QuickSnippetManager.SnippetItem> snips = QuickSnippetManager.loadAll(this);
            if (snips.isEmpty()) {
                TextView emptySnip = new TextView(this);
                emptySnip.setText("No shortcuts yet. Tap + Add to create code like /addr.");
                emptySnip.setTextColor(Color.parseColor(C_HINT));
                emptySnip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                emptySnip.setGravity(Gravity.CENTER);
                emptySnip.setPadding(dp(16), dp(42), dp(16), dp(16));
                if (imgOn) {
                    emptySnip.setShadowLayer(4f, 0f, 1.5f, Color.argb(200, 0, 0, 0));
                }
                scol.addView(emptySnip);
            } else {
                scol.addView(clipSectionHeader("TEXT SHORTCUTS (TYPE CODE + SPACE)"));
                for (int i = 0; i < snips.size(); i++) {
                    scol.addView(snippetCard(snips.get(i)));
                }
            }
            ssv.addView(scol);
            box.addView(ssv);
            return box;
        }

        if (addingClip) {
            LinearLayout addBox = new LinearLayout(this);
            addBox.setOrientation(LinearLayout.HORIZONTAL);
            addBox.setGravity(Gravity.CENTER_VERTICAL);
            addBox.setBackground(clipCardBg(false));
            addBox.setPadding(dp(8), dp(4), dp(8), dp(4));
            LinearLayout.LayoutParams ablp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            ablp.setMargins(dp(4), dp(2), dp(4), dp(4));
            addBox.setLayoutParams(ablp);

            final EditText input = new EditText(this);
            input.setHint("Type or paste text to save...");
            input.setHintTextColor(Color.parseColor(C_HINT));
            input.setTextColor(cTxt);
            input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            input.setSingleLine(true);
            input.setBackgroundColor(Color.TRANSPARENT);
            input.setLayoutParams(new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            addBox.addView(input);

            TextView save = new TextView(this);
            save.setText("Save");
            save.setTextColor(Color.parseColor(C_BG));
            save.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            save.setTypeface(null, Typeface.BOLD);
            save.setGravity(Gravity.CENTER);
            save.setBackground(pill(C_ACCENT, 12));
            save.setPadding(dp(12), 0, dp(12), 0);
            save.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, dp(30)));
            save.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    addManualClip(input.getText().toString());
                }
            });
            addBox.addView(save);
            box.addView(addBox);
        }

        ScrollView sv = new ScrollView(this);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        sv.setNestedScrollingEnabled(true);
        sv.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(196)));
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);

        if (!enabled) {
            LinearLayout offCard = new LinearLayout(this);
            offCard.setOrientation(LinearLayout.VERTICAL);
            offCard.setGravity(Gravity.CENTER);
            offCard.setBackground(clipCardBg(false));
            offCard.setPadding(dp(16), dp(18), dp(16), dp(18));
            LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            olp.setMargins(dp(4), dp(6), dp(4), dp(6));
            offCard.setLayoutParams(olp);

            TextView h1 = new TextView(this);
            h1.setText("Quick access to copied items");
            h1.setTextColor(cTxt);
            h1.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            h1.setTypeface(null, Typeface.BOLD);
            h1.setGravity(Gravity.CENTER);
            offCard.addView(h1);

            TextView h2 = new TextView(this);
            h2.setText("View and pin copied text or image");
            h2.setTextColor(Color.parseColor(C_HINT));
            h2.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            h2.setGravity(Gravity.CENTER);
            h2.setPadding(0, dp(4), 0, dp(12));
            offCard.addView(h2);

            TextView turnOn = new TextView(this);
            turnOn.setText("Turn on Clipboard");
            turnOn.setTextColor(Color.parseColor(C_BG));
            turnOn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            turnOn.setTypeface(null, Typeface.BOLD);
            turnOn.setGravity(Gravity.CENTER);
            turnOn.setBackground(pill(C_ACCENT, 18));
            turnOn.setPadding(dp(20), 0, dp(20), 0);
            turnOn.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, dp(36)));
            turnOn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    setClipboardEnabled(true);
                }
            });
            offCard.addView(turnOn);

            TextView note = new TextView(this);
            note.setText("Saved items stay on this device");
            note.setTextColor(Color.parseColor(C_HINT));
            note.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            note.setGravity(Gravity.CENTER);
            note.setPadding(0, dp(10), 0, 0);
            offCard.addView(note);

            col.addView(offCard);
            sv.addView(col);
            box.addView(sv);
            return box;
        }

        ArrayList<ClipEntry> all = loadClipEntries();
        ArrayList<ClipEntry> pinnedList = new ArrayList<ClipEntry>();
        ArrayList<ClipEntry> recentList = new ArrayList<ClipEntry>();
        for (int i = 0; i < all.size(); i++) {
            ClipEntry e = all.get(i);
            if (e.pinned) {
                pinnedList.add(e);
            } else {
                recentList.add(e);
            }
        }

        if (pinnedList.isEmpty() && recentList.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("No items yet. Copy text to see it here.");
            empty.setTextColor(Color.parseColor(C_HINT));
            empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(16), dp(42), dp(16), dp(16));
            if (imgOn) {
                empty.setShadowLayer(4f, 0f, 1.5f, Color.argb(200, 0, 0, 0));
            }
            col.addView(empty);
        } else {
            if (!recentList.isEmpty()) {
                col.addView(clipSectionHeader("RECENT"));
                addTwoColCards(col, recentList);
            }
            if (!pinnedList.isEmpty()) {
                col.addView(clipSectionHeader("PINNED"));
                addTwoColCards(col, pinnedList);
            }
        }

        sv.addView(col);
        box.addView(sv);
        return box;
    }

    private void addTwoColCards(LinearLayout parent, ArrayList<ClipEntry> items) {
        for (int i = 0; i < items.size(); i += 2) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            row.addView(clipGridCard(items.get(i)));
            if (i + 1 < items.size()) {
                row.addView(clipGridCard(items.get(i + 1)));
            } else {
                View spacerCard = new View(this);
                LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, dp(88), 1f);
                slp.setMargins(dp(3), dp(3), dp(3), dp(3));
                spacerCard.setLayoutParams(slp);
                row.addView(spacerCard);
            }
            parent.addView(row);
        }
    }

    private boolean voiceReady() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            toast("Microphone permission missing. Open Desh Bangla Keyboard app to grant.");
            Intent i = new Intent(this, SetupActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            return false;
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            toast("Voice typing service is not available on this device.");
            return false;
        }
        return true;
    }

    private void openVoice() {
        if (!voiceReady()) {
            return;
        }
        voiceBar = true;
        keepOn = true;
        failCount = 0;
        lastHeardAt = System.currentTimeMillis();
        statusMsg = MSG_WAIT;
        startVoice();
    }

    private String capFirst(String t) {
        if (t.length() == 0) {
            return t;
        }
        return Character.toUpperCase(t.charAt(0)) + t.substring(1);
    }

    private void closeVoice() {
        if (recognizer != null && listening) {
            recognizer.cancel();
        }
        keepOn = false;
        listening = false;
        unmuteBeep();
        voiceBar = false;
        statusMsg = MSG_TAP;
        render();
    }

    private void setVoiceLang(int l) {
        if (l == voiceLang) {
            return;
        }
        voiceLang = l;
        if (listening) {
            if (recognizer != null) {
                recognizer.cancel();
            }
            listening = false;
            statusMsg = MSG_WAIT;
            updatePreview();
            root.postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (voiceBar && !listening) {
                        startVoice();
                    }
                }
            }, 350);
        } else {
            render();
        }
    }

    private void toggleContinuous(int lang) {
        if (listening || keepOn) {
            stopContinuous();
            return;
        }
        if (!voiceReady()) {
            return;
        }
        voiceLang = lang;
        keepOn = true;
        listening = true;
        failCount = 0;
        lastHeardAt = System.currentTimeMillis();
        statusMsg = MSG_SPEAK;
        updatePreview();
        startVoice();
    }

    private void stopContinuous() {
        keepOn = false;
        if (listening && recognizer != null) {
            recognizer.stopListening();
            listening = false;
            unmuteBeep();
            statusMsg = MSG_TAP;
            updatePreview();
            return;
        }
        listening = false;
        unmuteBeep();
        statusMsg = MSG_TAP;
        updatePreview();
    }

    private void restartLater(long delayMs) {
        if (root == null) {
            return;
        }
        root.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (keepOn && !listening) {
                    startVoice();
                }
            }
        }, delayMs);
    }

    private void startVoice() {
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(this);
            recognizer.setRecognitionListener(new RecognitionListener() {
                @Override
                public void onReadyForSpeech(Bundle params) {
                    failCount = 0;
                    listening = true;
                    statusMsg = MSG_SPEAK;
                    updatePreview();
                    pulseLevel = 0.25f;
                    applyPulse(pulseLevel);
                }

                @Override
                public void onBeginningOfSpeech() {
                    statusMsg = MSG_SPEAK;
                    updatePreview();
                }

                @Override
                public void onRmsChanged(float rmsdB) {
                    float lvl = (rmsdB + 2f) / 12f;
                    if (lvl < 0.15f) {
                        lvl = 0.15f;
                    }
                    if (lvl > 1f) {
                        lvl = 1f;
                    }
                    pulseLevel = pulseLevel * 0.5f + lvl * 0.5f;
                    applyPulse(pulseLevel);
                }

                @Override
                public void onBufferReceived(byte[] buffer) {
                }

                @Override
                public void onEndOfSpeech() {
                    pulseLevel = 0f;
                    applyPulse(0f);
                }

                @Override
                public void onPartialResults(Bundle partialResults) {
                }

                @Override
                public void onEvent(int eventType, Bundle params) {
                }

                @Override
                public void onError(int error) {
                    listening = false;
                    if (keepOn) {
                        if (error == SpeechRecognizer.ERROR_NO_MATCH
                                || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                            if (System.currentTimeMillis() - lastHeardAt < 5 * 60 * 1000L) {
                                statusMsg = MSG_SPEAK;
                                updatePreview();
                                restartLater(250);
                                return;
                            }
                            keepOn = false;
                            toast("Mic stopped due to inactivity.");
                        } else if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY
                                || error == SpeechRecognizer.ERROR_CLIENT) {
                            failCount++;
                            if (failCount <= 6) {
                                if (recognizer != null) {
                                    recognizer.destroy();
                                    recognizer = null;
                                }
                                restartLater(600);
                                return;
                            }
                            keepOn = false;
                        } else {
                            keepOn = false;
                        }
                    }
                    unmuteBeep();
                    statusMsg = MSG_TAP;
                    updatePreview();
                    if (voiceBar) {
                        render();
                    }
                    if (error == SpeechRecognizer.ERROR_CLIENT) {
                        return;
                    }
                    if (error == SpeechRecognizer.ERROR_NO_MATCH
                            || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                        toast("Didn't catch that, please try again.");
                    } else if (error == SpeechRecognizer.ERROR_NETWORK
                            || error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT) {
                        toast("Check internet connection.");
                    } else {
                        toast("Voice typing error (code " + error + ")");
                    }
                }

                @Override
                public void onResults(Bundle results) {
                    listening = false;
                    failCount = 0;
                    if (!keepOn) {
                        unmuteBeep();
                    }
                    ArrayList<String> list =
                            results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if (list != null && !list.isEmpty()) {
                        String text = list.get(0);
                        InputConnection ic = getCurrentInputConnection();
                        if (trOn && !voiceBar) {
                            trVoiceText = text;
                            updatePreview();
                            if (ic != null && bnBuf.length() > 0) {
                                ic.finishComposingText();
                                bnBuf.setLength(0);
                            }
                            banglishOnline(text, new Done() {
                                @Override
                                public void ok(String r) {
                                    trVoiceText = capFirst(r);
                                    updatePreview();
                                    InputConnection c2 = getCurrentInputConnection();
                                    if (c2 != null) {
                                        c2.commitText(capFirst(r) + " ", 1);
                                    }
                                }
                            });
                        } else if (voiceLang == VL_BANGLISH) {
                            banglishOnline(text, new Done() {
                                @Override
                                public void ok(String r) {
                                    InputConnection c2 = getCurrentInputConnection();
                                    if (c2 != null) {
                                        c2.commitText(r + " ", 1);
                                    }
                                }
                            });
                        } else {
                            if (ic != null) {
                                ic.commitText(text + " ", 1);
                            }
                        }
                    }
                    if (keepOn) {
                        lastHeardAt = System.currentTimeMillis();
                        statusMsg = MSG_SPEAK;
                        updatePreview();
                        restartLater(250);
                        return;
                    }
                    statusMsg = MSG_TAP;
                    updatePreview();
                    if (voiceBar) {
                        render();
                    }
                }
            });
        }
        String lang = (voiceLang == VL_EN) ? "en-IN" : "bn-IN";
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, lang);
        intent.putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, true);
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false);
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 8000L);
        intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 6000L);
        listening = true;
        if (!MSG_SPEAK.equals(statusMsg)) {
            statusMsg = MSG_WAIT;
        }
        muteBeep();
        updatePreview();
        recognizer.startListening(intent);
    }

    private static final HashMap<String, String> COMMON = OnlineTranslit.COMMON;

    private String bnWordFixed(String w) {
        String dict = BnDict.convert(w);
        if (dict != null) {
            return dict;
        }
        String r = COMMON.get(w);
        if (r != null) {
            return r;
        }
        return bnWord(w);
    }

    private String toBanglish(String s) {
        String exactSentence = BnDict.lookupSentence(s);
        if (exactSentence != null && !exactSentence.isEmpty()) {
            return exactSentence;
        }
        StringBuilder out = new StringBuilder();
        StringBuilder run = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '\u0980' && c <= '\u09FF' && c != '\u0964') {
                run.append(c);
            } else {
                if (run.length() > 0) {
                    out.append(bnWordFixed(run.toString()));
                    run.setLength(0);
                }
                if (c == '\u0964') {
                    out.append('.');
                } else {
                    out.append(c);
                }
            }
        }
        if (run.length() > 0) {
            out.append(bnWordFixed(run.toString()));
        }
        return out.toString();
    }

    private String bnWord(String w) {
        ArrayList<String> txt = new ArrayList<String>();
        ArrayList<Integer> typ = new ArrayList<Integer>();
        int n = w.length();
        int i = 0;
        while (i < n) {
            char c = w.charAt(i);
            int ci = CONS.indexOf(c);
            if (ci >= 0) {
                String r = CONS_R[ci];
                int j = i + 1;
                if (j < n && w.charAt(j) == '\u09BC') {
                    if (c == '\u09A1') {
                        r = "r";
                    } else if (c == '\u09A2') {
                        r = "rh";
                    } else if (c == '\u09AF') {
                        r = "y";
                    }
                    j++;
                }
                if (j < n && w.charAt(j) == '\u09CD') {
                    txt.add(r);
                    typ.add(0);
                    i = j + 1;
                    continue;
                }
                int si = (j < n) ? VOW_S.indexOf(w.charAt(j)) : -1;
                if (si >= 0) {
                    txt.add(r + VOW_S_R[si]);
                    typ.add(2);
                    i = j + 1;
                    continue;
                }
                txt.add(r);
                typ.add(1);
                i = j;
                continue;
            }
            int vi = VOW_I.indexOf(c);
            if (vi >= 0) {
                txt.add(VOW_I_R[vi]);
                typ.add(0);
            } else if (c == '\u0982') {
                txt.add("ng");
                typ.add(0);
            } else if (c == '\u0983') {
                txt.add("h");
                typ.add(0);
            } else {
                int di = DIG.indexOf(c);
                if (di >= 0) {
                    txt.add(String.valueOf(di));
                    typ.add(0);
                }
            }
            i++;
        }
        StringBuilder out = new StringBuilder();
        boolean prevInh = false;
        int m = txt.size();
        for (int k = 0; k < m; k++) {
            out.append(txt.get(k));
            int ty = typ.get(k);
            if (ty == 1) {
                boolean last = (k == m - 1);
                boolean drop = last || (k > 0 && prevInh && k + 1 < m && typ.get(k + 1) == 2);
                if (!drop) {
                    out.append('o');
                }
                prevInh = !drop;
            } else {
                prevInh = false;
            }
        }
        return out.toString();
    }

    private StateListDrawable bg(String normal, String pressed) {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed}, shape(pressed));
        s.addState(new int[]{}, shape(normal));
        return s;
    }

    private GradientDrawable shape(String color) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(kc(color));
        g.setCornerRadius(dp(8));
        if (keyBorder) {
            g.setStroke(dp(1), borderCol);
        }
        return g;
    }

    private void applyTheme() {
        android.content.SharedPreferences sp = getSharedPreferences("desh_settings", MODE_PRIVATE);
        String[] c = KbTheme.colors(this, sp.getInt("theme", 1));
        C_BG = c[0];
        C_KEY = c[1];
        C_KEY_PRESSED = c[2];
        C_SPECIAL = c[3];
        C_SPECIAL_PRESSED = c[4];
        C_ENTER = c[5];
        C_ENTER_PRESSED = c[6];
        C_ACCENT = c[7];
        C_HINT = c[8];
        cTxt = Color.parseColor(c[9]);
        keyBorder = sp.getBoolean("key_border", false);
        borderCol = KbTheme.withAlpha(Color.parseColor(c[7]), 170);

        android.graphics.Bitmap bmp = null;
        if (sp.getBoolean("bg_image", false)) {
            bmp = KbTheme.loadBg(this);
        }
        imgOn = (bmp != null);
        if (root != null) {
            if (imgOn) {
                root.setBackground(new KbTheme.CropDrawable(bmp,
                        KbTheme.dimPercent(sp.getInt("bg_dim", 1))));
            } else {
                root.setBackgroundColor(Color.parseColor(C_BG));
            }
        }
    }

    private int kc(String hex) {
        int col = Color.parseColor(hex);
        if (imgOn) {
            return KbTheme.withAlpha(col, 210);
        }
        return col;
    }

    @Override
    public void onUpdateSelection(int oldSelStart, int oldSelEnd, int newSelStart, int newSelEnd,
                                  int candidatesStart, int candidatesEnd) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd,
                candidatesStart, candidatesEnd);
        refreshSuggestions();
    }

    private boolean smartBarOn() {
        return getSharedPreferences("desh_settings", MODE_PRIVATE).getBoolean("smart_bar", true);
    }

    private boolean autoCorrectOn() {
        return getSharedPreferences("desh_settings", MODE_PRIVATE).getBoolean("autocorrect", true);
    }

    private boolean textMode() {
        return (mode == EN || mode == BN) && !trOn && !voiceBar && !clipOpen;
    }

    private String enterLabel() {
        if (enterAction == EditorInfo.IME_ACTION_SEARCH) {
            return "\uD83D\uDD0D";
        }
        if (enterAction == EditorInfo.IME_ACTION_SEND) {
            return "\u27A4";
        }
        return "\u21B5";
    }

    private String beforeText() {
        try {
            InputConnection ic = getCurrentInputConnection();
            if (ic == null) {
                return "";
            }
            CharSequence b = ic.getTextBeforeCursor(40, 0);
            return b == null ? "" : b.toString();
        } catch (Throwable e) {
            return "";
        }
    }

    private String wordBeforeCursor(InputConnection ic) {
        CharSequence b = ic.getTextBeforeCursor(32, 0);
        if (b == null) {
            return "";
        }
        int i = b.length();
        int stop = Math.max(0, i - 24);
        while (i > stop) {
            char c = b.charAt(i - 1);
            boolean ok;
            if (mode == BN) {
                ok = c >= '\u0980' && c <= '\u09FF' && c != '\u0964' && c != '\u0965';
            } else {
                ok = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
                        || (c == '\'' && i - 1 > 0 && Character.isLetter(b.charAt(i - 2)));
            }
            if (!ok) {
                break;
            }
            i--;
        }
        return b.subSequence(i, b.length()).toString();
    }

    private void swapTopBar() {
        if (root != null && !clipOpen && !voiceBar && !trOn && root.getChildCount() > 0) {
            root.removeViewAt(0);
            root.addView(topBar(), 0);
        }
    }

    private int tint(int alpha) {
        return Color.argb(alpha, Color.red(cTxt), Color.green(cTxt), Color.blue(cTxt));
    }

    private android.graphics.drawable.Drawable softBg(int normalAlpha, int radiusDp) {
        StateListDrawable s = new StateListDrawable();
        GradientDrawable p = new GradientDrawable();
        p.setColor(tint(70));
        p.setCornerRadius(dp(radiusDp));
        GradientDrawable n = new GradientDrawable();
        n.setColor(tint(normalAlpha));
        n.setCornerRadius(dp(radiusDp));
        s.addState(new int[]{android.R.attr.state_pressed}, p);
        s.addState(new int[]{}, n);
        return s;
    }

    private View smartBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(46)));
        for (int i = 0; i < 3; i++) {
            slotViews[i] = null;
        }
        dividerViews[0] = null;
        dividerViews[1] = null;
        bar.addView(menuButton());

        boolean slots = (mode == EN || mode == BN) && !menuOpen;
        if (slots) {
            if (sugs.length != 3) {
                sugs = defaultSugs();
                sugTyped = "";
            }
            boolean emptySugs = true;
            for (int i = 0; i < 3; i++) {
                if (sugs[i] != null && sugs[i].length() > 0) {
                    emptySugs = false;
                    break;
                }
            }
            if (emptySugs) {
                bar.addView(makeClipBtn());
                View sp = new View(this);
                sp.setLayoutParams(new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
                bar.addView(sp);
                bar.addView(makeLogo());
        bar.addView(makeTopMic());
                slotViews[0] = null;
                slotViews[1] = null;
                slotViews[2] = null;
                dividerViews[0] = null;
                dividerViews[1] = null;
            } else {
                for (int i = 0; i < 3; i++) {
                    if (i > 0) {
                        View dv = divider();
                        dividerViews[i - 1] = dv;
                        bar.addView(dv);
                    }
                    bar.addView(makeSlot(i));
                }
                applySlotStyle();
            }
        } else {
            addTray(bar, mode == EN || mode == BN);
        }

        if (slots) {
            bar.post(new Runnable() {
                @Override
                public void run() {
                    refreshSuggestions();
                }
            });
        }
        return bar;
    }

    private View menuButton() {
        FrameLayout f = new FrameLayout(this);
        f.setClickable(true);
        f.setBackground(softBg(menuOpen ? 40 : 0, 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(42), dp(38));
        lp.setMargins(dp(4), dp(4), dp(2), dp(4));
        f.setLayoutParams(lp);
        GridGlyph g = new GridGlyph(this, menuOpen ? Color.parseColor(C_ACCENT) : cTxt);
        f.addView(g, new FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER));
        f.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                keyFeedback(v, "<TAP>");
                menuOpen = !menuOpen;
                menuCtx = menuOpen ? beforeText() : "";
                swapTopBar();
                if (!menuOpen) {
                    refreshSuggestions();
                }
            }
        });
        return f;
    }

    private View divider() {
        View d = new View(this);
        d.setBackgroundColor(tint(60));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(1), dp(22));
        d.setLayoutParams(lp);
        return d;
    }

    private View makeSlot(final int i) {
        TextView t = new TextView(this);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setGravity(Gravity.CENTER);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        t.setPadding(dp(4), 0, dp(4), 0);
        t.setTextColor(cTxt);
        if (imgOn) {
            t.setShadowLayer(4f, 0f, 1.5f, Color.argb(200, 0, 0, 0));
        }
        if (Build.VERSION.SDK_INT >= 26) {
            t.setAutoSizeTextTypeUniformWithConfiguration(11, 16, 1, TypedValue.COMPLEX_UNIT_SP);
        }
        if (i == 1) {
            t.setTypeface(null, Typeface.BOLD);
        }
        t.setBackground(softBg(0, 12));
        t.setText(i < sugs.length ? sugs[i] : "");
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(36), 1f);
        lp.setMargins(dp(3), 0, dp(3), 0);
        t.setLayoutParams(lp);
        t.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (i >= sugs.length || sugs[i].length() == 0) {
                    return;
                }
                keyFeedback(v, "<TAP>");
                applySuggestion(i);
            }
        });
        slotViews[i] = t;
        return t;
    }

    private void addTray(LinearLayout bar, boolean withClose) {
        View emptySlot = new View(this);
        emptySlot.setLayoutParams(new LinearLayout.LayoutParams(
                0, dp(36), 1f));
        bar.addView(emptySlot);

        bar.addView(makeLogo());
        bar.addView(makeTopMic());
        if (withClose) {
            bar.addView(trayItem("\u2715", 0.45f, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    menuOpen = false;
                    swapTopBar();
                    refreshSuggestions();
                }
            }));
        }
    }

    private View trayItem(String label, float weight, View.OnClickListener click) {
        TextView t = new TextView(this);
        t.setText(label);
        t.setSingleLine(true);
        t.setGravity(Gravity.CENTER);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        t.setTextColor(cTxt);
        t.setBackground(softBg(28, 12));
        if (imgOn) {
            t.setShadowLayer(4f, 0f, 1.5f, Color.argb(200, 0, 0, 0));
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(36), weight);
        lp.setMargins(dp(3), 0, dp(3), 0);
        t.setLayoutParams(lp);
        t.setOnClickListener(click);
        return t;
    }

    private void updateSlots(boolean animate) {
        for (int i = 0; i < 3; i++) {
            TextView t = slotViews[i];
            if (t == null) {
                continue;
            }
            String s = i < sugs.length ? sugs[i] : "";
            if (!s.contentEquals(t.getText())) {
                t.setText(s);
                if (animate) {
                    t.setAlpha(0.4f);
                    t.animate().alpha(1f).setDuration(140).start();
                }
            }
        }
        applySlotStyle();
    }

    private void applySlotStyle() {
        boolean[] has = new boolean[3];
        for (int i = 0; i < 3; i++) {
            has[i] = i < sugs.length && sugs[i] != null && sugs[i].length() > 0;
        }
        for (int i = 0; i < 2; i++) {
            if (dividerViews[i] != null) {
                dividerViews[i].setVisibility((has[i] && has[i + 1]) ? View.VISIBLE : View.INVISIBLE);
            }
        }
        if (slotViews[1] != null) {
            slotViews[1].setBackground(softBg(has[1] ? 30 : 0, 12));
        }
    }

    private void refreshSuggestions() {
        if (swiping || !textMode()) {
            return;
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) {
            return;
        }
        try {
            if (menuOpen && !beforeText().equals(menuCtx)) {
                menuOpen = false;
                swapTopBar();
            }
            CharSequence after = ic.getTextAfterCursor(1, 0);
            boolean mid = after != null && after.length() > 0 && Character.isLetter(after.charAt(0));
            String typed = mid ? "" : wordBeforeCursor(ic);
            String[] ns = typed.length() > 0 ? buildTyped(typed) : buildNext(ic);
            boolean wasEmpty = sugs.length == 0 || (sugs[0].length() == 0 && sugs[1].length() == 0 && sugs[2].length() == 0);
            boolean nowEmpty = ns[0].length() == 0 && ns[1].length() == 0 && ns[2].length() == 0;
            if (!java.util.Arrays.equals(ns, sugs) || !typed.equals(sugTyped)) {
                sugs = ns;
                sugTyped = typed;
                if (wasEmpty != nowEmpty && (mode == EN || mode == BN) && !menuOpen) {
                    swapTopBar();
                } else {
                    updateSlots(true);
                }
            }
        } catch (Throwable e) {
        }
    }

    private String pick(String[] a, int i) {
        return i < a.length ? a[i] : "";
    }

    private String[] buildTyped(String typed) {
        boolean bn = (mode == BN);
        String[][] c = WordList.candidates(typed, bn, autoCorrectOn());
        String[] strong = c[0];
        String[] weak = c[1];
        boolean known = WordList.isKnown(typed, bn);
        String left;
        String center;
        String right;
        if (known) {
            String[] all = new String[strong.length + weak.length];
            System.arraycopy(strong, 0, all, 0, strong.length);
            System.arraycopy(weak, 0, all, strong.length, weak.length);
            center = typed;
            left = pick(all, 0);
            right = pick(all, 1);
        } else if (strong.length > 0) {
            center = strong[0];
            left = typed;
            right = strong.length > 1 ? strong[1] : pick(weak, 0);
        } else {
            center = typed;
            left = pick(weak, 0);
            right = pick(weak, 1);
        }
        return new String[]{left, center, right};
    }

    private String[] buildNext(InputConnection ic) {
        CharSequence b = ic.getTextBeforeCursor(60, 0);
        String t = b == null ? "" : b.toString();
        int end = t.length();
        while (end > 0 && Character.isWhitespace(t.charAt(end - 1))) {
            end--;
        }
        boolean start = end == 0 || (t.length() > 0 && t.charAt(t.length() - 1) == '\n')
                || ".?!\u0964".indexOf(t.charAt(end - 1)) >= 0;
        String prev = "";
        if (!start) {
            int i = end;
            while (i > 0) {
                char c = t.charAt(i - 1);
                int ty = Character.getType(c);
                boolean ok = Character.isLetter(c) || c == '\''
                        || ty == Character.NON_SPACING_MARK || ty == Character.COMBINING_SPACING_MARK;
                if (!ok) {
                    break;
                }
                i--;
            }
            prev = t.substring(i, end);
        }
        String[] r = WordList.next(prev, mode == BN, start);
        return new String[]{r[1], r[0], r[2]};
    }

    private String[] defaultSugs() {
        return new String[]{"", "", ""};
    }

    private void applySuggestion(int i) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null || i >= sugs.length) {
            return;
        }
        String s = sugs[i];
        if (s == null || s.length() == 0) {
            return;
        }
        String typed = sugTyped;
        ic.beginBatchEdit();
        if (typed.length() > 0) {
            ic.deleteSurroundingText(typed.length(), 0);
        }
        ic.commitText(s + " ", 1);
        ic.endBatchEdit();
        lastOrig = null;
        lastFixed = null;
        refreshSuggestions();
    }

    private void autoCorrectBeforeSep(InputConnection ic) {
        lastOrig = null;
        lastFixed = null;
        if (mode != EN || trOn || !autoCorrectOn()) {
            return;
        }
        String w = wordBeforeCursor(ic);
        if (w.length() == 0 || w.equals(lastRejected)) {
            return;
        }
        CharSequence after = ic.getTextAfterCursor(1, 0);
        if (after != null && after.length() > 0 && Character.isLetter(after.charAt(0))) {
            return;
        }
        String fixed = WordList.autoCorrect(w);
        if (fixed == null) {
            return;
        }
        ic.beginBatchEdit();
        ic.deleteSurroundingText(w.length(), 0);
        ic.commitText(fixed, 1);
        ic.endBatchEdit();
        lastOrig = w;
        lastFixed = fixed;
    }

    private boolean undoAutoCorrect(InputConnection ic) {
        if (lastOrig == null || lastFixed == null) {
            return false;
        }
        String o = lastOrig;
        String f = lastFixed;
        lastOrig = null;
        lastFixed = null;
        CharSequence sel = ic.getSelectedText(0);
        if (sel != null && sel.length() > 0) {
            return false;
        }
        CharSequence b = ic.getTextBeforeCursor(f.length() + 1, 0);
        if (b == null || b.length() != f.length() + 1 || !b.toString().startsWith(f)) {
            return false;
        }
        ic.beginBatchEdit();
        ic.deleteSurroundingText(f.length() + 1, 0);
        ic.commitText(o, 1);
        ic.endBatchEdit();
        lastRejected = o;
        return true;
    }

    private void attachSpaceSwipe(View f) {
        final float step = dp(11);
        final float startDist = dp(10);
        f.setOnTouchListener(new View.OnTouchListener() {
            private float downX;
            private float anchorX;
            private boolean dragging;
            private TextView lab;

            @Override
            public boolean onTouch(View v, MotionEvent ev) {
                int a = ev.getActionMasked();
                if (a == MotionEvent.ACTION_DOWN) {
                    downX = ev.getX();
                    anchorX = downX;
                    dragging = false;
                    lab = null;
                    if (v instanceof FrameLayout && ((FrameLayout) v).getChildCount() > 0
                            && ((FrameLayout) v).getChildAt(0) instanceof TextView) {
                        lab = (TextView) ((FrameLayout) v).getChildAt(0);
                    }
                    v.setPressed(true);
                    if (v.getParent() != null) {
                        v.getParent().requestDisallowInterceptTouchEvent(true);
                    }
                    return true;
                }
                if (a == MotionEvent.ACTION_MOVE) {
                    float x = ev.getX();
                    if (!dragging && Math.abs(x - downX) > startDist) {
                        dragging = true;
                        swiping = true;
                        anchorX = x;
                        if (lab != null) {
                            lab.setText("\u25C0   \u25B6");
                        }
                    }
                    if (dragging) {
                        while (x - anchorX >= step) {
                            moveCursor(v, 1);
                            anchorX += step;
                        }
                        while (anchorX - x >= step) {
                            moveCursor(v, -1);
                            anchorX -= step;
                        }
                    }
                    return true;
                }
                if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                    v.setPressed(false);
                    boolean wasDrag = dragging;
                    dragging = false;
                    if (wasDrag) {
                        swiping = false;
                        if (lab != null) {
                            lab.setText(labelOf("<SPACE>"));
                        }
                        refreshSuggestions();
                    } else if (a == MotionEvent.ACTION_UP) {
                        keyFeedback(v, "<SPACE>");
                        handleKey("<SPACE>");
                    }
                    return true;
                }
                return false;
            }
        });
    }

    private void moveCursor(View v, int dir) {
        sendDownUpKeyEvents(dir > 0 ? KeyEvent.KEYCODE_DPAD_RIGHT : KeyEvent.KEYCODE_DPAD_LEFT);
        if (getSharedPreferences("desh_settings", MODE_PRIVATE).getBoolean("vibrate", true)) {
            v.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP,
                    android.view.HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING);
        }
    }

    private float heightScale() {
        int h = getSharedPreferences("desh_settings", MODE_PRIVATE).getInt("height", 1);
        if (h == 0) {
            return 0.85f;
        }
        if (h == 2) {
            return 1.15f;
        }
        return 1f;
    }

    private void keyFeedback(View v, String key) {
        android.content.SharedPreferences sp = getSharedPreferences("desh_settings", MODE_PRIVATE);
        if (sp.getBoolean("vibrate", true)) {
            v.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP,
                    android.view.HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING);
        }
        if (sp.getBoolean("sound", false)) {
            AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
            if (am != null) {
                int fx = AudioManager.FX_KEYPRESS_STANDARD;
                if (key.equals("<SPACE>")) {
                    fx = AudioManager.FX_KEYPRESS_SPACEBAR;
                } else if (key.equals("<DEL>")) {
                    fx = AudioManager.FX_KEYPRESS_DELETE;
                } else if (key.equals("<ENTER>")) {
                    fx = AudioManager.FX_KEYPRESS_RETURN;
                }
                am.playSoundEffect(fx);
            }
        }
    }

    private int dp(int v) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }
}
