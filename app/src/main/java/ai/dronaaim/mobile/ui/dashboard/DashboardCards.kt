package ai.dronaaim.mobile.ui.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.SensorsOutlined
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.dronaaim.mobile.core.format.Fmt
import ai.dronaaim.mobile.core.time.DateRange
import ai.dronaaim.mobile.domain.DashboardStats
import ai.dronaaim.mobile.domain.EventBreakdown
import ai.dronaaim.mobile.domain.EventTypes
import ai.dronaaim.mobile.domain.FnolAlert
import ai.dronaaim.mobile.domain.SafetyTrendPoint
import ai.dronaaim.mobile.ui.components.BarRow
import ai.dronaaim.mobile.ui.components.CardHeader
import ai.dronaaim.mobile.ui.components.DronaCard
import ai.dronaaim.mobile.ui.components.EmptyNote
import ai.dronaaim.mobile.ui.components.ErrorBox
import ai.dronaaim.mobile.ui.components.LoadingBox
import ai.dronaaim.mobile.ui.components.Pill
import ai.dronaaim.mobile.ui.components.PillTone
import ai.dronaaim.mobile.ui.components.RangeTag
import ai.dronaaim.mobile.ui.components.RangeTagButton
import ai.dronaaim.mobile.ui.components.softShadow
import ai.dronaaim.mobile.ui.theme.Drona
import ai.dronaaim.mobile.ui.theme.DronaType
import ai.dronaaim.mobile.ui.theme.Jakarta
import java.time.format.DateTimeFormatter
import java.util.Locale

// ---------------------------------------------------------------- FNOL alert carousel

/** Slim, swipeable cards for the newest pending FNOL alerts (`.alert.slim.tall`). */
@Composable
fun AlertCarousel(section: Section<List<FnolAlert>>, onOpen: (FnolAlert) -> Unit, onRetry: () -> Unit) {
    when (section) {
        Section.Loading -> AlertShell { LoadingBox(height = 64.dp) }
        is Section.Failed -> AlertShell { ErrorBox("Couldn't load FNOL alerts. ${section.message}", onRetry) }
        is Section.Ready -> {
            val alerts = section.data
            if (alerts.isEmpty()) {
                AlertShell { EmptyNote("No FNOL alerts waiting for a decision.", Modifier.padding(vertical = 0.dp)) }
                return
            }
            val pager = rememberPagerState { alerts.size }
            HorizontalPager(
                state = pager,
                pageSpacing = 10.dp,
                modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
            ) { i ->
                AlertCard(alerts[i], index = i, count = alerts.size, onOpen = { onOpen(alerts[i]) })
            }
        }
    }
}

@Composable
private fun AlertShell(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        Modifier.fillMaxWidth().padding(bottom = 14.dp).softShadow(shape).clip(shape).background(Drona.Card).padding(horizontal = 14.dp),
    ) { content() }
}

@Composable
private fun AlertCard(alert: FnolAlert, index: Int, count: Int, onOpen: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    val edge = if (alert.severe) Drona.Red else Drona.Orange
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(vertical = 4.dp)
            .softShadow(shape)
            .clip(shape)
            .background(Drona.Card)
            .clickable(role = Role.Button, onClickLabel = "View alert", onClick = onOpen),
    ) {
        Box(Modifier.width(4.dp).fillMaxHeight().clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp)).background(edge))
        Column(Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(24.dp).clip(CircleShape).background(edge), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                }
                Text(alert.typeLabel, style = DronaType.BodyBold.copy(color = Drona.Navy), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                Pill(if (alert.severe) "SEVERE" else "MAJOR", if (alert.severe) PillTone.Bad else PillTone.Warn, compact = true)
                Spacer(Modifier.weight(1f))
                Text("${index + 1}/$count", style = DronaType.Small.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold))
            }
            Text(
                alert.fleetName,
                style = DronaType.Body.copy(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, lineHeight = 16.sp),
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${alert.vehicle} · ${Fmt.ago(alert.occurredAt)}",
                    style = DronaType.Small, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                )
                Text("View ›", style = DronaType.Body.copy(color = Drona.Orange, fontWeight = FontWeight.Bold, fontSize = 12.sp))
            }
        }
        Box(Modifier.width(4.dp).fillMaxHeight().clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp)).background(edge))
    }
}

// ---------------------------------------------------------------- KPI grid

/** The four KPI cards. Avg safety score is deliberately not shown on mobile. */
@Composable
fun KpiGrid(section: Section<DashboardStats>, onFleets: () -> Unit, onDevices: () -> Unit, onRetry: () -> Unit) {
    when (section) {
        Section.Loading -> DronaCard(Modifier.padding(bottom = 14.dp)) { LoadingBox(height = 150.dp) }
        is Section.Failed -> DronaCard(Modifier.padding(bottom = 14.dp)) { ErrorBox("Couldn't load the totals. ${section.message}", onRetry) }
        is Section.Ready -> {
            val s = section.data
            Column(Modifier.padding(bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(Icons.Outlined.LocalShipping, Fmt.count(s.totalFleets), "Total fleets", Modifier.weight(1f), onClick = onFleets)
                    KpiCard(Icons.Outlined.DirectionsCar, Fmt.count(s.totalVehicles), "Total vehicles", Modifier.weight(1f)) {
                        Row {
                            Text(Fmt.count(s.activeVehicles), style = DronaType.Small.copy(color = Drona.Green, fontWeight = FontWeight.Bold))
                            Text(" active · ", style = DronaType.Small)
                            Text(Fmt.count(s.inactiveVehicles), style = DronaType.Small.copy(color = Drona.Red))
                            Text(" inactive", style = DronaType.Small)
                        }
                    }
                }
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(Icons.Outlined.Groups, Fmt.count(s.totalDrivers), "Total drivers", Modifier.weight(1f))
                    KpiCard(Icons.Outlined.SensorsOutlined, Fmt.count(s.assignedDevices), "Assigned devices", Modifier.weight(1f), onClick = onDevices) {
                        Text("${Fmt.count(s.totalDevices)} total devices", style = DronaType.Small)
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    icon: ImageVector,
    value: String,
    label: String,
    modifier: Modifier,
    onClick: (() -> Unit)? = null,
    meta: (@Composable () -> Unit)? = null,
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .fillMaxHeight()
            .softShadow(shape)
            .clip(shape)
            .background(Drona.Card)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(34.dp).clip(RoundedCornerShape(12.dp)).background(Drona.Sky), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = Drona.Blue, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.weight(1f))
            Text(value, style = DronaType.KpiValue, maxLines = 1)
        }
        Text(label, style = DronaType.KpiLabel, modifier = Modifier.padding(top = 8.dp))
        if (meta != null) Box(Modifier.padding(top = 3.dp)) { meta() }
    }
}

// ---------------------------------------------------------------- Safety Score

private val CHART_DATE = DateTimeFormatter.ofPattern("MM/dd", Locale.US)
private val TOOLTIP_DATE = DateTimeFormatter.ofPattern("MMM dd", Locale.US)

@Composable
fun SafetyScoreCard(
    section: Section<List<SafetyTrendPoint>>,
    range: DateRange?,
    orgName: String,
    onRange: () -> Unit,
    onRetry: () -> Unit,
) {
    DronaCard(Modifier.padding(bottom = 14.dp)) {
        CardHeader("Safety Score") { range?.let { RangeTagButton(it.shortLabel(), it.days, onRange) } }
        when (section) {
            Section.Loading -> LoadingBox(height = 150.dp)
            is Section.Failed -> ErrorBox("Couldn't load the safety score trend. ${section.message}", onRetry)
            is Section.Ready ->
                if (section.data.isEmpty()) EmptyNote("No trips in this date range.")
                else SafetyChart(section.data)
        }
        // The formula behind these two averages isn't confirmed yet, so both show NA (decision of 11 Dec 2026).
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AverageTile(Fmt.NA, orgName.ifBlank { "Your insurer" }, Drona.Navy, "Your average", Modifier.weight(1f))
            AverageTile(Fmt.NA, "DronaAIm", Drona.Orange, "Platform average", Modifier.weight(1f))
        }
    }
}

@Composable
private fun AverageTile(value: String, name: String, dot: Color, caption: String, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(Drona.Bg).padding(horizontal = 12.dp, vertical = 10.dp)) {
        Text(value, style = DronaType.KpiValue.copy(fontSize = 20.sp))
        Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(dot))
            Text(name, style = DronaType.Body.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(caption, style = DronaType.Small.copy(fontSize = 11.sp), modifier = Modifier.padding(top = 1.dp))
    }
}

/**
 * Line chart on the prototype's fixed 60–100 axis, with a soft fill underneath.
 * Tap or drag to see a day's score ("Dec 05 · Score 98.8"), like the web's tooltip.
 */
@Composable
private fun SafetyChart(points: List<SafetyTrendPoint>) {
    val measurer = rememberTextMeasurer()
    var selected by remember(points) { mutableStateOf<Int?>(null) }
    val axisStyle = TextStyle(fontFamily = Jakarta, fontSize = 9.sp, color = Drona.AxisText)
    val tipStyle = TextStyle(fontFamily = Jakarta, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
    val summary = "Safety score from ${points.first().date.format(TOOLTIP_DATE)} to ${points.last().date.format(TOOLTIP_DATE)}, " +
        "between ${Fmt.decimal(points.minOf { it.score }, 1)} and ${Fmt.decimal(points.maxOf { it.score }, 1)}"

    fun indexAt(x: Float, width: Float, left: Float): Int {
        if (points.size == 1) return 0
        val step = (width - left) / (points.size - 1)
        return ((x - left) / step).let { Math.round(it) }.coerceIn(0, points.lastIndex)
    }

    Canvas(
        Modifier
            .fillMaxWidth()
            .height(170.dp)
            .semantics { contentDescription = summary }
            .pointerInput(points) {
                detectTapGestures { o -> selected = indexAt(o.x, size.width.toFloat(), 24.dp.toPx()) }
            }
            .pointerInput(points) {
                detectDragGestures(onDragEnd = {}) { change, _ ->
                    selected = indexAt(change.position.x, size.width.toFloat(), 24.dp.toPx())
                }
            },
    ) {
        val left = 24.dp.toPx()
        val top = 11.dp.toPx()
        val bottom = size.height - 22.dp.toPx()
        val plotH = bottom - top
        fun y(v: Double) = (top + (100 - v.coerceIn(60.0, 100.0)) / 40.0 * plotH).toFloat()
        fun x(i: Int) = if (points.size == 1) (left + size.width) / 2 else left + i * (size.width - left) / (points.size - 1)

        // Grid lines and axis labels: 100, 90, 80, 70, 60.
        listOf(100, 90, 80, 70, 60).forEach { v ->
            val gy = y(v.toDouble())
            drawLine(Drona.Track, Offset(left, gy), Offset(size.width, gy), strokeWidth = 1.dp.toPx())
            drawText(measurer, v.toString(), Offset(0f, gy - 6.dp.toPx()), axisStyle)
        }

        val line = Path().apply {
            points.forEachIndexed { i, p -> if (i == 0) moveTo(x(i), y(p.score)) else lineTo(x(i), y(p.score)) }
        }
        val fill = Path().apply {
            addPath(line)
            lineTo(x(points.lastIndex), bottom)
            lineTo(x(0), bottom)
            close()
        }
        drawPath(fill, Brush.verticalGradient(listOf(Drona.Navy.copy(alpha = 0.18f), Drona.Navy.copy(alpha = 0f)), startY = top, endY = bottom))
        drawPath(line, Drona.Navy, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

        // First and last dates under the axis.
        drawText(measurer, points.first().date.format(CHART_DATE), Offset(left, size.height - 12.dp.toPx()), axisStyle)
        val lastLabel = measurer.measure(points.last().date.format(CHART_DATE), axisStyle)
        drawText(lastLabel, topLeft = Offset(size.width - lastLabel.size.width, size.height - 12.dp.toPx()))

        selected?.let { i -> drawTooltip(measurer, tipStyle, points[i], x(i), y(points[i].score), size) }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTooltip(
    measurer: TextMeasurer,
    style: TextStyle,
    p: SafetyTrendPoint,
    px: Float,
    py: Float,
    canvas: Size,
) {
    drawLine(Drona.Navy.copy(alpha = 0.25f), Offset(px, 0f), Offset(px, canvas.height - 22.dp.toPx()), strokeWidth = 1.dp.toPx())
    drawCircle(Color.White, radius = 5.dp.toPx(), center = Offset(px, py))
    drawCircle(Drona.Navy, radius = 3.5.dp.toPx(), center = Offset(px, py))
    val label = measurer.measure("${p.date.format(TOOLTIP_DATE)} · Score ${Fmt.decimal(p.score, 1)}", style)
    val padX = 7.dp.toPx()
    val w = label.size.width + padX * 2
    val h = label.size.height + 6.dp.toPx()
    val bx = (px - w / 2).coerceIn(0f, canvas.width - w)
    val by = (py - h - 10.dp.toPx()).coerceAtLeast(0f)
    drawRoundRect(Drona.Navy, topLeft = Offset(bx, by), size = Size(w, h), cornerRadius = CornerRadius(h / 2))
    drawText(label, topLeft = Offset(bx + padX, by + 3.dp.toPx()))
}

// ---------------------------------------------------------------- Events Breakdown

/** Bar colours from the prototype's Events Breakdown card. */
private fun eventColor(key: String): Color = when (key) {
    "speed" -> Color(0xFF16A34A)
    "accelerate" -> Color(0xFFF59E0B)
    "turn" -> Color(0xFFA78BFA)
    "brake" -> Color(0xFF38BDF8)
    "shock" -> Color(0xFFEF4444)
    "severeShock" -> Color(0xFFB91C1C)
    "panicButton" -> Color(0xFFEC4899)
    else -> Drona.Muted
}

@Composable
fun EventsBreakdownCard(section: Section<EventBreakdown>, range: DateRange?, onRetry: () -> Unit) {
    DronaCard(Modifier.padding(bottom = 14.dp)) {
        CardHeader("Events Breakdown") { range?.let { RangeTag(it.shortLabel()) } }
        when (section) {
            Section.Loading -> LoadingBox(height = 200.dp)
            is Section.Failed -> ErrorBox("Couldn't load the events breakdown. ${section.message}", onRetry)
            is Section.Ready -> {
                val e = section.data
                if ((e.totalEvents ?: 0) == 0) {
                    EmptyNote("No events in this date range.")
                } else {
                    Text("${Fmt.count(e.totalEvents)} events", style = DronaType.Small, modifier = Modifier.padding(bottom = 10.dp))
                    e.slices.forEach { s ->
                        BarRow(
                            label = s.label,
                            value = Fmt.percent(s.percentage),
                            valueNote = Fmt.count(s.count),
                            // Tiny shares still get a visible sliver, as in the prototype.
                            fraction = (maxOf(s.percentage, 1.5) / 100.0).toFloat(),
                            color = eventColor(s.key),
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Device Compliance

@Composable
fun DeviceComplianceCard(section: Section<DashboardStats>, onDevices: () -> Unit, onRetry: () -> Unit) {
    DronaCard(Modifier.padding(bottom = 14.dp)) {
        val total = (section as? Section.Ready)?.data?.totalDevices
        CardHeader("Device Compliance") { if (total != null) RangeTag("${Fmt.count(total)} devices") }
        when (section) {
            Section.Loading -> LoadingBox(height = 220.dp)
            is Section.Failed -> ErrorBox("Couldn't load device compliance. ${section.message}", onRetry)
            is Section.Ready -> {
                val s = section.data
                val pct = s.deviceCompliancePct ?: 0.0
                Gauge(pct)
                Text(
                    "${Fmt.count(s.assignedDevices)} of ${Fmt.count(s.totalDevices)} devices are on a vehicle",
                    style = DronaType.Body.copy(color = Drona.Muted, fontSize = 12.sp),
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp, bottom = 12.dp),
                )
                BarRow(
                    label = "Assigned",
                    value = Fmt.count(s.assignedDevices),
                    valueNote = Fmt.percent(s.deviceCompliancePct, 1),
                    fraction = (pct / 100).toFloat(),
                    color = Drona.Green,
                    caption = "Linked to a vehicle VIN and recording trips",
                )
                BarRow(
                    label = "Unassigned",
                    value = Fmt.count(s.unassignedDevices),
                    valueNote = s.deviceCompliancePct?.let { Fmt.percent(100 - it, 1) } ?: Fmt.NA,
                    fraction = ((100 - pct) / 100).toFloat(),
                    color = Drona.Red,
                    caption = "Not on a vehicle yet, so nothing is recorded",
                )
                Row(
                    Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = onDevices).padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("View devices ›", style = DronaType.Link)
                }
            }
        }
    }
}

/** Half-circle gauge (`.gauge-wrap`): grey track, navy arc for the assigned rate, value and label in the middle. */
@Composable
private fun Gauge(pct: Double) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Canvas(Modifier.width(200.dp).height(110.dp).semantics { contentDescription = "Assigned rate ${Fmt.percent(pct)}" }) {
            val stroke = 18.dp.toPx()
            val r = 80.dp.toPx()
            val topLeft = Offset(size.width / 2 - r, 100.dp.toPx() - r)
            val arcSize = Size(r * 2, r * 2)
            drawArc(Drona.Track, 180f, 180f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            if (pct > 0) {
                drawArc(Drona.Navy, 180f, (180f * (pct / 100).toFloat()).coerceIn(0f, 180f), useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            }
        }
        Column(Modifier.padding(top = 62.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(Fmt.percent(pct), style = DronaType.KpiValue.copy(fontSize = 22.sp))
            Text("ASSIGNED RATE", style = DronaType.Tiny.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp))
        }
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 0.dp), horizontalArrangement = Arrangement.Center) {
        Row(Modifier.width(200.dp).padding(horizontal = 6.dp)) {
            Text("0%", style = DronaType.Tiny.copy(fontSize = 10.sp))
            Spacer(Modifier.weight(1f))
            Text("100%", style = DronaType.Tiny.copy(fontSize = 10.sp))
        }
    }
}

/** Kept for the "below the DronaAIm average" note once the average formula is confirmed. Hidden while the tiles show NA. */
@Suppress("unused")
@Composable
private fun AverageNote(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Icon(Icons.Outlined.ArrowDownward, contentDescription = null, tint = Drona.Amber, modifier = Modifier.size(13.dp))
        Text(text, style = DronaType.Small.copy(color = Drona.Amber, fontWeight = FontWeight.SemiBold))
    }
}
