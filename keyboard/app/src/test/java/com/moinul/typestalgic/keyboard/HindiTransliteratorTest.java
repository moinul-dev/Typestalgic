package com.moinul.typestalgic.keyboard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * JUnit 4 tests for Hinglish -> Devanagari transliteration.
 * (Needs testImplementation 'junit:junit:4.13.2' in app/build.gradle
 * to run under Gradle; the class itself is pure JVM.)
 */
public class HindiTransliteratorTest {

    private static void check(String input, String expected) {
        assertEquals(input, expected, HindiTransliterator.convert(input));
    }

    @Test
    public void requiredWords() {
        check("namaste", "नमस्ते");
        check("mera", "मेरा");
        check("naam", "नाम");
        check("kaise", "कैसे");
        check("ho", "हो");
        check("dhanyavaad", "धन्यवाद");
        check("dhanyavad", "धन्यवाद");
        check("aap", "आप");
        check("hai", "है");
        check("kya", "क्या");
        check("bharat", "भारत");
        check("dost", "दोस्त");
        check("pyaar", "प्यार");
        check("khana", "खाना");
        check("paani", "पानी");
        check("accha", "अच्छा");
        check("achha", "अच्छा");
        check("theek", "ठीक");
        check("bahut", "बहुत");
        check("kal", "कल");
        check("aaj", "आज");
        check("ghar", "घर");
        check("school", "स्कूल");
    }

    @Test
    public void dictionaryWords() {
        check("main", "मैं");
        check("mein", "में");
        check("tum", "तुम");
        check("nahi", "नहीं");
        check("haan", "हाँ");
        check("kyun", "क्यों");
        check("kahan", "कहाँ");
        check("shukriya", "शुक्रिया");
        check("mohabbat", "मोहब्बत");
        check("zindagi", "ज़िंदगी");
        check("ladka", "लड़का");
        check("ladki", "लड़की");
        check("baccha", "बच्चा");
        check("kitaab", "किताब");
        check("bazaar", "बाज़ार");
        check("subah", "सुबह");
        check("shaam", "शाम");
        check("hindi", "हिंदी");
        check("computer", "कंप्यूटर");
        check("mumbai", "मुंबई");
        check("thanda", "ठंडा");
        check("chahiye", "चाहिए");
        check("paanch", "पाँच");
        check("hazaar", "हज़ार");
    }

    @Test
    public void ruleBasedWords() {
        // not in the dictionary: pure phonetic rules
        check("kalam", "कलम");
        check("nagar", "नगर");
        check("kita", "किता");
        check("pankha", "पंखा");      // anusvara before kh
        check("sundar", "सुंदर");      // anusvara before d (also dictionary)
        check("sansaar", "संसार");     // anusvara before s
        check("band", "बंद");
        check("rang", "रंग");          // final ng -> ंग
        check("jang", "जंग");
        check("kanya", "कन्या");       // n before y stays a cluster
        check("tumhara", "तुम्हारा");  // m before h stays म्ह
        check("hawa", "हवा");          // word-final a is long
        check("dawa", "दवा");
        check("gaya", "गया");
        check("diya", "दिया");
        check("kha", "खा");
        check("gha", "घा");
        check("chha", "छा");
        check("jha", "झा");
        check("tha", "था");
        check("dha", "धा");
        check("pha", "फा");
        check("bha", "भा");
        check("sha", "शा");
        check("Ta", "टा");            // capital = retroflex
        check("Da", "डा");
        check("Ra", "ड़ा");
        check("kee", "की");
        check("koo", "कू");
        check("kai", "कै");
        check("kau", "कौ");
        check("ko", "को");
        check("ki", "कि");
        check("ku", "कु");
        check("ke", "के");
        check("a", "अ");
        check("aa", "आ");
        check("2026", "२०२६");        // Devanagari digits
    }

    @Test
    public void alternateIsRetroflexVariant() {
        assertEquals("टोटा", HindiTransliterator.convertAlternate("tota"));
        assertEquals("तोता", HindiTransliterator.convert("tota"));
        // no t/d -> no alternate
        assertNull(HindiTransliterator.convertAlternate("mera"));
        assertNull(HindiTransliterator.convertAlternate(""));
        assertNull(HindiTransliterator.convertAlternate(null));
    }

    @Test
    public void emptyAndNull() {
        assertEquals("", HindiTransliterator.convert(""));
        assertEquals("", HindiTransliterator.convert(null));
    }

    @Test
    public void wordChars() {
        assertTrue(HindiTransliterator.isWordChar('a'));
        assertTrue(HindiTransliterator.isWordChar('Z'));
        assertTrue(HindiTransliterator.isWordChar('5'));
        assertTrue(HindiTransliterator.isWordChar('`'));
        assertTrue(HindiTransliterator.isWordChar('~'));
        assertFalse(HindiTransliterator.isWordChar(' '));
        assertFalse(HindiTransliterator.isWordChar('.'));
        assertFalse(HindiTransliterator.isWordChar('क'));
    }
}
