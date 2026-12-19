package com.semyqofu.secuex.ui.theme

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.semyqofu.secuex.R

object SecuexSpacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp
    val xxl = 48.dp
}

enum class ThemeMode(@StringRes val labelRes: Int) {
    SYSTEM(R.string.theme_system),
    LIGHT(R.string.theme_light),
    DARK(R.string.theme_dark)
}

enum class AccentPreset(
    val title: String,
    val seedColor: Color
) {
    MATRIX_MINT("Matrix Mint", Color(0xFF0DBD8B)),
    EXPRESSIVE_INDIGO("Electric Indigo", Color(0xFF5B5CE6)),
    CORAL_PULSE("Coral Pulse", Color(0xFFE05263)),
    AMBER_SUN("Amber Sun", Color(0xFFD97706))
}
