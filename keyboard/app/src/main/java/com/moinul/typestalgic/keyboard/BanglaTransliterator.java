package com.moinul.typestalgic.keyboard;

import java.util.HashMap;
import java.util.Map;

/**
 * Banglish (Roman) -> Bangla phonetic transliteration.
 *
 * Two layers:
 *  1. A dictionary of common Banglish words whose spelling is ambiguous
 *     (tomar = তোমার but kemon = কেমন — both written with "o").
 *  2. Avro-style phonetic rules for everything else:
 *     ami = আমি, valo = ভালো, bangladesh = বাংলাদেশ.
 *
 * Pure Java, no Android imports, so it is unit-testable on the JVM.
 */
public final class BanglaTransliterator {

    private BanglaTransliterator() {}

    // ------------------------------------------------------------------
    // Common-word dictionary (lowercase Banglish -> Bangla)
    // ------------------------------------------------------------------
    private static final Map<String, String> DICT = new HashMap<>();
    static {
        String[][] words = {
            {"ami","আমি"},{"tumi","তুমি"},{"apni","আপনি"},{"se","সে"},{"tara","তারা"},
            {"amra","আমরা"},{"tomra","তোমরা"},{"amar","আমার"},{"tomar","তোমার"},
            {"apnar","আপনার"},{"tar","তার"},{"tader","তাদের"},{"amader","আমাদের"},
            {"tomader","তোমাদের"},{"amake","আমাকে"},{"tomake","তোমাকে"},{"apnake","আপনাকে"},
            {"valo","ভালো"},{"bhalo","ভালো"},{"kharap","খারাপ"},{"kemon","কেমন"},
            {"acho","আছো"},{"achen","আছেন"},{"achi","আছি"},{"ache","আছে"},{"chilo","ছিল"},
            {"hobe","হবে"},{"hoye","হয়ে"},{"hoy","হয়"},{"hoiche","হইছে"},{"hoise","হইছে"},
            {"dhonnobad","ধন্যবাদ"},{"salam","সালাম"},{"assalamualaikum","আসসালামু আলাইকুম"},
            {"bangladesh","বাংলাদেশ"},{"bangla","বাংলা"},{"dhaka","ঢাকা"},{"noakhali","নোয়াখালী"},
            {"ki","কি"},{"keno","কেন"},{"kobe","কবে"},{"kothay","কোথায়"},{"kivabe","কিভাবে"},
            {"ke","কে"},{"kara","কারা"},{"konta","কোনটা"},{"kon","কোন"},{"koto","কত"},
            {"jodi","যদি"},{"jokhon","যখন"},{"tokhon","তখন"},{"ekhon","এখন"},{"akhon","এখন"},
            {"jai","যাই"},{"jabe","যাবে"},{"jabo","যাবো"},{"gelo","গেল"},{"geche","গেছে"},
            {"asbe","আসবে"},{"asbo","আসবো"},{"asho","আসো"},{"asen","আসেন"},{"ese","এসে"},
            {"korbo","করব"},{"korbe","করবে"},{"korchi","করছি"},{"kore","করে"},{"kora","করা"},
            {"kori","করি"},{"koro","করো"},{"koren","করেন"},{"korlam","করলাম"},{"korche","করছে"},
            {"bolbo","বলব"},{"bolbe","বলবে"},{"bole","বলে"},{"boli","বলি"},{"bolo","বলো"},
            {"bolen","বলেন"},{"bollam","বল্লাম"},{"bolche","বলছে"},{"kotha","কথা"},
            {"dekhbo","দেখব"},{"dekhe","দেখে"},{"dekhi","দেখি"},{"dekho","দেখো"},{"dekha","দেখা"},
            {"jani","জানি"},{"jano","জানো"},{"jane","জানে"},{"janen","জানেন"},{"jana","জানা"},
            {"chai","চাই"},{"chao","চাও"},{"chay","চায়"},{"chan","চান"},{"chaiche","চাইছে"},
            {"parbo","পারব"},{"parbe","পারবে"},{"pari","পারি"},{"paro","পারো"},{"pare","পারে"},
            {"parina","পারি না"},{"lagbe","লাগবে"},{"lage","লাগে"},{"lagche","লাগছে"},
            {"dorkar","দরকার"},{"jamela","ঝামেলা"},{"jhamela","ঝামেলা"},{"somossa","সমস্যা"},
            {"somosya","সমস্যা"},{"thik","ঠিক"},{"vul","ভুল"},{"bhul","ভুল"},{"sotti","সত্যি"},
            {"mittha","মিথ্যা"},{"hya","হ্যাঁ"},{"haa","হ্যাঁ"},{"na","না"},{"nah","না"},
            {"ar","আর"},{"ebong","এবং"},{"kintu","কিন্তু"},{"tobe","তবে"},{"tai","তাই"},
            {"jonno","জন্য"},{"jonne","জন্য"},{"sathe","সাথে"},{"shathe","সাথে"},{"theke","থেকে"},
            {"diye","দিয়ে"},{"niye","নিয়ে"},{"korei","করেই"},{"holo","হলো"},{"holam","হলাম"},
            {"ajke","আজকে"},{"aj","আজ"},{"kalke","কালকে"},{"kal","কাল"},{"gotokal","গতকাল"},
            {"sokal","সকাল"},{"dupur","দুপুর"},{"bikal","বিকাল"},{"rat","রাত"},{"rate","রাতে"},
            {"din","দিন"},{"somoy","সময়"},{"shomoy","সময়"},{"bocchor","বছর"},{"bochor","বছর"},
            {"mas","মাস"},{"soptaho","সপ্তাহ"},{"ghonta","ঘণ্টা"},{"minit","মিনিট"},
            {"manush","মানুষ"},{"chele","ছেলে"},{"meye","মেয়ে"},{"baba","বাবা"},{"ma","মা"},
            {"vai","ভাই"},{"bhai","ভাই"},{"bon","বোন"},{"bondhu","বন্ধু"},{"dost","দোস্ত"},
            {"basha","বাসা"},{"bari","বাড়ি"},{"ghor","ঘর"},{"school","স্কুল"},{"college","কলেজ"},
            {"kaj","কাজ"},{"taka","টাকা"},{"khabar","খাবার"},{"pani","পানি"},{"cha","চা"},
            {"vat","ভাত"},{"bhat","ভাত"},{"mobile","মোবাইল"},{"phone","ফোন"},{"video","ভিডিও"},
            {"chobi","ছবি"},{"gan","গান"},{"gaan","গান"},{"golpo","গল্প"},{"kobita","কবিতা"},
            {"valo","ভালো"},{"sundor","সুন্দর"},{"shundor","সুন্দর"},{"boro","বড়"},{"choto","ছোট"},
            {"notun","নতুন"},{"purano","পুরানো"},{"onek","অনেক"},{"olpo","অল্প"},{"beshi","বেশি"},
            {"kom","কম"},{"sob","সব"},{"shob","সব"},{"kisu","কিছু"},{"kichu","কিছু"},
            {"keu","কেউ"},{"kothao","কোথাও"},{"kokhono","কখনো"},{"abar","আবার"},{"are","আরে"},
            {"accha","আচ্ছা"},{"acha","আচ্ছা"},{"thak","থাক"},{"thako","থাকো"},{"thaki","থাকি"},
            {"bosho","বসো"},{"boso","বসো"},{"darao","দাঁড়াও"},{"cholo","চলো"},{"cholen","চলেন"},
            {"daw","দাও"},{"dao","দাও"},{"den","দেন"},{"dilam","দিলাম"},{"diyechi","দিয়েছি"},
            {"naw","নাও"},{"nao","নাও"},{"nen","নেন"},{"nilam","নিলাম"},
            {"bujhi","বুঝি"},{"bujho","বুঝো"},{"bujhe","বুঝে"},{"bujhte","বুঝতে"},
            {"likhi","লিখি"},{"likho","লিখো"},{"likhe","লিখে"},{"lekha","লেখা"},
            {"pori","পড়ি"},{"poro","পড়ো"},{"pore","পড়ে"},{"pora","পড়া"},
            {"shuni","শুনি"},{"shuno","শুনো"},{"shune","শুনে"},
            {"ghum","ঘুম"},{"ghumabo","ঘুমাবো"},{"khelbo","খেলব"},{"khela","খেলা"},
            {"sokalbela","সকালবেলা"},{"bhalobasa","ভালোবাসা"},{"valobasa","ভালোবাসা"},
            {"bhalobashi","ভালোবাসি"},{"valobashi","ভালোবাসি"},{"miss","মিস"},
            {"janina","জানি না"},{"bujina","বুঝি না"},{"parbona","পারব না"},
            {"hobena","হবে না"},{"jabona","যাবো না"},{"asbona","আসবো না"},
            {"ekta","একটা"},{"duita","দুইটা"},{"tinta","তিনটা"},{"prothom","প্রথম"},
            {"shesh","শেষ"},{"ses","শেষ"},{"majhe","মাঝে"},{"upore","উপরে"},{"niche","নিচে"},
            {"samne","সামনে"},{"pichone","পিছনে"},{"baire","বাইরে"},{"vitore","ভিতরে"},
            {"kache","কাছে"},{"dure","দূরে"},{"ekhane","এখানে"},{"okhane","ওখানে"},
            {"sekhane","সেখানে"},{"jekhane","যেখানে"},{"mone","মনে"},{"mon","মন"},
            {"matha","মাথা"},{"hat","হাত"},{"pa","পা"},{"chokh","চোখ"},
            {"allah","আল্লাহ"},{"inshallah","ইনশাআল্লাহ"},{"alhamdulillah","আলহামদুলিল্লাহ"},
            {"mashallah","মাশাআল্লাহ"},{"subhanallah","সুবহানাল্লাহ"},
            {"eid","ঈদ"},{"mubarak","মোবারক"},{"roja","রোজা"},{"namaj","নামাজ"},
            {"gyan","জ্ঞান"},{"biggan","বিজ্ঞান"},{"porikkha","পরীক্ষা"},{"result","রেজাল্ট"},
            {"anga","অঙ্গ"},{"singho","সিংহ"},{"krishi","কৃষি"},{"shikkha","শিক্ষা"},
            {"sikkha","শিক্ষা"},{"doctor","ডাক্তার"},{"hospital","হাসপাতাল"},
            {"bazar","বাজার"},{"dokan","দোকান"},{"rasta","রাস্তা"},{"gari","গাড়ি"},
            {"train","ট্রেন"},{"bus","বাস"},{"biman","বিমান"},{"nouka","নৌকা"},
            {"nodi","নদী"},{"sagor","সাগর"},{"pahad","পাহাড়"},{"akash","আকাশ"},
            {"bristi","বৃষ্টি"},{"brishti","বৃষ্টি"},{"rod","রোদ"},{"batash","বাতাস"},
            {"ful","ফুল"},{"phul","ফুল"},{"gach","গাছ"},{"pata","পাতা"},
            {"gorom","গরম"},{"thanda","ঠান্ডা"},{"shit","শীত"},{"gorome","গরমে"},
            {"khida","খিদা"},{"pipasha","পিপাসা"},{"klanto","ক্লান্ত"},{"osustho","অসুস্থ"},
            {"sustho","সুস্থ"},{"shustho","সুস্থ"},{"khushi","খুশি"},{"dukho","দুঃখ"},
            {"rag","রাগ"},{"voy","ভয়"},{"bhoy","ভয়"},{"hashe","হাসে"},{"hasi","হাসি"},
            {"kanna","কান্না"},{"kande","কাঁদে"},{"dostto","দোস্ত"},{"jan","জান"},
            {"priyo","প্রিয়"},{"shona","সোনা"},{"sona","সোনা"},{"lokkhi","লক্ষ্মী"},
            {"apu","আপু"},{"vaia","ভাইয়া"},{"bhaia","ভাইয়া"},{"mama","মামা"},{"kaka","কাকা"},
            {"chacha","চাচা"},{"fupu","ফুপু"},{"khala","খালা"},{"dada","দাদা"},{"dadi","দাদি"},
            {"nana","নানা"},{"nani","নানি"},{"sir","স্যার"},{"madam","ম্যাডাম"},
            {"student","ছাত্র"},{"teacher","শিক্ষক"},{"class","ক্লাস"},{"bohi","বই"},{"boi","বই"},
            {"khata","খাতা"},{"kolom","কলম"},{"pencil","পেন্সিল"},{"computer","কম্পিউটার"},
            {"internet","ইন্টারনেট"},{"facebook","ফেসবুক"},{"youtube","ইউটিউব"},
            {"whatsapp","হোয়াটসঅ্যাপ"},{"messenger","মেসেঞ্জার"},{"instagram","ইনস্টাগ্রাম"},
            {"channel","চ্যানেল"},{"subscriber","সাবস্ক্রাইবার"},{"like","লাইক"},
            {"comment","কমেন্ট"},{"share","শেয়ার"},{"follow","ফলো"},{"upload","আপলোড"},
            {"download","ডাউনলোড"},{"link","লিংক"},{"website","ওয়েবসাইট"},{"app","অ্যাপ"},
            {"keyboard","কিবোর্ড"},{"typewriter","টাইপরাইটার"},{"typestalgic","Typestalgic"},
        };
        for (String[] w : words) DICT.put(w[0], w[1]);
    }

    // ------------------------------------------------------------------
    // Phonetic tokens (longest match first)
    // ------------------------------------------------------------------
    private static final String[][] CONSONANTS = {
        {"kkh", "ক্ষ"}, {"kh", "খ"}, {"gh", "ঘ"}, {"chh", "ছ"}, {"ch", "ছ"},
        {"jh", "ঝ"}, {"th", "থ"}, {"dh", "ধ"}, {"ph", "ফ"}, {"bh", "ভ"},
        {"sh", "শ"}, {"Th", "ঠ"}, {"Dh", "ঢ"}, {"Rh", "ঢ়"},
        {"k", "ক"}, {"g", "গ"}, {"c", "চ"}, {"j", "জ"}, {"T", "ট"}, {"D", "ড"},
        {"N", "ণ"}, {"t", "ত"}, {"d", "দ"}, {"n", "ন"}, {"p", "প"}, {"f", "ফ"},
        {"b", "ব"}, {"v", "ভ"}, {"m", "ম"}, {"r", "র"}, {"l", "ল"}, {"s", "স"},
        {"h", "হ"}, {"z", "জ"}, {"x", "ক্স"}, {"R", "ড়"}, {"q", "ক"},
        // y / w handled specially (phala / standalone)
    };

    private static final String[][] VOWELS = {
        // token, independent form, kar (dependent) form
        {"oi", "ঐ", "ৈ"}, {"ou", "ঔ", "ৌ"}, {"ee", "ঈ", "ী"}, {"oo", "ঊ", "ূ"},
        {"rri", "ঋ", "ৃ"},
        {"a", "আ", "া"}, {"i", "ই", "ি"}, {"I", "ঈ", "ী"}, {"u", "উ", "ু"},
        {"U", "ঊ", "ূ"}, {"e", "এ", "ে"}, {"E", "এ", "ে"}, {"O", "ও", "ো"},
        // "o" handled specially: word-final -> ো, medial -> inherent (silent)
    };

    private static final String BANGLA_DIGITS = "০১২৩৪৫৬৭৮৯";

    /** Convert one Banglish word to Bangla. */
    public static String convert(String word) {
        return convert(word, false);
    }

    /**
     * Alternate conversion with the "o" rule flipped (medial o -> ো,
     * final o -> inherent). Used as the second suggestion, e.g.
     * tomar: main তমার is wrong but dictionary wins; for unknown words
     * the alternate often is the right one.
     */
    public static String convertAlternate(String word) {
        String dict = DICT.get(word.toLowerCase());
        if (dict != null) {
            String rule = convertRules(word, true);
            return rule.equals(dict) ? null : rule;
        }
        String main = convertRules(word, false);
        String alt = convertRules(word, true);
        return alt.equals(main) ? null : alt;
    }

    private static String convert(String word, boolean flipO) {
        if (word == null || word.isEmpty()) return "";
        String dict = DICT.get(word.toLowerCase());
        if (dict != null && !flipO) return dict;
        return convertRules(word, flipO);
    }

    private static String convertRules(String word, boolean flipO) {
        StringBuilder out = new StringBuilder();
        int i = 0;
        boolean prevConsonant = false; // last emitted thing can take a kar / hasant
        while (i < word.length()) {
            String rest = word.substring(i);

            // ng -> ং (bangla = বাংলা, rong = রং)
            if (rest.startsWith("ng")) {
                out.append('ং');
                i += 2;
                prevConsonant = false;
                continue;
            }
            // explicit hasant
            if (rest.charAt(0) == '`') {
                if (prevConsonant) out.append('্');
                i += 1;
                prevConsonant = false;
                continue;
            }
            // chandrabindu
            if (rest.charAt(0) == '~') {
                out.append('ঁ');
                i += 1;
                continue;
            }
            // digits -> Bangla digits
            char c0 = rest.charAt(0);
            if (c0 >= '0' && c0 <= '9') {
                out.append(BANGLA_DIGITS.charAt(c0 - '0'));
                i += 1;
                prevConsonant = false;
                continue;
            }
            // y: phala after consonant (hya = হ্যা), য় after vowel, য at start
            if (c0 == 'y') {
                if (prevConsonant) out.append("্য");
                else if (out.length() > 0) out.append("য়");
                else out.append('য');
                i += 1;
                prevConsonant = true;
                continue;
            }
            // w: ব-ফলা after consonant, ও standalone
            if (c0 == 'w') {
                if (prevConsonant) out.append("্ব");
                else out.append('ও');
                i += 1;
                prevConsonant = true;
                continue;
            }
            // r as র-ফলা when directly after a consonant (priyo = প্রিয়)
            if (c0 == 'r' && prevConsonant && !rest.startsWith("rri")) {
                out.append("্র");
                i += 1;
                prevConsonant = true;
                continue;
            }
            // vowels
            String[] vowel = matchVowel(rest);
            if (vowel != null) {
                if (prevConsonant) out.append(vowel[2]);
                else out.append(vowel[1]);
                i += vowel[0].length();
                prevConsonant = false;
                continue;
            }
            // "o" special
            if (c0 == 'o') {
                boolean wordFinal = (i == word.length() - 1);
                boolean useKar = flipO ? !wordFinal : wordFinal;
                if (prevConsonant) {
                    if (useKar) out.append('ো');
                    // else inherent অ: emit nothing
                } else {
                    out.append(useKar || wordFinal ? 'ও' : 'অ');
                }
                i += 1;
                prevConsonant = false;
                continue;
            }
            // consonants
            String[] cons = matchConsonant(rest);
            if (cons != null) {
                if (prevConsonant) out.append('্');
                out.append(cons[1]);
                i += cons[0].length();
                prevConsonant = true;
                continue;
            }
            // anything else passes through
            out.append(c0);
            i += 1;
            prevConsonant = false;
        }
        return out.toString();
    }

    private static String[] matchVowel(String rest) {
        for (String[] v : VOWELS) if (rest.startsWith(v[0])) return v;
        return null;
    }

    private static String[] matchConsonant(String rest) {
        for (String[] c : CONSONANTS) if (rest.startsWith(c[0])) return c;
        return null;
    }

    /** True if the character can be part of a Banglish composing word. */
    public static boolean isWordChar(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
                || (c >= '0' && c <= '9') || c == '`' || c == '~';
    }
}
