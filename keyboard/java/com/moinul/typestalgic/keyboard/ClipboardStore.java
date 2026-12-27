package com.moinul.typestalgic.keyboard;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Local-only clipboard history (max 20, pinned items kept first).
 * Stored in the app's private preferences — never sent anywhere.
 */
public final class ClipboardStore {
    private static final String PREF = "typestalgic_clipboard";
    private static final String KEY = "items";
    public static final int MAX_ITEMS = 20;
    private static final int MAX_CHARS = 2000;

    public static final class Item {
        public String text;
        public boolean pinned;
        public long time;

        Item(String text, boolean pinned, long time) {
            this.text = text; this.pinned = pinned; this.time = time;
        }
    }

    private ClipboardStore() {}

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public static synchronized List<Item> load(Context c) {
        List<Item> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(sp(c).getString(KEY, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                out.add(new Item(o.optString("t"), o.optBoolean("p"), o.optLong("ts")));
            }
        } catch (JSONException ignored) {}
        return out;
    }

    private static synchronized void save(Context c, List<Item> items) {
        JSONArray arr = new JSONArray();
        try {
            for (Item it : items) {
                JSONObject o = new JSONObject();
                o.put("t", it.text);
                o.put("p", it.pinned);
                o.put("ts", it.time);
                arr.put(o);
            }
        } catch (JSONException ignored) {}
        sp(c).edit().putString(KEY, arr.toString()).apply();
    }

    /** Add a copied text (dedupes, newest first, pinned survive trimming). */
    public static synchronized void add(Context c, String text) {
        if (text == null) return;
        String t = text.trim();
        if (t.isEmpty()) return;
        if (t.length() > MAX_CHARS) t = t.substring(0, MAX_CHARS);
        List<Item> items = load(c);
        boolean wasPinned = false;
        for (int i = items.size() - 1; i >= 0; i--) {
            if (items.get(i).text.equals(t)) {
                wasPinned = items.get(i).pinned;
                items.remove(i);
            }
        }
        items.add(0, new Item(t, wasPinned, System.currentTimeMillis()));
        // Trim unpinned beyond the cap.
        int unpinned = 0;
        for (int i = items.size() - 1; i >= 0; i--) {
            if (!items.get(i).pinned) {
                unpinned++;
                if (unpinned > MAX_ITEMS) items.remove(i);
            }
        }
        save(c, items);
    }

    public static synchronized void togglePin(Context c, int index) {
        List<Item> items = load(c);
        if (index < 0 || index >= items.size()) return;
        items.get(index).pinned = !items.get(index).pinned;
        save(c, items);
    }

    public static synchronized void remove(Context c, int index) {
        List<Item> items = load(c);
        if (index < 0 || index >= items.size()) return;
        items.remove(index);
        save(c, items);
    }

    /** Clear everything except pinned items. */
    public static synchronized void clearUnpinned(Context c) {
        List<Item> items = load(c);
        List<Item> keep = new ArrayList<>();
        for (Item it : items) if (it.pinned) keep.add(it);
        save(c, keep);
    }
}
