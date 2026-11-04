package com.kitchen.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// ---------- Світла палітра: іменовані токени ----------
val Blush = Color(0xFFFFF2F6)              // фон: світло-рожевий
val BlushLow = Color(0xFFFDE7EF)
val PowderPink = Color(0xFFF8D9E4)         // картки, верхня та нижня панелі
val PowderPinkHigh = Color(0xFFF3C8D8)
val PowderPinkHighest = Color(0xFFEDB9CC)
val RoseBorder = Color(0xFFE8B4C7)         // тонкі рамки
val Raspberry = Color(0xFFB5154F)          // кнопки, FAB, вибрані чіпи, індикатор навігації
val Burgundy = Color(0xFF4A1228)           // текст: темно-бордовий
val BurgundyMuted = Color(0xFF7A3E55)
val InputWhite = Color(0xFFFFFFFF)         // поля вводу

// ---------- Темна палітра (ті самі відтінки) ----------
val NightBackground = Color(0xFF231019)
val NightLow = Color(0xFF2C1520)
val NightCard = Color(0xFF3A1C29)
val NightCardHigh = Color(0xFF482434)
val NightCardHighest = Color(0xFF562C3F)
val NightBorder = Color(0xFF5C3447)
val NightRaspberry = Color(0xFFD13A73)
val NightText = Color(0xFFFBE3EC)
val NightTextMuted = Color(0xFFD9A8BB)
val NightInput = Color(0xFF4A2535)

val LightColors = lightColorScheme(
    primary = Raspberry,
    onPrimary = Color.White,
    primaryContainer = PowderPinkHigh,
    onPrimaryContainer = Burgundy,
    secondary = Color(0xFF8C3558),
    onSecondary = Color.White,
    secondaryContainer = PowderPinkHigh,
    onSecondaryContainer = Burgundy,
    tertiary = BurgundyMuted,
    onTertiary = Color.White,
    background = Blush,
    onBackground = Burgundy,
    surface = Blush,
    onSurface = Burgundy,
    // Чуть відрізняється від surfaceContainer, щоб contentColorFor давав onSurface, а не приглушений колір.
    surfaceVariant = Color(0xFFF9DCE6),
    onSurfaceVariant = BurgundyMuted,
    surfaceTint = Raspberry,
    surfaceContainerLowest = InputWhite,
    surfaceContainerLow = BlushLow,
    surfaceContainer = PowderPink,
    surfaceContainerHigh = PowderPinkHigh,
    surfaceContainerHighest = PowderPinkHighest,
    outline = Color(0xFFC98AA3),
    outlineVariant = RoseBorder,
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFFAD8D4),
    onErrorContainer = Color(0xFF5C0F0A),
)

val DarkColors = darkColorScheme(
    primary = NightRaspberry,
    onPrimary = Color.White,
    primaryContainer = NightCardHighest,
    onPrimaryContainer = NightText,
    secondary = Color(0xFFE08AAB),
    onSecondary = Color(0xFF3B0F20),
    secondaryContainer = NightCardHigh,
    onSecondaryContainer = NightText,
    tertiary = NightTextMuted,
    onTertiary = Color(0xFF3B0F20),
    background = NightBackground,
    onBackground = NightText,
    surface = NightBackground,
    onSurface = NightText,
    surfaceVariant = Color(0xFF3C1E2B),
    onSurfaceVariant = NightTextMuted,
    surfaceTint = NightRaspberry,
    surfaceContainerLowest = Color(0xFF1B0C13),
    surfaceContainerLow = NightLow,
    surfaceContainer = NightCard,
    surfaceContainerHigh = NightCardHigh,
    surfaceContainerHighest = NightCardHighest,
    outline = Color(0xFF8A5368),
    outlineVariant = NightBorder,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF5C0F0A),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFFAD8D4),
)

/** Додаткові токени, яких немає в ColorScheme. */
@Immutable
class KitchenExtraColors(
    val heart: Color,        // ❤ — червоний
    val time: Color,         // годинник — помаранчевий
    val badge: Color,        // значок «приготовано» — зелений
    val border: Color,       // 1 dp рамка карток
    val input: Color,        // фон полів вводу
    val darkButton: Color,   // широка темна кнопка онбордингу
    val onDarkButton: Color,
    val scrim: Color,        // градієнт під заголовком на фото
)

val LightExtraColors = KitchenExtraColors(
    heart = Color(0xFFD14B58),
    time = Color(0xFFD9892C),
    badge = Color(0xFF4A9A5F),
    border = RoseBorder,
    input = InputWhite,
    darkButton = Color(0xFF33121F),
    onDarkButton = Color.White,
    scrim = Color(0xCC2A0A16),
)

val DarkExtraColors = KitchenExtraColors(
    heart = Color(0xFFE5707A),
    time = Color(0xFFE8AD62),
    badge = Color(0xFF7BC48A),
    border = NightBorder,
    input = NightInput,
    darkButton = NightText,
    onDarkButton = Color(0xFF33121F),
    scrim = Color(0xE6140409),
)

val LocalExtraColors = staticCompositionLocalOf { LightExtraColors }

val extra: KitchenExtraColors
    @androidx.compose.runtime.Composable
    @ReadOnlyComposable
    get() = LocalExtraColors.current
