package com.moinul.typestalgic.keyboard;

import android.content.Context;
import android.content.SharedPreferences;

/** All keyboard settings, shared by the IME service and settings screen. */
public final class Prefs {
    private static final String NAME = "typestalgic_keyboard";

    public static final int THEME_DARK_METAL = 0;
    public static final int THEME_CREAM = 1;
    public static final int THEME_RED_RIBBON = 2;
    public static final int THEME_MIDNIGHT = 3;
    public static final int THEME_FOREST = 4;
    public static final int THEME_SUNSET = 5;
    public static final int THEME_MONO = 6;
    public static final String[] THEME_NAMES = {
            "Dark Metal", "Cream Paper", "Red Ribbon", "Midnight",
            "Forest", "Sunset", "Mono"};

    public static final int SIZE_SMALL = 0;
    public static final int SIZE_MEDIUM = 1;
    public static final int SIZE_LARGE = 2;
    public static final int SIZE_XLARGE = 3;
    public static final String[] SIZE_NAMES = {"Small", "Medium", "Large", "Extra Large"};

    /** Custom accent colour choices (0 = theme default). */
    public static final int[] ACCENTS = {
            0, 0xFFC0392B, 0xFF2471A3, 0xFF1E8449, 0xFF7D3C98,
            0xFFD4820A, 0xFF148F77, 0xFF2E2E2E};
    public static final String[] ACCENT_NAMES = {
            "Theme default", "Ribbon Red", "Ink Blue", "Forest Green",
            "Violet", "Amber", "Teal", "Charcoal"};

    public static final int ONEHAND_OFF = 0;
    public static final int ONEHAND_LEFT = 1;
    public static final int ONEHAND_RIGHT = 2;

    private Prefs() {}

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public static boolean soundOn(Context c) { return sp(c).getBoolean("sound", true); }
    public static void setSoundOn(Context c, boolean v) { sp(c).edit().putBoolean("sound", v).apply(); }

    /** 0..100 */
    public static int volume(Context c) { return sp(c).getInt("volume", 70); }
    public static void setVolume(Context c, int v) { sp(c).edit().putInt("volume", v).apply(); }

    public static boolean vibrationOn(Context c) { return sp(c).getBoolean("vibration", true); }
    public static void setVibrationOn(Context c, boolean v) { sp(c).edit().putBoolean("vibration", v).apply(); }

    public static int theme(Context c) {
        int t = sp(c).getInt("theme", THEME_DARK_METAL);
        return (t < 0 || t >= THEME_NAMES.length) ? THEME_DARK_METAL : t;
    }
    public static void setTheme(Context c, int v) { sp(c).edit().putInt("theme", v).apply(); }

    public static int accent(Context c) {
        int a = sp(c).getInt("accent", 0);
        return (a < 0 || a >= ACCENTS.length) ? 0 : a;
    }
    public static void setAccent(Context c, int v) { sp(c).edit().putInt("accent", v).apply(); }

    public static int keySize(Context c) {
        int s = sp(c).getInt("keySize", SIZE_MEDIUM);
        return (s < 0 || s >= SIZE_NAMES.length) ? SIZE_MEDIUM : s;
    }
    public static void setKeySize(Context c, int v) { sp(c).edit().putInt("keySize", v).apply(); }

    /** Extra height scale from the Resize panel, 0.8 .. 1.3. */
    public static float heightScale(Context c) {
        return sp(c).getFloat("heightScale", 1f);
    }
    public static void setHeightScale(Context c, float v) {
        sp(c).edit().putFloat("heightScale", Math.max(0.8f, Math.min(1.3f, v))).apply();
    }

    /** Current language code, see Languages. Migrates the v1 bangla flag. */
    public static String language(Context c) {
        String lang = sp(c).getString("language", null);
        if (lang == null) {
            lang = sp(c).getBoolean("bangla", false) ? Languages.BN : Languages.EN;
        }
        return Languages.isValid(lang) ? lang : Languages.EN;
    }
    public static void setLanguage(Context c, String v) {
        sp(c).edit().putString("language", v)
                .putBoolean("bangla", Languages.BN.equals(v)).apply();
    }

    /** Comma-separated enabled language codes for the cycle key. */
    public static String enabledLanguages(Context c) {
        return sp(c).getString("enabledLanguages", Languages.DEFAULT_ENABLED);
    }
    public static void setEnabledLanguages(Context c, String v) {
        sp(c).edit().putString("enabledLanguages", v).apply();
    }

    public static boolean suggestionsOn(Context c) { return sp(c).getBoolean("suggestions", true); }
    public static void setSuggestionsOn(Context c, boolean v) { sp(c).edit().putBoolean("suggestions", v).apply(); }

    /** Auto-replace a mistyped English word on space. Off by default. */
    public static boolean autocorrectOn(Context c) { return sp(c).getBoolean("autocorrect", false); }
    public static void setAutocorrectOn(Context c, boolean v) { sp(c).edit().putBoolean("autocorrect", v).apply(); }

    public static boolean clipboardHistoryOn(Context c) { return sp(c).getBoolean("clipHistory", true); }
    public static void setClipboardHistoryOn(Context c, boolean v) { sp(c).edit().putBoolean("clipHistory", v).apply(); }

    public static int oneHanded(Context c) { return sp(c).getInt("oneHanded", ONEHAND_OFF); }
    public static void setOneHanded(Context c, int v) { sp(c).edit().putInt("oneHanded", v).apply(); }

    public static boolean floating(Context c) { return sp(c).getBoolean("floating", false); }
    public static void setFloating(Context c, boolean v) { sp(c).edit().putBoolean("floating", v).apply(); }

    public static boolean numberHints(Context c) { return sp(c).getBoolean("numberHints", true); }
    public static void setNumberHints(Context c, boolean v) { sp(c).edit().putBoolean("numberHints", v).apply(); }

    public static String translateTarget(Context c) { return sp(c).getString("translateTarget", "bn"); }
    public static void setTranslateTarget(Context c, String v) { sp(c).edit().putString("translateTarget", v).apply(); }

    // Legacy v1 helpers (kept so old callers still compile during migration).
    public static boolean banglaMode(Context c) { return Languages.BN.equals(language(c)); }
    public static void setBanglaMode(Context c, boolean v) {
        setLanguage(c, v ? Languages.BN : Languages.EN);
    }
}
