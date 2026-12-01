package com.bugenzhao.mnga.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import com.bugenzhao.mnga.storage.ColorSchemeMode
import com.bugenzhao.mnga.storage.ThemeColor
import com.itos.coui.theme.LocalCouiDarkTheme
import android.os.Build
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.platform.LocalContext

private fun tint(base: Color, factor: Float): Color = Color(
    red = (base.red * factor).coerceIn(0f, 1f),
    green = (base.green * factor).coerceIn(0f, 1f),
    blue = (base.blue * factor).coerceIn(0f, 1f),
    alpha = base.alpha,
)

private fun blend(a: Color, b: Color, t: Float): Color = Color(
    red = a.red + (b.red - a.red) * t,
    green = a.green + (b.green - a.green) * t,
    blue = a.blue + (b.blue - a.blue) * t,
    alpha = a.alpha + (b.alpha - a.alpha) * t,
)

private fun Color.luminance(): Float =
    (0.2126f * red + 0.7152f * green + 0.0722f * blue)

/**
 * ColorOS 17 风格色板：中性灰底 + 单一强调色。
 *
 * COUI 通过 `CouiMaterial3Style` 从这里的 [ColorScheme] 反推它自己的
 * [com.itos.coui.theme.CouiColorScheme]，所以这一份配色同时决定了 Material 组件
 * 与 COUI 组件（顶栏、弹窗、底部面板、菜单）的观感，改色只需要改这里。
 *
 * 层级约定（保持单调，数字越大越"离用户近"）：
 * - `background`            页面底色，浅色略灰、深色纯黑，让卡片浮起来
 * - `surface`               卡片与内容面板
 * - `surfaceContainer` 系列  次级容器（chip、输入框、分割区）
 * - `surfaceBright`         COUI 用作容器底色，取与 surface 同值以保证材质染色一致
 */
private fun scheme(accent: Color, dark: Boolean, tintBackground: Boolean = false): ColorScheme {
    val onAccent = if (accent.luminance() > 0.5f && !dark) Color(0xFF141414) else Color.White
    val container = if (dark) tint(accent, 0.28f) else blend(accent, Color.White, 0.82f)
    val onContainer =
        if (dark) blend(accent, Color.White, 0.85f)
        else tint(accent, 0.35f).copy(alpha = 1f).let { blend(it, Color.Black, 0.25f) }

    return if (dark) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = container,
            onPrimaryContainer = onContainer,
            secondary = blend(accent, Color(0xFF9AA0A6), 0.6f),
            tertiary = blend(accent, Color(0xFFEFB8C8), 0.5f),
            // tintBackground：动态取色时让底色带上壁纸主色的极浅色相，
            // 这是 MD3「整个界面跟着变色」的关键，只换 accent 是看不出来的。
            background = if (tintBackground) blend(Color(0xFF0A0A0C), accent, 0.16f) else Color(0xFF000000),
            onBackground = Color(0xFFF2F2F2),
            surface = if (tintBackground) blend(Color(0xFF1E1E1E), accent, 0.10f) else Color(0xFF1E1E1E),
            onSurface = Color(0xFFF2F2F2),
            surfaceBright = Color(0xFF2A2A2A),
            surfaceDim = Color(0xFF121212),
            surfaceVariant = Color(0xFF2A2A2A),
            onSurfaceVariant = Color(0xFFA8ACB2),
            surfaceContainerLowest = Color(0xFF0A0A0A),
            surfaceContainerLow = Color(0xFF161616),
            surfaceContainer = Color(0xFF1E1E1E),
            surfaceContainerHigh = Color(0xFF2A2A2A),
            surfaceContainerHighest = Color(0xFF333333),
            outline = Color(0xFF4A4D52),
            outlineVariant = Color(0xFF33363A),
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = container,
            onPrimaryContainer = onContainer,
            secondary = blend(accent, Color(0xFF6B6F76), 0.55f),
            tertiary = blend(accent, Color(0xFFB36B7F), 0.5f),
            background = if (tintBackground) blend(Color(0xFFFFFFFF), accent, 0.15f) else Color(0xFFF0F1F2),
            onBackground = Color(0xFF1A1A1A),
            surface = if (tintBackground) blend(Color(0xFFFFFFFF), accent, 0.06f) else Color(0xFFFFFFFF),
            onSurface = Color(0xFF1A1A1A),
            surfaceBright = Color(0xFFFFFFFF),
            surfaceDim = Color(0xFFE4E6E9),
            surfaceVariant = Color(0xFFF0F1F2),
            onSurfaceVariant = Color(0xFF6B6F76),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF7F8F9),
            surfaceContainer = Color(0xFFF0F1F2),
            surfaceContainerHigh = Color(0xFFE9EAEC),
            surfaceContainerHighest = Color(0xFFE1E3E5),
            outline = Color(0xFFD5D8DC),
            outlineVariant = Color(0xFFE4E6E9),
        )
    }
}

/**
 * 经典 NGA 配色：浅黄底 + 深灰文字，复刻网页论坛观感。
 *
 * 保留为可选项，但底色往 ColorOS 的中性灰拉近一档，避免与 COUI 的玻璃材质
 * 冲突；语义层级仍保持 surface 最浅、Container 系递进加深。
 */
private fun classicScheme(accent: Color): ColorScheme =
    scheme(accent, dark = false).copy(
        background = Color(0xFFF7EFD9),
        onBackground = Color(0xFF333333),
        surface = Color(0xFFFDF6E3),
        onSurface = Color(0xFF333333),
        surfaceBright = Color(0xFFFDF6E3),
        surfaceDim = Color(0xFFEDE2C6),
        surfaceVariant = Color(0xFFF3E7C9),
        onSurfaceVariant = Color(0xFF6B5D3E),
        surfaceContainerLowest = Color(0xFFFDF6E3),
        surfaceContainerLow = Color(0xFFF8EDD2),
        surfaceContainer = Color(0xFFF3E7C9),
        surfaceContainerHigh = Color(0xFFEEDFBC),
        surfaceContainerHighest = Color(0xFFE8D7AE),
        outline = Color(0xFFD9C48F),
        outlineVariant = Color(0xFFE8D8A8),
    )

@Composable
fun LumaGATheme(
    themeColor: ThemeColor,
    colorSchemeMode: ColorSchemeMode,
    /** 跟随壁纸取色（Material You）：开启后主色来自系统，整套底色会带对应的极浅色相。 */
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val dark = when (colorSchemeMode) {
        ColorSchemeMode.AUTO -> isSystemInDarkTheme()
        ColorSchemeMode.LIGHT -> false
        ColorSchemeMode.DARK -> true
        ColorSchemeMode.CLASSIC -> false
    }

    // 系统从壁纸算出的配色只有 Android 12+ 才有；拿它的 primary 作为 accent，
    // 其余层级仍由现有的 scheme() 派生，这样明暗对比和层级关系不会被系统配色打断。
    val context = LocalContext.current
    // 两者严格互斥：开关打开就完全采用系统从壁纸算出的配色，主题色一点不参与；
    // 关掉才回到用户在设置里选的主题色。不做「灰了就回退」这种混合判断，
    // 否则行为会变得难以预期 —— 用户开了开关就该看到壁纸色，哪怕是灰的。
    val dynamicAccent = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val sys = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        sys.primary
    } else {
        null
    }

    val accent = dynamicAccent ?: Color(if (dark) themeColor.darkColor else themeColor.lightColor)
    val colors = when (colorSchemeMode) {
        ColorSchemeMode.CLASSIC -> classicScheme(accent)
        else -> scheme(accent, dark, tintBackground = dynamicAccent != null)
    }

    MaterialTheme(
        colorScheme = colors,
        typography = LumaGATypography,
    ) {
        // COUI 不会从自定义色板猜深浅模式，需要显式告诉它。
        // `Coui.initialize(CouiMaterial3Style())` 已在 Application 里完成，
        // 它会在组件作用域内读取当前 MaterialTheme 反推 COUI 配色。
        CompositionLocalProvider(LocalCouiDarkTheme provides dark) {
            content()
        }
    }
}
