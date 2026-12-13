package bg.anastasov.aptechka.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import bg.anastasov.aptechka.R

/** Темата „Мента“ от „Стилът на Иво“ – светла и тъмна. */
data class Pal(
    val dark: Boolean,
    val bg: Color,
    val surface: Color,
    val soft: Color,
    val ink: Color,
    val mute: Color,
    val line: Color,
    val primary: Color,
    val primaryText: Color,
    val onPrimary: Color,
    val primarySoft: Color,
    val onPrimarySoft: Color,
    val header: Color,
    val onHeader: Color,
    val accent: Color,
    val onAccent: Color,
    val success: Color,
    val successSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val warn: Color,
    val warnSoft: Color,
    val shadow: Color,
    val bar: Color,
)

val LightPal = Pal(
    dark = false,
    bg = Color(0xFFF7FBF9), surface = Color(0xFFFFFFFF), soft = Color(0xFFEEF6F3),
    ink = Color(0xFF173B35), mute = Color(0xFF4F6E68), line = Color(0xFFDDEBE6),
    primary = Color(0xFF1B8069), primaryText = Color(0xFF177060), onPrimary = Color(0xFFFFFFFF),
    primarySoft = Color(0xFFDDF3EC), onPrimarySoft = Color(0xFF145F4F),
    header = Color(0xFFCDEDE5), onHeader = Color(0xFF173B35),
    accent = Color(0xFFF08A6E), onAccent = Color(0xFF4A1A0C),
    success = Color(0xFF17784B), successSoft = Color(0xFFDFF3E8),
    danger = Color(0xFFCC3640), dangerSoft = Color(0xFFFBE4E5),
    warn = Color(0xFFA3501F), warnSoft = Color(0xFFFDE9DF),
    shadow = Color(0x1F173B35), bar = Color(0xFFFFFFFF),
)

val DarkPal = Pal(
    dark = true,
    bg = Color(0xFF0F1E1B), surface = Color(0xFF172B27), soft = Color(0xFF1F3A34),
    ink = Color(0xFFE6F4F0), mute = Color(0xFF93B3AC), line = Color(0xFF274540),
    primary = Color(0xFF5FD3B8), primaryText = Color(0xFF5FD3B8), onPrimary = Color(0xFF07302A),
    primarySoft = Color(0xFF1E4A41), onPrimarySoft = Color(0xFFA8EBDC),
    header = Color(0xFF1A3631), onHeader = Color(0xFFE6F4F0),
    accent = Color(0xFFF5A08A), onAccent = Color(0xFF4A1A0C),
    success = Color(0xFF4FD08F), successSoft = Color(0xFF173D2C),
    danger = Color(0xFFFF7A80), dangerSoft = Color(0xFF45222A),
    warn = Color(0xFFF5A87A), warnSoft = Color(0xFF45301F),
    shadow = Color(0x59000000), bar = Color(0xFF172B27),
)

object Th { var c by mutableStateOf(LightPal) }

/** Текущата палитра (чете се в композицията, затова смяната на темата прерисува всичко). */
val C: Pal get() = Th.c

/** Цветове за хората в семейството. */
val People = listOf(
    Color(0xFF1B8069) to Color(0xFFDDF3EC),
    Color(0xFFB3303F) to Color(0xFFFDE3E6),
    Color(0xFF3E37A8) to Color(0xFFE6E5FB),
    Color(0xFF8A5A00) to Color(0xFFFFF0D2),
    Color(0xFF6B3FA0) to Color(0xFFF0E6FB),
)

@OptIn(ExperimentalTextApi::class)
private fun vf(w: Int) = Font(R.font.manrope, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))

val Body = FontFamily(vf(400), vf(500), vf(600), vf(700), vf(800))
