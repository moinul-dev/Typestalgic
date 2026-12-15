package com.moinul.typestalgic

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import kotlin.random.Random

class TypestalgicIMEService : InputMethodService() {
    private lateinit var soundManager: SoundManager
    private var kbView: TypewriterKeyboardView? = null

    override fun onCreate() {
        super.onCreate()
        soundManager = SoundManager(this)
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.addPrimaryClipChangedListener {
            val txt = cm.primaryClip?.getItemAt(0)?.text?.toString()
            if (!txt.isNullOrBlank()) kbView?.addClipboardItem(txt)
        }
    }

    override fun onCreateInputView(): View {
        val prefs = getSharedPreferences("typestalgic_prefs", Context.MODE_PRIVATE)
        val themeId = prefs.getString("theme_id", "glass") ?: "glass"
        val sizePct = prefs.getInt("keyboard_size", 100)
        val numRow = prefs.getBoolean("show_num_row", true)

        val baseH = (resources.displayMetrics.heightPixels * 0.36f).toInt()
        val view = TypewriterKeyboardView(this).apply {
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (baseH * (sizePct / 100f)).toInt())
            activeTheme = ThemeRepository.getThemeById(themeId)
            showNumberRow = numRow
            listener = object : TypewriterKeyboardView.KeyboardActionListener {
                override fun onCommitText(text: String) {
                    if (text == " ") soundManager.playSpace()
                    else soundManager.playKey(0.94f + Random.nextFloat() * 0.12f)
                    currentInputConnection?.commitText(text, 1)
                }
                override fun onBackspace() {
                    soundManager.playKey(0.88f)
                    currentInputConnection?.deleteSurroundingText(1, 0)
                }
                override fun onEnter() {
                    soundManager.playBell()
                    currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
                    currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
                }
                override fun onVoiceInput() {
                    val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                    imm.showInputMethodPicker()
                }
                override fun onOpenSettings() {
                    startActivity(Intent(this@TypestalgicIMEService, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }
        }
        kbView = view
        return view
    }

    override fun onStartInputView(info: android.view.inputmethod.EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        val prefs = getSharedPreferences("typestalgic_prefs", Context.MODE_PRIVATE)
        kbView?.activeTheme = ThemeRepository.getThemeById(prefs.getString("theme_id", "glass") ?: "glass")
        kbView?.showNumberRow = prefs.getBoolean("show_num_row", true)
        val sizePct = prefs.getInt("keyboard_size", 100)
        val baseH = (resources.displayMetrics.heightPixels * 0.36f).toInt()
        kbView?.layoutParams?.height = (baseH * (sizePct / 100f)).toInt()
        kbView?.requestLayout()
    }

    override fun onDestroy() {
        soundManager.release()
        super.onDestroy()
    }
}
