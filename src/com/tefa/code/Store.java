package com.tefa.code;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * TEFA CODE - local history storage (SharedPreferences + JSON).
 */
public final class Store {

    private static final String PREF = "tefa_store";
    private static final String KEY = "items";
    private static final int MAX = 100;

    public static class Item {
        public final String title;
        public final String payload;
        public final long time;

        public Item(String title, String payload, long time) {
            this.title = title == null ? "" : title;
            this.payload = payload == null ? "" : payload;
            this.time = time;
        }
    }

    private Store() {
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public static List<Item> all(Context c) {
        List<Item> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(prefs(c).getString(KEY, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                out.add(new Item(o.optString("title"), o.optString("payload"), o.optLong("time")));
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    public static void add(Context c, String title, String payload) {
        List<Item> items = all(c);
        items.add(0, new Item(title, payload, System.currentTimeMillis()));
        while (items.size() > MAX) {
            items.remove(items.size() - 1);
        }
        save(c, items);
    }

    public static void remove(Context c, int index) {
        List<Item> items = all(c);
        if (index >= 0 && index < items.size()) {
            items.remove(index);
            save(c, items);
        }
    }

    public static void clear(Context c) {
        prefs(c).edit().putString(KEY, "[]").apply();
    }

    private static void save(Context c, List<Item> items) {
        JSONArray arr = new JSONArray();
        try {
            for (Item it : items) {
                JSONObject o = new JSONObject();
                o.put("title", it.title);
                o.put("payload", it.payload);
                o.put("time", it.time);
                arr.put(o);
            }
        } catch (Exception ignored) {
        }
        prefs(c).edit().putString(KEY, arr.toString()).apply();
    }
}
