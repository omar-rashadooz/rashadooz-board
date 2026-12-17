package com.rashadooz.board;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import org.json.*;

// Clipboard history: stored only on this device, unpinned items expire after 72 hours
class Clips {
    private static final long LIFE = 72L * 60 * 60 * 1000;

    static class Item {
        String text;
        long time;
        boolean pinned;
        Item(String text, long time, boolean pinned) {
            this.text = text;
            this.time = time;
            this.pinned = pinned;
        }
    }

    private static boolean migrated;

    static SharedPreferences prefs(Context c) {
        SharedPreferences p = c.getSharedPreferences("board", Context.MODE_PRIVATE);
        if (!migrated) {
            migrated = true;
            // Older builds used the key "pairs" for two different things, which crashed the app.
            // Move the old value to the key that matches its type
            Object old = p.getAll().get("pairs");
            if (old != null) {
                SharedPreferences.Editor e = p.edit().remove("pairs");
                if (old instanceof String) e.putString("bigrams", (String) old);
                else if (old instanceof Boolean) e.putBoolean("autopair", (Boolean) old);
                e.apply();
            }
        }
        return p;
    }

    static ArrayList<Item> load(Context c) {
        ArrayList<Item> list = new ArrayList<>();
        boolean expired = false;
        try {
            JSONArray a = new JSONArray(prefs(c).getString("clips", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                Item item = new Item(o.getString("t"), o.getLong("time"), o.getBoolean("p"));
                if (item.pinned || System.currentTimeMillis() - item.time < LIFE) list.add(item);
                else expired = true;
            }
        } catch (JSONException ignored) { }
        if (expired) save(c, list);
        return list;
    }

    private static void save(Context c, ArrayList<Item> list) {
        JSONArray a = new JSONArray();
        int unpinned = 0;
        try {
            for (Item i : list) {
                if (!i.pinned && ++unpinned > 30) continue;
                a.put(new JSONObject().put("t", i.text).put("time", i.time).put("p", i.pinned));
            }
        } catch (JSONException ignored) { }
        prefs(c).edit().putString("clips", a.toString()).apply();
    }

    static void add(Context c, String text, boolean fresh) {
        if (text.isEmpty() || text.length() > 20000) return;
        // Don't bring back a deleted or expired clip just because it is still on the clipboard
        if (!fresh && prefs(c).getInt("last", 0) == text.hashCode()) return;
        prefs(c).edit().putInt("last", text.hashCode()).apply();
        ArrayList<Item> list = load(c);
        boolean pinned = prefs(c).getBoolean("autopin", false);
        for (int i = list.size() - 1; i >= 0; i--)
            if (list.get(i).text.equals(text)) pinned |= list.remove(i).pinned;
        list.add(0, new Item(text, System.currentTimeMillis(), pinned));
        save(c, list);
    }

    static void pin(Context c, String text) {
        ArrayList<Item> list = load(c);
        for (Item i : list)
            if (i.text.equals(text)) {
                i.pinned = !i.pinned;
                i.time = System.currentTimeMillis();
            }
        save(c, list);
    }

    static void remove(Context c, String text) {
        ArrayList<Item> list = load(c);
        list.removeIf(i -> i.text.equals(text));
        save(c, list);
    }

    static void clearUnpinned(Context c) {
        ArrayList<Item> list = load(c);
        list.removeIf(i -> !i.pinned);
        save(c, list);
    }
}
