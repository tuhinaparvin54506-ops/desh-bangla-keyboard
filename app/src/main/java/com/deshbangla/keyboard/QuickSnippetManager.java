// File: app/src/main/java/com/deshbangla/keyboard/QuickSnippetManager.java
package com.deshbangla.keyboard;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Locale;

final class QuickSnippetManager {

    private static final String PREF_NAME = "desh_snippets";
    private static final String KEY_ITEMS = "items_json";

    static final class SnippetItem {
        final String trigger;
        final String expansion;

        SnippetItem(String trigger, String expansion) {
            this.trigger = trigger;
            this.expansion = expansion;
        }
    }

    private QuickSnippetManager() {
    }

    static ArrayList<SnippetItem> loadAll(Context context) {
        ArrayList<SnippetItem> out = new ArrayList<SnippetItem>();
        try {
            SharedPreferences sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            String raw = sp.getString(KEY_ITEMS, "");
            if (raw != null && raw.trim().length() > 0) {
                JSONArray arr = new JSONArray(raw);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject obj = arr.optJSONObject(i);
                    if (obj == null) {
                        continue;
                    }
                    String trig = obj.optString("trigger", "").trim();
                    String exp = obj.optString("expansion", "");
                    if (!trig.isEmpty() && !exp.trim().isEmpty()) {
                        out.add(new SnippetItem(trig, exp));
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    static boolean saveSnippet(Context context, String rawTrigger, String rawExpansion) {
        if (context == null || rawTrigger == null || rawExpansion == null) {
            return false;
        }
        String trig = normalizeTrigger(rawTrigger);
        String exp = rawExpansion.trim();
        if (trig.isEmpty() || exp.isEmpty()) {
            return false;
        }
        ArrayList<SnippetItem> list = loadAll(context);
        for (int i = list.size() - 1; i >= 0; i--) {
            if (normalizeTrigger(list.get(i).trigger).equals(trig)) {
                list.remove(i);
            }
        }
        list.add(0, new SnippetItem(trig, exp));
        writeAll(context, list);
        return true;
    }

    static void deleteSnippet(Context context, String trigger) {
        if (context == null || trigger == null) {
            return;
        }
        String target = normalizeTrigger(trigger);
        ArrayList<SnippetItem> list = loadAll(context);
        for (int i = list.size() - 1; i >= 0; i--) {
            if (normalizeTrigger(list.get(i).trigger).equals(target)) {
                list.remove(i);
            }
        }
        writeAll(context, list);
    }

    static String matchExpansion(Context context, String tokenBeforeCursor) {
        if (context == null || tokenBeforeCursor == null || tokenBeforeCursor.isEmpty()) {
            return null;
        }
        String candidate = normalizeTrigger(tokenBeforeCursor);
        if (candidate.isEmpty()) {
            return null;
        }
        ArrayList<SnippetItem> list = loadAll(context);
        for (int i = 0; i < list.size(); i++) {
            SnippetItem item = list.get(i);
            if (normalizeTrigger(item.trigger).equals(candidate)) {
                return item.expansion;
            }
        }
        return null;
    }

    static String normalizeTrigger(String s) {
        if (s == null) {
            return "";
        }
        return s.trim().toLowerCase(Locale.ROOT);
    }

    private static void writeAll(Context context, ArrayList<SnippetItem> list) {
        try {
            JSONArray arr = new JSONArray();
            for (int i = 0; i < list.size(); i++) {
                SnippetItem item = list.get(i);
                JSONObject obj = new JSONObject();
                obj.put("trigger", item.trigger);
                obj.put("expansion", item.expansion);
                arr.put(obj);
            }
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_ITEMS, arr.toString())
                    .apply();
        } catch (Throwable ignored) {
        }
    }
}
