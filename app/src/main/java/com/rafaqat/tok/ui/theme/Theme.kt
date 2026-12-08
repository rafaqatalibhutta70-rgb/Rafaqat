package com.rafaqat.tok.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafaqat.tok.R

// Original "Aurora Obsidian" Palette (Deep Midnight Navy + Electric Emerald + Sunset Coral + Amber Gold)
val AuroraObsidian = Color(0xFF0A0F1A)
val AuroraMidnightSurface = Color(0xFF111827)
val AuroraCardSurface = Color(0xFF1A2334)
val AuroraSoftCard = Color(0xFF1E293B)
val AuroraBorderSlate = Color(0xFF2B394F)
val AuroraMutedSlate = Color(0xFF94A3B8)
val AuroraIvory = Color(0xFFF8FAFC)
val AuroraCoral = Color(0xFFFF6B4A)
val AuroraEmerald = Color(0xFF10B981)
val AuroraLiveEmerald = Color(0xFF22C55E)
val AuroraAmberGold = Color(0xFFF59E0B)
val AuroraSkyBadge = Color(0xFF38BDF8)
val AuroraGlassBg = Color(0xCC111827)

val AuroraBrandGradient = Brush.linearGradient(
    colors = listOf(AuroraEmerald, AuroraAmberGold)
)

val AuroraHeroGradient = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF0F292E),
        AuroraMidnightSurface,
        AuroraObsidian
    )
)

// Backwards-compatible semantic color tokens mapped to the original Aurora Obsidian palette
val TikTokBlack = AuroraObsidian
val TikTokDarkSurface = AuroraMidnightSurface
val TikTokElevatedSurface = AuroraCardSurface
val TikTokCardGray = AuroraSoftCard
val TikTokDividerGray = AuroraBorderSlate
val TikTokMutedGray = AuroraMutedSlate
val TikTokWhite = AuroraIvory
val TikTokRed = AuroraCoral
val TikTokCyan = AuroraEmerald
val TikTokLiveGreen = AuroraLiveEmerald
val TikTokVipGold = AuroraAmberGold
val TikTokBlueVerified = AuroraSkyBadge

val OutfitFontFamily = FontFamily(
    Font(R.font.outfit, FontWeight.Normal),
    Font(R.font.outfit, FontWeight.Medium),
    Font(R.font.outfit, FontWeight.SemiBold),
    Font(R.font.outfit, FontWeight.Bold)
)

val PlusJakartaFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val AppTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = PlusJakartaFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = PlusJakartaFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelSmall = TextStyle(
        fontFamily = PlusJakartaFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

private val DarkColorScheme = darkColorScheme(
    primary = AuroraEmerald,
    secondary = AuroraCoral,
    tertiary = AuroraAmberGold,
    background = AuroraObsidian,
    surface = AuroraMidnightSurface,
    surfaceVariant = AuroraCardSurface,
    outline = AuroraBorderSlate,
    onPrimary = Color(0xFF042117),
    onSecondary = AuroraIvory,
    onBackground = AuroraIvory,
    onSurface = AuroraIvory,
    onSurfaceVariant = AuroraMutedSlate
)

@Composable
fun RafaqatTokTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
