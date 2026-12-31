package com.uaybalam.gaia.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import com.pico.spatial.ui.design.PicoTheme

object GaiaType {
    val headline: TextStyle
        @Composable get() = PicoTheme.typography.headlineLarge

    val title: TextStyle
        @Composable get() = PicoTheme.typography.titleLarge

    val body: TextStyle
        @Composable get() = PicoTheme.typography.bodyLarge

    val label: TextStyle
        @Composable get() = PicoTheme.typography.labelMedium

    val caption: TextStyle
        @Composable get() = PicoTheme.typography.bodySmall
}
