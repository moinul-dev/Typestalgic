package com.moinul.typestalgic

import android.graphics.Color

data class TypewriterTheme(
    val id: String,
    val name: String,
    val bgColor: Int,
    val isGlassTransparent: Boolean,
    val keyRingColor: Int,
    val keyFaceColor: Int,
    val keyPressedColor: Int,
    val textColor: Int,
    val metalLeverColor: Int,
    val topBarTextColor: Int
)

object ThemeRepository {
    val themes = listOf(
        TypewriterTheme(
            id = "glass",
            name = "Frosted Glass (Transparent Blur)",
            bgColor = Color.argb(155, 240, 238, 232),
            isGlassTransparent = true,
            keyRingColor = Color.argb(220, 170, 170, 175),
            keyFaceColor = Color.argb(195, 255, 255, 255),
            keyPressedColor = Color.argb(230, 215, 215, 220),
            textColor = Color.parseColor("#18181A"),
            metalLeverColor = Color.argb(180, 130, 130, 135),
            topBarTextColor = Color.parseColor("#222225")
        ),
        TypewriterTheme(
            id = "dark_glass",
            name = "Black Glass 1920s",
            bgColor = Color.argb(185, 20, 20, 24),
            isGlassTransparent = true,
            keyRingColor = Color.parseColor("#9E9E9E"),
            keyFaceColor = Color.argb(220, 30, 30, 35),
            keyPressedColor = Color.parseColor("#121215"),
            textColor = Color.parseColor("#F5F3EE"),
            metalLeverColor = Color.parseColor("#6E6E75"),
            topBarTextColor = Color.parseColor("#E0DED8")
        ),
        TypewriterTheme(
            id = "ivory",
            name = "Classic Ivory",
            bgColor = Color.parseColor("#EFECE6"),
            isGlassTransparent = false,
            keyRingColor = Color.parseColor("#9A968E"),
            keyFaceColor = Color.parseColor("#FAF8F5"),
            keyPressedColor = Color.parseColor("#E0DBD0"),
            textColor = Color.parseColor("#232220"),
            metalLeverColor = Color.parseColor("#8E8C84"),
            topBarTextColor = Color.parseColor("#4A4842")
        ),
        TypewriterTheme(
            id = "brass",
            name = "Royal Brass",
            bgColor = Color.parseColor("#2B261E"),
            isGlassTransparent = false,
            keyRingColor = Color.parseColor("#D4AF37"),
            keyFaceColor = Color.parseColor("#3B3326"),
            keyPressedColor = Color.parseColor("#1F1B14"),
            textColor = Color.parseColor("#F7E7B4"),
            metalLeverColor = Color.parseColor("#B5942B"),
            topBarTextColor = Color.parseColor("#E5C86B")
        ),
        TypewriterTheme(
            id = "mint",
            name = "1950s Mint",
            bgColor = Color.parseColor("#CBE0D8"),
            isGlassTransparent = false,
            keyRingColor = Color.parseColor("#6C8A80"),
            keyFaceColor = Color.parseColor("#F5FAF8"),
            keyPressedColor = Color.parseColor("#B5CFC5"),
            textColor = Color.parseColor("#1D332B"),
            metalLeverColor = Color.parseColor("#5E7A70"),
            topBarTextColor = Color.parseColor("#2B473D")
        ),
        TypewriterTheme(
            id = "wood",
            name = "Mahogany Wood",
            bgColor = Color.parseColor("#3E2417"),
            isGlassTransparent = false,
            keyRingColor = Color.parseColor("#C29B61"),
            keyFaceColor = Color.parseColor("#573321"),
            keyPressedColor = Color.parseColor("#2B180E"),
            textColor = Color.parseColor("#F5E6D3"),
            metalLeverColor = Color.parseColor("#9C7A49"),
            topBarTextColor = Color.parseColor("#E3C8A8")
        )
    )

    fun getThemeById(id: String): TypewriterTheme = themes.find { it.id == id } ?: themes.first()
}
