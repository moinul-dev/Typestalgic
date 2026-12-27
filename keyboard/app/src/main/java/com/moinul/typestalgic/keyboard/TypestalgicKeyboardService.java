package com.moinul.typestalgic.keyboard;

import android.Manifest;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.inputmethodservice.InputMethodService;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputContentInfo;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;


import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

/**
 * Typestalgic Keyboard v2 IME — Gboard-style feature bar in Typestalgic's
 * own round-key typewriter design, usable worldwide:
 * toolbar (drawer, settings, theme, clipboard, emoji, translate, voice),
 * feature drawer (next language, autofill, stickers, GIFs, one-handed,
 * text editing, share, resize, floating, undo), clipboard history,
 * English suggestions, Bangla + Hindi phonetic, Arabic/Spanish/French/
 * German layouts.
 *
 * Privacy: typing never leaves the phone. The only network call is the
 * Translate panel, sending only text the user explicitly translates.
 * Microphone is used only when voice typing is tapped.
 * Backspace deletes normally, always.
 */
public class TypestalgicKeyboardService extends InputMethodService
        implements KeyboardView.Listener {

    private static final String DOWNLOAD_URL =
            "https://github.com/moinul-dev/typestalgic/releases/latest/download/Typestalgic-Keyboard-2.0.apk";

    private KeyboardView keyboardView;
    private FrameLayout root;
    private LinearLayout column;
    private LinearLayout toolbar;
    private LinearLayout suggestionBar;
    private FrameLayout panelContainer;
    private TextView dragHandle;
    private SoundEngine sound;
    private String language = Languages.EN;
    private final StringBuilder composing = new StringBuilder(); // phonetic buffer
    private EditorInfo currentEditor;
    private String currentPanel = null;

    // Undo stack: each entry {kind, text} kind: C=committed, D=deleted
    private final Deque<String[]> undoStack = new ArrayDeque<>();
    private boolean applyingUndo = false;

    // Translate panel state
    private final StringBuilder translateBuffer = new StringBuilder();
    private TextView translateSourceView;
    private TextView translateResultView;
    private String translateResult = "";

    private SpeechRecognizer recognizer;
    private boolean listening = false;
    private ClipboardManager.OnPrimaryClipChangedListener clipListener;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    // ------------------------------------------------------------------
    @Override
    public void onCreate() {
        super.onCreate();
        sound = new SoundEngine();
        language = Prefs.language(this);
        EnglishSuggest.ensureLoaded(this);
        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (cm != null) {
            clipListener = () -> {
                if (!Prefs.clipboardHistoryOn(this)) return;
                try {
                    ClipData clip = cm.getPrimaryClip();
                    if (clip != null && clip.getItemCount() > 0) {
                        CharSequence t = clip.getItemAt(0).coerceToText(this);
                        if (t != null) ClipboardStore.add(this, t.toString());
                    }
                } catch (Exception ignored) {}
                refreshSuggestionBar();
            };
            cm.addPrimaryClipChangedListener(clipListener);
        }
    }

    @Override
    public void onDestroy() {
        if (sound != null) sound.release();
        if (recognizer != null) { recognizer.destroy(); recognizer = null; }
        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (cm != null && clipListener != null) {
            cm.removePrimaryClipChangedListener(clipListener);
        }
        super.onDestroy();
    }

    @Override
    public View onCreateInputView() {
        root = new FrameLayout(this);
        column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);

        dragHandle = new TextView(this);
        dragHandle.setText("⠿  drag to move  ⠿");
        dragHandle.setGravity(Gravity.CENTER);
        dragHandle.setTextSize(12);
        dragHandle.setPadding(0, dp(6), 0, dp(6));
        dragHandle.setVisibility(View.GONE);
        setupDrag();
        column.addView(dragHandle);

        toolbar = new LinearLayout(this);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        column.addView(toolbar);

        suggestionBar = new LinearLayout(this);
        suggestionBar.setOrientation(LinearLayout.HORIZONTAL);
        suggestionBar.setGravity(Gravity.CENTER_VERTICAL);
        column.addView(suggestionBar);

        panelContainer = new FrameLayout(this);
        panelContainer.setVisibility(View.GONE);
        column.addView(panelContainer);

        keyboardView = new KeyboardView(this);
        keyboardView.setListener(this);
        column.addView(keyboardView);

        root.addView(column, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        applySettingsToView();
        buildToolbar();
        refreshSuggestionBar();
        return root;
    }

    @Override
    public void onStartInput(EditorInfo attribute, boolean restarting) {
        super.onStartInput(attribute, restarting);
        currentEditor = attribute;
        composing.setLength(0);
        language = Prefs.language(this);
        if (keyboardView != null) {
            applySettingsToView();
            buildToolbar();
            refreshSuggestionBar();
        }
    }

    @Override
    public void onWindowShown() {
        super.onWindowShown();
        if (keyboardView != null) {
            language = Prefs.language(this);
            applySettingsToView();
            buildToolbar();
            refreshSuggestionBar();
        }
    }

    @Override
    public void onFinishInput() {
        commitComposing();
        closePanel();
        super.onFinishInput();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (keyboardView != null) {
            keyboardView.setCompact(
                    newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE);
        }
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private void applySettingsToView() {
        if (keyboardView == null) return;
        keyboardView.applySettings(Prefs.theme(this), Prefs.accent(this),
                Prefs.keySize(this), Prefs.heightScale(this),
                Prefs.numberHints(this), language);
        keyboardView.setCompact(getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE);
        int[] c = keyboardView.colors();
        if (root != null) root.setBackgroundColor(c[0]);
        if (toolbar != null) toolbar.setBackgroundColor(c[0]);
        if (suggestionBar != null) suggestionBar.setBackgroundColor(c[0]);
        if (panelContainer != null) panelContainer.setBackgroundColor(c[0]);
        if (dragHandle != null) {
            dragHandle.setBackgroundColor(c[1]);
            dragHandle.setTextColor(c[7]);
        }
        applyWindowMode();
    }

    /** One-handed shrink / floating window margins. */
    private void applyWindowMode() {
        if (column == null || root == null) return;
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) column.getLayoutParams();
        int screenW = getResources().getDisplayMetrics().widthPixels;
        boolean floating = Prefs.floating(this);
        int oneHand = Prefs.oneHanded(this);
        dragHandle.setVisibility(floating ? View.VISIBLE : View.GONE);
        if (floating) {
            lp.width = (int) (screenW * 0.88f);
            lp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
            lp.leftMargin = dp(8); lp.rightMargin = dp(8);
            lp.bottomMargin = dp(28);
            column.setBackground(roundedBg(keyboardView.colors()[1], 18));
            column.setPadding(dp(4), dp(2), dp(4), dp(4));
        } else if (oneHand != Prefs.ONEHAND_OFF) {
            lp.width = (int) (screenW * 0.82f);
            lp.gravity = Gravity.BOTTOM
                    | (oneHand == Prefs.ONEHAND_LEFT ? Gravity.START : Gravity.END);
            lp.leftMargin = 0; lp.rightMargin = 0; lp.bottomMargin = 0;
            column.setBackgroundColor(Color.TRANSPARENT);
            column.setPadding(0, 0, 0, 0);
        } else {
            lp.width = ViewGroup.LayoutParams.MATCH_PARENT;
            lp.gravity = Gravity.BOTTOM;
            lp.leftMargin = 0; lp.rightMargin = 0; lp.bottomMargin = 0;
            column.setBackgroundColor(Color.TRANSPARENT);
            column.setPadding(0, 0, 0, 0);
        }
        column.setLayoutParams(lp);
    }

    private GradientDrawable roundedBg(int color, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    private void setupDrag() {
        final float[] last = new float[2];
        dragHandle.setOnTouchListener((v, e) -> {
            FrameLayout.LayoutParams lp =
                    (FrameLayout.LayoutParams) column.getLayoutParams();
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    last[0] = e.getRawX(); last[1] = e.getRawY();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    int dx = (int) (e.getRawX() - last[0]);
                    int dy = (int) (e.getRawY() - last[1]);
                    last[0] = e.getRawX(); last[1] = e.getRawY();
                    lp.gravity = Gravity.BOTTOM | Gravity.START;
                    lp.leftMargin = Math.max(0, lp.leftMargin + dx);
                    lp.bottomMargin = Math.max(0, lp.bottomMargin - dy);
                    column.setLayoutParams(lp);
                    return true;
                default:
                    return true;
            }
        });
    }

    // ------------------------------------------------------------------
    // Toolbar + suggestion bar
    // ------------------------------------------------------------------
    private void buildToolbar() {
        if (toolbar == null || keyboardView == null) return;
        toolbar.removeAllViews();
        int[] c = keyboardView.colors();
        toolbar.addView(toolButton("⊞", "Features", v -> togglePanel("drawer")));
        toolbar.addView(toolButton("⚙", "Settings", v -> openSettings()));
        toolbar.addView(toolButton("🎨", "Theme", v -> togglePanel("theme")));
        toolbar.addView(toolButton("📋", "Clipboard", v -> togglePanel("clipboard")));
        toolbar.addView(toolButton("🙂", "Emoji", v -> {
            closePanel();
            if (keyboardView.isEmojiLayer()) keyboardView.showLetters();
            else keyboardView.showEmojiLayer();
        }));
        toolbar.addView(toolButton("文A", "Translate", v -> togglePanel("translate")));
        toolbar.addView(toolButton(listening ? "🔴" : "🎤", "Voice", v -> toggleVoice()));
        // language name at the end
        TextView lang = new TextView(this);
        lang.setText(Languages.shortName(language));
        lang.setTextColor(c[7]);
        lang.setTextSize(12);
        lang.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        lang.setGravity(Gravity.CENTER);
        lang.setPadding(dp(6), dp(10), dp(10), dp(10));
        lang.setOnClickListener(v -> togglePanel("language"));
        toolbar.addView(lang, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    }

    private Button toolButton(String icon, String desc, View.OnClickListener l) {
        int[] c = keyboardView.colors();
        Button b = new Button(this);
        b.setText(icon);
        b.setContentDescription(desc);
        b.setTextSize(icon.length() > 1 ? 14 : 18);
        b.setTextColor(c[7]);
        b.setBackgroundColor(Color.TRANSPARENT);
        b.setPadding(dp(10), dp(8), dp(10), dp(8));
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setOnClickListener(l);
        return b;
    }

    private void refreshSuggestionBar() {
        if (suggestionBar == null || keyboardView == null) return;
        suggestionBar.removeAllViews();
        int[] c = keyboardView.colors();
        List<String> chips = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();

        if (Languages.isPhonetic(language) && composing.length() > 0) {
            String word = composing.toString();
            String main = convertPhonetic(word);
            String alt = convertPhoneticAlt(word);
            chips.add(main);
            actions.add(() -> commitSuggestion(main));
            if (alt != null && !alt.equals(main)) {
                chips.add(alt);
                actions.add(() -> commitSuggestion(alt));
            }
            chips.add(word);
            actions.add(() -> commitSuggestion(word));
        } else if (Prefs.suggestionsOn(this) && Languages.EN.equals(language)) {
            String current = currentWord();
            if (current != null && current.length() >= 2) {
                for (String s : EnglishSuggest.suggest(this, current, 3)) {
                    chips.add(s);
                    actions.add(() -> replaceCurrentWord(s));
                }
            }
        }
        if (chips.isEmpty()) {
            // Paste chip + undo chip when available, else a quiet hint.
            String clip = primaryClipText();
            if (clip != null && !clip.isEmpty()) {
                chips.add("📋 Paste");
                actions.add(this::pastePrimary);
            }
            if (!undoStack.isEmpty()) {
                chips.add("↩ Undo");
                actions.add(this::doUndo);
            }
            if (chips.isEmpty()) {
                TextView hint = new TextView(this);
                hint.setText(Languages.isPhonetic(language)
                        ? (Languages.BN.equals(language)
                                ? "Banglish likho → বাংলা hobe"
                                : "Hinglish likho → हिन्दी hoga")
                        : "T Y P E S T A L G I C");
                hint.setTextColor(c[7]);
                hint.setAlpha(0.55f);
                hint.setTextSize(12);
                hint.setTypeface(Typeface.MONOSPACE);
                hint.setGravity(Gravity.CENTER);
                suggestionBar.addView(hint, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(34)));
                return;
            }
        }
        for (int i = 0; i < chips.size(); i++) {
            final Runnable action = actions.get(i);
            Button b = new Button(this);
            b.setText(chips.get(i));
            b.setTextSize(15);
            b.setTextColor(i == 0 ? c[5] : c[7]);
            b.setTypeface(i == 0 ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            b.setBackground(roundedBg(i == 0 ? c[2] : c[1], 16));
            b.setPadding(dp(14), dp(4), dp(14), dp(4));
            b.setAllCaps(false);
            b.setOnClickListener(v -> { action.run(); onFeedback(0); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, dp(36), 1f);
            lp.setMargins(dp(4), dp(2), dp(4), dp(2));
            suggestionBar.addView(b, lp);
        }
    }

    private String primaryClipText() {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip() != null
                    && cm.getPrimaryClip().getItemCount() > 0) {
                CharSequence t = cm.getPrimaryClip().getItemAt(0).coerceToText(this);
                return t != null ? t.toString() : null;
            }
        } catch (Exception ignored) {}
        return null;
    }

    private void pastePrimary() {
        String t = primaryClipText();
        if (t != null && !t.isEmpty()) commitTextTracked(t);
    }

    private String currentWord() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return null;
        CharSequence before = ic.getTextBeforeCursor(48, 0);
        if (before == null) return null;
        int i = before.length();
        while (i > 0 && Character.isLetter(before.charAt(i - 1))) i--;
        return before.subSequence(i, before.length()).toString();
    }

    private void replaceCurrentWord(String replacement) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        String current = currentWord();
        if (current == null || current.isEmpty()) return;
        // Keep the capitalisation the user started with.
        String out = replacement;
        if (Character.isUpperCase(current.charAt(0)) && !out.isEmpty()) {
            out = Character.toUpperCase(out.charAt(0)) + out.substring(1);
        }
        ic.beginBatchEdit();
        ic.deleteSurroundingText(current.length(), 0);
        ic.commitText(out + " ", 1);
        ic.endBatchEdit();
        recordUndo("R", current, out + " ");
        refreshSuggestionBar();
    }

    private void commitSuggestion(String word) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        composing.setLength(0);
        ic.commitText(word + " ", 1);
        recordUndo("C", word + " ", null);
        refreshSuggestionBar();
    }

    // ------------------------------------------------------------------
    // Undo
    // ------------------------------------------------------------------
    private void recordUndo(String kind, String text, String extra) {
        if (applyingUndo || text == null || text.isEmpty()) return;
        undoStack.push(new String[]{kind, text, extra});
        while (undoStack.size() > 50) undoStack.removeLast();
    }

    private void doUndo() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null || undoStack.isEmpty()) {
            toast("Nothing to undo");
            return;
        }
        String[] entry = undoStack.pop();
        applyingUndo = true;
        try {
            ic.beginBatchEdit();
            switch (entry[0]) {
                case "C": // was committed -> delete it
                    ic.deleteSurroundingText(entry[1].length(), 0);
                    break;
                case "D": // was deleted -> put it back
                    ic.commitText(entry[1], 1);
                    break;
                case "R": // replaced old with new
                    ic.deleteSurroundingText(entry[2].length(), 0);
                    ic.commitText(entry[1], 1);
                    break;
            }
            ic.endBatchEdit();
        } finally {
            applyingUndo = false;
        }
        refreshSuggestionBar();
    }

    private void commitTextTracked(String text) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        commitComposing();
        ic.commitText(text, 1);
        recordUndo("C", text, null);
        refreshSuggestionBar();
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    // ------------------------------------------------------------------
    // Panels (drawer / clipboard / sticker / gif / textedit / translate /
    // theme / language / resize / autofill)
    // ------------------------------------------------------------------
    private void togglePanel(String name) {
        if (name.equals(currentPanel)) closePanel();
        else openPanel(name);
        onFeedback(0);
    }

    private void closePanel() {
        currentPanel = null;
        if (panelContainer != null) {
            panelContainer.setVisibility(View.GONE);
            panelContainer.removeAllViews();
        }
        if (keyboardView != null) keyboardView.setVisibility(View.VISIBLE);
    }

    private void openPanel(String name) {
        currentPanel = name;
        panelContainer.removeAllViews();
        panelContainer.setVisibility(View.VISIBLE);
        // Translate + resize keep the keys visible; others replace them.
        boolean keepKeys = name.equals("translate") || name.equals("resize");
        keyboardView.setVisibility(keepKeys ? View.VISIBLE : View.GONE);
        View panel;
        switch (name) {
            case "drawer": panel = buildDrawer(); break;
            case "clipboard": panel = buildClipboardPanel(); break;
            case "sticker": panel = buildStickerPanel(false); break;
            case "gif": panel = buildStickerPanel(true); break;
            case "textedit": panel = buildTextEditPanel(); break;
            case "translate": panel = buildTranslatePanel(); break;
            case "theme": panel = buildThemePanel(); break;
            case "language": panel = buildLanguagePanel(); break;
            case "resize": panel = buildResizePanel(); break;
            case "autofill": panel = buildAutofillPanel(); break;
            default: panel = buildDrawer();
        }
        panelContainer.addView(panel, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private LinearLayout panelRoot(String title) {
        int[] c = keyboardView.colors();
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(12), dp(8), dp(12), dp(12));
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(c[7]);
        t.setTextSize(15);
        t.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        head.addView(t, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button close = toolButton("✕", "Close", v -> closePanel());
        head.addView(close);
        root.addView(head);
        return root;
    }

    private Button panelButton(String label, View.OnClickListener l) {
        int[] c = keyboardView.colors();
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(14);
        b.setTextColor(c[5]);
        b.setBackground(roundedBg(c[2], 14));
        b.setPadding(dp(10), dp(12), dp(10), dp(12));
        b.setAllCaps(false);
        b.setOnClickListener(l);
        return b;
    }

    private TextView panelText(String text, float size) {
        int[] c = keyboardView.colors();
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(c[7]);
        tv.setTextSize(size);
        tv.setLineSpacing(0, 1.25f);
        return tv;
    }

    private View buildDrawer() {
        LinearLayout root = panelRoot("FEATURES");
        String[][] items = {
                {"🌐\nNext language", "nextlang"},
                {"🔑\nAutofill", "autofill"},
                {"🏷️\nSticker", "sticker"},
                {"🎞️\nGIF", "gif"},
                {"📋\nClipboard", "clipboard"},
                {"✏️\nText edit", "textedit"},
                {"↩\nUndo", "undo"},
                {"文A\nTranslate", "translate"},
                {"🎤\nVoice", "voice"},
                {"🎨\nTheme", "theme"},
                {"🖐️\nOne-handed", "onehand"},
                {"↔️\nResize", "resize"},
                {"🪟\nFloating", "floating"},
                {"🔗\nShare keyboard", "share"},
                {"🌍\nLanguages", "language"},
                {"⚙\nSettings", "settings"},
        };
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(4);
        for (String[] item : items) {
            Button b = panelButton(item[0], v -> drawerAction(item[1]));
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = 0;
            lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            lp.setMargins(dp(4), dp(4), dp(4), dp(4));
            grid.addView(b, lp);
        }
        root.addView(grid);
        return root;
    }

    private void drawerAction(String action) {
        switch (action) {
            case "nextlang": onLangCycle(); closePanel(); break;
            case "autofill": openPanel("autofill"); break;
            case "sticker": openPanel("sticker"); break;
            case "gif": openPanel("gif"); break;
            case "clipboard": openPanel("clipboard"); break;
            case "textedit": openPanel("textedit"); break;
            case "undo": doUndo(); closePanel(); break;
            case "translate": openPanel("translate"); break;
            case "voice": closePanel(); toggleVoice(); break;
            case "theme": openPanel("theme"); break;
            case "onehand": {
                int cur = Prefs.oneHanded(this);
                int next = cur == Prefs.ONEHAND_OFF ? Prefs.ONEHAND_RIGHT
                        : cur == Prefs.ONEHAND_RIGHT ? Prefs.ONEHAND_LEFT
                        : Prefs.ONEHAND_OFF;
                Prefs.setOneHanded(this, next);
                if (next != Prefs.ONEHAND_OFF) Prefs.setFloating(this, false);
                applyWindowMode();
                toast(next == Prefs.ONEHAND_OFF ? "One-handed off"
                        : next == Prefs.ONEHAND_RIGHT ? "One-handed: right" : "One-handed: left");
                closePanel();
                break;
            }
            case "resize": openPanel("resize"); break;
            case "floating": {
                boolean f = !Prefs.floating(this);
                Prefs.setFloating(this, f);
                if (f) Prefs.setOneHanded(this, Prefs.ONEHAND_OFF);
                applyWindowMode();
                toast(f ? "Floating keyboard — drag the top bar" : "Floating off");
                closePanel();
                break;
            }
            case "share": shareKeyboard(); closePanel(); break;
            case "language": openPanel("language"); break;
            case "settings": closePanel(); openSettings(); break;
        }
        onFeedback(0);
    }

    private void openSettings() {
        Intent i = new Intent(this, SettingsActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
    }

    private void shareKeyboard() {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT,
                "Typestalgic Keyboard — round typewriter keys, clack sounds, "
                        + "English + Bangla + Hindi + Arabic and more. Free:\n"
                        + DOWNLOAD_URL);
        Intent chooser = Intent.createChooser(i, "Share Typestalgic Keyboard");
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(chooser);
    }

    private View buildClipboardPanel() {
        LinearLayout root = panelRoot("CLIPBOARD");
        List<ClipboardStore.Item> items = ClipboardStore.load(this);
        if (items.isEmpty()) {
            root.addView(panelText("Nothing copied yet. Copy any text and it "
                    + "will appear here — stored only on this phone.", 14));
        } else {
            ScrollView scroll = new ScrollView(this);
            LinearLayout list = new LinearLayout(this);
            list.setOrientation(LinearLayout.VERTICAL);
            for (int i = 0; i < items.size(); i++) {
                final int index = i;
                ClipboardStore.Item item = items.get(i);
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                Button paste = panelButton(
                        (item.pinned ? "📌 " : "") + shorten(item.text, 60), v -> {
                            commitTextTracked(item.text);
                            closePanel();
                        });
                paste.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
                row.addView(paste, new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                row.addView(toolButton(item.pinned ? "📌" : "📍", "Pin", v -> {
                    ClipboardStore.togglePin(this, index);
                    openPanel("clipboard");
                }));
                row.addView(toolButton("🗑", "Delete", v -> {
                    ClipboardStore.remove(this, index);
                    openPanel("clipboard");
                }));
                list.addView(row);
            }
            scroll.addView(list);
            scroll.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(230)));
            root.addView(scroll);
        }
        Button clear = panelButton("Clear history (pinned stay)", v -> {
            ClipboardStore.clearUnpinned(this);
            openPanel("clipboard");
        });
        root.addView(clear);
        return root;
    }

    private String shorten(String s, int max) {
        String one = s.replace("\n", " ");
        return one.length() > max ? one.substring(0, max) + "…" : one;
    }

    private View buildStickerPanel(boolean gif) {
        LinearLayout root = panelRoot(gif ? "GIF" : "STICKERS");
        root.addView(panelText(gif
                ? "Built-in animated GIFs (no internet needed). "
                        + "Tap one to send it in apps that accept GIFs."
                : "Built-in typewriter stickers. Tap one to send it "
                        + "in apps that accept images.", 13));
        String folder = gif ? "gifs" : "stickers";
        String[] files;
        try {
            files = getAssets().list(folder);
        } catch (Exception e) {
            files = new String[0];
        }
        if (files == null) files = new String[0];
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(4);
        // Text stickers first (work everywhere).
        if (!gif) {
            String[] textStickers = {"(◕‿◕)", "¯\\_(ツ)_/¯", "(╯°□°)╯", "♡ ♡ ♡",
                    "★ THANK YOU ★", "☕", "✿◠‿◠", "( •_•)>⌐■-■"};
            for (String ts : textStickers) {
                Button b = panelButton(ts, v -> { commitTextTracked(ts); closePanel(); });
                GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
                lp.width = 0;
                lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
                lp.setMargins(dp(4), dp(4), dp(4), dp(4));
                grid.addView(b, lp);
            }
        }
        for (String f : files) {
            if (f.endsWith(".txt")) continue;
            final String path = folder + "/" + f;
            String label = f.replaceAll("\\.(png|gif)$", "").replace('_', ' ');
            Button b = panelButton((gif ? "🎞️ " : "🏷️ ") + label,
                    v -> sendAssetImage(path, gif ? "image/gif" : "image/png"));
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = 0;
            lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            lp.setMargins(dp(4), dp(4), dp(4), dp(4));
            grid.addView(b, lp);
        }
        ScrollView scroll = new ScrollView(this);
        scroll.addView(grid);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(250)));
        root.addView(scroll);
        return root;
    }

    /** Send a bundled sticker/GIF via commitContent (rich content). */
    private void sendAssetImage(String assetPath, String mime) {
        InputConnection ic = getCurrentInputConnection();
        EditorInfo ei = currentEditor;
        if (ic == null || ei == null) return;
        if (Build.VERSION.SDK_INT < 25) {
            toast("Stickers need Android 7.1 or newer on this phone.");
            return;
        }
        boolean supported = false;
        if (ei.contentMimeTypes != null) {
            for (String m : ei.contentMimeTypes) {
                if (m.equals(mime) || m.equals("image/*") || m.equals("*/*")) {
                    supported = true;
                    break;
                }
            }
        }
        if (!supported) {
            toast("This app doesn't accept " + (mime.contains("gif") ? "GIFs" : "stickers")
                    + " from the keyboard. Try WhatsApp or Messenger.");
            return;
        }
        try {
            File dir = new File(getCacheDir(), "shared");
            if (!dir.exists()) dir.mkdirs();
            String name = assetPath.substring(assetPath.lastIndexOf('/') + 1);
            File out = new File(dir, name);
            try (InputStream in = getAssets().open(assetPath);
                 FileOutputStream fos = new FileOutputStream(out)) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
            }
            Uri uri = Uri.parse("content://" + getPackageName()
                    + ".stickers/shared/" + name);
            if (ei.packageName != null) {
                grantUriPermission(ei.packageName, uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION);
            }
            InputContentInfo info = new InputContentInfo(uri,
                    new android.content.ClipDescription(name, new String[]{mime}),
                    null);
            boolean ok = ic.commitContent(info,
                    InputConnection.INPUT_CONTENT_GRANT_READ_URI_PERMISSION, null);
            if (ok) closePanel();
            else toast("Couldn't send here — the app refused it.");
        } catch (Exception e) {
            toast("Couldn't send that file.");
        }
    }

    private boolean selectMode = false;

    private View buildTextEditPanel() {
        LinearLayout root = panelRoot("TEXT EDITING");
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(4);
        Object[][] actions = {
                {"⬅", (Runnable) () -> sendArrow(KeyEvent.KEYCODE_DPAD_LEFT)},
                {"⬆", (Runnable) () -> sendArrow(KeyEvent.KEYCODE_DPAD_UP)},
                {"⬇", (Runnable) () -> sendArrow(KeyEvent.KEYCODE_DPAD_DOWN)},
                {"➡", (Runnable) () -> sendArrow(KeyEvent.KEYCODE_DPAD_RIGHT)},
                {selectMode ? "☑ Select" : "☐ Select", (Runnable) () -> {
                    selectMode = !selectMode;
                    openPanel("textedit");
                }},
                {"Select all", (Runnable) () -> contextAction(android.R.id.selectAll)},
                {"✂ Cut", (Runnable) () -> contextAction(android.R.id.cut)},
                {"⧉ Copy", (Runnable) () -> contextAction(android.R.id.copy)},
                {"📋 Paste", (Runnable) this::pastePrimary},
                {"⌫ Delete", (Runnable) this::onBackspace},
                {"↩ Undo", (Runnable) this::doUndo},
                {"Done", (Runnable) this::closePanel},
        };
        for (Object[] a : actions) {
            final Runnable r = (Runnable) a[1];
            Button b = panelButton((String) a[0], v -> { r.run(); onFeedback(0); });
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = 0;
            lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            lp.setMargins(dp(4), dp(4), dp(4), dp(4));
            grid.addView(b, lp);
        }
        root.addView(grid);
        root.addView(panelText("Tip: turn on Select, then use arrows to "
                + "highlight text, then Cut or Copy.", 13));
        return root;
    }

    private void sendArrow(int keyCode) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        int meta = selectMode ? KeyEvent.META_SHIFT_ON : 0;
        ic.sendKeyEvent(new KeyEvent(0, 0, KeyEvent.ACTION_DOWN, keyCode, 0, meta));
        ic.sendKeyEvent(new KeyEvent(0, 0, KeyEvent.ACTION_UP, keyCode, 0, meta));
    }

    private void contextAction(int id) {
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) ic.performContextMenuAction(id);
        refreshSuggestionBar();
    }

    private View buildAutofillPanel() {
        LinearLayout root = panelRoot("AUTOFILL");
        root.addView(panelText("Passwords and addresses are filled by "
                + "Android's own autofill service (for security, keyboards "
                + "can't read them). When a login field asks, Android shows "
                + "your saved details above the keyboard automatically.\n\n"
                + "Quick options:", 14));
        root.addView(panelButton("📋 Paste copied text", v -> {
            pastePrimary();
            closePanel();
        }));
        root.addView(panelButton("📋 Open clipboard history", v -> openPanel("clipboard")));
        root.addView(panelButton("⚙ Android autofill settings", v -> {
            try {
                Intent i = new Intent(Settings.ACTION_REQUEST_SET_AUTOFILL_SERVICE);
                i.setData(Uri.parse("package:" + getPackageName()));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            } catch (Exception e) {
                try {
                    Intent i = new Intent(Settings.ACTION_SETTINGS);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                } catch (Exception ignored) {}
            }
            closePanel();
        }));
        return root;
    }

    private View buildThemePanel() {
        LinearLayout root = panelRoot("THEME");
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(3);
        for (int i = 0; i < Prefs.THEME_NAMES.length; i++) {
            final int theme = i;
            String label = (Prefs.theme(this) == i ? "● " : "○ ") + Prefs.THEME_NAMES[i];
            Button b = panelButton(label, v -> {
                Prefs.setTheme(this, theme);
                applySettingsToView();
                buildToolbar();
                refreshSuggestionBar();
                openPanel("theme");
            });
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = 0;
            lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            lp.setMargins(dp(4), dp(4), dp(4), dp(4));
            grid.addView(b, lp);
        }
        root.addView(grid);
        root.addView(panelText("Accent colour:", 13));
        LinearLayout accents = new LinearLayout(this);
        accents.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < Prefs.ACCENTS.length; i++) {
            final int idx = i;
            Button dot = new Button(this);
            dot.setText(Prefs.accent(this) == i ? "●" : "○");
            dot.setTextColor(Prefs.ACCENTS[i] == 0
                    ? keyboardView.colors()[7] : Prefs.ACCENTS[i]);
            dot.setTextSize(20);
            dot.setBackgroundColor(Color.TRANSPARENT);
            dot.setMinWidth(0);
            dot.setMinimumWidth(0);
            dot.setPadding(dp(8), dp(4), dp(8), dp(4));
            dot.setOnClickListener(v -> {
                Prefs.setAccent(this, idx);
                applySettingsToView();
                openPanel("theme");
            });
            accents.addView(dot);
        }
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.addView(accents);
        root.addView(hs);
        return root;
    }

    private View buildLanguagePanel() {
        LinearLayout root = panelRoot("LANGUAGES");
        root.addView(panelText("Tap a language to use it now. "
                + "✓ = included when you tap the language key to cycle.", 13));
        List<String> enabled = Languages.enabledList(Prefs.enabledLanguages(this));
        ScrollView scroll = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        for (String code : Languages.CODES) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            Button name = panelButton(
                    (code.equals(language) ? "● " : "○ ") + Languages.name(code),
                    v -> {
                        setLanguage(code);
                        closePanel();
                    });
            name.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            row.addView(name, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            boolean isEnabled = enabled.contains(code);
            Button check = toolButton(isEnabled ? "☑" : "☐", "Cycle", v -> {
                List<String> list2 = Languages.enabledList(Prefs.enabledLanguages(this));
                if (list2.contains(code)) {
                    if (list2.size() > 1 && !Languages.EN.equals(code)) list2.remove(code);
                } else {
                    list2.add(code);
                }
                StringBuilder sb = new StringBuilder();
                for (String s : list2) {
                    if (sb.length() > 0) sb.append(",");
                    sb.append(s);
                }
                Prefs.setEnabledLanguages(this, sb.toString());
                openPanel("language");
            });
            row.addView(check);
            list.addView(row);
        }
        scroll.addView(list);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(260)));
        root.addView(scroll);
        return root;
    }

    private View buildResizePanel() {
        LinearLayout root = panelRoot("RESIZE");
        LinearLayout sizes = new LinearLayout(this);
        sizes.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < Prefs.SIZE_NAMES.length; i++) {
            final int size = i;
            Button b = panelButton(
                    (Prefs.keySize(this) == i ? "● " : "") + Prefs.SIZE_NAMES[i], v -> {
                        Prefs.setKeySize(this, size);
                        applySettingsToView();
                        openPanel("resize");
                    });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(dp(3), dp(3), dp(3), dp(3));
            sizes.addView(b, lp);
        }
        root.addView(sizes);
        root.addView(panelText("Fine height:", 13));
        SeekBar seek = new SeekBar(this);
        seek.setMax(50);
        seek.setProgress((int) ((Prefs.heightScale(this) - 0.8f) * 100));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                if (!fromUser) return;
                Prefs.setHeightScale(TypestalgicKeyboardService.this, 0.8f + p / 100f);
                applySettingsToView();
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        root.addView(seek);
        return root;
    }

    private View buildTranslatePanel() {
        LinearLayout root = panelRoot("TRANSLATE");
        String from = language;
        root.addView(panelText("Type below with the keys, choose a language, "
                + "tap Translate. Only this text is sent to the free "
                + "MyMemory service — normal typing never leaves your phone.", 12));
        translateSourceView = panelText(
                translateBuffer.length() == 0
                        ? "Type here… (" + Languages.name(from) + ")"
                        : translateBuffer.toString(), 16);
        translateSourceView.setPadding(dp(10), dp(10), dp(10), dp(10));
        translateSourceView.setBackground(roundedBg(keyboardView.colors()[1], 12));
        root.addView(translateSourceView);
        LinearLayout targets = new LinearLayout(this);
        targets.setOrientation(LinearLayout.HORIZONTAL);
        String target = Prefs.translateTarget(this);
        for (int i = 0; i < TranslateClient.TARGET_CODES.length; i++) {
            final String code = TranslateClient.TARGET_CODES[i];
            if (code.equals(from)) continue;
            Button b = panelButton(
                    (code.equals(target) ? "● " : "") + TranslateClient.TARGET_NAMES[i],
                    v -> {
                        Prefs.setTranslateTarget(this, code);
                        openPanel("translate");
                    });
            b.setTextSize(12);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(dp(3), dp(6), dp(3), dp(6));
            targets.addView(b, lp);
        }
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.addView(targets);
        root.addView(hs);
        translateResultView = panelText(
                translateResult.isEmpty() ? "" : translateResult, 16);
        translateResultView.setPadding(dp(10), dp(8), dp(10), dp(8));
        root.addView(translateResultView);
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button go = panelButton("文A Translate", v -> runTranslate());
        Button insert = panelButton("Insert result", v -> {
            if (!translateResult.isEmpty()) {
                commitTextTracked(translateResult);
                translateBuffer.setLength(0);
                translateResult = "";
                closePanel();
            } else {
                toast("Translate something first");
            }
        });
        Button clear = panelButton("Clear", v -> {
            translateBuffer.setLength(0);
            translateResult = "";
            openPanel("translate");
        });
        for (Button b : new Button[]{go, insert, clear}) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(dp(3), dp(3), dp(3), dp(3));
            actions.addView(b, lp);
        }
        root.addView(actions);
        return root;
    }

    private void runTranslate() {
        String text = translateBuffer.toString().trim();
        if (text.isEmpty()) {
            toast("Type something to translate first");
            return;
        }
        String from = language;
        String to = Prefs.translateTarget(this);
        if (from.equals(to)) to = Languages.EN.equals(from) ? "bn" : "en";
        if (translateResultView != null) translateResultView.setText("Translating…");
        TranslateClient.translate(text, from, to, new TranslateClient.Callback() {
            @Override public void onResult(String translated) {
                mainHandler.post(() -> {
                    translateResult = translated;
                    if (translateResultView != null) {
                        translateResultView.setText(translated);
                    }
                });
            }
            @Override public void onError(String message) {
                mainHandler.post(() -> {
                    translateResult = "";
                    if (translateResultView != null) {
                        translateResultView.setText(message);
                    }
                });
            }
        });
    }

    private void updateTranslateSource() {
        if (translateSourceView != null) {
            translateSourceView.setText(translateBuffer.length() == 0
                    ? "Type here… (" + Languages.name(language) + ")"
                    : translateBuffer.toString());
        }
    }

    private boolean translateMode() {
        return "translate".equals(currentPanel);
    }

    // ------------------------------------------------------------------
    // Voice typing (microphone only while tapped)
    // ------------------------------------------------------------------
    private void toggleVoice() {
        if (listening) {
            if (recognizer != null) recognizer.stopListening();
            return;
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            Intent i = new Intent(this, MicPermissionActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            toast("Allow the microphone, then tap 🎤 again");
            return;
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            toast("Voice typing isn't available on this phone");
            return;
        }
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(this);
            recognizer.setRecognitionListener(new RecognitionListener() {
                @Override public void onReadyForSpeech(Bundle p) {
                    toast("Listening… speak now");
                }
                @Override public void onBeginningOfSpeech() {}
                @Override public void onRmsChanged(float rms) {}
                @Override public void onBufferReceived(byte[] b) {}
                @Override public void onEndOfSpeech() {}
                @Override public void onError(int error) {
                    listening = false;
                    buildToolbar();
                    toast(error == SpeechRecognizer.ERROR_NO_MATCH
                            ? "Didn't catch that — try again"
                            : "Voice typing stopped (error " + error + ")");
                }
                @Override public void onResults(Bundle results) {
                    listening = false;
                    buildToolbar();
                    ArrayList<String> matches = results.getStringArrayList(
                            SpeechRecognizer.RESULTS_RECOGNITION);
                    if (matches != null && !matches.isEmpty()) {
                        String text = matches.get(0);
                        if (!text.isEmpty()) {
                            commitTextTracked(text + " ");
                        }
                    }
                }
                @Override public void onPartialResults(Bundle p) {}
                @Override public void onEvent(int t, Bundle p) {}
            });
        }
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE,
                Languages.voiceTag(language));
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false);
        try {
            recognizer.startListening(intent);
            listening = true;
            buildToolbar();
        } catch (Exception e) {
            listening = false;
            toast("Voice typing couldn't start");
        }
    }

    // ------------------------------------------------------------------
    // KeyboardView.Listener
    // ------------------------------------------------------------------
    private String convertPhonetic(String word) {
        return Languages.HI.equals(language)
                ? HindiTransliterator.convert(word)
                : BanglaTransliterator.convert(word);
    }

    private String convertPhoneticAlt(String word) {
        return Languages.HI.equals(language)
                ? HindiTransliterator.convertAlternate(word)
                : BanglaTransliterator.convertAlternate(word);
    }

    private boolean phoneticWordChar(char ch) {
        return Languages.HI.equals(language)
                ? HindiTransliterator.isWordChar(ch)
                : BanglaTransliterator.isWordChar(ch);
    }

    @Override
    public void onChar(String text) {
        if (translateMode()) {
            if (Languages.isPhonetic(language) && text.length() == 1
                    && phoneticWordChar(text.charAt(0))) {
                composing.append(text);
                // show converted preview in buffer tail
                updateTranslateSource();
                refreshSuggestionBar();
            } else {
                flushComposingToTranslate();
                translateBuffer.append(text);
                updateTranslateSource();
            }
            return;
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        if (Languages.isPhonetic(language) && text.length() == 1
                && phoneticWordChar(text.charAt(0))) {
            composing.append(text);
            ic.setComposingText(convertPhonetic(composing.toString()), 1);
            refreshSuggestionBar();
        } else {
            commitComposing();
            ic.commitText(text, 1);
            recordUndo("C", text, null);
            refreshSuggestionBar();
        }
    }

    private void flushComposingToTranslate() {
        if (composing.length() > 0) {
            translateBuffer.append(convertPhonetic(composing.toString()));
            composing.setLength(0);
        }
    }

    @Override
    public void onSpace() {
        if (translateMode()) {
            flushComposingToTranslate();
            translateBuffer.append(" ");
            updateTranslateSource();
            refreshSuggestionBar();
            return;
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        // Optional autocorrect: only when the user turned it on.
        if (Prefs.autocorrectOn(this) && Languages.EN.equals(language)
                && composing.length() == 0) {
            String current = currentWord();
            if (current != null && current.length() >= 3) {
                String fix = EnglishSuggest.correction(this, current);
                if (fix != null) {
                    replaceCurrentWord(fix);
                    return;
                }
            }
        }
        boolean hadComposing = composing.length() > 0;
        String composed = hadComposing ? convertPhonetic(composing.toString()) : null;
        commitComposing();
        ic.commitText(" ", 1);
        recordUndo("C", (composed != null ? composed : "") + " ", null);
        refreshSuggestionBar();
    }

    @Override
    public void onEnter() {
        if (translateMode()) {
            runTranslate();
            return;
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        commitComposing();
        int action = currentEditor != null
                ? currentEditor.imeOptions & EditorInfo.IME_MASK_ACTION : 0;
        boolean noEnterAction = currentEditor != null
                && (currentEditor.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0;
        if (action != EditorInfo.IME_ACTION_NONE
                && action != EditorInfo.IME_ACTION_UNSPECIFIED && !noEnterAction) {
            ic.performEditorAction(action);
        } else {
            ic.commitText("\n", 1);
            recordUndo("C", "\n", null);
        }
        refreshSuggestionBar();
    }

    @Override
    public void onBackspace() {
        if (translateMode()) {
            if (composing.length() > 0) {
                composing.deleteCharAt(composing.length() - 1);
            } else if (translateBuffer.length() > 0) {
                translateBuffer.deleteCharAt(translateBuffer.length() - 1);
            }
            updateTranslateSource();
            refreshSuggestionBar();
            return;
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        if (composing.length() > 0) {
            composing.deleteCharAt(composing.length() - 1);
            if (composing.length() == 0) {
                ic.setComposingText("", 1);
                ic.finishComposingText();
            } else {
                ic.setComposingText(convertPhonetic(composing.toString()), 1);
            }
            refreshSuggestionBar();
            return;
        }
        // Normal delete, one code point (surrogate-pair safe).
        CharSequence before = ic.getTextBeforeCursor(2, 0);
        String deleted = null;
        if (before != null && before.length() > 0) {
            int cp = Character.codePointBefore(before, before.length());
            deleted = new String(Character.toChars(cp));
        }
        ic.deleteSurroundingTextInCodePoints(1, 0);
        if (deleted != null) recordUndo("D", deleted, null);
        refreshSuggestionBar();
    }

    @Override
    public void onBackspaceWord() {
        if (translateMode()) {
            composing.setLength(0);
            int i = translateBuffer.length();
            while (i > 0 && Character.isWhitespace(translateBuffer.charAt(i - 1))) i--;
            while (i > 0 && !Character.isWhitespace(translateBuffer.charAt(i - 1))) i--;
            translateBuffer.delete(i, translateBuffer.length());
            updateTranslateSource();
            refreshSuggestionBar();
            return;
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        if (composing.length() > 0) {
            composing.setLength(0);
            ic.setComposingText("", 1);
            ic.finishComposingText();
            refreshSuggestionBar();
            return;
        }
        CharSequence before = ic.getTextBeforeCursor(64, 0);
        if (before == null || before.length() == 0) return;
        int i = before.length();
        while (i > 0 && Character.isWhitespace(before.charAt(i - 1))) i--;
        while (i > 0 && !Character.isWhitespace(before.charAt(i - 1))) i--;
        int deleteCount = before.length() - i;
        if (deleteCount > 0) {
            String deleted = before.subSequence(i, before.length()).toString();
            ic.deleteSurroundingText(deleteCount, 0);
            recordUndo("D", deleted, null);
        }
        refreshSuggestionBar();
    }

    @Override
    public void onLangCycle() {
        String next = Languages.next(language, Prefs.enabledLanguages(this));
        setLanguage(next);
    }

    private void setLanguage(String code) {
        commitComposing();
        language = code;
        Prefs.setLanguage(this, code);
        if (keyboardView != null) keyboardView.setLanguage(code);
        buildToolbar();
        refreshSuggestionBar();
        toast(Languages.name(code));
    }

    @Override
    public void onFeedback(int kind) {
        if (Prefs.soundOn(this) && sound != null) {
            float volume = Prefs.volume(this) / 100f;
            switch (kind) {
                case 1: sound.playThock(volume); break;
                case 2: sound.playClunk(volume); break;
                case 3: sound.playBell(volume); break;
                default: sound.playClack(volume);
            }
        }
        if (Prefs.vibrationOn(this)) {
            Vibrator vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (vibrator != null && vibrator.hasVibrator()) {
                long ms = kind == 1 ? 18 : 10;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(
                            ms, VibrationEffect.DEFAULT_AMPLITUDE));
                } else {
                    vibrator.vibrate(ms);
                }
            }
        }
    }

    // ------------------------------------------------------------------
    private void commitComposing() {
        if (composing.length() == 0) return;
        InputConnection ic = getCurrentInputConnection();
        String word = convertPhonetic(composing.toString());
        composing.setLength(0);
        if (ic != null && !translateMode()) ic.commitText(word, 1);
    }
}
