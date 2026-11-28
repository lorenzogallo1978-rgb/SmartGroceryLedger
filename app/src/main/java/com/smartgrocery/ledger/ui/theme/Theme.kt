package com.smartgrocery.ledger.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

private val LightColors = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = valRoyalBlue,
    onSecondary = Color.White,
    secondaryContainer = RoyalBlueContainer,
    background = SurfaceLight,
    surface = CardWhite,
    onSurface = Color(0xFF1A1C1B),
    surfaceVariant = Color(0xFFECF2EE),
    onSurfaceVariant = Color(0xFF414944),
    error = DebtRed
)

@Composable
fun SmartGroceryLedgerTheme(
    content: @Composable () -> Unit
) {
    // فرض اتجاه الواجهة من اليمين إلى اليسار (RTL) في جميع الشاشات والمكونات
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = LightColors,
            typography = AppTypography,
            content = content
        )
    }
}
```
