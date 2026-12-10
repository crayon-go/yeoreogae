package kr.yeoreogae.ui.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kr.yeoreogae.R

/** 화면 색. 밝은 테마·어두운 테마 두 벌 */
@Immutable
data class Palette(
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val brand: Color,
    val brandSoft: Color,
    val onBrand: Color,
    val ink: Color,
    val sub: Color,
    val hint: Color,
    val line: Color,
    val danger: Color,
    val scrim: Color,
    val isDark: Boolean,
)

val LightPalette = Palette(
    bg = Color(0xFFF7F5FC),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFF0ECFA),
    brand = Color(0xFF6A4DF4),
    brandSoft = Color(0xFFEDE8FF),
    onBrand = Color.White,
    ink = Color(0xFF1C1830),
    sub = Color(0xFF6F6987),
    hint = Color(0xFF77718F),  // 대비 4.3:1 (배경), 4.6:1 (카드). 예전 0xFFA39EB8 은 2.4:1
    line = Color(0xFFE8E3F4),
    danger = Color(0xFFE0464C),
    scrim = Color(0x80140F24),
    isDark = false,
)

val DarkPalette = Palette(
    bg = Color(0xFF110F17),
    surface = Color(0xFF1B1824),
    surface2 = Color(0xFF252131),
    brand = Color(0xFF9D88FF),
    brandSoft = Color(0xFF2B2445),
    onBrand = Color(0xFF140F24),
    ink = Color(0xFFF1EEF9),
    sub = Color(0xFFAAA4C0),
    hint = Color(0xFF8A84A3),  // 대비 5.4:1. 예전 0xFF6E6887 은 3.6:1
    line = Color(0xFF2E2A3C),
    danger = Color(0xFFFF6B70),
    scrim = Color(0xB3000000),
    isDark = true,
)

val LocalPalette = staticCompositionLocalOf { LightPalette }

/** 공간 색 라벨 — 같은 앱의 공간들을 한눈에 구분 */
object SpaceColors {
    val all = listOf(
        Color(0xFF6A4DF4), // 보라
        Color(0xFF2F80ED), // 파랑
        Color(0xFF12A594), // 청록
        Color(0xFF30A46C), // 초록
        Color(0xFFF2A516), // 노랑
        Color(0xFFF76B15), // 주황
        Color(0xFFE5487E), // 분홍
        Color(0xFF6F6E77), // 회색
    )
    /** 색 이름 (all 과 같은 순서) */
    val nameRes = listOf(
        R.string.common_color_purple, R.string.common_color_blue, R.string.common_color_teal, R.string.common_color_green,
        R.string.common_color_yellow, R.string.common_color_orange, R.string.common_color_pink, R.string.common_color_gray,
    )
    fun names(context: Context): List<String> = nameRes.map(context::getString)

    /** 색을 고르지 않았으면 공간 번호로 정한다 */
    fun of(tag: Int?, number: Int): Color = all[(tag ?: (number - 1)).mod(all.size)]
    fun argb(tag: Int?, number: Int): Int = android.graphics.Color.argb(
        255,
        (of(tag, number).red * 255).toInt(),
        (of(tag, number).green * 255).toInt(),
        (of(tag, number).blue * 255).toInt(),
    )
}

/** 색 이름은 그대로 두고 현재 테마의 값을 돌려준다 */
object Yc {
    val Bg: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.bg
    val Card: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.surface
    val Surface2: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.surface2
    val Brand: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.brand
    val BrandSoft: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.brandSoft
    val OnBrand: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.onBrand
    val Ink: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.ink
    val Sub: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.sub
    val Hint: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.hint
    val Line: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.line
    val Chip: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.surface2
    val Danger: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.danger
    val Scrim: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.scrim
}

object Ys {
    val Card = RoundedCornerShape(22.dp)
    val Row = RoundedCornerShape(16.dp)
    val Button = RoundedCornerShape(16.dp)
    val Pill = RoundedCornerShape(50)
    val Field = RoundedCornerShape(16.dp)
    val Sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
}

object Yt {
    val Display: TextStyle @Composable @ReadOnlyComposable
        get() = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Yc.Ink, letterSpacing = (-0.8).sp)
    val Headline: TextStyle @Composable @ReadOnlyComposable
        get() = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Yc.Ink, letterSpacing = (-0.5).sp)
    val Title: TextStyle @Composable @ReadOnlyComposable
        get() = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Yc.Ink, letterSpacing = (-0.3).sp)
    val CardTitle: TextStyle @Composable @ReadOnlyComposable
        get() = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Yc.Ink)
    val Body: TextStyle @Composable @ReadOnlyComposable
        get() = TextStyle(fontSize = 16.sp, color = Yc.Ink, lineHeight = 22.sp)
    val BodySub: TextStyle @Composable @ReadOnlyComposable
        get() = TextStyle(fontSize = 15.sp, color = Yc.Sub, lineHeight = 22.sp)
    val Caption: TextStyle @Composable @ReadOnlyComposable
        get() = TextStyle(fontSize = 13.sp, color = Yc.Sub, lineHeight = 18.sp)
    val Label: TextStyle @Composable @ReadOnlyComposable
        get() = TextStyle(fontSize = 13.sp, color = Yc.Sub, fontWeight = FontWeight.SemiBold, letterSpacing = 0.2.sp)
    val Button: TextStyle @Composable @ReadOnlyComposable
        get() = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Yc.OnBrand)
}

@Composable
fun YeoreogaeTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val p = if (dark) DarkPalette else LightPalette
    val scheme = if (dark) darkColorScheme(
        primary = p.brand, onPrimary = p.onBrand, background = p.bg, surface = p.surface,
        onSurface = p.ink, error = p.danger, surfaceContainerLow = p.surface,
    ) else lightColorScheme(
        primary = p.brand, onPrimary = p.onBrand, background = p.bg, surface = p.surface,
        onSurface = p.ink, error = p.danger, surfaceContainerLow = p.surface,
    )
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
