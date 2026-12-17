package com.rashadooz.board;

import android.content.Context;
import java.io.*;
import java.util.*;
import org.json.*;

// Suggestions only, never autocorrect. Learned words stay on this device.
// Order: your learned words, code keywords, then the 5000 most common words of the language
class Words {
    private static final String BUILT_IN = "auto bool break case catch char class const continue "
            + "def default delete double elif else enum except export extends false float for from "
            + "function if import include int let long namespace new nullptr print printf private "
            + "public return sizeof static std string struct switch template this throw true try "
            + "typedef undefined unsigned using vector virtual void while yield async await";
    private static Map<String, Integer> learned;
    private static String[] english, arabic;
    private static Map<String, Map<String, Integer>> pairs; // previous word -> next words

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

    private static void save(Context c) {
        Clips.prefs(c).edit().putString("words", new JSONObject(load(c)).toString()).apply();
    }

    private static String[] dictionary(Context c, boolean arabicWord) {
        if (arabicWord ? arabic != null : english != null) return arabicWord ? arabic : english;
        ArrayList<String> list = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                c.getAssets().open(arabicWord ? "words_ar.txt" : "words_en.txt"), "UTF-8"))) {
            for (String line; (line = r.readLine()) != null; ) list.add(line);
        } catch (IOException ignored) { }
        String[] result = list.toArray(new String[0]);
        if (arabicWord) arabic = result;
        else english = result;
        return result;
    }

    static void learn(Context c, String word) {
        if (word.length() < 3 || word.length() > 30 || Character.isDigit(word.charAt(0))) return;
        Map<String, Integer> map = load(c);
        if (map.size() >= 1000 && !map.containsKey(word)) map.values().removeIf(n -> n < 2);
        if (map.size() >= 1000 && !map.containsKey(word)) return;
        map.merge(word, 1, Integer::sum);
        save(c);
    }

    // For the settings screen: {word, count}, most used first
    static List<String[]> all(Context c) {
        Map<String, Integer> map = load(c);
        List<String[]> list = new ArrayList<>();
        for (Map.Entry<String, Integer> e : map.entrySet())
            list.add(new String[]{e.getKey(), String.valueOf(e.getValue())});
        list.sort((x, y) -> Integer.parseInt(y[1]) - Integer.parseInt(x[1]));
        return list;
    }

    static boolean add(Context c, String word) {
        word = word.trim();
        if (word.isEmpty() || word.length() > 30 || word.matches(".*\\s.*")) return false;
        load(c).merge(word, 3, Integer::sum);
        save(c);
        return true;
    }

    static void remove(Context c, String word) {
        load(c).remove(word);
        save(c);
        String low = word.toLowerCase(Locale.ROOT);
        Map<String, Map<String, Integer>> p = pairMap(c);
        p.remove(low);
        for (Map<String, Integer> next : p.values()) next.remove(low);
        p.values().removeIf(Map::isEmpty);
        savePairs(c);
    }

    // The learned word that matches a suggestion, or null for a built-in one
    static String find(Context c, String shown) {
        for (String key : load(c).keySet()) if (key.equalsIgnoreCase(shown)) return key;
        return null;
    }

    private static Map<String, Map<String, Integer>> pairMap(Context c) {
        if (pairs != null) return pairs;
        pairs = new HashMap<>();
        try {
            JSONObject o = new JSONObject(Clips.prefs(c).getString("bigrams", "{}"));
            for (Iterator<String> i = o.keys(); i.hasNext(); ) {
                String prev = i.next();
                JSONObject inner = o.getJSONObject(prev);
                Map<String, Integer> m = new HashMap<>();
                for (Iterator<String> j = inner.keys(); j.hasNext(); ) {
                    String next = j.next();
                    m.put(next, inner.getInt(next));
                }
                pairs.put(prev, m);
            }
        } catch (JSONException ignored) { }
        return pairs;
    }

    private static void savePairs(Context c) {
        Clips.prefs(c).edit().putString("bigrams", new JSONObject(pairMap(c)).toString()).apply();
    }

    // The last word of the text, only if the text ends with a space or new line
    static String lastWord(String text) {
        int end = text.length();
        while (end > 0 && Character.isWhitespace(text.charAt(end - 1))) end--;
        if (end == text.length()) return "";
        int start = end;
        while (start > 0 && part(text.charAt(start - 1))) start--;
        return text.substring(start, end).toLowerCase(Locale.ROOT);
    }

    // Remember that "next" followed "prev", so the order you write in is learned
    static void pair(Context c, String prev, String next) {
        next = next.toLowerCase(Locale.ROOT);
        if (prev.length() < 2 || next.length() < 2 || next.length() > 30
                || Character.isDigit(next.charAt(0))) return;
        Map<String, Map<String, Integer>> p = pairMap(c);
        if (p.size() >= 800 && !p.containsKey(prev)) return;
        Map<String, Integer> m = p.computeIfAbsent(prev, k -> new HashMap<>());
        m.merge(next, 1, Integer::sum);
        if (m.size() > 8) {
            String weakest = null;
            for (Map.Entry<String, Integer> e : m.entrySet())
                if (weakest == null || e.getValue() < m.get(weakest)) weakest = e.getKey();
            m.remove(weakest);
        }
        savePairs(c);
    }

    static List<String> next(Context c, String prev) {
        List<String> found = new ArrayList<>();
        Map<String, Integer> m = prev.isEmpty() ? null : pairMap(c).get(prev);
        if (m == null) return found;
        found.addAll(m.keySet());
        found.sort((x, y) -> m.get(y) - m.get(x));
        return found.size() > 3 ? found.subList(0, 3) : found;
    }

    static boolean rename(Context c, String old, String fresh) {
        Integer n = load(c).get(old);
        if (n == null || !add(c, fresh)) return false;
        if (!old.equals(fresh.trim())) load(c).remove(old);
        load(c).put(fresh.trim(), n);
        save(c);
        return true;
    }

    static List<String> match(Context c, String prefix) {
        List<String> found = new ArrayList<>();
        if (prefix.isEmpty()) return found;
        String low = prefix.toLowerCase(Locale.ROOT);
        boolean capital = Character.isUpperCase(prefix.charAt(0));
        Map<String, Integer> map = load(c);
        List<String> mine = new ArrayList<>();
        for (String w : map.keySet())
            if (w.toLowerCase(Locale.ROOT).startsWith(low) && !w.equals(prefix)) mine.add(w);
        mine.sort((x, y) -> map.get(y) - map.get(x));
        for (String w : mine) if (found.size() < 3) found.add(w);
        for (String w : BUILT_IN.split(" "))
            if (found.size() < 3 && w.startsWith(low) && !w.equals(prefix) && !found.contains(w)) found.add(w);
        boolean arabicWord = Character.UnicodeBlock.of(prefix.charAt(0)) == Character.UnicodeBlock.ARABIC;
        if (found.size() < 3)
            for (String w : dictionary(c, arabicWord)) {
                if (!w.startsWith(low) || w.equals(low)) continue;
                String shown = capital ? Character.toUpperCase(w.charAt(0)) + w.substring(1) : w;
                if (!found.contains(shown)) found.add(shown);
                if (found.size() == 3) break;
            }
        return found;
    }

    static void clear(Context c) {
        learned = null;
        pairs = null;
        Clips.prefs(c).edit().remove("words").remove("bigrams").apply();
    }
}
