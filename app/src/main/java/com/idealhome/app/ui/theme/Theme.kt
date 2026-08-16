package com.idealhome.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ===== v4 最终定稿配色 =====
val Blue = Color(0xFF6366F1)
val BlueBg = Color(0xFFEEF0FF)
val BlueInk = Color(0xFF4338CA)
val Indigo = Color(0xFF7C3AED)
val IndigoBg = Color(0xFFF3EEFE)
val Red = Color(0xFFF43F5E)
val RedBg = Color(0xFFFFF1F4)
val Green = Color(0xFF10B981)
val GreenBg = Color(0xFFECFDF5)
val Teal = Color(0xFF0EA5A4)
val TealBg = Color(0xFFE6FAF8)
val Amber = Color(0xFFF59E0B)
val AmberBg = Color(0xFFFEF3E2)
val Pink = Color(0xFFEC4899)
val PinkBg = Color(0xFFFCE7F3)
val Orange = Color(0xFFFB923C)
val Violet = Color(0xFFA78BFA)

/** hex（如 #6366F1）→ Compose Color，解析失败回退 Indigo */
fun colorOf(hex: String): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (_: Exception) { Indigo }

val Bg = Color(0xFFF7F8FC)
val Surface = Color(0xFFFFFFFF)
val Surface2 = Color(0xFFF1F2F7)
val Surface3 = Color(0xFFE9EBF2)
val Ink = Color(0xFF18181B)
val Ink2 = Color(0xFF52525B)
val Ink3 = Color(0xFFA1A1AA)
val Line = Color(0xFFECECF1)
val Line2 = Color(0xFFF4F4F7)

// 深色模式
val DarkBg = Color(0xFF0B0C10)
val DarkSurface = Color(0xFF171A21)
val DarkSurface2 = Color(0xFF21252E)
val DarkSurface3 = Color(0xFF2A2F3A)
val DarkInk = Color(0xFFECEEF2)
val DarkInk2 = Color(0xFFA8AEB9)
val DarkInk3 = Color(0xFF6C7280)
val DarkLine = Color(0xFF262A33)
val DarkBlueBg = Color(0xFF1E2546)

// ===== 排版系统（Apple/Modern 极简层级，3 级标题 + 正文 + 标签）=====
private val AppTypography = Typography(
    // 页面大标题：今天 / 记时间 / 设置
    displayMedium = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 34.sp, letterSpacing = (-0.4).sp),
    // 区块标题：今日动态 / 近7天账单
    titleLarge = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold, lineHeight = 24.sp),
    // 卡片标题 / 列表项
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, lineHeight = 22.sp),
    // 正文
    bodyLarge = TextStyle(fontSize = 14.5.sp, fontWeight = FontWeight.Normal, lineHeight = 21.sp),
    bodyMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal, lineHeight = 19.sp),
    // 辅助说明
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 17.sp),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, lineHeight = 15.sp)
)

// ===== 圆角系统（统一刻度：8 / 12 / 16 / 20 / 28）=====
private val AppShapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(28.dp)
)

private val LightColors = lightColorScheme(
    primary = Blue, onPrimary = Color.White,
    primaryContainer = BlueBg, onPrimaryContainer = BlueInk,
    secondary = Indigo, onSecondary = Color.White,
    secondaryContainer = IndigoBg, onSecondaryContainer = BlueInk,
    error = Red, onError = Color.White, errorContainer = RedBg,
    background = Bg, onBackground = Ink,
    surface = Surface, onSurface = Ink,
    surfaceVariant = Surface2, onSurfaceVariant = Ink2,
    outline = Line, outlineVariant = Line2
)

private val DarkColors = darkColorScheme(
    primary = Blue, onPrimary = Color.White,
    primaryContainer = DarkBlueBg, onPrimaryContainer = Color(0xFFC7D2FE),
    secondary = Indigo, onSecondary = Color.White,
    secondaryContainer = Color(0xFF241F3A), onSecondaryContainer = Color(0xFFDDD6FE),
    error = Red, onError = Color.White, errorContainer = Color(0xFF3A1D22),
    background = DarkBg, onBackground = DarkInk,
    surface = DarkSurface, onSurface = DarkInk,
    surfaceVariant = DarkSurface2, onSurfaceVariant = DarkInk2,
    outline = DarkLine, outlineVariant = Color(0xFF1F222A)
)

@Composable
fun IdealHomeTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
