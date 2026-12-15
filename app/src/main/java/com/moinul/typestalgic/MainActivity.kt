package com.moinul.typestalgic

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.inputmethod.InputMethodManager
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.slider.Slider
import kotlin.random.Random

class MainActivity : AppCompatActivity() {
    private lateinit var soundManager: SoundManager
    private var startTimeMs = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        soundManager = SoundManager(this)
        val prefs = getSharedPreferences("typestalgic_prefs", Context.MODE_PRIVATE)

        val scroll = ScrollView(this).apply { setBackgroundColor(Color.parseColor("#F5F2EB")) }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 56, 48, 56)
        }

        val title = TextView(this).apply {
            text = "Typestalgic"
            textSize = 32f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            setTextColor(Color.parseColor("#1F1E1C"))
        }
        val sub = TextView(this).apply {
            text = "Glass Blur & 3D Vintage Typewriter Keyboard"
            textSize = 14f
            setTextColor(Color.parseColor("#6B675E"))
            setPadding(0, 4, 0, 28)
        }

        val btnEnable = MaterialButton(this).apply {
            text = "1. Enable Typestalgic Keyboard"
            setBackgroundColor(Color.parseColor("#232220"))
            setTextColor(Color.WHITE)
            setOnClickListener { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) }
        }

        val btnSwitch = MaterialButton(this).apply {
            text = "2. Select Typestalgic Now"
            setBackgroundColor(Color.parseColor("#8B1E1E"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
            }
        }

        // Theme Picker
        val themeHeader = TextView(this).apply {
            text = "Choose Your Typewriter Theme:"
            textSize = 16f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            setTextColor(Color.parseColor("#1F1E1C"))
            setPadding(0, 32, 0, 12)
        }

        val radioGroup = RadioGroup(this)
        val savedTheme = prefs.getString("theme_id", "glass")
        ThemeRepository.themes.forEach { theme ->
            val rb = RadioButton(this).apply {
                text = theme.name
                textSize = 15f
                setTextColor(Color.parseColor("#232220"))
                isChecked = theme.id == savedTheme
                setOnClickListener {
                    prefs.edit().putString("theme_id", theme.id).apply()
                    soundManager.playKey(1.05f)
                }
            }
            radioGroup.addView(rb)
        }

        // Gboard Feature: Number Row Toggle
        val numSwitch = MaterialSwitch(this).apply {
            text = "Show Number Row (1 - 0)"
            textSize = 15f
            setTextColor(Color.parseColor("#1F1E1C"))
            isChecked = prefs.getBoolean("show_num_row", true)
            setPadding(0, 24, 0, 12)
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean("show_num_row", checked).apply()
            }
        }

        // Keyboard Size Slider
        val sizeText = TextView(this).apply {
            val s = prefs.getInt("keyboard_size", 100)
            text = "Keyboard Size: $s%"
            textSize = 15f
            setTextColor(Color.parseColor("#1F1E1C"))
            setPadding(0, 16, 0, 8)
        }
        val sizeSlider = Slider(this).apply {
            valueFrom = 85f; valueTo = 125f; stepSize = 1f
            value = prefs.getInt("keyboard_size", 100).toFloat()
            addOnChangeListener { _, v, _ ->
                sizeText.text = "Keyboard Size: ${v.toInt()}%"
                prefs.edit().putInt("keyboard_size", v.toInt()).apply()
            }
        }

        // Ink on Paper & Live WPM Speed Tracker
        val wpmText = TextView(this).apply {
            text = "Ink on Paper Practice • 0 WPM"
            textSize = 16f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            setTextColor(Color.parseColor("#1F1E1C"))
            setPadding(0, 28, 0, 12)
        }

        val paperPad = EditText(this).apply {
            hint = "Start typing here to feel the 3D keys, hear the bell ding, and track your WPM..."
            minLines = 5
            typeface = Typeface.MONOSPACE
            setBackgroundColor(Color.parseColor("#FAF8F2"))
            setTextColor(Color.parseColor("#1F1E1C"))
            setPadding(32, 32, 32, 32)
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    if (s.isNullOrEmpty()) { startTimeMs = 0L; return }
                    if (startTimeMs == 0L) startTimeMs = System.currentTimeMillis()
                    if (count > before) {
                        when (s.last()) {
                            '\n' -> soundManager.playBell()
                            ' ' -> soundManager.playSpace()
                            else -> soundManager.playKey(0.94f + Random.nextFloat() * 0.12f)
                        }
                    }
                    val elapsedMin = ((System.currentTimeMillis() - startTimeMs) / 60000.0).coerceAtLeast(0.02)
                    val words = s.length / 5.0
                    wpmText.text = "Ink on Paper Practice • ${(words / elapsedMin).toInt()} WPM"
                }
                override fun afterTextChanged(s: Editable?) {}
            })
        }

        root.addView(title); root.addView(sub)
        root.addView(btnEnable); root.addView(btnSwitch)
        root.addView(themeHeader); root.addView(radioGroup)
        root.addView(numSwitch); root.addView(sizeText); root.addView(sizeSlider)
        root.addView(wpmText); root.addView(paperPad)
        scroll.addView(root)
        setContentView(scroll)
    }

    override fun onDestroy() {
        soundManager.release()
        super.onDestroy()
    }
}
