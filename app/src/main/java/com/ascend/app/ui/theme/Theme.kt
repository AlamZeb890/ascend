package com.ascend.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object Neo {
    val Bg = Color(0xFF05060F)
    val Bg2 = Color(0xFF0B0F24)
    val Cyan = Color(0xFF00E5FF)
    val Magenta = Color(0xFFFF2BD6)
    val Violet = Color(0xFF7C4DFF)
    val Lime = Color(0xFFB6FF3B)
    val Amber = Color(0xFFFFC23D)
    val Red = Color(0xFFFF4D6D)
    val Blue = Color(0xFF3D7BFF)
    val Text = Color(0xFFE8ECFF)
    val Dim = Color(0xFF8A93B8)
    val Ink = Color(0xFF04050C)

    val palette = listOf(Cyan, Magenta, Lime, Amber, Violet, Blue)
}

@Composable
fun AscendTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Neo.Cyan,
            onPrimary = Neo.Ink,
            secondary = Neo.Magenta,
            tertiary = Neo.Lime,
            background = Neo.Bg,
            onBackground = Neo.Text,
            surface = Neo.Bg2,
            onSurface = Neo.Text,
            surfaceVariant = Color(0xFF151A36),
            onSurfaceVariant = Neo.Dim,
        ),
        content = content,
    )
}
