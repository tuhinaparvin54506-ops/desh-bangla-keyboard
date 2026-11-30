package com.deshbangla.keyboard;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import org.json.JSONArray;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.Normalizer;
import java.util.HashMap;

/**
 * বাংলা -> Banglish অনুবাদ ইন্টারনেটের মাধ্যমে করে।
 * ইন্টারনেট না থাকলে ফিচারটি চলে না (BanglaIME ব্যবহারকারীকে জানায়)।
 */
public final class OnlineTranslit {

    private OnlineTranslit() {
    }

    public interface Callback {
        /** online = রোমান অক্ষরে লেখা (পাওয়া না গেলে null) */
        void onResult(String online);

        void onError();
    }

    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public static boolean hasInternet(Context c) {
        try {
            ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) {
                return true;
            }
            if (Build.VERSION.SDK_INT >= 23) {
                Network n = cm.getActiveNetwork();
                if (n == null) {
                    return false;
                }
                NetworkCapabilities caps = cm.getNetworkCapabilities(n);
                return caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
            }
            NetworkInfo ni = cm.getActiveNetworkInfo();
            return ni != null && ni.isConnected();
        } catch (Throwable e) {
            // অনুমতি না থাকলে আন্দাজে চালু ধরে নেয়; আসল অনুরোধ ব্যর্থ হলে ত্রুটি দেখাবে
            return true;
        }
    }

    public static void romanize(final String bangla, final Callback cb) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                String result = null;
                boolean ok = false;
                HttpURLConnection con = null;
                try {
                    String q = bangla.length() > 1500 ? bangla.substring(0, 1500) : bangla;
                    URL url = new URL("https://translate.googleapis.com/translate_a/single"
                            + "?client=gtx&sl=bn&tl=en&dt=t&dt=rm&q=" + URLEncoder.encode(q, "UTF-8"));
                    con = (HttpURLConnection) url.openConnection();
                    con.setConnectTimeout(6000);
                    con.setReadTimeout(9000);
                    con.setRequestProperty("User-Agent", "Mozilla/5.0");
                    if (con.getResponseCode() == 200) {
                        InputStream in = con.getInputStream();
                        BufferedReader br = new BufferedReader(new InputStreamReader(in, "UTF-8"));
                        StringBuilder sb = new StringBuilder();
                        String line;
                        while ((line = br.readLine()) != null) {
                            sb.append(line);
                        }
                        br.close();
                        ok = true;
                        result = parse(sb.toString());
                    }
                } catch (Throwable e) {
                    ok = false;
                } finally {
                    if (con != null) {
                        con.disconnect();
                    }
                }
                final boolean fok = ok;
                final String fres = result;
                MAIN.post(new Runnable() {
                    @Override
                    public void run() {
                        if (fok) {
                            cb.onResult(fres);
                        } else {
                            cb.onError();
                        }
                    }
                });
            }
        }).start();
    }

    // উত্তর থেকে রোমান অক্ষরের অংশটা বের করে
    private static String parse(String json) {
        try {
            JSONArray root = new JSONArray(json);
            JSONArray sentences = root.getJSONArray(0);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < sentences.length(); i++) {
                JSONArray e = sentences.optJSONArray(i);
                if (e == null || !e.isNull(0)) {
                    continue;
                }
                String t = null;
                if (e.length() > 3 && !e.isNull(3)) {
                    t = e.optString(3, null);
                }
                if ((t == null || t.length() == 0) && e.length() > 2 && !e.isNull(2)) {
                    t = e.optString(2, null);
                }
                if (t != null && t.length() > 0) {
                    if (sb.length() > 0) {
                        sb.append(' ');
                    }
                    sb.append(t);
                }
            }
            if (sb.length() == 0) {
                return null;
            }
            return clean(sb.toString());
        } catch (Throwable e) {
            return null;
        }
    }

    // দাগ/ডায়াক্রিটিক সরিয়ে সহজ Banglish বানায় (āmi -> ami, bhālō -> bhalo)
    static String clean(String s) {
        s = s.replace("ś", "sh").replace("Ś", "Sh").replace("ṣ", "sh").replace("Ṣ", "Sh")
                .replace("ṅ", "ng").replace("ṁ", "ng").replace("ṃ", "ng").replace("ñ", "n")
                .replace("ṛ", "ri").replace("ṝ", "ri").replace("ḥ", "h");
        s = Normalizer.normalize(s, Normalizer.Form.NFD);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.getType(c) != Character.NON_SPACING_MARK) {
                sb.append(c);
            }
        }
        String r = sb.toString();
        // চ = "c", ছ = "ch" (রোমানাইজেশনে) -> চলতি Banglish: চ = "ch", ছ = "chh"
        r = r.replace("ch", "\u0001").replace("c", "ch").replace("\u0001", "chh");
        r = r.replace("Ch", "\u0002").replace("C", "Ch").replace("\u0002", "Chh");
        return r.trim();
    }

    // পরিচিত বাংলা শব্দ -> Banglish বানান (নির্ভুল বানানের জন্য)
    static final HashMap<String, String> COMMON = new HashMap<String, String>();

    static {
        String[] p = {
        "আমি", "ami", "তুমি", "tumi", "আপনি", "apni", "সে", "se",
        "আমরা", "amra", "তোমরা", "tomra", "তারা", "tara", "আমার", "amar",
        "তোমার", "tomar", "আপনার", "apnar", "তার", "tar", "আমাকে", "amake",
        "তোমাকে", "tomake", "আপনাকে", "apnake", "কি", "ki", "কী", "ki",
        "কেমন", "kemon", "কেন", "keno", "কোথায়", "kothay", "কখন", "kokhon",
        "কবে", "kobe", "কে", "ke", "কাকে", "kake", "এখন", "ekhon",
        "তখন", "tokhon", "আজ", "aj", "কাল", "kal", "আছি", "achi",
        "আছো", "acho", "আছেন", "achen", "আছে", "ache", "নেই", "nei",
        "না", "na", "হ্যাঁ", "hyan", "ঠিক", "thik", "ভালো", "bhalo",
        "ভাল", "bhalo", "খারাপ", "kharap", "খুব", "khub", "একটু", "ektu",
        "একটা", "ekta", "দুটো", "duto", "ধন্যবাদ", "dhonnobad", "বাংলা", "bangla",
        "ইংরেজি", "ingreji", "ভাই", "bhai", "বোন", "bon", "মা", "ma",
        "বাবা", "baba", "দাদা", "dada", "দিদি", "didi", "বন্ধু", "bondhu",
        "টাকা", "taka", "ফোন", "phone", "করছি", "korchi", "করছো", "korcho",
        "করছেন", "korchen", "করি", "kori", "করো", "koro", "করব", "korbo",
        "করবো", "korbo", "করেছি", "korechi", "যাচ্ছি", "jachchi", "যাবো", "jabo",
        "যাব", "jabo", "যাই", "jai", "আসছি", "aschi", "আসবো", "asbo",
        "আসো", "asho", "এসো", "esho", "বলো", "bolo", "বলছি", "bolchi",
        "বলব", "bolbo", "শোনো", "shono", "দেখো", "dekho", "দেখি", "dekhi",
        "খাবো", "khabo", "খেয়েছি", "kheyechi", "পারি", "pari", "পারো", "paro",
        "পারব", "parbo", "পারবো", "parbo", "পারছি", "parchi", "জানি", "jani",
        "জানো", "jano", "চাই", "chai", "চাও", "chao", "দাও", "dao",
        "নাও", "nao", "হবে", "hobe", "হয়", "hoy", "হয়েছে", "hoyeche",
        "হচ্ছে", "hochche", "থাকি", "thaki", "থাকো", "thako", "থাকবো", "thakbo",
        "আর", "ar", "আবার", "abar", "কিন্তু", "kintu", "তাই", "tai",
        "যদি", "jodi", "তাহলে", "tahole", "এবং", "ebong", "অথবা", "athoba",
        "এই", "ei", "ওই", "oi", "সেই", "sei", "এটা", "eta",
        "ওটা", "ota", "সেটা", "seta", "এখানে", "ekhane", "ওখানে", "okhane",
        "সেখানে", "sekhane", "সাথে", "sathe", "জন্য", "jonno", "থেকে", "theke",
        "পর", "por", "আগে", "age", "পরে", "pore", "সব", "sob",
        "সবাই", "sobai", "কিছু", "kichhu", "কিছুই", "kichhui", "অনেক", "onek",
        "নতুন", "notun", "পুরনো", "purono", "রাত", "rat", "দিন", "din",
        "সকাল", "sokal", "বিকাল", "bikal", "সন্ধ্যা", "sondhya", "নাম", "nam",
        "মানুষ", "manush", "ভালোবাসি", "bhalobashi", "ভালোবাসা", "bhalobasha", "সুন্দর", "sundor",
        "বাড়ি", "bari", "কাজ", "kaj", "পড়ি", "pori", "পড়ছি", "porchi",
        "লিখি", "likhi", "লিখছি", "likhchi", "ঘুম", "ghum", "অফিস", "office",
        "স্কুল", "school", "মোবাইল", "mobile",
        "করছ", "korcho", "বলছ", "bolcho", "যাচ্ছ", "jachcho", "আসছ", "ascho",
        "খাচ্ছ", "khachcho", "দেখছ", "dekhcho", "পড়ছ", "porcho", "লিখছ", "likhcho",
        "থাকছ", "thakcho", "চাইছ", "chaicho", "দিচ্ছ", "dichcho", "নিচ্ছ", "nichcho"
        };
        for (int i = 0; i + 1 < p.length; i += 2) {
            COMMON.put(p[i], p[i + 1]);
        }
    }

    // পরিচিত শব্দের বানান নিজস্ব তালিকা থেকে নেয়, বাকিটা ইন্টারনেটের উত্তর থেকে
    static String merge(String bn, String online) {
        String[] bw = bn.trim().split("\\s+");
        String[] ow = online.trim().split("\\s+");
        if (bw.length != ow.length) {
            return online;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < bw.length; i++) {
            String c = COMMON.get(bw[i]);
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(c != null ? c : ow[i]);
        }
        return sb.toString();
    }
}

/** মেনু আইকন: ২×২ গোল-কোণা বর্গ */
final class GridGlyph extends View {
    private final android.graphics.Paint p =
            new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    private final android.graphics.RectF r = new android.graphics.RectF();
    private final int color;

    GridGlyph(Context c, int color) {
        super(c);
        this.color = color;
    }

    @Override
    protected void onDraw(android.graphics.Canvas cv) {
        float s = Math.min(getWidth(), getHeight());
        float g = s * 0.14f;
        float q = (s - g) / 2f;
        p.setColor(color);
        p.setStyle(android.graphics.Paint.Style.STROKE);
        p.setStrokeWidth(s * 0.1f);
        for (int a = 0; a < 2; a++) {
            for (int b = 0; b < 2; b++) {
                float l = b * (q + g);
                float t = a * (q + g);
                r.set(l + s * 0.05f, t + s * 0.05f, l + q - s * 0.05f, t + q - s * 0.05f);
                cv.drawRoundRect(r, s * 0.12f, s * 0.12f, p);
            }
        }
    }
}
