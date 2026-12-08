package com.rashadooz.board;

import android.content.Context;
import java.util.*;
import org.json.*;

// Suggestions only, never autocorrect. Learned words stay on this device
class Words {
    private static final String BUILT_IN = "auto bool break case catch char class const continue "
            + "def default delete double elif else enum except export extends false float for from "
            + "function if import include int let long namespace new nullptr print printf private "
            + "public return sizeof static std string struct switch template this throw true try "
            + "typedef undefined unsigned using vector virtual void while yield async await";
    private static Map<String, Integer> learned;

    static boolean part(char c) {
        return Character.isLetterOrDigit(c) || c == '_'
                || Character.getType(c) == Character.NON_SPACING_MARK;
    }

    private static Map<String, Integer> load(Context c) {
        if (learned != null) return learned;
        learned = new HashMap<>();
        try {
            JSONObject o = new JSONObject(Clips.prefs(c).getString("words", "{}"));
            for (Iterator<String> i = o.keys(); i.hasNext(); ) {
                String word = i.next();
                learned.put(word, o.getInt(word));
            }
        } catch (JSONException ignored) { }
        return learned;
    }

    static void learn(Context c, String word) {
        if (word.length() < 3 || word.length() > 30 || Character.isDigit(word.charAt(0))) return;
        Map<String, Integer> map = load(c);
        if (map.size() >= 1000 && !map.containsKey(word)) map.values().removeIf(n -> n < 2);
        if (map.size() >= 1000 && !map.containsKey(word)) return;
        map.merge(word, 1, Integer::sum);
        Clips.prefs(c).edit().putString("words", new JSONObject(map).toString()).apply();
    }

    static List<String> match(Context c, String prefix) {
        List<String> found = new ArrayList<>();
        if (prefix.isEmpty()) return found;
        Map<String, Integer> map = load(c);
        for (String w : map.keySet())
            if (w.startsWith(prefix) && !w.equals(prefix)) found.add(w);
        found.sort((x, y) -> map.get(y) - map.get(x));
        for (String w : BUILT_IN.split(" "))
            if (w.startsWith(prefix) && !w.equals(prefix) && !found.contains(w)) found.add(w);
        return found.size() > 3 ? found.subList(0, 3) : found;
    }

    static void clear(Context c) {
        learned = null;
        Clips.prefs(c).edit().remove("words").apply();
    }
}
