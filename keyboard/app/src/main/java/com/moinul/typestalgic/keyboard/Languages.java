package com.moinul.typestalgic.keyboard;

import java.util.ArrayList;
import java.util.List;

/**
 * Worldwide language set for Typestalgic Keyboard v2.
 * English, Bangla phonetic, Hindi phonetic, Arabic layout, and
 * Spanish / French / German with accent long-press popups.
 */
public final class Languages {
    public static final String EN = "en";
    public static final String BN = "bn";
    public static final String HI = "hi";
    public static final String AR = "ar";
    public static final String ES = "es";
    public static final String FR = "fr";
    public static final String DE = "de";

    public static final String[] CODES = {EN, BN, HI, AR, ES, FR, DE};
    public static final String[] NAMES = {
            "English", "বাংলা (Banglish)", "हिन्दी (Hinglish)", "العربية",
            "Español", "Français", "Deutsch"};
    /** Short label drawn on the space bar / language key. */
    public static final String[] SHORT = {
            "English", "বাংলা", "हिन्दी", "العربية", "Español", "Français", "Deutsch"};
    /** Label on the language-cycle key = next language hint. */
    public static final String[] KEY_LABEL = {"EN", "বাং", "हिं", "عر", "ES", "FR", "DE"};
    /** BCP-47 tags for voice typing. */
    public static final String[] VOICE_TAG = {
            "en-US", "bn-BD", "hi-IN", "ar-SA", "es-ES", "fr-FR", "de-DE"};

    public static final String DEFAULT_ENABLED = "en,bn,hi,ar,es,fr,de";

    private Languages() {}

    public static int index(String code) {
        for (int i = 0; i < CODES.length; i++) if (CODES[i].equals(code)) return i;
        return 0;
    }

    public static boolean isValid(String code) {
        if (code == null) return false;
        for (String c : CODES) if (c.equals(code)) return true;
        return false;
    }

    public static boolean isPhonetic(String code) {
        return BN.equals(code) || HI.equals(code);
    }

    public static boolean isRtl(String code) { return AR.equals(code); }

    public static List<String> enabledList(String csv) {
        List<String> out = new ArrayList<>();
        if (csv != null) {
            for (String part : csv.split(",")) {
                String p = part.trim();
                if (isValid(p) && !out.contains(p)) out.add(p);
            }
        }
        if (!out.contains(EN)) out.add(0, EN);
        return out;
    }

    /** Next enabled language after {@code current} (wraps). */
    public static String next(String current, String enabledCsv) {
        List<String> list = enabledList(enabledCsv);
        int i = list.indexOf(current);
        if (i < 0) return list.get(0);
        return list.get((i + 1) % list.size());
    }

    public static String name(String code) { return NAMES[index(code)]; }
    public static String shortName(String code) { return SHORT[index(code)]; }
    public static String keyLabel(String code) { return KEY_LABEL[index(code)]; }
    public static String voiceTag(String code) { return VOICE_TAG[index(code)]; }

    /**
     * Letter rows for a language. Phonetic languages type Latin letters
     * (converted live); Arabic has its own layout; French AZERTY,
     * German QWERTZ, Spanish QWERTY + ñ.
     */
    public static String[] letterRows(String code) {
        switch (code) {
            case AR:
                return new String[]{
                        "ضصثقفغعهخحج",
                        "شسيبلاتنمك",
                        "ئءؤرلاىةوزظ"};
            case FR:
                return new String[]{"azertyuiop", "qsdfghjklm", "wxcvbn"};
            case DE:
                return new String[]{"qwertzuiopü", "asdfghjklöä", "yxcvbnm"};
            case ES:
                return new String[]{"qwertyuiop", "asdfghjklñ", "zxcvbnm"};
            default:
                return new String[]{"qwertyuiop", "asdfghjkl", "zxcvbnm"};
        }
    }

    /** Long-press alternates for a base character, or null. */
    public static String alternates(String code, char base) {
        char b = Character.toLowerCase(base);
        // Number row hints are handled by the view (q=1 ... p=0).
        switch (b) {
            case 'a': return "àáâäãåāæ";
            case 'c': return "çćč";
            case 'e': return "èéêëē";
            case 'i': return "ìíîïī";
            case 'n': return "ñń";
            case 'o': return "òóôöõøōœ";
            case 's': return "ßśš";
            case 'u': return "ùúûüū";
            case 'y': return "ÿý";
            case 'z': return "źżž";
            case 'l': return "ł";
            case 'd': return "ðď";
            case 't': return "þť";
            case 'r': return "ř";
            case 'g': return "ğ";
            case 'ı': return "i";
            case 'ş': return "s";
            default: return null;
        }
    }
}
