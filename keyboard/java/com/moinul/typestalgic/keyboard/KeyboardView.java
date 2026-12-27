package com.moinul.typestalgic.keyboard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/**
 * The typewriter keyboard surface: round cream keys on a metal body,
 * drawn entirely in code. v2 adds worldwide layouts (English, Bangla
 * phonetic, Hindi phonetic, Arabic, Spanish, French AZERTY, German
 * QWERTZ), long-press accent popups, number hints on the top row,
 * seven themes and an extra-large size. The toolbar/panels above the
 * keys are real Android views built by the service.
 *
 * Backspace works normally — tap deletes one character, holding it
 * repeats, holding longer deletes word by word. (The no-delete rule
 * belongs to the Typestalgic writing app, never to this keyboard.)
 */
public class KeyboardView extends View {

    public interface Listener {
        void onChar(String text);
        void onSpace();
        void onEnter();
        void onBackspace();
        void onBackspaceWord();
        void onLangCycle();
        /** kind: 0 clack, 1 thock (space), 2 clunk (backspace/enter), 3 bell */
        void onFeedback(int kind);
    }

    private enum Layer { LETTERS, SYMBOLS, SYMBOLS2, EMOJI }
    private enum Shift { OFF, ON, CAPS }

    private static final class Key {
        String label;
        String output;
        String code;
        String hint;        // small number hint, top row
        String alternates;  // long-press popup characters
        float weight;
        final RectF rect = new RectF();
        boolean round = true;

        Key(String label, String output, float weight) {
            this.label = label; this.output = output; this.weight = weight;
        }
        static Key special(String label, String code, float weight) {
            Key k = new Key(label, null, weight);
            k.code = code; k.round = false;
            return k;
        }
    }

    private static final String[] EMOJIS = {
        "😀","😂","😍","❤️","👍","🙏","😢","😅",
        "🔥","👏","🥺","🤍","🎂","🎉","😎","🤔",
        "😴","🤣","😘","🥰","😡","👌","✌️","💯",
        "🌙","⭐","🌸","🍵","⚽","🎵","📚","✈️"
    };

    private Listener listener;
    private Layer layer = Layer.LETTERS;
    private Shift shift = Shift.OFF;
    private String language = Languages.EN;
    private boolean compact = false;
    private int theme = Prefs.THEME_DARK_METAL;
    private int accentIndex = 0;
    private int keySize = Prefs.SIZE_MEDIUM;
    private float heightScale = 1f;
    private boolean numberHints = true;

    private final List<List<Key>> rows = new ArrayList<>();
    private Key pressedKey = null;
    private long lastShiftTap = 0;

    // Long-press alternates popup state
    private Key pendingKey = null;      // char key waiting for up/long-press
    private boolean popupShown = false;
    private int popupIndex = 0;
    private final List<RectF> popupRects = new ArrayList<>();
    private List<String> popupChars = new ArrayList<>();

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Handler handler = new Handler(Looper.getMainLooper());
    private long backspaceDownAt = 0;
    private final Runnable backspaceRepeat = new Runnable() {
        @Override public void run() {
            if (pressedKey == null || !"BACKSPACE".equals(pressedKey.code)) return;
            long held = System.currentTimeMillis() - backspaceDownAt;
            if (held > 1500) {
                if (listener != null) { listener.onBackspaceWord(); listener.onFeedback(2); }
                handler.postDelayed(this, 350);
            } else {
                if (listener != null) { listener.onBackspace(); listener.onFeedback(2); }
                handler.postDelayed(this, 55);
            }
        }
    };
    private final Runnable longPress = () -> {
        if (pendingKey != null && pendingKey.alternates != null
                && !pendingKey.alternates.isEmpty()) {
            popupShown = true;
            popupChars = new ArrayList<>();
            for (int i = 0; i < pendingKey.alternates.length(); i++) {
                popupChars.add(String.valueOf(pendingKey.alternates.charAt(i)));
            }
            popupIndex = 0;
            if (listener != null) listener.onFeedback(3);
            invalidate();
        }
    };

    public KeyboardView(Context context) { super(context); init(); }
    public KeyboardView(Context context, AttributeSet attrs) { super(context, attrs); init(); }

    private void init() {
        setFocusable(false);
        rebuildRows();
    }

    public void setListener(Listener l) { listener = l; }

    public void applySettings(int theme, int accent, int keySize, float heightScale,
                              boolean numberHints, String language) {
        this.theme = theme;
        this.accentIndex = accent;
        this.keySize = keySize;
        this.heightScale = heightScale;
        this.numberHints = numberHints;
        this.language = language;
        rebuildRows();
        requestLayout();
        invalidate();
    }

    public void setLanguage(String lang) {
        language = lang;
        layer = Layer.LETTERS;
        shift = Shift.OFF;
        rebuildRows();
        invalidate();
    }

    public String language() { return language; }

    public void setCompact(boolean c) {
        compact = c;
        requestLayout();
        invalidate();
    }

    public void showEmojiLayer() {
        layer = Layer.EMOJI;
        rebuildRows();
        requestLayout();
        invalidate();
    }

    public void showLetters() {
        layer = Layer.LETTERS;
        rebuildRows();
        requestLayout();
        invalidate();
    }

    public boolean isEmojiLayer() { return layer == Layer.EMOJI; }

    /** Theme colours shared with the service toolbar/panels. */
    public int[] colors() { return themeColors(); }

    // ------------------------------------------------------------------
    // Layout
    // ------------------------------------------------------------------
    private void rebuildRows() {
        rows.clear();
        switch (layer) {
            case SYMBOLS:
                rows.add(charRow("1234567890"));
                rows.add(charRow("-/:;()৳&@\""));
                List<Key> r3 = charRowList("!?।#%*+=");
                r3.add(Key.special("⌫", "BACKSPACE", 1.5f));
                rows.add(r3);
                rows.add(bottomRow("ABC", "=\\<"));
                break;
            case SYMBOLS2:
                rows.add(charRow("~`|•√π÷×§∆"));
                rows.add(charRow("€£¥¢^°={}"));
                List<Key> s3 = charRowList("©®™✓[]<>");
                s3.add(Key.special("⌫", "BACKSPACE", 1.5f));
                rows.add(s3);
                rows.add(bottomRow("ABC", "?123"));
                break;
            case EMOJI:
                for (int r = 0; r < 4; r++) {
                    List<Key> row = new ArrayList<>();
                    for (int c = 0; c < 8; c++) {
                        String e = EMOJIS[r * 8 + c];
                        Key k = new Key(e, e, 1f);
                        k.round = false;
                        row.add(k);
                    }
                    rows.add(row);
                }
                rows.add(bottomRow("ABC", null));
                break;
            default: {
                String[] letterRows = Languages.letterRows(language);
                boolean rtl = Languages.isRtl(language);
                for (int r = 0; r < letterRows.length; r++) {
                    String chars = letterRows[r];
                    if (r < letterRows.length - 1) {
                        List<Key> row = new ArrayList<>();
                        for (int i = 0; i < chars.length(); i++) {
                            row.add(letterKey(chars.charAt(i), r));
                        }
                        rows.add(row);
                    } else {
                        List<Key> row = new ArrayList<>();
                        if (!rtl) row.add(Key.special(
                                shift == Shift.CAPS ? "⇪" : "⇧", "SHIFT", 1.5f));
                        for (int i = 0; i < chars.length(); i++) {
                            row.add(letterKey(chars.charAt(i), r));
                        }
                        row.add(Key.special("⌫", "BACKSPACE", 1.5f));
                        rows.add(row);
                    }
                }
                rows.add(bottomRow("?123", null));
            }
        }
    }

    private Key letterKey(char ch, int rowIndex) {
        boolean upper = shift != Shift.OFF && !Languages.isRtl(language);
        String s = String.valueOf(upper ? Character.toUpperCase(ch) : ch);
        Key k = new Key(s, s, 1f);
        String alt = Languages.alternates(language, ch);
        if (alt != null) {
            k.alternates = upper ? alt.toUpperCase() : alt;
        }
        // Number hints on the top letter row: q=1 ... p=0 (Latin layouts).
        if (rowIndex == 0 && numberHints && !Languages.isRtl(language)) {
            String top = Languages.letterRows(language)[0];
            int idx = top.indexOf(ch);
            if (idx >= 0 && idx < 10) {
                String digit = String.valueOf((idx + 1) % 10);
                k.hint = digit;
                k.alternates = digit + (k.alternates != null ? k.alternates : "");
            }
        }
        return k;
    }

    private List<Key> charRow(String chars) { return charRowList(chars); }

    private List<Key> charRowList(String chars) {
        List<Key> row = new ArrayList<>();
        for (int i = 0; i < chars.length(); i++) {
            String s = String.valueOf(chars.charAt(i));
            row.add(new Key(s, s, 1f));
        }
        return row;
    }

    private List<Key> bottomRow(String layerLabel, String secondLabel) {
        List<Key> row = new ArrayList<>();
        row.add(Key.special(layerLabel, "LAYER", 1.4f));
        if (secondLabel != null) {
            row.add(Key.special(secondLabel, "LAYER2", 1.2f));
        } else {
            row.add(Key.special(Languages.keyLabel(
                    Languages.next(language, Languages.DEFAULT_ENABLED)), "LANG", 1.2f));
        }
        row.add(Key.special(Languages.shortName(language), "SPACE", 4.0f));
        row.add(new Key(",", ",", 0.9f));
        row.add(new Key(".", ".", 0.9f));
        row.add(Key.special("⏎", "ENTER", 1.5f));
        return row;
    }

    // ------------------------------------------------------------------
    // Measure / draw
    // ------------------------------------------------------------------
    private float dp(float v) { return v * getResources().getDisplayMetrics().density; }

    private float rowHeight() {
        float base;
        switch (keySize) {
            case Prefs.SIZE_SMALL: base = 50; break;
            case Prefs.SIZE_LARGE: base = 64; break;
            case Prefs.SIZE_XLARGE: base = 72; break;
            default: base = 57;
        }
        return dp((compact ? base * 0.78f : base) * heightScale);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int width = MeasureSpec.getSize(widthSpec);
        int height = (int) (rowHeight() * rows.size() + dp(8));
        setMeasuredDimension(width, height);
    }

    // Theme colours: body, bodyEdge, keyFace, keyFacePressed, ring, text, accent, stripText
    private int[] themeColors() {
        int[] c;
        switch (theme) {
            case Prefs.THEME_CREAM:
                c = new int[]{0xFFE8DCC4, 0xFFD8C8A4, 0xFFFFFBF0, 0xFFF0E2C4,
                        0xFF9A8256, 0xFF3A2E1E, 0xFFB03A2E, 0xFF5A4A30};
                break;
            case Prefs.THEME_RED_RIBBON:
                c = new int[]{0xFF2A1414, 0xFF1C0D0D, 0xFFF3EAD8, 0xFFE4CFC0,
                        0xFFB03A2E, 0xFF33231C, 0xFFD64541, 0xFFF3EAD8};
                break;
            case Prefs.THEME_MIDNIGHT:
                c = new int[]{0xFF10182B, 0xFF0A0F1E, 0xFFE8ECF5, 0xFFC9D4EC,
                        0xFF3D5A99, 0xFF16213C, 0xFF4D7CFE, 0xFFE8ECF5};
                break;
            case Prefs.THEME_FOREST:
                c = new int[]{0xFF16241B, 0xFF0E1A12, 0xFFF0EBD8, 0xFFD9E4C5,
                        0xFF4E7A57, 0xFF22301F, 0xFF7FB069, 0xFFF0EBD8};
                break;
            case Prefs.THEME_SUNSET:
                c = new int[]{0xFF2B1A24, 0xFF1E1119, 0xFFFFEFE0, 0xFFF5D5B8,
                        0xFFC96F4A, 0xFF3A2118, 0xFFFF8C42, 0xFFFFEFE0};
                break;
            case Prefs.THEME_MONO:
                c = new int[]{0xFF1A1A1A, 0xFF0D0D0D, 0xFFF5F5F5, 0xFFD9D9D9,
                        0xFF666666, 0xFF1A1A1A, 0xFFFFFFFF, 0xFFF5F5F5};
                break;
            default: // dark metal
                c = new int[]{0xFF23201D, 0xFF171412, 0xFFF3EAD8, 0xFFE2D3B4,
                        0xFF8A7A5C, 0xFF33291D, 0xFFC0392B, 0xFFF3EAD8};
        }
        if (accentIndex > 0 && accentIndex < Prefs.ACCENTS.length) {
            c[6] = Prefs.ACCENTS[accentIndex];
        }
        return c;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int[] c = themeColors();
        float w = getWidth(), h = getHeight();
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(c[0]);
        canvas.drawRect(0, 0, w, h, paint);
        paint.setColor(c[6]);
        canvas.drawRect(0, 0, w, dp(2), paint);

        layoutKeys();
        for (List<Key> row : rows) for (Key k : row) drawKey(canvas, k, c);
        drawPopup(canvas, c);
        drawAlternates(canvas, c);
    }

    private void layoutKeys() {
        float w = getWidth();
        float rowH = rowHeight();
        float top = dp(4);
        float pad = dp(3);
        for (int r = 0; r < rows.size(); r++) {
            List<Key> row = rows.get(r);
            float totalWeight = 0;
            for (Key k : row) totalWeight += k.weight;
            float inset = (layer == Layer.LETTERS && r == 1
                    && row.size() == 9) ? w * 0.045f : 0;
            float x = inset;
            float usable = w - inset * 2;
            for (Key k : row) {
                float kw = usable * k.weight / totalWeight;
                k.rect.set(x + pad, top + r * rowH + pad, x + kw - pad, top + (r + 1) * rowH - pad);
                x += kw;
            }
        }
    }

    private void drawKey(Canvas canvas, Key k, int[] c) {
        boolean pressed = k == pressedKey;
        float pressDy = pressed ? dp(2) : 0;
        RectF r = new RectF(k.rect);
        r.offset(0, pressDy);

        paint.setStyle(Paint.Style.FILL);
        if (k.round) {
            float radius = Math.min(r.width(), r.height()) * 0.46f;
            paint.setColor(pressed ? c[6] : c[4]);
            canvas.drawCircle(r.centerX(), r.centerY(), radius, paint);
            paint.setColor(pressed ? c[3] : c[2]);
            canvas.drawCircle(r.centerX(), r.centerY(), radius - dp(3), paint);
        } else {
            float radius = Math.min(r.width(), r.height()) * 0.32f;
            paint.setColor(pressed ? c[6] : c[4]);
            canvas.drawRoundRect(r, radius, radius, paint);
            RectF face = new RectF(r);
            face.inset(dp(3), dp(3));
            paint.setColor(pressed ? c[3] : c[2]);
            canvas.drawRoundRect(face, radius - dp(2), radius - dp(2), paint);
        }

        boolean isEmoji = layer == Layer.EMOJI && k.output != null;
        paint.setColor(c[5]);
        paint.setTextAlign(Paint.Align.CENTER);
        if (isEmoji) {
            paint.setTypeface(Typeface.DEFAULT);
            paint.setTextSize(dp(24));
        } else if ("SPACE".equals(k.code)) {
            paint.setTypeface(Typeface.MONOSPACE);
            paint.setTextSize(dp(13));
            paint.setAlpha(170);
        } else if (k.code != null) {
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            paint.setTextSize(k.label.length() > 2 ? dp(14) : dp(19));
        } else {
            paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
            paint.setTextSize(dp(20));
        }
        if ("SHIFT".equals(k.code) && shift != Shift.OFF) paint.setColor(c[6]);
        Paint.FontMetrics fm = paint.getFontMetrics();
        float baseline = r.centerY() - (fm.ascent + fm.descent) / 2f;
        canvas.drawText(k.label, r.centerX(), baseline, paint);
        paint.setAlpha(255);

        if (k.hint != null) {
            paint.setTypeface(Typeface.DEFAULT);
            paint.setTextSize(dp(10));
            paint.setColor(c[5]);
            paint.setAlpha(150);
            canvas.drawText(k.hint, r.right - dp(8), r.top + dp(12), paint);
            paint.setAlpha(255);
        }
    }

    private void drawPopup(Canvas canvas, int[] c) {
        Key k = pressedKey;
        if (k == null || k.output == null || layer == Layer.EMOJI || popupShown) return;
        float size = dp(54);
        float cx = Math.max(size / 2, Math.min(getWidth() - size / 2, k.rect.centerX()));
        float bottom = k.rect.top - dp(6);
        if (bottom - size < 0) return; // top row: no room, skip
        RectF bubble = new RectF(cx - size / 2, bottom - size, cx + size / 2, bottom);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(c[6]);
        canvas.drawRoundRect(bubble, dp(14), dp(14), paint);
        RectF face = new RectF(bubble);
        face.inset(dp(3), dp(3));
        paint.setColor(c[2]);
        canvas.drawRoundRect(face, dp(11), dp(11), paint);
        paint.setColor(c[5]);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        paint.setTextSize(dp(28));
        paint.setTextAlign(Paint.Align.CENTER);
        Paint.FontMetrics fm = paint.getFontMetrics();
        canvas.drawText(k.label, bubble.centerX(),
                bubble.centerY() - (fm.ascent + fm.descent) / 2f, paint);
    }

    private void drawAlternates(Canvas canvas, int[] c) {
        popupRects.clear();
        if (!popupShown || pendingKey == null || popupChars.isEmpty()) return;
        float cell = dp(46);
        float totalW = cell * popupChars.size();
        float startX = pendingKey.rect.centerX() - totalW / 2f;
        startX = Math.max(dp(4), Math.min(getWidth() - totalW - dp(4), startX));
        float bottom = pendingKey.rect.top - dp(8);
        float top = Math.max(dp(2), bottom - cell);
        RectF bg = new RectF(startX - dp(4), top - dp(4),
                startX + totalW + dp(4), top + cell + dp(4));
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(c[1]);
        canvas.drawRoundRect(bg, dp(14), dp(14), paint);
        paint.setTextAlign(Paint.Align.CENTER);
        for (int i = 0; i < popupChars.size(); i++) {
            RectF cellRect = new RectF(startX + i * cell, top,
                    startX + (i + 1) * cell, top + cell);
            popupRects.add(cellRect);
            if (i == popupIndex) {
                paint.setColor(c[6]);
                canvas.drawRoundRect(cellRect, dp(12), dp(12), paint);
            }
            paint.setColor(i == popupIndex ? 0xFFFFFFFF : c[7]);
            paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
            paint.setTextSize(dp(22));
            Paint.FontMetrics fm = paint.getFontMetrics();
            canvas.drawText(popupChars.get(i), cellRect.centerX(),
                    cellRect.centerY() - (fm.ascent + fm.descent) / 2f, paint);
        }
    }

    // ------------------------------------------------------------------
    // Touch
    // ------------------------------------------------------------------
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX(), y = event.getY();
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                Key k = keyAt(x, y);
                if (k != null) {
                    pressedKey = k;
                    if (k.code == null && k.alternates != null
                            && !k.alternates.isEmpty() && layer == Layer.LETTERS) {
                        // Wait: tap commits on release, hold opens alternates.
                        pendingKey = k;
                        popupShown = false;
                        handler.removeCallbacks(longPress);
                        handler.postDelayed(longPress, 340);
                    } else {
                        pressKey(k);
                    }
                    invalidate();
                }
                return true;
            }
            case MotionEvent.ACTION_MOVE:
                if (popupShown && !popupRects.isEmpty()) {
                    for (int i = 0; i < popupRects.size(); i++) {
                        RectF r = popupRects.get(i);
                        if (x >= r.left && x < r.right) {
                            if (popupIndex != i) {
                                popupIndex = i;
                                invalidate();
                            }
                            break;
                        }
                    }
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: {
                handler.removeCallbacks(longPress);
                if (pendingKey != null && listener != null) {
                    if (popupShown && popupIndex < popupChars.size()) {
                        listener.onChar(popupChars.get(popupIndex));
                        listener.onFeedback(0);
                        afterLetter();
                    } else if (event.getActionMasked() == MotionEvent.ACTION_UP) {
                        listener.onChar(pendingKey.output);
                        listener.onFeedback(0);
                        afterLetter();
                    }
                }
                pendingKey = null;
                popupShown = false;
                pressedKey = null;
                handler.removeCallbacks(backspaceRepeat);
                invalidate();
                return true;
            }
            default:
                return true;
        }
    }

    private void afterLetter() {
        if (layer == Layer.LETTERS && shift == Shift.ON) {
            shift = Shift.OFF;
            rebuildRows();
        }
    }

    private Key keyAt(float x, float y) {
        for (List<Key> row : rows)
            for (Key k : row)
                if (k.rect.contains(x, y)) return k;
        return null;
    }

    private void pressKey(Key k) {
        if (listener == null) return;
        if (k.code == null) {
            listener.onChar(k.output);
            listener.onFeedback(0);
            afterLetter();
            return;
        }
        switch (k.code) {
            case "SHIFT": {
                long now = System.currentTimeMillis();
                if (shift == Shift.CAPS) shift = Shift.OFF;
                else if (shift == Shift.ON && now - lastShiftTap < 350) {
                    shift = Shift.CAPS;
                    listener.onFeedback(3); // bell: caps lock
                } else shift = shift == Shift.ON ? Shift.OFF : Shift.ON;
                lastShiftTap = now;
                if (shift != Shift.CAPS) listener.onFeedback(0);
                rebuildRows();
                break;
            }
            case "BACKSPACE":
                listener.onBackspace();
                listener.onFeedback(2);
                backspaceDownAt = System.currentTimeMillis();
                handler.removeCallbacks(backspaceRepeat);
                handler.postDelayed(backspaceRepeat, 420);
                break;
            case "SPACE":
                listener.onSpace();
                listener.onFeedback(1);
                break;
            case "ENTER":
                listener.onEnter();
                listener.onFeedback(2);
                break;
            case "LANG":
                listener.onLangCycle();
                listener.onFeedback(3);
                break;
            case "LAYER":
                layer = layer == Layer.LETTERS ? Layer.SYMBOLS : Layer.LETTERS;
                listener.onFeedback(0);
                rebuildRows();
                requestLayout();
                break;
            case "LAYER2":
                layer = layer == Layer.SYMBOLS ? Layer.SYMBOLS2 : Layer.SYMBOLS;
                listener.onFeedback(0);
                rebuildRows();
                requestLayout();
                break;
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        handler.removeCallbacks(backspaceRepeat);
        handler.removeCallbacks(longPress);
        super.onDetachedFromWindow();
    }
}
