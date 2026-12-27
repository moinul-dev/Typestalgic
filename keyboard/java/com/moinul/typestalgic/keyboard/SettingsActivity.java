package com.moinul.typestalgic.keyboard;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

/**
 * Setup + settings screen. Two big buttons do the whole job:
 *  1. "Keyboard chalu koro"  -> system input-method settings (turn it on)
 *  2. "Keyboard bachai koro" -> system keyboard picker (select it)
 * Then a test field, sound/vibration/theme/key-size controls, and the
 * privacy note. UI is built in code to keep the app dependency-free.
 */
public class SettingsActivity extends Activity {

    private static final int BG = 0xFF1D1A17;
    private static final int CREAM = 0xFFF3EAD8;
    private static final int MUTED = 0xFFB8A888;
    private static final int RED = 0xFFC0392B;
    private static final int CARD = 0xFF2A2622;

    private TextView statusText;
    private Button themeButton;
    private Button sizeButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        root.setPadding(pad, pad, pad, pad);
        scroll.addView(root);

        root.addView(title("Typestalgic Keyboard"));
        root.addView(body("Round typewriter keys and clack sounds in WhatsApp, "
                + "Facebook — everywhere, for the whole world. English, "
                + "Bangla (ami valo achi → আমি ভালো আছি), Hindi, Arabic, "
                + "Spanish, French and German. Toolbar with clipboard, "
                + "emoji, stickers, GIFs, translate and voice typing. "
                + "Backspace works normally, like every keyboard.", CREAM));
        root.addView(spacer(10));

        statusText = body("", MUTED);
        root.addView(statusText);
        root.addView(spacer(12));

        Button enable = bigButton("1 · Keyboard chalu koro (Turn on)");
        enable.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
        root.addView(enable);
        root.addView(spacer(10));

        Button choose = bigButton("2 · Keyboard bachai koro (Choose)");
        choose.setOnClickListener(v -> {
            InputMethodManager imm =
                    (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) imm.showInputMethodPicker();
        });
        root.addView(choose);
        root.addView(spacer(8));
        root.addView(body("Android shows a scary warning for every keyboard app — "
                + "that is normal. Your typing never leaves your phone. "
                + "Internet is used only when you tap Translate, and the "
                + "microphone only when you tap voice typing.", MUTED));
        root.addView(spacer(18));

        root.addView(sectionTitle("Test it here"));
        EditText test = new EditText(this);
        test.setHint("Ekhane type kore dekho…");
        test.setHintTextColor(MUTED);
        test.setTextColor(CREAM);
        test.setTextSize(18);
        test.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        test.setMinLines(2);
        test.setBackgroundColor(CARD);
        test.setPadding(dp(14), dp(14), dp(14), dp(14));
        root.addView(test);
        root.addView(spacer(18));

        root.addView(sectionTitle("Sound & feel"));
        root.addView(switchRow("Key clack sounds", Prefs.soundOn(this),
                (button, checked) -> Prefs.setSoundOn(this, checked)));

        TextView volumeLabel = body("Sound volume", CREAM);
        root.addView(volumeLabel);
        SeekBar volume = new SeekBar(this);
        volume.setMax(100);
        volume.setProgress(Prefs.volume(this));
        volume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                Prefs.setVolume(SettingsActivity.this, p);
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        root.addView(volume);

        root.addView(switchRow("Vibration on key press", Prefs.vibrationOn(this),
                (button, checked) -> Prefs.setVibrationOn(this, checked)));
        root.addView(spacer(14));

        root.addView(sectionTitle("Look"));
        themeButton = cycleButton("Theme", Prefs.THEME_NAMES[Prefs.theme(this)]);
        themeButton.setOnClickListener(v -> {
            int next = (Prefs.theme(this) + 1) % Prefs.THEME_NAMES.length;
            Prefs.setTheme(this, next);
            themeButton.setText("Theme: " + Prefs.THEME_NAMES[next] + "  (tap to change)");
        });
        root.addView(themeButton);
        root.addView(spacer(8));
        sizeButton = cycleButton("Key size", Prefs.SIZE_NAMES[Prefs.keySize(this)]);
        sizeButton.setOnClickListener(v -> {
            int next = (Prefs.keySize(this) + 1) % Prefs.SIZE_NAMES.length;
            Prefs.setKeySize(this, next);
            sizeButton.setText("Key size: " + Prefs.SIZE_NAMES[next] + "  (tap to change)");
        });
        root.addView(sizeButton);
        root.addView(spacer(8));
        final Button accentButton = cycleButton("Accent colour",
                Prefs.ACCENT_NAMES[Prefs.accent(this)]);
        accentButton.setOnClickListener(v -> {
            int next = (Prefs.accent(this) + 1) % Prefs.ACCENT_NAMES.length;
            Prefs.setAccent(this, next);
            accentButton.setText("Accent colour: " + Prefs.ACCENT_NAMES[next]
                    + "  (tap to change)");
        });
        root.addView(accentButton);
        root.addView(spacer(18));

        root.addView(sectionTitle("Typing help"));
        root.addView(switchRow("Word suggestions (English)", Prefs.suggestionsOn(this),
                (button, checked) -> Prefs.setSuggestionsOn(this, checked)));
        root.addView(switchRow("Autocorrect on space (English)", Prefs.autocorrectOn(this),
                (button, checked) -> Prefs.setAutocorrectOn(this, checked)));
        root.addView(switchRow("Number hints on top row", Prefs.numberHints(this),
                (button, checked) -> Prefs.setNumberHints(this, checked)));
        root.addView(switchRow("Clipboard history (this phone only)",
                Prefs.clipboardHistoryOn(this),
                (button, checked) -> Prefs.setClipboardHistoryOn(this, checked)));
        root.addView(spacer(14));

        root.addView(sectionTitle("Languages (tap language key to cycle)"));
        final java.util.List<String> enabled =
                Languages.enabledList(Prefs.enabledLanguages(this));
        for (final String code : Languages.CODES) {
            root.addView(switchRow(Languages.name(code), enabled.contains(code),
                    (button, checked) -> {
                        java.util.List<String> list = Languages.enabledList(
                                Prefs.enabledLanguages(SettingsActivity.this));
                        if (checked) {
                            if (!list.contains(code)) list.add(code);
                        } else if (!Languages.EN.equals(code) && list.size() > 1) {
                            list.remove(code);
                        }
                        StringBuilder sb = new StringBuilder();
                        for (String x : list) {
                            if (sb.length() > 0) sb.append(",");
                            sb.append(x);
                        }
                        Prefs.setEnabledLanguages(SettingsActivity.this, sb.toString());
                    }));
        }
        root.addView(spacer(14));

        root.addView(sectionTitle("Feature tour"));
        root.addView(body("⊞ Features drawer — next language, autofill, "
                + "stickers, GIFs, one-handed, text editing, resize, "
                + "floating keyboard, undo, share.\n"
                + "📋 Clipboard history with pin. 🙂 Emoji. "
                + "文A Translate (free, daily limit). 🎤 Voice typing.\n"
                + "Long-press a letter for accents (à á ä) or numbers "
                + "on the top row. Hold backspace to delete words. "
                + "Undo brings back deleted text.", CREAM));
        root.addView(spacer(14));

        root.addView(sectionTitle("How Bangla typing works"));
        root.addView(body("Tap the বাং key on the keyboard, then type Banglish:\n"
                + "ami → আমি · tumi → তুমি · valo → ভালো · kemon acho → কেমন আছো\n"
                + "dhonnobad → ধন্যবাদ · bangladesh → বাংলাদেশ\n"
                + "The Bangla word appears above the keys while you type. "
                + "Space finishes the word. Capital letters give ট ড ণ ড় ঈ ঊ "
                + "(Ta = টা, Da = ডা). Tap EN to go back to English.", CREAM));
        root.addView(spacer(14));
        root.addView(body("Privacy: no account, no ads, no analytics. "
                + "Typing, clipboard history and settings stay on your "
                + "phone. Internet is used only for the Translate panel "
                + "(only the text you translate, sent to the free MyMemory "
                + "service) and the microphone only for voice typing. "
                + "Made by Moinul Islam · Moinul Studio.", MUTED));

        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        String current = Settings.Secure.getString(
                getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD);
        boolean active = current != null && current.contains(getPackageName());
        statusText.setText(active
                ? "✓ Typestalgic Keyboard is your current keyboard. Open WhatsApp and type!"
                : "Not selected yet — do step 1, then step 2 above.");
        statusText.setTextColor(active ? 0xFF9BC53D : MUTED);
    }

    // ------------------------------------------------------------------
    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private TextView title(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(CREAM);
        tv.setTextSize(28);
        tv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        return tv;
    }

    private TextView sectionTitle(String text) {
        TextView tv = new TextView(this);
        tv.setText(text.toUpperCase());
        tv.setTextColor(RED);
        tv.setTextSize(13);
        tv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tv.setPadding(0, 0, 0, dp(8));
        return tv;
    }

    private TextView body(String text, int color) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(color);
        tv.setTextSize(15);
        tv.setLineSpacing(0, 1.25f);
        return tv;
    }

    private Button bigButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(17);
        b.setTextColor(CREAM);
        b.setBackgroundColor(RED);
        b.setPadding(dp(16), dp(16), dp(16), dp(16));
        b.setAllCaps(false);
        return b;
    }

    private Button cycleButton(String label, String value) {
        Button b = new Button(this);
        b.setText(label + ": " + value + "  (tap to change)");
        b.setTextSize(15);
        b.setTextColor(CREAM);
        b.setBackgroundColor(CARD);
        b.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        b.setPadding(dp(16), dp(14), dp(16), dp(14));
        b.setAllCaps(false);
        return b;
    }

    private View switchRow(String label, boolean checked,
                           android.widget.CompoundButton.OnCheckedChangeListener listener) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView tv = body(label, CREAM);
        tv.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        Switch sw = new Switch(this);
        sw.setChecked(checked);
        sw.setOnCheckedChangeListener(listener);
        row.addView(tv);
        row.addView(sw);
        row.setPadding(0, dp(6), 0, dp(6));
        return row;
    }

    private View spacer(int heightDp) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(heightDp)));
        return v;
    }
}
