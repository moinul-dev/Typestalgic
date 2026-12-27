package com.moinul.typestalgic.keyboard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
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
 * The typewriter keyboard surface: round cream keys on a dark metal body,
 * drawn entirely in code (no layout XML, no images).
 *
 * Backspace works normally — tap deletes one character, holding it repeats,
 * holding longer deletes word by word. (The no-delete rule belongs to the
 * Typestalgic writing app, never to this keyboard.)
 */
public class KeyboardView extends View {

    public interface Listener {
        void onChar(String text);
        void onSpace();
        void onEnter();
        void onBackspace();
        void onBackspaceWord();
        void onLangToggle();
        void onSuggestionTap(boolean alternate);
        void onPasteTap();
        /** kind: 0 clack, 1 thock (space), 2 clunk (backspace/enter), 3 bell */
        void onFeedback(int kind);
    }

    private enum Layer { LETTERS, SYMBOLS, EMOJI }
    private enum Shift { OFF, ON, CAPS }

    private static final class Key {
        String label;      // drawn label
        String output;     // committed text for char keys (null = special)
        String code;       // special code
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
        "😴","🤣","😘","🥰","😡","👌","✌️","💯"
    };

    private Listener listener;
    private Layer layer = Layer.LETTERS;
    private Shift shift = Shift.OFF;
    private boolean bangla = false;
    private boolean compact = false;
    private int theme = Prefs.THEME_DARK_METAL;
    private int keySize = Prefs.SIZE_MEDIUM;

    private String suggestionMain = null;
    private String suggestionAlt = null;
    private boolean clipboardAvailable = false;

    private final List<List<Key>> rows = new ArrayList<>();
    private Key pressedKey = null;
    private long lastShiftTap = 0;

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

    public KeyboardView(Context context) { super(context); init(); }
    public KeyboardView(Context context, AttributeSet attrs) { super(context, attrs); init(); }

    private void init() {
        setFocusable(false);
        rebuildRows();
    }

    public void setListener(Listener l) { listener = l; }

    public void applySettings(int theme, int keySize, boolean banglaMode) {
        this.theme = theme;
        this.keySize = keySize;
        this.bangla = banglaMode;
        rebuildRows();
        requestLayout();
        invalidate();
    }

    public void setBangla(boolean b) {
        bangla = b;
        rebuildRows();
        invalidate();
    }

    public void setCompact(boolean c) {
        compact = c;
        requestLayout();
        invalidate();
    }

    public void setSuggestions(String main, String alt) {
        suggestionMain = main;
        suggestionAlt = alt;
        invalidate();
    }

    public void setClipboardAvailable(boolean available) {
        if (clipboardAvailable != available) {
            clipboardAvailable = available;
            invalidate();
        }
    }

    public boolean isEmojiLayer() { return layer == Layer.EMOJI; }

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
                rows.add(bottomRow("ABC"));
                break;
            case EMOJI:
                for (int r = 0; r < 3; r++) {
                    List<Key> row = new ArrayList<>();
                    for (int c = 0; c < 8; c++) {
                        String e = EMOJIS[r * 8 + c];
                        Key k = new Key(e, e, 1f);
                        k.round = false;
                        row.add(k);
                    }
                    rows.add(row);
                }
                rows.add(bottomRow("ABC"));
                break;
            default:
                rows.add(charRow("qwertyuiop"));
                rows.add(charRow("asdfghjkl"));
                List<Key> row3 = new ArrayList<>();
                row3.add(Key.special(shift == Shift.CAPS ? "⇪" : "⇧", "SHIFT", 1.5f));
                for (char ch : "zxcvbnm".toCharArray()) row3.add(letterKey(ch));
                row3.add(Key.special("⌫", "BACKSPACE", 1.5f));
                rows.add(row3);
                rows.add(bottomRow("?123"));
        }
    }

    private Key letterKey(char ch) {
        boolean upper = shift != Shift.OFF;
        String s = String.valueOf(upper ? Character.toUpperCase(ch) : ch);
        return new Key(s, s, 1f);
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

    private List<Key> bottomRow(String layerLabel) {
        List<Key> row = new ArrayList<>();
        row.add(Key.special(layerLabel, "LAYER", 1.4f));
        row.add(Key.special(bangla ? "EN" : "বাং", "LANG", 1.3f));
        Key space = Key.special(bangla ? "বাংলা" : "Typestalgic", "SPACE", 4.2f);
        row.add(space);
        row.add(new Key(",", ",", 1f));
        row.add(new Key(".", ".", 1f));
        row.add(Key.special("⏎", "ENTER", 1.6f));
        return row;
    }

    // ------------------------------------------------------------------
    // Measure / draw
    // ------------------------------------------------------------------
    private float dp(float v) { return v * getResources().getDisplayMetrics().density; }

    private float stripHeight() { return dp(46); }

    private float rowHeight() {
        float base = keySize == Prefs.SIZE_SMALL ? 50 : keySize == Prefs.SIZE_LARGE ? 64 : 57;
        return dp(compact ? base * 0.78f : base);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int width = MeasureSpec.getSize(widthSpec);
        int height = (int) (stripHeight() + rowHeight() * rows.size() + dp(10));
        setMeasuredDimension(width, height);
    }

    // Theme colours: body, bodyEdge, keyFace, keyFacePressed, ring, text, accent, stripText
    private int[] themeColors() {
        switch (theme) {
            case Prefs.THEME_CREAM:
                return new int[]{0xFFE8DCC4, 0xFFD8C8A4, 0xFFFFFBF0, 0xFFF0E2C4,
                        0xFF9A8256, 0xFF3A2E1E, 0xFFB03A2E, 0xFF5A4A30};
            case Prefs.THEME_RED_RIBBON:
                return new int[]{0xFF2A1414, 0xFF1C0D0D, 0xFFF3EAD8, 0xFFE4CFC0,
                        0xFFB03A2E, 0xFF33231C, 0xFFD64541, 0xFFF3EAD8};
            default: // dark metal
                return new int[]{0xFF23201D, 0xFF171412, 0xFFF3EAD8, 0xFFE2D3B4,
                        0xFF8A7A5C, 0xFF33291D, 0xFFC0392B, 0xFFF3EAD8};
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int[] c = themeColors();
        float w = getWidth(), h = getHeight();
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(c[0]);
        canvas.drawRect(0, 0, w, h, paint);
        // red ribbon line under the strip
        paint.setColor(c[6]);
        canvas.drawRect(0, stripHeight(), w, stripHeight() + dp(2), paint);

        drawStrip(canvas, c);
        layoutKeys();
        for (List<Key> row : rows) for (Key k : row) drawKey(canvas, k, c);
        drawPopup(canvas, c);
    }

    private final RectF pasteRect = new RectF();
    private final RectF mainSugRect = new RectF();
    private final RectF altSugRect = new RectF();
    private final RectF emojiRect = new RectF();

    private void drawStrip(Canvas canvas, int[] c) {
        float w = getWidth();
        float midY = stripHeight() / 2f;
        paint.setTextAlign(Paint.Align.CENTER);

        // Emoji toggle, right
        emojiRect.set(w - dp(56), dp(4), w - dp(6), stripHeight() - dp(4));
        paint.setTypeface(Typeface.DEFAULT);
        paint.setTextSize(dp(20));
        paint.setColor(c[7]);
        canvas.drawText(layer == Layer.EMOJI ? "ABC" : "🙂",
                emojiRect.centerX(), midY + dp(7), paint);

        float leftEdge = dp(6);
        if (clipboardAvailable) {
            pasteRect.set(dp(6), dp(6), dp(92), stripHeight() - dp(6));
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(c[2]);
            canvas.drawRoundRect(pasteRect, dp(16), dp(16), paint);
            paint.setColor(c[5]);
            paint.setTextSize(dp(14));
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            canvas.drawText("📋 Paste", pasteRect.centerX(), midY + dp(5), paint);
            leftEdge = dp(100);
        } else {
            pasteRect.setEmpty();
        }

        float centerSpace = emojiRect.left - leftEdge;
        if (suggestionMain != null && !suggestionMain.isEmpty()) {
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            paint.setTextSize(dp(20));
            paint.setColor(c[7]);
            float mainW = paint.measureText(suggestionMain) + dp(28);
            float altW = suggestionAlt != null ? paint.measureText(suggestionAlt) + dp(28) : 0;
            float total = mainW + altW;
            float startX = leftEdge + Math.max(0, (centerSpace - total) / 2f);
            mainSugRect.set(startX, dp(4), startX + mainW, stripHeight() - dp(4));
            canvas.drawText(suggestionMain, mainSugRect.centerX(), midY + dp(7), paint);
            if (suggestionAlt != null) {
                altSugRect.set(mainSugRect.right, dp(4), mainSugRect.right + altW, stripHeight() - dp(4));
                paint.setTypeface(Typeface.DEFAULT);
                paint.setAlpha(170);
                canvas.drawText(suggestionAlt, altSugRect.centerX(), midY + dp(7), paint);
                paint.setAlpha(255);
            } else {
                altSugRect.setEmpty();
            }
        } else {
            mainSugRect.setEmpty();
            altSugRect.setEmpty();
            paint.setTypeface(Typeface.MONOSPACE);
            paint.setTextSize(dp(13));
            paint.setColor(c[7]);
            paint.setAlpha(140);
            String hint = bangla ? "Banglish লিখো → বাংলা হবে" : "T Y P E S T A L G I C";
            canvas.drawText(hint, leftEdge + centerSpace / 2f, midY + dp(5), paint);
            paint.setAlpha(255);
        }
    }

    private void layoutKeys() {
        float w = getWidth();
        float rowH = rowHeight();
        float top = stripHeight() + dp(6);
        float pad = dp(3);
        for (int r = 0; r < rows.size(); r++) {
            List<Key> row = rows.get(r);
            float totalWeight = 0;
            for (Key k : row) totalWeight += k.weight;
            // second letter row is inset like a real typewriter
            float inset = (layer == Layer.LETTERS && r == 1) ? w * 0.045f : 0;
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
            // metal ring
            paint.setColor(pressed ? c[6] : c[4]);
            canvas.drawCircle(r.centerX(), r.centerY(), radius, paint);
            // cream face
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

        // label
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
    }

    private void drawPopup(Canvas canvas, int[] c) {
        Key k = pressedKey;
        if (k == null || k.output == null || layer == Layer.EMOJI) return;
        float size = dp(54);
        float cx = Math.max(size / 2, Math.min(getWidth() - size / 2, k.rect.centerX()));
        float bottom = k.rect.top - dp(6);
        if (bottom - size < stripHeight()) return; // top row: no room, skip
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

    // ------------------------------------------------------------------
    // Touch
    // ------------------------------------------------------------------
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX(), y = event.getY();
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (y < stripHeight()) {
                    handleStripTap(x, y);
                    return true;
                }
                Key k = keyAt(x, y);
                if (k != null) {
                    pressedKey = k;
                    pressKey(k);
                    invalidate();
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                pressedKey = null;
                handler.removeCallbacks(backspaceRepeat);
                invalidate();
                return true;
            default:
                return true;
        }
    }

    private void handleStripTap(float x, float y) {
        if (listener == null) return;
        if (emojiRect.contains(x, y)) {
            layer = layer == Layer.EMOJI ? Layer.LETTERS : Layer.EMOJI;
            listener.onFeedback(0);
            rebuildRows();
            invalidate();
        } else if (!pasteRect.isEmpty() && pasteRect.contains(x, y)) {
            listener.onPasteTap();
            listener.onFeedback(0);
        } else if (!mainSugRect.isEmpty() && mainSugRect.contains(x, y)) {
            listener.onSuggestionTap(false);
            listener.onFeedback(0);
        } else if (!altSugRect.isEmpty() && altSugRect.contains(x, y)) {
            listener.onSuggestionTap(true);
            listener.onFeedback(0);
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
            if (layer == Layer.LETTERS && shift == Shift.ON) {
                shift = Shift.OFF;
                rebuildRows();
            }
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
                listener.onLangToggle();
                listener.onFeedback(3);
                break;
            case "LAYER":
                layer = layer == Layer.LETTERS ? Layer.SYMBOLS : Layer.LETTERS;
                listener.onFeedback(0);
                rebuildRows();
                break;
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        handler.removeCallbacks(backspaceRepeat);
        super.onDetachedFromWindow();
    }
}
