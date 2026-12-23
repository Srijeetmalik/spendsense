package com.spendsense.app.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.spendsense.app.data.Category

// Brand palette
val Forest = Color(0xFF146C53)
val ForestDeep = Color(0xFF0D3B2E)
val ForestMid = Color(0xFF1C7458)
val Mint = Color(0xFFD5EFE2)
val Amber = Color(0xFFE58A3A)
val Gold = Color(0xFFFFC56B)
val Indigo = Color(0xFF4F63E8)
val CreditGreen = Color(0xFF12A06A)
val WarningAmber = Color(0xFFE59A2F)
val DangerRed = Color(0xFFD14343)

val LightColors = androidx.compose.material3.lightColorScheme(
    primary = Forest,
    onPrimary = Color.White,
    primaryContainer = Mint,
    onPrimaryContainer = Color(0xFF0B3F30),
    secondary = Amber,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE8D2),
    onSecondaryContainer = Color(0xFF6B3A0E),
    tertiary = Indigo,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE3E7FF),
    onTertiaryContainer = Color(0xFF1B2A78),
    background = Color(0xFFF5F6F1),
    onBackground = Color(0xFF12211B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF12211B),
    surfaceVariant = Color(0xFFEEF1EA),
    onSurfaceVariant = Color(0xFF627069),
    surfaceContainer = Color(0xFFF0F2EC),
    surfaceContainerLow = Color(0xFFF8F9F5),
    surfaceContainerHigh = Color(0xFFEAEEE7),
    outline = Color(0xFFDDE3DB),
    outlineVariant = Color(0xFFE9EDE7),
    error = DangerRed,
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E1),
    onErrorContainer = Color(0xFF7A1B18)
)

val DarkColors = androidx.compose.material3.darkColorScheme(
    primary = Color(0xFF5FD3A7),
    onPrimary = Color(0xFF06382A),
    primaryContainer = Color(0xFF174C3B),
    onPrimaryContainer = Color(0xFFC9F3E1),
    secondary = Color(0xFFFFB16B),
    onSecondary = Color(0xFF4A2800),
    secondaryContainer = Color(0xFF4B3018),
    onSecondaryContainer = Color(0xFFFFE0C2),
    tertiary = Color(0xFF9DA9FF),
    onTertiary = Color(0xFF17246B),
    tertiaryContainer = Color(0xFF27336F),
    onTertiaryContainer = Color(0xFFE0E4FF),
    background = Color(0xFF0B1310),
    onBackground = Color(0xFFEDF4EF),
    surface = Color(0xFF121D18),
    onSurface = Color(0xFFEDF4EF),
    surfaceVariant = Color(0xFF1B2A23),
    onSurfaceVariant = Color(0xFFA1B3A9),
    surfaceContainer = Color(0xFF17241E),
    surfaceContainerLow = Color(0xFF101A16),
    surfaceContainerHigh = Color(0xFF1D2C25),
    outline = Color(0xFF2B3B33),
    outlineVariant = Color(0xFF1E2C25),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF5C1010),
    errorContainer = Color(0xFF5C1F1C),
    onErrorContainer = Color(0xFFFFDAD6)
)

fun heroBrush(): Brush = Brush.linearGradient(
    colors = listOf(ForestDeep, Color(0xFF155743), ForestMid)
)

fun heroAccentBrush(): Brush = Brush.linearGradient(
    colors = listOf(Gold, Color(0xFFFFD99A))
)

fun categoryColor(category: Category): Color = when (category) {
    Category.FOOD -> Color(0xFFFF7A59)
    Category.GROCERIES -> Color(0xFF27AE74)
    Category.SHOPPING -> Color(0xFF7B61FF)
    Category.TRANSPORT -> Color(0xFF2F80ED)
    Category.BILLS -> Color(0xFFE6A82E)
    Category.ENTERTAINMENT -> Color(0xFFE0569A)
    Category.HEALTH -> Color(0xFF16A6A6)
    Category.TRAVEL -> Color(0xFFF2994A)
    Category.EDUCATION -> Color(0xFF4F8EF7)
    Category.INVESTMENTS -> Color(0xFF0E9F6E)
    Category.CASH -> Color(0xFF7C8AA0)
    Category.TRANSFERS -> Color(0xFF9B7BF7)
    Category.INCOME -> Color(0xFF22A06B)
    Category.OTHER -> Color(0xFF94A3B8)
}
