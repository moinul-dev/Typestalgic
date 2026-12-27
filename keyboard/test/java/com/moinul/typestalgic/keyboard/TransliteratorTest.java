package com.moinul.typestalgic.keyboard;

/**
 * Plain-JVM test (no JUnit dependency). Run:
 *   javac -encoding UTF-8 -d /tmp/tk-test \
 *     app/src/main/java/com/moinul/typestalgic/keyboard/BanglaTransliterator.java \
 *     app/src/test/java/com/moinul/typestalgic/keyboard/TransliteratorTest.java
 *   java -cp /tmp/tk-test com.moinul.typestalgic.keyboard.TransliteratorTest
 */
public final class TransliteratorTest {
    private static int passed = 0, failed = 0;

    private static void check(String input, String expected) {
        String got = BanglaTransliterator.convert(input);
        if (expected.equals(got)) {
            passed++;
        } else {
            failed++;
            System.out.println("FAIL " + input + " -> " + got + " (expected " + expected + ")");
        }
    }

    public static void main(String[] args) {
        // Required words
        check("ami", "আমি");
        check("tumi", "তুমি");
        check("valo", "ভালো");
        check("bangladesh", "বাংলাদেশ");
        check("dhonnobad", "ধন্যবাদ");
        // Dictionary / ambiguous o
        check("tomar", "তোমার");
        check("kemon", "কেমন");
        check("acho", "আছো");
        check("keno", "কেন");
        check("kothay", "কোথায়");
        check("jamela", "ঝামেলা");
        check("korbo", "করব");
        check("jodi", "যদি");
        check("hya", "হ্যাঁ");
        check("accha", "আচ্ছা");
        // Pure rules (not in dictionary)
        check("kita", "কিতা");
        check("sokal", "সকাল");
        check("priyo", "প্রিয়");
        check("rong", "রং");
        check("ekhon", "এখন");
        check("kivabe", "কিভাবে");
        check("mone", "মনে");
        check("hobe", "হবে");
        check("amar", "আমার");
        check("apni", "আপনি");
        check("dhaka", "ঢাকা");
        check("bangla", "বাংলা");
        check("school", "স্কুল");
        check("krishi", "কৃষি");
        check("shikkha", "শিক্ষা");
        check("gyan", "জ্ঞান");
        check("boi", "বই");
        check("cha", "চা");
        check("2026", "২০২৬");
        check("o", "ও");
        check("a", "আ");
        check("ei", "এই");
        check("oi", "ঐ");
        check("ou", "ঔ");
        check("kha", "খা");
        check("gha", "ঘা");
        check("chha", "ছা");
        check("jha", "ঝা");
        check("tha", "থা");
        check("dha", "ধা");
        check("pha", "ফা");
        check("bha", "ভা");
        check("sha", "শা");
        check("Ta", "টা");
        check("Da", "ডা");
        check("Ra", "ড়া");
        check("kore", "করে");
        check("diye", "দিয়ে");
        check("niye", "নিয়ে");
        check("sathe", "সাথে");
        check("theke", "থেকে");
        check("jonno", "জন্য");
        check("sundor", "সুন্দর");
        check("onek", "অনেক");
        check("manush", "মানুষ");
        check("bondhu", "বন্ধু");
        check("baba", "বাবা");
        check("mama", "মামা");
        check("golpo", "গল্প");
        check("kobita", "কবিতা");
        check("bristi", "বৃষ্টি");
        check("akash", "আকাশ");
        check("nodi", "নদী");
        check("gari", "গাড়ি");
        check("bari", "বাড়ি");
        check("taka", "টাকা");
        check("pani", "পানি");
        check("khabar", "খাবার");
        check("ghum", "ঘুম");
        check("somoy", "সময়");
        check("rat", "রাত");
        check("din", "দিন");
        check("ajke", "আজকে");
        check("kalke", "কালকে");
        check("inshallah", "ইনশাআল্লাহ");
        check("alhamdulillah", "আলহামদুলিল্লাহ");
        check("assalamualaikum", "আসসালামু আলাইকুম");
        check("noakhali", "নোয়াখালী");
        check("typestalgic", "Typestalgic");

        // Alternate suggestion exists where o is ambiguous
        String alt = BanglaTransliterator.convertAlternate("kolo");
        if ("কোল".equals(alt)) passed++;
        else { failed++; System.out.println("FAIL alternate kolo -> " + alt + " (expected কোল)"); }

        System.out.println("TransliteratorTest: " + passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }
}
