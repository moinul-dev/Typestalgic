package com.moinul.typestalgic.keyboard;

import java.util.HashMap;
import java.util.Map;

/**
 * Hinglish (Roman) -> Hindi (Devanagari) phonetic transliteration.
 *
 * Two layers, mirroring BanglaTransliterator:
 *  1. A dictionary of common Hinglish words whose spelling is ambiguous
 *     (theek = ठीक not थीक, main = मैं with chandrabindu, ...).
 *  2. Phonetic rules for everything else:
 *     namaste = नमस्ते, kaise = कैसे, dost = दोस्त, pyaar = प्यार.
 *
 * Hinglish conventions used by the rules:
 *  - "a" after a consonant is the inherent schwa (kalam = कलम);
 *    word-final "a" is long (mera = मेरा, hawa = हवा), "aa" is always ा.
 *  - A consonant directly followed by another consonant takes a virama
 *    (dost = दोस्त, namaste = नमस्ते), except a word-final consonant,
 *    which keeps the (unwritten-schwa) plain form (kal = कल, ghar = घर).
 *  - "n"/"m" before a stop consonant becomes anusvara (hindi = हिंदी,
 *    pankha = पंखा, sundar = सुंदर); final "ng" is anusvara (rang = रंग).
 *  - Capital T/Th/D/Dh/N/R give the retroflex series, as in the Bangla
 *    engine (Ta = टा, Ra = ड़ा); plain t/d are dental (tum = तुम).
 *
 * Pure Java, no Android imports, so it is unit-testable on the JVM.
 */
public final class HindiTransliterator {

    private HindiTransliterator() {}

    // ------------------------------------------------------------------
    // Common-word dictionary (lowercase Hinglish -> Devanagari)
    // ------------------------------------------------------------------
    private static final Map<String, String> DICT = new HashMap<>();
    static {
        String[][] words = {
            // pronouns / question words
            {"main","मैं"},{"mein","में"},{"mai","मैं"},{"tum","तुम"},{"aap","आप"},
            {"hum","हम"},{"woh","वह"},{"wo","वो"},{"yeh","यह"},{"ye","ये"},
            {"mera","मेरा"},{"meri","मेरी"},{"mere","मेरे"},{"tera","तेरा"},
            {"teri","तेरी"},{"tere","तेरे"},{"tumhara","तुम्हारा"},
            {"tumhari","तुम्हारी"},{"aapka","आपका"},{"aapki","आपकी"},
            {"uska","उसका"},{"uski","उसकी"},{"iska","इसका"},{"iski","इसकी"},
            {"hamara","हमारा"},{"hamari","हमारी"},{"unka","उनका"},{"inka","इनका"},
            {"mujhe","मुझे"},{"tujhe","तुझे"},{"tumhe","तुम्हें"},{"aapko","आपको"},
            {"use","उसे"},{"ise","इसे"},{"unhe","उन्हें"},{"inhe","इन्हें"},
            {"mujhse","मुझसे"},{"tumse","तुमसे"},{"aapse","आपसे"},
            {"kya","क्या"},{"kyun","क्यों"},{"kyon","क्यों"},{"kaise","कैसे"},
            {"kaisa","कैसा"},{"kaisi","कैसी"},{"kahan","कहाँ"},{"kab","कब"},
            {"kaun","कौन"},{"kitna","कितना"},{"kitni","कितनी"},{"kitne","कितने"},
            {"kiska","किसका"},{"kise","किसे"},{"kisne","किसने"},
            {"yahan","यहाँ"},{"wahan","वहाँ"},{"idhar","इधर"},{"udhar","उधर"},
            {"kidhar","किधर"},{"jahan","जहाँ"},
            // be / have / negation / particles
            {"hai","है"},{"hain","हैं"},{"tha","था"},{"thi","थी"},{"the","थे"},
            {"ho","हो"},{"hoon","हूँ"},{"hun","हूँ"},{"hoga","होगा"},{"hogi","होगी"},
            {"hona","होना"},{"nahi","नहीं"},{"nahin","नहीं"},{"na","ना"},
            {"haan","हाँ"},{"han","हाँ"},{"ji","जी"},{"bhi","भी"},{"hi","ही"},
            {"aur","और"},{"lekin","लेकिन"},{"magar","मगर"},{"kyunki","क्योंकि"},
            {"agar","अगर"},{"toh","तो"},{"to","तो"},{"phir","फिर"},{"abhi","अभी"},
            {"ab","अब"},{"tab","तब"},{"jab","जब"},{"kabhi","कभी"},{"hamesha","हमेशा"},
            {"aksar","अक्सर"},{"shayad","शायद"},{"zaroor","ज़रूर"},{"bilkul","बिल्कुल"},
            {"bahut","बहुत"},{"bohot","बहुत"},{"thoda","थोड़ा"},{"thodi","थोड़ी"},
            {"zyada","ज़्यादा"},{"kam","कम"},{"sab","सब"},{"sabhi","सभी"},
            {"kuch","कुछ"},{"kuchh","कुछ"},{"koi","कोई"},{"har","हर"},
            {"mat","मत"},{"sirf","सिर्फ़"},{"bas","बस"},{"acha","अच्छा"},
            {"accha","अच्छा"},{"achha","अच्छा"},{"theek","ठीक"},{"thik","ठीक"},
            {"sahi","सही"},{"galat","गलत"},{"thanda","ठंडा"},{"thandi","ठंडी"},
            // greetings / everyday
            {"namaste","नमस्ते"},{"namaskar","नमस्कार"},{"dhanyavaad","धन्यवाद"},
            {"dhanyavad","धन्यवाद"},{"shukriya","शुक्रिया"},{"salaam","सलाम"},
            {"salam","सलाम"},{"alvida","अलविदा"},{"mubarak","मुबारक"},
            {"janamdin","जन्मदिन"},{"shaadi","शादी"},{"shadi","शादी"},
            {"inshallah","इंशाअल्लाह"},{"mashallah","माशाअल्लाह"},
            // common verbs (base + frequent forms)
            {"karna","करना"},{"karo","करो"},{"karta","करता"},{"karti","करती"},
            {"karte","करते"},{"kiya","किया"},{"kar","कर"},{"karunga","करूँगा"},
            {"jana","जाना"},{"jao","जाओ"},{"jata","जाता"},{"jati","जाती"},
            {"gaya","गया"},{"gayi","गई"},{"gaye","गए"},{"aana","आना"},
            {"aao","आओ"},{"aata","आता"},{"aati","आती"},{"aaya","आया"},
            {"aayi","आई"},{"khana","खाना"},{"khao","खाओ"},{"khata","खाता"},
            {"khaya","खाया"},{"peena","पीना"},{"piyo","पियो"},{"piya","पिया"},
            {"sona","सोना"},{"soya","सोया"},{"uthna","उठना"},{"utha","उठा"},
            {"baithna","बैठना"},{"baitha","बैठा"},{"bolna","बोलना"},
            {"bolo","बोलो"},{"bola","बोला"},{"sunna","सुनना"},{"suno","सुनो"},
            {"suna","सुना"},{"dekhna","देखना"},{"dekho","देखो"},{"dekha","देखा"},
            {"padhna","पढ़ना"},{"padho","पढ़ो"},{"padha","पढ़ा"},
            {"likhna","लिखना"},{"likho","लिखो"},{"likha","लिखा"},
            {"seekhna","सीखना"},{"samajhna","समझना"},{"samjha","समझा"},
            {"samajh","समझ"},{"chahiye","चाहिए"},{"chahta","चाहता"},
            {"chahti","चाहती"},{"sakta","सकता"},{"sakti","सकती"},
            {"milna","मिलना"},{"mila","मिला"},{"mili","मिली"},{"dena","देना"},
            {"do","दो"},{"diya","दिया"},{"lena","लेना"},{"lo","लो"},
            {"liya","लिया"},{"rehna","रहना"},{"rehta","रहता"},{"raha","रहा"},
            {"rahi","रही"},{"rahe","रहे"},{"chalna","चलना"},{"chalo","चलो"},
            {"chala","चला"},{"rukna","रुकना"},{"ruko","रुको"},{"bhoolna","भूलना"},
            {"bhool","भूल"},{"yaad","याद"},{"sochna","सोचना"},{"socha","सोचा"},
            {"hasna","हँसना"},{"hasi","हँसी"},{"rona","रोना"},{"roya","रोया"},
            {"khelna","खेलना"},{"khel","खेल"},{"khela","खेला"},
            {"kaam","काम"},{"karne","करने"},{"hone","होने"},{"jaane","जाने"},
            // people / family
            {"dost","दोस्त"},{"bhai","भाई"},{"behen","बहन"},{"behan","बहन"},
            {"maa","माँ"},{"ma","माँ"},{"papa","पापा"},{"beta","बेटा"},
            {"beti","बेटी"},{"ladka","लड़का"},{"ladki","लड़की"},
            {"aadmi","आदमी"},{"aurat","औरत"},{"baccha","बच्चा"},
            {"bachcha","बच्चा"},{"bacha","बच्चा"},{"log","लोग"},
            {"insaan","इंसान"},{"bachpan","बचपन"},{"buzurg","बुज़ुर्ग"},
            {"padosi","पड़ोसी"},{"mehman","मेहमान"},{"rishtedaar","रिश्तेदार"},
            {"parivaar","परिवार"},{"parivar","परिवार"},{"gharwale","घरवाले"},
            // home / food / daily nouns
            {"ghar","घर"},{"paani","पानी"},{"pani","पानी"},{"chai","चाय"},
            {"doodh","दूध"},{"roti","रोटी"},{"chawal","चावल"},{"sabzi","सब्ज़ी"},
            {"phal","फल"},{"mithaas","मिठास"},{"namak","नमक"},{"cheeni","चीनी"},
            {"kitab","किताब"},{"kitaab","किताब"},{"school","स्कूल"},
            {"college","कॉलेज"},{"class","क्लास"},{"padhai","पढ़ाई"},
            {"naukri","नौकरी"},{"paisa","पैसा"},{"paise","पैसे"},
            {"bazaar","बाज़ार"},{"bazar","बाज़ार"},{"dukaan","दुकान"},
            {"dukan","दुकान"},{"sadak","सड़क"},{"gaadi","गाड़ी"},{"gadi","गाड़ी"},
            {"train","ट्रेन"},{"bus","बस"},{"phone","फ़ोन"},{"mobile","मोबाइल"},
            {"computer","कंप्यूटर"},{"internet","इंटरनेट"},{"video","वीडियो"},
            {"photo","फोटो"},{"gaana","गाना"},{"gana","गाना"},{"film","फ़िल्म"},
            {"cricket","क्रिकेट"},{"doctor","डॉक्टर"},{"hospital","अस्पताल"},
            {"dawa","दवा"},{"bimaar","बीमार"},{"bimari","बीमारी"},
            {"khabar","खबर"},{"baat","बात"},{"sawal","सवाल"},{"jawab","जवाब"},
            {"matlab","मतलब"},{"wajah","वजह"},{"tarah","तरह"},{"jagah","जगह"},
            {"cheez","चीज़"},{"naam","नाम"},{"umar","उम्र"},{"rang","रंग"},
            {"awaaz","आवाज़"},{"awaz","आवाज़"},{"hawa","हवा"},
            {"baarish","बारिश"},{"barish","बारिश"},{"dhoop","धूप"},
            {"chaand","चाँद"},{"chand","चाँद"},{"taara","तारा"},
            {"suraj","सूरज"},{"aasmaan","आसमान"},{"asman","आसमान"},
            {"zameen","ज़मीन"},{"nadi","नदी"},{"samundar","समुंदर"},
            {"pahad","पहाड़"},{"ped","पेड़"},{"phool","फूल"},{"jaan","जान"},
            {"dil","दिल"},{"zindagi","ज़िंदगी"},{"duniya","दुनिया"},
            {"khushi","खुशी"},{"dukh","दुख"},{"gussa","गुस्सा"},{"dar","डर"},
            {"ummeed","उम्मीद"},{"umeed","उम्मीद"},{"sapna","सपना"},
            {"sach","सच"},{"jhooth","झूठ"},{"jhootha","झूठा"},
            {"mohabbat","मोहब्बत"},{"pyaar","प्यार"},{"pyar","प्यार"},
            {"ishq","इश्क़"},{"aankh","आँख"},{"aankhein","आँखें"},
            {"haath","हाथ"},{"pair","पैर"},{"sir","सिर"},{"chehra","चेहरा"},
            {"baal","बाल"},{"khoon","खून"},{"neend","नींद"},{"bhookh","भूख"},
            {"pyaas","प्यास"},{"thakaan","थकान"},
            // place / country / language
            {"sheher","शहर"},{"shahar","शहर"},{"gaon","गाँव"},{"desh","देश"},
            {"bharat","भारत"},{"india","इंडिया"},{"hindi","हिंदी"},
            {"urdu","उर्दू"},{"english","अंग्रेज़ी"},{"bangla","बांग्ला"},
            {"bangladesh","बांग्लादेश"},{"delhi","दिल्ली"},{"mumbai","मुंबई"},
            {"dhaka","ढाका"},{"krishna","कृष्ण"},{"gyaan","ज्ञान"},
            {"gyan","ज्ञान"},{"vidya","विद्या"},{"shiksha","शिक्षा"},
            // time
            {"aaj","आज"},{"kal","कल"},{"parso","परसों"},{"din","दिन"},
            {"raat","रात"},{"subah","सुबह"},{"shaam","शाम"},{"sham","शाम"},
            {"saal","साल"},{"mahina","महीना"},{"hafta","हफ्ता"},
            {"samay","समय"},{"waqt","वक्त"},{"ghanta","घंटा"},{"minute","मिनट"},
            {"second","सेकंड"},{"der","देर"},{"jaldi","जल्दी"},{"dheere","धीरे"},
            {"pehle","पहले"},{"baad","बाद"},{"saath","साथ"},{"bina","बिना"},
            {"liye","लिए"},{"upar","ऊपर"},{"neeche","नीचे"},{"andar","अंदर"},
            {"bahar","बाहर"},{"paas","पास"},{"door","दूर"},{"samne","सामने"},
            {"saamne","सामने"},{"peeche","पीछे"},{"beech","बीच"},
            {"taraf","तरफ़"},{"ore","ओर"},{"paar","पार"},
            // adjectives
            {"bada","बड़ा"},{"badi","बड़ी"},{"bade","बड़े"},{"chhota","छोटा"},
            {"chhoti","छोटी"},{"naya","नया"},{"nayi","नई"},{"purana","पुराना"},
            {"sundar","सुंदर"},{"garam","गरम"},{"mushkil","मुश्किल"},
            {"aasan","आसान"},{"ameer","अमीर"},{"gareeb","गरीब"},
            {"khush","खुश"},{"udaas","उदास"},{"thaka","थका"},
            {"mazboot","मज़बूत"},{"kamzor","कमज़ोर"},{"tez","तेज़"},
            {"lamba","लंबा"},{"chhoti","छोटी"},{"uncha","ऊँचा"},
            {"neecha","नीचा"},{"safed","सफ़ेद"},{"kaala","काला"},
            {"laal","लाल"},{"peela","पीला"},{"hara","हरा"},{"neela","नीला"},
            {"gulaabi","गुलाबी"},{"bhoora","भूरा"},{"sunehra","सुनहरा"},
            // numbers
            {"ek","एक"},{"do","दो"},{"teen","तीन"},{"chaar","चार"},
            {"char","चार"},{"paanch","पाँच"},{"panch","पाँच"},{"chhe","छह"},
            {"saat","सात"},{"aath","आठ"},{"nau","नौ"},{"das","दस"},
            {"gyarah","ग्यारह"},{"baarah","बारह"},{"bees","बीस"},
            {"sau","सौ"},{"hazaar","हज़ार"},{"hazar","हज़ार"},{"lakh","लाख"},
            {"crore","करोड़"},{"pehla","पहला"},{"doosra","दूसरा"},
            {"dusra","दूसरा"},{"teesra","तीसरा"},
            // misc common
            {"zindagi","ज़िंदगी"},{"kismat","किस्मत"},{"naseeb","नसीब"},
            {"koshish","कोशिश"},{"mehnat","मेहनत"},{"safalta","सफलता"},
            {"haar","हार"},{"jeet","जीत"},{"jeetna","जीतना"},{"haarna","हारना"},
            {"shuru","शुरू"},{"khatam","खत्म"},{"poora","पूरा"},{"pura","पूरा"},
            {"aadha","आधा"},{"khali","खाली"},{"bhara","भरा"},
            {"sachcha","सच्चा"},{"achchha","अच्छा"},{"bura","बुरा"},
            {"buri","बुरी"},{"pagal","पागल"},{"samajhdar","समझदार"},
            {"bewakoof","बेवकूफ़"},{"chalak","चालाक"},{"seedha","सीधा"},
            {"ulta","उल्टा"},{"sachmein","सच में"},{"typestalgic","Typestalgic"},
        };
        for (String[] w : words) DICT.put(w[0], w[1]);
    }

    // ------------------------------------------------------------------
    // Phonetic tokens (longest match first)
    // ------------------------------------------------------------------
    private static final String[][] CONSONANTS = {
        {"cch", "च्छ"}, {"sch", "स्क"}, {"ksh", "क्ष"},
        {"kh", "ख"}, {"gh", "घ"}, {"chh", "छ"}, {"ch", "च"},
        {"jh", "झ"}, {"th", "थ"}, {"dh", "ध"}, {"ph", "फ"}, {"bh", "भ"},
        {"sh", "श"}, {"Th", "ठ"}, {"Dh", "ढ"}, {"Rh", "ढ़"},
        {"k", "क"}, {"g", "ग"}, {"c", "क"}, {"j", "ज"}, {"T", "ट"}, {"D", "ड"},
        {"N", "ण"}, {"t", "त"}, {"d", "द"}, {"n", "न"}, {"p", "प"}, {"f", "फ़"},
        {"b", "ब"}, {"v", "व"}, {"w", "व"}, {"m", "म"}, {"y", "य"}, {"r", "र"},
        {"l", "ल"}, {"s", "स"}, {"h", "ह"}, {"z", "ज़"}, {"x", "क्स"},
        {"R", "ड़"}, {"q", "क़"},
    };

    private static final String[][] VOWELS = {
        // token, independent form, matra (dependent) form
        {"ai", "ऐ", "ै"}, {"au", "औ", "ौ"}, {"ee", "ई", "ी"}, {"oo", "ऊ", "ू"},
        {"aa", "आ", "ा"},
        {"i", "इ", "ि"}, {"I", "ई", "ी"}, {"u", "उ", "ु"}, {"U", "ऊ", "ू"},
        {"e", "ए", "े"}, {"E", "ए", "े"}, {"o", "ओ", "ो"}, {"O", "ओ", "ो"},
        // "a" handled specially: inherent schwa medially, ा word-finally
    };

    private static final String HINDI_DIGITS = "०१२३४५६७८९";

    /** Convert one Hinglish word to Devanagari. */
    public static String convert(String word) {
        if (word == null || word.isEmpty()) return "";
        String dict = DICT.get(word.toLowerCase());
        if (dict != null) return dict;
        return convertRules(word, false);
    }

    /**
     * Alternate conversion with t/d read as retroflex (ट/ड) instead of
     * dental (त/द) — the main ambiguity plain Hinglish cannot show, e.g.
     * "tota" main तोता, alternate टोटा. Returns null when there is no
     * different alternate (dictionary word with identical rule form, or
     * the word has no t/d).
     */
    public static String convertAlternate(String word) {
        if (word == null || word.isEmpty()) return null;
        String main = convert(word);
        String alt = convertRules(word, true);
        return alt.equals(main) ? null : alt;
    }

    private static String convertRules(String word, boolean retroflexTD) {
        StringBuilder out = new StringBuilder();
        int i = 0;
        boolean prevConsonant = false; // last emitted thing can take a matra / virama
        while (i < word.length()) {
            String rest = word.substring(i);
            char c0 = rest.charAt(0);

            // "ng": word-final -> ंग (rang = रंग, jang = जंग);
            // before a consonant -> anusvara only (angrezi ~ अंग्रेज़ी)
            if (rest.startsWith("ng") && i + 2 == word.length()) {
                out.append("ंग");
                i += 2;
                prevConsonant = false;
                continue;
            }
            if (rest.startsWith("ng") && isConsonantStart(word.charAt(i + 2))) {
                out.append('ं');
                i += 2;
                prevConsonant = false;
                continue;
            }
            // explicit virama
            if (c0 == '`') {
                if (prevConsonant) out.append('्');
                i += 1;
                prevConsonant = false;
                continue;
            }
            // chandrabindu
            if (c0 == '~') {
                out.append('ँ');
                i += 1;
                continue;
            }
            // digits -> Devanagari digits
            if (c0 >= '0' && c0 <= '9') {
                out.append(HINDI_DIGITS.charAt(c0 - '0'));
                i += 1;
                prevConsonant = false;
                continue;
            }
            // "a": inherent schwa after a consonant, ा word-finally,
            // अ standalone. ("aa" is matched as a vowel below.)
            if (c0 == 'a' && !rest.startsWith("aa")
                    && !rest.startsWith("ai") && !rest.startsWith("au")) {
                boolean wordFinal = (i == word.length() - 1);
                if (prevConsonant) {
                    if (wordFinal) out.append('ा');
                    // else inherent schwa: emit nothing
                } else {
                    out.append('अ');
                }
                i += 1;
                prevConsonant = false;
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
            // anusvara: n/m before a stop or s/sh (hindi = हिंदी,
            // pankha = पंखा, sundar = सुंदर, sansar = संसार). Not before
            // h/y/r/l/w/n/m, where the cluster is written out
            // (tumhara = तुम्हारा, kanya = कन्या, janma = जन्म).
            if ((c0 == 'n' || c0 == 'm') && prevConsonant == false
                    && out.length() > 0 && i + 1 < word.length()
                    && isAnusvaraTrigger(word.substring(i + 1))) {
                out.append('ं');
                i += 1;
                prevConsonant = false;
                continue;
            }
            // consonants
            String[] cons = matchConsonant(rest, retroflexTD);
            if (cons != null) {
                if (prevConsonant) out.append('्');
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

    /** True if the substring starts with a stop/sibilant that nasalises a preceding n/m. */
    private static boolean isAnusvaraTrigger(String rest) {
        String[] triggers = {"kh", "gh", "chh", "ch", "jh", "th", "dh", "ph",
                "bh", "sh", "k", "g", "c", "j", "t", "d", "p", "b", "s"};
        for (String t : triggers) if (rest.startsWith(t)) return true;
        return false;
    }

    private static boolean isConsonantStart(char c) {
        return "bcdfghjklmnpqrstvwxyz".indexOf(c) >= 0;
    }

    private static String[] matchVowel(String rest) {
        for (String[] v : VOWELS) if (rest.startsWith(v[0])) return v;
        return null;
    }

    private static String[] matchConsonant(String rest, boolean retroflexTD) {
        if (retroflexTD) {
            if (rest.startsWith("th")) return new String[]{"th", "ठ"};
            if (rest.startsWith("dh")) return new String[]{"dh", "ढ"};
            if (rest.startsWith("t")) return new String[]{"t", "ट"};
            if (rest.startsWith("d")) return new String[]{"d", "ड"};
        }
        for (String[] c : CONSONANTS) if (rest.startsWith(c[0])) return c;
        return null;
    }

    /** True if the character can be part of a Hinglish composing word. */
    public static boolean isWordChar(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
                || (c >= '0' && c <= '9') || c == '`' || c == '~';
    }
}
