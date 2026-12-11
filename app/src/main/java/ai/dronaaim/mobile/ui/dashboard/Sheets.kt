package ai.dronaaim.mobile.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.ViewHeadline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.dronaaim.mobile.core.time.DateRange
import ai.dronaaim.mobile.data.PortfolioSort
import ai.dronaaim.mobile.domain.RiskClass
import ai.dronaaim.mobile.domain.UserProfile
import ai.dronaaim.mobile.ui.components.PrimaryButton
import ai.dronaaim.mobile.ui.components.SheetHandle
import ai.dronaaim.mobile.ui.theme.Drona
import ai.dronaaim.mobile.ui.theme.DronaType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** Bottom sheet with the prototype's look: 28dp top corners, grab handle, title and optional subtitle. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DronaSheet(title: String, onDismiss: () -> Unit, subtitle: String? = null, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = Color.White,
        dragHandle = { SheetHandle() },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
        ) {
            Text(title, style = DronaType.SheetTitle, modifier = Modifier.padding(bottom = 4.dp))
            if (subtitle != null) Text(subtitle, style = DronaType.PageSub, modifier = Modifier.padding(bottom = 12.dp))
            else Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun SheetListItem(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    danger: Boolean = false,
    trailing: @Composable () -> Unit = {
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = Drona.Muted, modifier = Modifier.size(16.dp))
    },
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(Drona.Bg), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = if (danger) Drona.Red else Drona.Navy, modifier = Modifier.size(16.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = DronaType.BodyBold.copy(fontSize = 14.sp, color = if (danger) Drona.Red else Drona.Ink))
            if (subtitle != null) Text(subtitle, style = DronaType.Small, modifier = Modifier.padding(top = 1.dp))
        }
        trailing()
    }
}

/** Filter chip (`.fchip`): grey, navy when on. */
@Composable
private fun FilterChip(text: String, on: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Text(
        text,
        style = DronaType.Body.copy(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = if (on) Color.White else Drona.Ink),
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (on) Drona.Navy else Drona.Bg)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { selected = on }
            .padding(horizontal = 14.dp, vertical = 9.dp),
    )
}

// ---------------------------------------------------------------- Sort, filter & view

enum class PortfolioSheet { Menu, Sort, Filter }

@Composable
fun PortfolioMenuSheet(
    state: PortfolioState,
    onDismiss: () -> Unit,
    onView: (PortfolioView) -> Unit,
    onOpen: (PortfolioSheet) -> Unit,
    onClearFilters: () -> Unit,
) {
    DronaSheet("Sort, filter & view", onDismiss) {
        Text("Choose your view", style = DronaType.SectionLabel, modifier = Modifier.padding(bottom = 8.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Drona.Bg).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            PortfolioView.entries.forEach { v ->
                val on = v == state.view
                Row(
                    Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (on) Color.White else Color.Transparent)
                        .clickable(role = Role.Tab) { onView(v) }
                        .semantics { selected = on },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val icon = when (v) {
                        PortfolioView.Table -> Icons.Outlined.TableChart
                        PortfolioView.Compact -> Icons.Outlined.ViewHeadline
                        PortfolioView.Cards -> Icons.Outlined.ViewAgenda
                    }
                    Icon(icon, contentDescription = null, tint = if (on) Drona.Navy else Drona.Muted, modifier = Modifier.size(15.dp))
                    Text("  ${v.label}", style = DronaType.Body.copy(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = if (on) Drona.Navy else Drona.Muted))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        SheetListItem(Icons.AutoMirrored.Outlined.Sort, "Sort", state.sort.label) { onOpen(PortfolioSheet.Sort) }
        SheetListItem(
            Icons.Outlined.FilterAlt,
            "Filter",
            state.risk?.let { "Risk: ${it.name}" } ?: "No filters",
        ) { onOpen(PortfolioSheet.Filter) }
        if (state.activeFilterCount > 0) {
            SheetListItem(Icons.Outlined.Close, "Clear all filters", danger = true, trailing = {}) { onClearFilters() }
        }
    }
}

@Composable
fun SortSheet(current: PortfolioSort, onDismiss: () -> Unit, onPick: (PortfolioSort) -> Unit) {
    DronaSheet("Sort by", onDismiss) {
        PortfolioSort.entries.forEach { s ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(role = Role.RadioButton) { onPick(s) }
                    .semantics { selected = s == current }
                    .padding(horizontal = 4.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(s.label, style = DronaType.Body.copy(fontSize = 14.sp), modifier = Modifier.weight(1f))
                if (s == current) Icon(Icons.Outlined.Check, contentDescription = "Selected", tint = Drona.Blue, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/** Risk class filter. The API filters on one class at a time (fleetList `riskClass`). */
@Composable
fun RiskFilterSheet(current: RiskClass?, onDismiss: () -> Unit, onPick: (RiskClass?) -> Unit) {
    DronaSheet("Filter by risk", onDismiss, subtitle = "Risk comes from events per mile: under 0.05 is Low, up to 0.15 Medium, above that High.") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip("All risk", current == null) { onPick(null) }
            FilterChip("Low", current == RiskClass.LOW) { onPick(RiskClass.LOW) }
            FilterChip("Medium", current == RiskClass.MEDIUM) { onPick(RiskClass.MEDIUM) }
            FilterChip("High", current == RiskClass.HIGH) { onPick(RiskClass.HIGH) }
        }
    }
}

// ---------------------------------------------------------------- Date range picker

private val NICE_DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.US)

/**
 * The prototype's range picker: presets, From/To boxes and a month calendar (Monday first).
 * Tap a start day, then an end day. Days after [today] can't be picked.
 */
@Composable
fun DateRangeSheet(current: DateRange, today: LocalDate, onDismiss: () -> Unit, onApply: (DateRange) -> Unit) {
    var from by remember { mutableStateOf(current.from) }
    var to by remember { mutableStateOf(current.to) }
    /** 0: the next tap sets the start; 1: the next tap sets the end. */
    var step by remember { mutableStateOf(0) }
    var month by remember { mutableStateOf(YearMonth.from(current.to)) }
    val days = (java.time.temporal.ChronoUnit.DAYS.between(from, to) + 1).toInt()

    fun preset(r: DateRange) {
        from = r.from; to = r.to; step = 0; month = YearMonth.from(r.to)
    }

    DronaSheet("Date range", onDismiss) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                "Last 7 days" to DateRange.lastDays(7, today),
                "Last 30 days" to DateRange.lastDays(30, today),
                "Last 90 days" to DateRange.lastDays(90, today),
                "This month" to DateRange.thisMonth(today),
            ).forEach { (label, r) ->
                FilterChip(label, from == r.from && to == r.to, Modifier.weight(1f)) { preset(r) }
            }
        }

        Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DateBox("From", from, on = step == 0, Modifier.weight(1f)) { step = 0 }
            Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = Drona.Muted, modifier = Modifier.size(16.dp))
            DateBox("To", to, on = step == 1, Modifier.weight(1f)) { step = 1 }
        }

        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Drona.Bg).padding(horizontal = 8.dp, vertical = 10.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 0.dp).padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                NavButton(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, "Previous month", enabled = true) { month = month.minusMonths(1) }
                Text(
                    "${month.month.getDisplayName(TextStyle.FULL, Locale.US)} ${month.year}",
                    style = DronaType.BodyBold.copy(color = Drona.Navy, fontSize = 14.sp),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                NavButton(Icons.AutoMirrored.Outlined.KeyboardArrowRight, "Next month", enabled = month < YearMonth.from(today)) { month = month.plusMonths(1) }
            }
            Row(Modifier.fillMaxWidth()) {
                listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su").forEach {
                    Text(it, style = DronaType.Tiny.copy(fontWeight = FontWeight.SemiBold), textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(4.dp))
            val lead = month.atDay(1).dayOfWeek.value - DayOfWeek.MONDAY.value
            val cells: List<LocalDate?> = List(lead) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
            cells.chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth()) {
                    week.forEach { d -> DayCell(d, from, to, today, Modifier.weight(1f)) { picked ->
                        when {
                            step == 0 -> { from = picked; to = picked; step = 1 }
                            picked.isBefore(from) -> from = picked
                            else -> { to = picked; step = 0 }
                        }
                    } }
                    repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        Text(
            if (step == 1) "Now tap the last day of the range" else "Tap a day to start a new range",
            style = DronaType.Small,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                "$days day${if (days > 1) "s" else ""} selected",
                style = DronaType.BodyBold.copy(color = Drona.Navy),
            )
            PrimaryButton("Apply", onClick = { onApply(DateRange(from, to)) }, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun DateBox(label: String, date: LocalDate, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .clip(shape)
            .background(if (on) Color.White else Drona.Bg)
            .border(1.5.dp, if (on) Drona.Navy else Color.Transparent, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
    ) {
        Text(label, style = DronaType.Small.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium))
        Text(date.format(NICE_DATE), style = DronaType.BodyBold.copy(color = Drona.Navy, fontSize = 14.5.sp), maxLines = 1)
    }
}

@Composable
private fun NavButton(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = if (enabled) 1f else 0.35f))
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, tint = Drona.Navy.copy(alpha = if (enabled) 1f else 0.35f), modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun DayCell(d: LocalDate?, from: LocalDate, to: LocalDate, today: LocalDate, modifier: Modifier, onPick: (LocalDate) -> Unit) {
    Box(modifier.aspectRatio(1f).padding(2.dp), contentAlignment = Alignment.Center) {
        if (d == null) return@Box
        val disabled = d.isAfter(today)
        val isEdge = d == from || d == to
        val inRange = d.isAfter(from) && d.isBefore(to)
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(if (inRange) RoundedCornerShape(8.dp) else CircleShape)
                .background(
                    when {
                        isEdge -> Drona.Navy
                        inRange -> Drona.Sky
                        else -> Color.Transparent
                    },
                )
                .then(if (d == today && !isEdge) Modifier.border(1.dp, Drona.Blue, CircleShape) else Modifier)
                .clickable(enabled = !disabled, role = Role.Button) { onPick(d) },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                d.dayOfMonth.toString(),
                style = DronaType.Body.copy(
                    fontSize = 13.sp,
                    fontWeight = if (isEdge) FontWeight.Bold else FontWeight.Medium,
                    color = when {
                        isEdge -> Color.White
                        disabled -> Drona.Muted.copy(alpha = 0.4f)
                        inRange -> Drona.Navy
                        else -> Drona.Ink
                    },
                ),
            )
        }
    }
}

// ---------------------------------------------------------------- Profile

@Composable
fun ProfileSheet(profile: UserProfile?, insurerName: String?, onDismiss: () -> Unit, onSignOut: () -> Unit) {
    DronaSheet(profile?.fullName ?: "Profile", onDismiss, subtitle = profile?.email) {
        if (insurerName != null) {
            Text("Viewing", style = DronaType.SectionLabel, modifier = Modifier.padding(bottom = 4.dp))
            Text("$insurerName · Super Insurer", style = DronaType.Body, modifier = Modifier.padding(bottom = 12.dp))
        }
        SheetListItem(Icons.AutoMirrored.Outlined.Logout, "Sign out", danger = true, trailing = {}) { onSignOut() }
    }
}
