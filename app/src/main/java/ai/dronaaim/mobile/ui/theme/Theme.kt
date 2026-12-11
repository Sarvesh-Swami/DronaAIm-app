package ai.dronaaim.mobile.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.dronaaim.mobile.R

/** Colours from the prototype's CSS variables (dronaaim UI/index.html, :root). */
object Drona {
    val Navy = Color(0xFF0B2F4E)
    val Navy2 = Color(0xFF123F66)
    val NavyGradientEnd = Color(0xFF2C6AA0)
    val Blue = Color(0xFF1F6FB2)
    val Sky = Color(0xFFE8F1FA)
    val Orange = Color(0xFFF26522)
    val OrangeSoft = Color(0xFFFFF1E6)
    val Green = Color(0xFF16A34A)
    val GreenSoft = Color(0xFFE7F7ED)
    val Amber = Color(0xFFD97706)
    val AmberSoft = Color(0xFFFDF3DC)
    val Red = Color(0xFFDC2626)
    val RedSoft = Color(0xFFFDECEC)
    val Ink = Color(0xFF0F1E2E)
    val Muted = Color(0xFF7A8696)
    val Line = Color(0xFFEDF0F4)
    val Bg = Color(0xFFF4F6F9)
    val Card = Color.White
    val Track = Color(0xFFEEF2F6)
    val AxisText = Color(0xFF9AA7B5)
    val LogoGreen = Color(0xFF83D860)
    val RoleGreen = Color(0xFF8EE3A6)
    val TableHead = Color(0xFFE3EAF1)
    val ChipOutline = Color(0xFFCFD9E3)
}

@OptIn(ExperimentalTextApi::class)
private fun jakarta(weight: FontWeight) = Font(
    resId = R.font.plus_jakarta_sans,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

/** Plus Jakarta Sans, the prototype's font. One variable font file, five weights. */
val Jakarta = FontFamily(
    jakarta(FontWeight.Normal),
    jakarta(FontWeight.Medium),
    jakarta(FontWeight.SemiBold),
    jakarta(FontWeight.Bold),
    jakarta(FontWeight.ExtraBold),
)

/** Text styles named after what they are used for in the prototype. */
object DronaType {
    val PageTitle = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.Bold, fontSize = 22.sp, letterSpacing = (-0.44).sp, color = Drona.Navy)
    val PageSub = TextStyle(fontFamily = Jakarta, fontSize = 12.5.sp, color = Drona.Muted)
    val CardTitle = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.Bold, fontSize = 15.5.sp, letterSpacing = (-0.15).sp, color = Drona.Navy)
    val KpiValue = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.Bold, fontSize = 24.sp, letterSpacing = (-0.48).sp, color = Drona.Navy)
    val KpiLabel = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = Drona.Muted)
    val Body = TextStyle(fontFamily = Jakarta, fontSize = 13.sp, color = Drona.Ink)
    val BodyBold = Body.copy(fontWeight = FontWeight.Bold)
    val Small = TextStyle(fontFamily = Jakarta, fontSize = 11.5.sp, color = Drona.Muted)
    val Tiny = TextStyle(fontFamily = Jakarta, fontSize = 10.5.sp, color = Drona.Muted)
    val Pill = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.Bold, fontSize = 10.5.sp, letterSpacing = 0.3.sp)
    val Link = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Drona.Blue)
    val Button = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, textAlign = TextAlign.Center)
    val SheetTitle = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Drona.Navy)
    val SectionLabel = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = Drona.Muted)
}

private val colorScheme = lightColorScheme(
    primary = Drona.Navy,
    onPrimary = Color.White,
    secondary = Drona.Orange,
    onSecondary = Color.White,
    background = Drona.Bg,
    onBackground = Drona.Ink,
    surface = Drona.Card,
    onSurface = Drona.Ink,
    surfaceVariant = Drona.Bg,
    onSurfaceVariant = Drona.Muted,
    error = Drona.Red,
    outline = Drona.Line,
)

private val shapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun DronaTheme(content: @Composable () -> Unit) {
    val base = MaterialTheme.typography
    MaterialTheme(
        colorScheme = colorScheme,
        shapes = shapes,
        typography = base.copy(
            bodyLarge = base.bodyLarge.copy(fontFamily = Jakarta),
            bodyMedium = base.bodyMedium.copy(fontFamily = Jakarta),
            bodySmall = base.bodySmall.copy(fontFamily = Jakarta),
            labelLarge = base.labelLarge.copy(fontFamily = Jakarta),
            labelMedium = base.labelMedium.copy(fontFamily = Jakarta),
            labelSmall = base.labelSmall.copy(fontFamily = Jakarta),
            titleLarge = base.titleLarge.copy(fontFamily = Jakarta),
            titleMedium = base.titleMedium.copy(fontFamily = Jakarta),
            titleSmall = base.titleSmall.copy(fontFamily = Jakarta),
            headlineSmall = base.headlineSmall.copy(fontFamily = Jakarta),
        ),
        content = content,
    )
}
