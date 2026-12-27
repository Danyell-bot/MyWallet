package com.example.mywallet.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

object MW {
    val Bg: Color get() = MwTheme.bg
    val Accent: Color get() = MwTheme.accent
    val Mint: Color get() = MwTheme.mint
    /** text and icons that sit on an accent-coloured button */
    val OnAccent: Color get() = MwTheme.onAccent
    val Tint: Color get() = MwTheme.tint
    /** text, icons, and (with a low alpha) fills and borders: white on the dark themes, near-black on Paper */
    val Ink: Color get() = if (MwStyle.light) Color(0xFF1F1B16) else Color.White
    val Rose: Color get() = if (MwStyle.light) Color(0xFFB4233F) else Color(0xFFFF9FB0)
    val Amber: Color get() = if (MwStyle.light) Color(0xFF8A5200) else Color(0xFFFFCB7A)
    val Sky: Color get() = if (MwStyle.light) Color(0xFF1F5FB8) else Color(0xFF9CC4FF)
    val Violet: Color get() = if (MwStyle.light) Color(0xFF6243C7) else Color(0xFFB9A6FF)
    /** overdue, over budget, delete */
    val Danger: Color get() = if (MwStyle.light) Color(0xFFC62F4B) else Color(0xFFFF6B81)
    val Dim: Color get() = Ink.copy(alpha = 0.78f)
    val Faint: Color get() = Ink.copy(alpha = if (MwStyle.light) 0.66f else 0.6f)
    /** solid surfaces that sit on top of everything: bottom sheets, and pop-up cards */
    val Sheet: Color get() = lerp(Bg, Color.White, if (MwStyle.light) 0.55f else 0.045f)
    val Card: Color get() = lerp(Bg, Color.White, if (MwStyle.light) 0.8f else 0.08f)
    /** the full-screen streak moments are always dark */
    val Night: Color get() = if (MwStyle.light) Color(0xFF14110D) else Bg
    /** fill of the main buttons */
    val Btn: Brush get() = Brush.linearGradient(listOf(lerp(Accent, Color.White, 0.16f), Accent))
}

/**
 * Glass look: soft white gradient, thin bright border. There is no real blur, because the only thing
 * behind a panel is the background glow, which is already smooth.
 */
fun Modifier.glass(shape: Shape = MwShape(24.dp), tint: Color? = null): Modifier {
    if (!MwStyle.isClassic) return themedPanel(shape, tint, false)
    val top = tint?.copy(alpha = 0.42f) ?: Color.White.copy(alpha = 0.14f)
    return this
        .clip(shape)
        .background(MW.Bg.copy(alpha = 0.22f))
        .background(Brush.linearGradient(listOf(top, Color.White.copy(alpha = 0.05f))))
        .border(1.dp, Color.White.copy(alpha = 0.17f), shape)
}

/** A more solid version, for long lists and small tiles. */
fun Modifier.glassLite(shape: Shape = MwShape(24.dp), tint: Color? = null): Modifier {
    if (!MwStyle.isClassic) return themedPanel(shape, tint, false)
    val top = tint?.copy(alpha = 0.42f) ?: Color.White.copy(alpha = 0.14f)
    return this
        .clip(shape)
        .background(MW.Sheet.copy(alpha = 0.55f))
        .background(Brush.linearGradient(listOf(top, Color.White.copy(alpha = 0.05f))))
        .border(1.dp, Color.White.copy(alpha = 0.17f), shape)
}

/** Nearly solid, for the tab bar and the dock: records scroll underneath them. */
fun Modifier.glassDark(shape: Shape): Modifier = if (!MwStyle.isClassic) themedPanel(shape, null, true) else this
    .clip(shape)
    .background(MW.Sheet.copy(alpha = 0.94f))
    .border(1.dp, Color.White.copy(alpha = 0.2f), shape)

@Composable
fun Text(
    text: AnnotatedString, modifier: Modifier = Modifier, color: Color = Color.Unspecified, fontSize: TextUnit = TextUnit.Unspecified,
    textAlign: TextAlign = TextAlign.Unspecified, overflow: TextOverflow = TextOverflow.Clip, maxLines: Int = Int.MAX_VALUE, style: TextStyle = TextStyle.Default, softWrap: Boolean = true,
) = BasicText(text, modifier, style.merge(color = color, fontSize = fontSize, textAlign = textAlign), overflow = overflow, softWrap = softWrap, maxLines = maxLines)

@Composable
fun Text(
    text: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified, fontSize: TextUnit = TextUnit.Unspecified,
    textAlign: TextAlign = TextAlign.Unspecified, overflow: TextOverflow = TextOverflow.Clip, maxLines: Int = Int.MAX_VALUE, style: TextStyle = TextStyle.Default, softWrap: Boolean = true,
) = Text(AnnotatedString(text), modifier, color, fontSize, textAlign, overflow, maxLines, style, softWrap)

/** status bar icons: dark on the light theme, white on the full-screen stories, which are always dark */
@Composable
fun BarIcons(dark: Boolean) {
    val w = findActivity(LocalContext.current)?.window ?: return
    androidx.compose.runtime.DisposableEffect(dark) {
        val c = androidx.core.view.WindowCompat.getInsetsController(w, w.decorView)
        val was = c.isAppearanceLightStatusBars
        fun set(v: Boolean) { c.isAppearanceLightStatusBars = v; c.isAppearanceLightNavigationBars = v }
        set(dark)
        onDispose { set(was) }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    radius: Dp = 24.dp,
    tint: Color? = null,
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.glass(MwShape(radius), tint).padding(padding), content = content)
}

@Composable
fun Lbl(text: String, modifier: Modifier = Modifier, color: Color = MW.Dim) {
    Text(
        (if (MwStyle.cur.id == "cat") "\uD83D\uDC3E " else "") + text.uppercase(), modifier,
        style = MwTs(color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.13.em),
    )
}

fun numStyle(size: Float, color: Color = MW.Ink) = MwTs(
    color = color, fontSize = size.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.035).em,
    fontFeatureSettings = "tnum",
)

@Composable
fun MoneyText(parts: Pair<String, String>, size: Float, color: Color = MW.Ink, modifier: Modifier = Modifier) {
    Text(
        buildAnnotatedString {
            append(parts.first)
            withStyle(SpanStyle(fontSize = (size * 0.56f).sp, color = color.copy(alpha = 0.55f))) { append(parts.second) }
        },
        modifier, style = numStyle(size, color),
    )
}
