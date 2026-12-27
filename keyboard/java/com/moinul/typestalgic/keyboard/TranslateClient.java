package com.moinul.typestalgic.keyboard;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Translate panel backend: MyMemory free translation API (no key).
 * Anonymous quota is limited per day/IP; when it runs out the panel
 * says so honestly instead of inventing a translation.
 *
 * Privacy: this is the ONLY network call in the app, and it sends
 * only the text the user typed into the Translate panel and tapped
 * Translate on. Normal typing is never sent anywhere.
 */
public final class TranslateClient {

    public interface Callback {
        void onResult(String translated);
        void onError(String message);
    }

    public static final String[] TARGET_CODES = {"en", "bn", "hi", "ar", "es", "fr", "de"};
    public static final String[] TARGET_NAMES = {
            "English", "বাংলা", "हिन्दी", "العربية", "Español", "Français", "Deutsch"};

    private TranslateClient() {}

    public static void translate(String text, String from, String to, Callback cb) {
        new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                String q = URLEncoder.encode(text, "UTF-8");
                String pair = URLEncoder.encode(from + "|" + to, "UTF-8");
                URL url = new URL("https://api.mymemory.translated.net/get?q="
                        + q + "&langpair=" + pair);
                conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(15000);
                conn.setRequestProperty("User-Agent", "TypestalgicKeyboard/2.0");
                int code = conn.getResponseCode();
                BufferedReader r = new BufferedReader(new InputStreamReader(
                        code >= 400 ? conn.getErrorStream() : conn.getInputStream(),
                        StandardCharsets.UTF_8));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = r.readLine()) != null) sb.append(line);
                r.close();
                JSONObject json = new JSONObject(sb.toString());
                int status = json.optInt("responseStatus", code);
                JSONObject data = json.optJSONObject("responseData");
                String translated = data != null ? data.optString("translatedText", "") : "";
                if (status == 429 || translated.contains("MYMEMORY WARNING")
                        || translated.contains("USED ALL AVAILABLE FREE")) {
                    cb.onError("Free translate limit reached for today. "
                            + "Try again tomorrow — your text was not stored.");
                } else if (status != 200 || translated.isEmpty()) {
                    cb.onError("Translation failed (server said " + status
                            + "). Check internet and try again.");
                } else {
                    cb.onResult(translated);
                }
            } catch (Exception e) {
                cb.onError("No internet connection, or the translate "
                        + "service is unreachable right now.");
            } finally {
                if (conn != null) conn.disconnect();
            }
        }).start();
    }
}
