package com.moinul.typestalgic.keyboard;

import android.content.Context;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Offline English suggestions from a bundled common-word list
 * (assets/words_en.txt, most frequent first). Suggestions only —
 * the keyboard never silently rewrites a word unless the user
 * turns autocorrect on in settings.
 */
public final class EnglishSuggest {
    private static List<String> words;
    private static Set<String> wordSet;

    private EnglishSuggest() {}

    public static synchronized void ensureLoaded(Context c) {
        if (words != null) return;
        words = new ArrayList<>();
        wordSet = new HashSet<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                c.getAssets().open("words_en.txt"), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                String w = line.trim().toLowerCase();
                if (!w.isEmpty() && wordSet.add(w)) words.add(w);
            }
        } catch (Exception ignored) {}
    }

    public static boolean isWord(Context c, String w) {
        ensureLoaded(c);
        return w != null && wordSet.contains(w.toLowerCase());
    }

    /**
     * Up to {@code max} suggestions for the word being typed:
     * prefix completions first (frequency order), then one-edit fixes.
     */
    public static List<String> suggest(Context c, String typed, int max) {
        ensureLoaded(c);
        List<String> out = new ArrayList<>();
        if (typed == null || typed.length() < 2) return out;
        String t = typed.toLowerCase();
        for (String w : words) {
            if (w.length() > t.length() && w.startsWith(t) && !out.contains(w)) {
                out.add(w);
                if (out.size() >= max) return out;
            }
        }
        if (!wordSet.contains(t)) {
            for (String w : words) {
                if (Math.abs(w.length() - t.length()) <= 1
                        && editDistanceAtMostOne(t, w) && !out.contains(w)) {
                    out.add(w);
                    if (out.size() >= max) break;
                }
            }
        }
        return out;
    }

    /** Best single correction, or null if the word looks fine. */
    public static String correction(Context c, String typed) {
        ensureLoaded(c);
        if (typed == null || typed.length() < 3) return null;
        String t = typed.toLowerCase();
        if (wordSet.contains(t)) return null;
        for (String w : words) {
            if (Math.abs(w.length() - t.length()) <= 1 && editDistanceAtMostOne(t, w)) {
                return w;
            }
        }
        return null;
    }

    static boolean editDistanceAtMostOne(String a, String b) {
        int la = a.length(), lb = b.length();
        if (Math.abs(la - lb) > 1) return false;
        int i = 0, j = 0, edits = 0;
        while (i < la && j < lb) {
            if (a.charAt(i) == b.charAt(j)) { i++; j++; continue; }
            if (++edits > 1) return false;
            if (la > lb) i++;
            else if (lb > la) j++;
            else {
                // substitution or adjacent transposition
                if (i + 1 < la && j + 1 < lb
                        && a.charAt(i) == b.charAt(j + 1)
                        && a.charAt(i + 1) == b.charAt(j)) {
                    i += 2; j += 2;
                } else { i++; j++; }
            }
        }
        if (i < la || j < lb) edits++;
        return edits <= 1;
    }
}
