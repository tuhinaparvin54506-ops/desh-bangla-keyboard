package com.deshbangla.keyboard;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.Normalizer;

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
}
