package com.moinul.typestalgic.keyboard;

import android.content.Context;
import android.content.SharedPreferences;

/** All keyboard settings, shared by the IME service and settings screen. */
public final class Prefs {
    private static final String NAME = "typestalgic_keyboard";

    public static final int THEME_DARK_METAL = 0;
    public static final int THEME_CREAM = 1;
    public static final int THEME_RED_RIBBON = 2;
    public static final String[] THEME_NAMES = {"Dark Metal", "Cream Paper", "Red Ribbon"};

    public static final int SIZE_SMALL = 0;
    public static final int SIZE_MEDIUM = 1;
    public static final int SIZE_LARGE = 2;
    public static final String[] SIZE_NAMES = {"Small", "Medium", "Large"};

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

    public static int theme(Context c) { return sp(c).getInt("theme", THEME_DARK_METAL); }
    public static void setTheme(Context c, int v) { sp(c).edit().putInt("theme", v).apply(); }

    public static int keySize(Context c) { return sp(c).getInt("keySize", SIZE_MEDIUM); }
    public static void setKeySize(Context c, int v) { sp(c).edit().putInt("keySize", v).apply(); }

    /** Last language: true = Bangla phonetic, false = English. */
    public static boolean banglaMode(Context c) { return sp(c).getBoolean("bangla", false); }
    public static void setBanglaMode(Context c, boolean v) { sp(c).edit().putBoolean("bangla", v).apply(); }
}
