package ai.dronaaim.mobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.dronaaim.mobile.domain.RiskClass
import ai.dronaaim.mobile.ui.theme.Drona
import ai.dronaaim.mobile.ui.theme.DronaType

/** The prototype's soft card shadow: 0 1px 2px / 0 6px 20px at very low opacity. */
fun Modifier.softShadow(shape: Shape, elevation: Dp = 6.dp): Modifier = shadow(
    elevation = elevation,
    shape = shape,
    clip = false,
    ambientColor = Drona.Navy.copy(alpha = 0.10f),
    spotColor = Drona.Navy.copy(alpha = 0.10f),
)

/** White rounded card with the soft shadow (`.card`). */
@Composable
fun DronaCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .softShadow(shape)
            .clip(shape)
            .background(Drona.Card)
            .padding(contentPadding),
        content = content,
    )
}

/** Card title on the left, an optional control on the right (`.card-head`). */
@Composable
fun CardHeader(title: String, modifier: Modifier = Modifier, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(
        modifier = modifier.fillMaxWidth().padding(bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, style = DronaType.CardTitle, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        trailing()
    }
}

enum class PillTone(val bg: Color, val fg: Color) {
    Ok(Drona.GreenSoft, Drona.Green),
    Warn(Drona.AmberSoft, Drona.Amber),
    Bad(Drona.RedSoft, Drona.Red),
    Info(Drona.Sky, Drona.Blue),
    Mute(Drona.Bg, Drona.Muted),
}

@Composable
fun Pill(text: String, tone: PillTone, modifier: Modifier = Modifier, compact: Boolean = false) {
    Text(
        text = text,
        style = DronaType.Pill.copy(fontSize = if (compact) 9.5.sp else 10.5.sp),
        color = tone.fg,
        maxLines = 1,
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(tone.bg)
            .padding(horizontal = if (compact) 6.dp else 8.dp, vertical = if (compact) 2.dp else 3.dp),
    )
}

/** LOW / MEDIUM / HIGH badge; "NA" when events per mile is missing. */
@Composable
fun RiskPill(risk: RiskClass?, modifier: Modifier = Modifier) {
    when (risk) {
        RiskClass.LOW -> Pill("LOW", PillTone.Ok, modifier)
        RiskClass.MEDIUM -> Pill("MEDIUM", PillTone.Warn, modifier)
        RiskClass.HIGH -> Pill("HIGH", PillTone.Bad, modifier)
        null -> Pill("NA", PillTone.Mute, modifier)
    }
}

/** Score colours from the prototype's scoreCls: 90+ green, 80+ amber, below red. */
fun scoreTone(score: Int?): PillTone = when {
    score == null -> PillTone.Mute
    score >= 90 -> PillTone.Ok
    score >= 80 -> PillTone.Warn
    else -> PillTone.Bad
}

/** Round score badge on fleet cards (`.score`). */
@Composable
fun ScoreCircle(score: Int?, size: Dp = 40.dp) {
    val tone = scoreTone(score)
    Box(
        modifier = Modifier.size(size).clip(CircleShape).background(tone.bg),
        contentAlignment = Alignment.Center,
    ) {
        Text(score?.toString() ?: "NA", color = tone.fg, fontWeight = FontWeight.Bold, fontSize = 14.sp, style = DronaType.Body)
    }
}

/** Small rounded score chip for rows and tables (`.sc`). */
@Composable
fun ScoreChip(score: Int?) {
    val tone = scoreTone(score)
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 30.dp)
            .height(22.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(tone.bg)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(score?.toString() ?: "NA", color = tone.fg, fontWeight = FontWeight.Bold, fontSize = 12.sp, style = DronaType.Body)
    }
}

/** The tappable date-range tag on card headers (`.range-tag.rt-btn`): clock · "11 Nov – 11 Dec" · **31d** · ▾. */
@Composable
fun RangeTagButton(label: String, days: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Drona.Sky)
            .clickable(role = Role.Button, onClickLabel = "Change date range", onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .semantics { contentDescription = "Date range $label, $days days. Change date range" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(Icons.Outlined.Schedule, contentDescription = null, tint = Drona.Navy, modifier = Modifier.size(13.dp))
        Text(label, style = DronaType.Tiny.copy(fontWeight = FontWeight.SemiBold, color = Drona.Navy))
        Text("${days}d", style = DronaType.Tiny.copy(fontWeight = FontWeight.Bold, color = Drona.Blue))
        Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null, tint = Drona.Navy, modifier = Modifier.size(12.dp))
    }
}

/** Static grey tag on card headers (`.range-tag`). */
@Composable
fun RangeTag(text: String) {
    Text(
        text,
        style = DronaType.Tiny,
        maxLines = 1,
        modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(Drona.Bg).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/** A labelled horizontal bar (`.bar-row`). */
@Composable
fun BarRow(
    label: String,
    value: String,
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
    valueNote: String? = null,
    caption: String? = null,
) {
    Column(modifier.fillMaxWidth().padding(bottom = 10.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = DronaType.Body.copy(fontSize = 12.5.sp), modifier = Modifier.weight(1f))
            Text(value, style = DronaType.BodyBold.copy(fontSize = 12.5.sp))
            if (valueNote != null) {
                Text(" · $valueNote", style = DronaType.Small.copy(fontWeight = FontWeight.Medium))
            }
        }
        Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(999.dp)).background(Drona.Bg)) {
            Box(
                Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(color),
            )
        }
        if (caption != null) Text(caption, style = DronaType.Small.copy(fontSize = 11.sp), modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
fun LoadingBox(modifier: Modifier = Modifier, height: Dp = 120.dp) {
    Box(modifier.fillMaxWidth().height(height), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = Drona.Navy, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
    }
}

/** Inline error with a retry link, used inside cards so one failed call doesn't blank the whole screen. */
@Composable
fun ErrorBox(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(message, style = DronaType.Body.copy(color = Drona.Muted), textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            "Try again",
            style = DronaType.Link,
            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = onRetry).padding(6.dp),
        )
    }
}

@Composable
fun EmptyNote(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = DronaType.Body.copy(color = Drona.Muted),
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth().padding(vertical = 24.dp),
    )
}

/** Primary navy button (`.btn`). */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (enabled) Drona.Navy else Drona.Navy.copy(alpha = 0.45f))
            .clickable(enabled = enabled && !loading, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
        } else {
            Text(text, style = DronaType.Button, color = Color.White)
        }
    }
}

@Composable
fun SheetHandle() {
    Box(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 14.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.width(40.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFFD5DCE4)))
    }
}
