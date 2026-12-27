package com.moinul.typestalgic.keyboard;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.res.Configuration;
import android.inputmethodservice.InputMethodService;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;

/**
 * Typestalgic Keyboard IME.
 *
 * English: plain QWERTY with typewriter keys and clacks.
 * Bangla: type Banglish ("ami valo achi"), the word composes live into
 * Bangla (আমি ভালো আছি) and commits on space/punctuation. Backspace inside
 * a composing word removes the last Banglish letter; otherwise it deletes
 * normally, exactly like every other keyboard. No internet permission —
 * nothing typed ever leaves the phone.
 */
public class TypestalgicKeyboardService extends InputMethodService
        implements KeyboardView.Listener {

    private KeyboardView keyboardView;
    private SoundEngine sound;
    private boolean bangla;
    private final StringBuilder composing = new StringBuilder(); // Banglish buffer
    private EditorInfo currentEditor;

    @Override
    public void onCreate() {
        super.onCreate();
        sound = new SoundEngine();
        bangla = Prefs.banglaMode(this);
    }

    @Override
    public void onDestroy() {
        if (sound != null) sound.release();
        super.onDestroy();
    }

    @Override
    public View onCreateInputView() {
        keyboardView = new KeyboardView(this);
        keyboardView.setListener(this);
        applySettingsToView();
        return keyboardView;
    }

    @Override
    public void onStartInput(EditorInfo attribute, boolean restarting) {
        super.onStartInput(attribute, restarting);
        currentEditor = attribute;
        composing.setLength(0);
        if (keyboardView != null) {
            applySettingsToView();
            updateSuggestions();
            updateClipboard();
        }
    }

    @Override
    public void onWindowShown() {
        super.onWindowShown();
        if (keyboardView != null) {
            applySettingsToView();
            updateClipboard();
        }
    }

    @Override
    public void onFinishInput() {
        commitComposing();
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

    private void applySettingsToView() {
        if (keyboardView == null) return;
        keyboardView.applySettings(Prefs.theme(this), Prefs.keySize(this), bangla);
        keyboardView.setCompact(getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE);
    }

    // ------------------------------------------------------------------
    // KeyboardView.Listener
    // ------------------------------------------------------------------
    @Override
    public void onChar(String text) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        if (bangla && text.length() == 1
                && BanglaTransliterator.isWordChar(text.charAt(0))) {
            composing.append(text);
            ic.setComposingText(
                    BanglaTransliterator.convert(composing.toString()), 1);
            updateSuggestions();
        } else {
            commitComposing();
            ic.commitText(text, 1);
            updateSuggestions();
        }
    }

    @Override
    public void onSpace() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        commitComposing();
        ic.commitText(" ", 1);
        updateSuggestions();
        updateClipboard();
    }

    @Override
    public void onEnter() {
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
        }
        updateSuggestions();
    }

    @Override
    public void onBackspace() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        if (composing.length() > 0) {
            composing.deleteCharAt(composing.length() - 1);
            if (composing.length() == 0) {
                ic.setComposingText("", 1);
                ic.finishComposingText();
            } else {
                ic.setComposingText(
                        BanglaTransliterator.convert(composing.toString()), 1);
            }
            updateSuggestions();
            return;
        }
        // Normal delete, one code point (surrogate-pair safe).
        ic.deleteSurroundingTextInCodePoints(1, 0);
        updateSuggestions();
    }

    @Override
    public void onBackspaceWord() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        if (composing.length() > 0) {
            composing.setLength(0);
            ic.setComposingText("", 1);
            ic.finishComposingText();
            updateSuggestions();
            return;
        }
        CharSequence before = ic.getTextBeforeCursor(64, 0);
        if (before == null || before.length() == 0) return;
        int i = before.length();
        while (i > 0 && Character.isWhitespace(before.charAt(i - 1))) i--;
        while (i > 0 && !Character.isWhitespace(before.charAt(i - 1))) i--;
        int deleteCount = before.length() - i;
        if (deleteCount > 0) ic.deleteSurroundingText(deleteCount, 0);
        updateSuggestions();
    }

    @Override
    public void onLangToggle() {
        commitComposing();
        bangla = !bangla;
        Prefs.setBanglaMode(this, bangla);
        if (keyboardView != null) keyboardView.setBangla(bangla);
        updateSuggestions();
    }

    @Override
    public void onSuggestionTap(boolean alternate) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null || composing.length() == 0) return;
        String word = composing.toString();
        String chosen = alternate
                ? BanglaTransliterator.convertAlternate(word)
                : BanglaTransliterator.convert(word);
        if (chosen == null) chosen = BanglaTransliterator.convert(word);
        composing.setLength(0);
        ic.commitText(chosen + " ", 1);
        updateSuggestions();
    }

    @Override
    public void onPasteTap() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm == null || !cm.hasPrimaryClip()) return;
        ClipData clip = cm.getPrimaryClip();
        if (clip == null || clip.getItemCount() == 0) return;
        CharSequence text = clip.getItemAt(0).coerceToText(this);
        if (text != null && text.length() > 0) {
            commitComposing();
            ic.commitText(text, 1);
            updateSuggestions();
        }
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
        String word = BanglaTransliterator.convert(composing.toString());
        composing.setLength(0);
        if (ic != null) ic.commitText(word, 1);
    }

    private void updateSuggestions() {
        if (keyboardView == null) return;
        if (bangla && composing.length() > 0) {
            String word = composing.toString();
            keyboardView.setSuggestions(
                    BanglaTransliterator.convert(word),
                    BanglaTransliterator.convertAlternate(word));
        } else {
            keyboardView.setSuggestions(null, null);
        }
    }

    private void updateClipboard() {
        if (keyboardView == null) return;
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        boolean has = false;
        try {
            has = cm != null && cm.hasPrimaryClip()
                    && cm.getPrimaryClip() != null
                    && cm.getPrimaryClip().getItemCount() > 0
                    && cm.getPrimaryClip().getItemAt(0).getText() != null
                    && cm.getPrimaryClip().getItemAt(0).getText().length() > 0;
        } catch (Exception ignored) {}
        keyboardView.setClipboardAvailable(has);
    }
}
