package com.moinul.typestalgic

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot

class TypewriterKeyboardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    interface KeyboardActionListener {
        fun onCommitText(text: String)
        fun onBackspace()
        fun onEnter()
        fun onVoiceInput()
        fun onOpenSettings()
    }

    var listener: KeyboardActionListener? = null
    var activeTheme: TypewriterTheme = ThemeRepository.themes.first()
        set(value) { field = value; invalidate() }
    var showNumberRow: Boolean = true
        set(value) { field = value; invalidate() }
    var oneHandedMode: Int = 0 // 0 = Full, 1 = Left, 2 = Right
        set(value) { field = value; invalidate() }

    private var isShifted = true
    private var isSymbols = false
    private var isEmojiMode = false
    private var isClipboardMode = false
    private var pressedKey: String? = null
    private var currentWordPrefix = ""

    private val clipboardHistory = mutableListOf(
        "Typed with Typestalgic ✨",
        "Assalamu Alaikum!",
        "Check out my retro typewriter keyboard!"
    )

    private val commonWords = listOf(
        "I'm", "I", "The", "This", "That", "Thank", "Thanks", "You", "Your", "Hello",
        "Hi", "How", "Have", "Good", "Great", "Love", "Like", "Let's", "Please", "Sorry",
        "Yes", "No", "Okay", "Sure", "What", "When", "Where", "Why", "Who", "Will", "With"
    )

    private val emojis = listOf(
        "😀", "😂", "🥰", "😍", "😎", "🥳", "😭", "😡", "🤔", "🙏",
        "❤️", "🔥", "✨", "🎉", "👍", "👏", "💯", "🌹", "☕", "🖋️",
        "📜", "🎶", "🌙", "⭐", "🦋", "🍀", "🤍", "🖤", "💫", "🫶"
    )

    data class KeyHitBox(val code: String, val rect: RectF, val isRound: Boolean)
    private val hitBoxes = mutableListOf<KeyHitBox>()
    private val topBarBoxes = mutableListOf<Pair<RectF, String>>()

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glassHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val leverPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val capPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    private val barTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }

    private val numRow = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
    private val row1Alpha = listOf("Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P")
    private val row2Alpha = listOf("A", "S", "D", "F", "G", "H", "J", "K", "L")
    private val row3Alpha = listOf("SHIFT", "Z", "X", "C", "V", "B", "N", "M", "DEL")

    private val row1Sym = listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/")
    private val row2Sym = listOf("*", "\"", "'", ":", ";", "!", "?", "~", "`")
    private val row3Sym = listOf("SHIFT", "%", "^", "=", "{", "}", "[", "]", "DEL")

    fun addClipboardItem(text: String) {
        if (text.isNotBlank() && !clipboardHistory.contains(text)) {
            clipboardHistory.add(0, text)
            if (clipboardHistory.size > 15) clipboardHistory.removeLast()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        hitBoxes.clear()
        topBarBoxes.clear()

        val fullW = width.toFloat()
        val h = height.toFloat()
        if (fullW == 0f || h == 0f) return

        // One-handed width calculation
        val w = if (oneHandedMode == 0) fullW else fullW * 0.84f
        val offsetX = when (oneHandedMode) {
            1 -> 0f
            2 -> fullW - w
            else -> 0f
        }

        // Glass Blur / Transparent Frosted Layer
        bgPaint.color = activeTheme.bgColor
        canvas.drawRect(offsetX, 0f, offsetX + w, h, bgPaint)

        if (activeTheme.isGlassTransparent) {
            glassHighlightPaint.shader = LinearGradient(
                offsetX, 0f, offsetX, h,
                Color.argb(65, 255, 255, 255),
                Color.argb(10, 255, 255, 255),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(offsetX, 0f, offsetX + w, h, glassHighlightPaint)
        }

        val topBarH = h * 0.15f
        drawGboardTopBar(canvas, offsetX, w, topBarH)

        if (isEmojiMode) {
            drawEmojiDrawer(canvas, offsetX, w, topBarH, h)
            return
        }
        if (isClipboardMode) {
            drawClipboardDrawer(canvas, offsetX, w, topBarH, h)
            return
        }

        val totalRows = if (showNumberRow) 5 else 4
        val keyAreaTop = topBarH + h * 0.045f
        val rowH = (h - keyAreaTop - h * 0.02f) / totalRows
        val radius = (w / 11.6f) * 0.46f

        // Draw 3D Metallic Typebar Levers above top letter row
        val leverRowTop = if (showNumberRow) keyAreaTop + rowH else keyAreaTop
        val colW = w / 10f
        for (i in 0 until 10) {
            val cx = offsetX + colW * i + colW / 2f
            val cy = leverRowTop + rowH * 0.5f
            leverPaint.color = activeTheme.metalLeverColor
            leverPaint.strokeWidth = 6f
            canvas.drawLine(cx, cy - radius * 1.45f, cx, cy, leverPaint)
        }

        var currentY = keyAreaTop
        if (showNumberRow) {
            drawKeyRow(canvas, numRow, offsetX, w, currentY, rowH, radius * 0.86f)
            currentY += rowH
        }

        val r1 = if (isSymbols) row1Sym else row1Alpha
        val r2 = if (isSymbols) row2Sym else row2Alpha
        val r3 = if (isSymbols) row3Sym else row3Alpha

        drawKeyRow(canvas, r1, offsetX, w, currentY, rowH, radius)
        currentY += rowH
        drawKeyRow(canvas, r2, offsetX, w, currentY, rowH, radius)
        currentY += rowH
        drawKeyRow(canvas, r3, offsetX, w, currentY, rowH, radius)
        currentY += rowH
        drawBottomRow(canvas, offsetX, w, currentY, rowH, radius)
    }

    private fun drawGboardTopBar(canvas: Canvas, offsetX: Float, w: Float, barH: Float) {
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(45, 128, 128, 128)
            strokeWidth = 2f
        }
        canvas.drawLine(offsetX, barH, offsetX + w, barH, linePaint)

        barTextPaint.color = activeTheme.topBarTextColor
        barTextPaint.textSize = barH * 0.38f

        // Gboard Toolbar Icons: [Themes/Settings] [Clipboard] [One-Handed] | Suggestions | [Voice Mic]
        val iconW = barH * 0.95f
        val rTheme = RectF(offsetX + 6f, 4f, offsetX + iconW, barH - 4f)
        val rClip = RectF(rTheme.right, 4f, rTheme.right + iconW, barH - 4f)
        val rHand = RectF(rClip.right, 4f, rClip.right + iconW, barH - 4f)
        val rMic = RectF(offsetX + w - iconW - 6f, 4f, offsetX + w - 6f, barH - 4f)

        topBarBoxes.add(rTheme to "CMD_SETTINGS")
        topBarBoxes.add(rClip to "CMD_CLIPBOARD")
        topBarBoxes.add(rHand to "CMD_ONEHAND")
        topBarBoxes.add(rMic to "CMD_VOICE")

        canvas.drawText("🎨", rTheme.centerX(), rTheme.centerY() + barTextPaint.textSize * 0.35f, barTextPaint)
        canvas.drawText("📋", rClip.centerX(), rClip.centerY() + barTextPaint.textSize * 0.35f, barTextPaint)
        canvas.drawText("🤏", rHand.centerX(), rHand.centerY() + barTextPaint.textSize * 0.35f, barTextPaint)
        canvas.drawText("🎙️", rMic.centerX(), rMic.centerY() + barTextPaint.textSize * 0.35f, barTextPaint)

        // Smart Word Suggestions in middle
        val matches = if (currentWordPrefix.isEmpty()) listOf("I'm", "I", "The")
        else commonWords.filter { it.startsWith(currentWordPrefix, ignoreCase = true) }.take(3).ifEmpty { listOf(currentWordPrefix, "The", "And") }

        val sugLeft = rHand.right + 8f
        val sugWidth = (rMic.left - 8f - sugLeft) / 3f
        if (sugWidth > 30f) {
            matches.forEachIndexed { idx, word ->
                val rect = RectF(sugLeft + idx * sugWidth, 4f, sugLeft + (idx + 1) * sugWidth, barH - 4f)
                topBarBoxes.add(rect to "SUG:$word")
                canvas.drawText(word, rect.centerX(), rect.centerY() + barTextPaint.textSize * 0.35f, barTextPaint)
            }
        }
    }

    private fun drawEmojiDrawer(canvas: Canvas, offsetX: Float, w: Float, top: Float, h: Float) {
        val cols = 6
        val rows = 5
        val cellW = w / cols
        val cellH = (h - top - 70f) / rows
        textPaint.textSize = cellH * 0.55f

        emojis.forEachIndexed { idx, emoji ->
            val r = idx / cols
            val c = idx % cols
            val rect = RectF(offsetX + c * cellW, top + r * cellH, offsetX + (c + 1) * cellW, top + (r + 1) * cellH)
            hitBoxes.add(KeyHitBox("EMOJI:$emoji", rect, isRound = false))
            canvas.drawText(emoji, rect.centerX(), rect.centerY() + textPaint.textSize * 0.35f, textPaint)
        }

        // Back to ABC button
        val backRect = RectF(offsetX + 20f, h - 65f, offsetX + w - 20f, h - 10f)
        hitBoxes.add(KeyHitBox("CLOSE_DRAWER", backRect, isRound = false))
        drawPillKey(canvas, backRect, "ABC • Back to Typewriter", false)
    }

    private fun drawClipboardDrawer(canvas: Canvas, offsetX: Float, w: Float, top: Float, h: Float) {
        val itemH = (h - top - 75f) / 4f
        barTextPaint.color = activeTheme.textColor
        barTextPaint.textSize = itemH * 0.32f

        clipboardHistory.take(4).forEachIndexed { idx, clip ->
            val rect = RectF(offsetX + 24f, top + 10f + idx * itemH, offsetX + w - 24f, top + (idx + 1) * itemH - 4f)
            hitBoxes.add(KeyHitBox("CLIP:$clip", rect, isRound = false))
            drawPillKey(canvas, rect, clip.take(36), false)
        }

        val backRect = RectF(offsetX + 24f, h - 65f, offsetX + w - 24f, h - 10f)
        hitBoxes.add(KeyHitBox("CLOSE_DRAWER", backRect, isRound = false))
        drawPillKey(canvas, backRect, "ABC • Close Clipboard", false)
    }

    private fun drawKeyRow(canvas: Canvas, keys: List<String>, offsetX: Float, w: Float, top: Float, rowH: Float, radius: Float) {
        val spacing = radius * 2.18f
        val totalW = keys.size * spacing
        val startX = offsetX + (w - totalW) / 2f + spacing / 2f
        val cy = top + rowH / 2f

        keys.forEachIndexed { idx, code ->
            val cx = startX + idx * spacing
            val label = when (code) {
                "SHIFT" -> "⇧"
                "DEL" -> "⌫"
                else -> if (isShifted && !isSymbols) code.uppercase() else code.lowercase()
            }
            val rect = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
            hitBoxes.add(KeyHitBox(code, rect, isRound = true))
            drawRoundKeyCap(canvas, cx, cy, radius, label, pressedKey == code, code == "DEL", code == "SHIFT" && isShifted)
        }
    }

    private fun drawBottomRow(canvas: Canvas, offsetX: Float, w: Float, top: Float, rowH: Float, radius: Float) {
        val cy = top + rowH / 2f
        val pad = w * 0.022f
        val keyH = radius * 1.65f

        val symW = w * 0.14f
        val emojiW = w * 0.12f
        val enterW = w * 0.16f
        val spaceW = w - (symW + emojiW + enterW + pad * 5)

        val rSym = RectF(offsetX + pad, cy - keyH / 2f, offsetX + pad + symW, cy + keyH / 2f)
        val rEmoji = RectF(rSym.right + pad, cy - keyH / 2f, rSym.right + pad + emojiW, cy + keyH / 2f)
        val rSpace = RectF(rEmoji.right + pad, cy - keyH / 2f, rEmoji.right + pad + spaceW, cy + keyH / 2f)
        val rEnter = RectF(rSpace.right + pad, cy - keyH / 2f, rSpace.right + pad + enterW, cy + keyH / 2f)

        hitBoxes.add(KeyHitBox("SYM", rSym, isRound = false))
        hitBoxes.add(KeyHitBox("EMOJI_OPEN", rEmoji, isRound = false))
        hitBoxes.add(KeyHitBox("SPACE", rSpace, isRound = false))
        hitBoxes.add(KeyHitBox("ENTER", rEnter, isRound = false))

        drawPillKey(canvas, rSym, if (isSymbols) "ABC" else "123", pressedKey == "SYM")
        drawPillKey(canvas, rEmoji, "😊", pressedKey == "EMOJI_OPEN")
        drawPillKey(canvas, rSpace, "TYPESTALGIC", pressedKey == "SPACE")
        drawPillKey(canvas, rEnter, "⏎", pressedKey == "ENTER")
    }

    private fun drawRoundKeyCap(canvas: Canvas, cx: Float, cy: Float, r: Float, label: String, pressed: Boolean, isRed: Boolean, shiftOn: Boolean) {
        val dy = if (pressed) 4f else 0f
        capPaint.color = Color.argb(85, 0, 0, 0)
        canvas.drawCircle(cx, cy + 6f, r, capPaint)

        ringPaint.color = if (isRed) Color.parseColor("#8B1E1E") else activeTheme.keyRingColor
        canvas.drawCircle(cx, cy + dy, r, ringPaint)

        capPaint.color = when {
            isRed -> if (pressed) Color.parseColor("#B71C1C") else Color.parseColor("#D32F2F")
            pressed || shiftOn -> activeTheme.keyPressedColor
            else -> activeTheme.keyFaceColor
        }
        canvas.drawCircle(cx, cy + dy, r * 0.84f, capPaint)

        textPaint.color = if (isRed) Color.WHITE else activeTheme.textColor
        textPaint.textSize = r * 0.88f
        canvas.drawText(label, cx, cy + dy + textPaint.textSize * 0.34f, textPaint)
    }

    private fun drawPillKey(canvas: Canvas, rect: RectF, label: String, pressed: Boolean) {
        val dy = if (pressed) 4f else 0f
        val c = rect.height() / 2f
        capPaint.color = Color.argb(80, 0, 0, 0)
        canvas.drawRoundRect(RectF(rect.left, rect.top + 5f, rect.right, rect.bottom + 5f), c, c, capPaint)

        ringPaint.color = activeTheme.keyRingColor
        canvas.drawRoundRect(RectF(rect.left, rect.top + dy, rect.right, rect.bottom + dy), c, c, ringPaint)

        capPaint.color = if (pressed) activeTheme.keyPressedColor else activeTheme.keyFaceColor
        canvas.drawRoundRect(RectF(rect.left + 3.5f, rect.top + 3.5f + dy, rect.right - 3.5f, rect.bottom - 3.5f + dy), c, c, capPaint)

        textPaint.color = if (label == "TYPESTALGIC") Color.argb(130, Color.red(activeTheme.textColor), Color.green(activeTheme.textColor), Color.blue(activeTheme.textColor)) else activeTheme.textColor
        textPaint.textSize = rect.height() * 0.35f
        canvas.drawText(label, rect.centerX(), rect.centerY() + dy + textPaint.textSize * 0.35f, textPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x
        val y = event.y

        if (event.action == MotionEvent.ACTION_DOWN) {
            for ((rect, cmd) in topBarBoxes) {
                if (rect.contains(x, y)) {
                    performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    when {
                        cmd == "CMD_SETTINGS" -> listener?.onOpenSettings()
                        cmd == "CMD_CLIPBOARD" -> { isClipboardMode = !isClipboardMode; isEmojiMode = false; invalidate() }
                        cmd == "CMD_ONEHAND" -> { oneHandedMode = (oneHandedMode + 1) % 3 }
                        cmd == "CMD_VOICE" -> listener?.onVoiceInput()
                        cmd.startsWith("SUG:") -> {
                            val word = cmd.removePrefix("SUG:")
                            if (currentWordPrefix.isNotEmpty()) {
                                repeat(currentWordPrefix.length) { listener?.onBackspace() }
                            }
                            listener?.onCommitText("$word ")
                            currentWordPrefix = ""
                            invalidate()
                        }
                    }
                    return true
                }
            }

            val hit = hitBoxes.find {
                if (it.isRound) hypot(x - it.rect.centerX(), y - it.rect.centerY()) <= it.rect.width() * 0.58f
                else it.rect.contains(x, y)
            }
            if (hit != null) {
                pressedKey = hit.code
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                invalidate()
            }
            return true
        }

        if (event.action == MotionEvent.ACTION_UP || event.action == MotionEvent.ACTION_CANCEL) {
            val code = pressedKey
            pressedKey = null
            invalidate()
            if (code != null && event.action == MotionEvent.ACTION_UP) {
                handleKeyRelease(code)
            }
            return true
        }
        return super.onTouchEvent(event)
    }

    private fun handleKeyRelease(code: String) {
        when {
            code == "CLOSE_DRAWER" -> { isEmojiMode = false; isClipboardMode = false; invalidate() }
            code == "EMOJI_OPEN" -> { isEmojiMode = true; isClipboardMode = false; invalidate() }
            code.startsWith("EMOJI:") -> listener?.onCommitText(code.removePrefix("EMOJI:"))
            code.startsWith("CLIP:") -> { listener?.onCommitText(code.removePrefix("CLIP:")); isClipboardMode = false; invalidate() }
            code == "SHIFT" -> { isShifted = !isShifted; invalidate() }
            code == "SYM" -> { isSymbols = !isSymbols; invalidate() }
            code == "DEL" -> {
                if (currentWordPrefix.isNotEmpty()) currentWordPrefix = currentWordPrefix.dropLast(1)
                listener?.onBackspace()
                invalidate()
            }
            code == "SPACE" -> {
                currentWordPrefix = ""
                listener?.onCommitText(" ")
                invalidate()
            }
            code == "ENTER" -> {
                currentWordPrefix = ""
                listener?.onEnter()
                invalidate()
            }
            else -> {
                val out = if (isShifted && !isSymbols) code.uppercase() else code.lowercase()
                if (out.first().isLetter()) currentWordPrefix += out
                else currentWordPrefix = ""
                listener?.onCommitText(out)
                if (isShifted && !isSymbols) { isShifted = false; invalidate() }
            }
        }
    }
}
