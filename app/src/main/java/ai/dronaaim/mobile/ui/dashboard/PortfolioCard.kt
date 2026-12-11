package ai.dronaaim.mobile.ui.dashboard

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.dronaaim.mobile.core.format.Fmt
import ai.dronaaim.mobile.core.time.DateRange
import ai.dronaaim.mobile.domain.PortfolioFleet
import ai.dronaaim.mobile.ui.components.CardHeader
import ai.dronaaim.mobile.ui.components.DronaCard
import ai.dronaaim.mobile.ui.components.EmptyNote
import ai.dronaaim.mobile.ui.components.ErrorBox
import ai.dronaaim.mobile.ui.components.LoadingBox
import ai.dronaaim.mobile.ui.components.RangeTagButton
import ai.dronaaim.mobile.ui.components.RiskPill
import ai.dronaaim.mobile.ui.components.ScoreChip
import ai.dronaaim.mobile.ui.components.ScoreCircle
import ai.dronaaim.mobile.ui.theme.Drona
import ai.dronaaim.mobile.ui.theme.DronaType
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

/** The prototype caps the list area inside the card at 460px and scrolls it on its own. */
private val LIST_AREA_MAX = 460.dp

@Composable
fun PortfolioCard(
    state: PortfolioState,
    range: DateRange?,
    onRange: () -> Unit,
    onSearch: (String) -> Unit,
    onOpenMenu: () -> Unit,
    onClearRisk: () -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onOpenFleet: (PortfolioFleet) -> Unit,
) {
    DronaCard(Modifier.padding(bottom = 14.dp)) {
        CardHeader("Portfolio Performance") { range?.let { RangeTagButton(it.shortLabel(), it.days, onRange) } }

        // Search + ⋮ (sort, filter & view)
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SearchField(state.search, onSearch, "Search fleets…", Modifier.weight(1f))
            Box {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Drona.Bg)
                        .clickable(role = Role.Button, onClickLabel = "Sort, filter and view", onClick = onOpenMenu),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = "Sort, filter and view", tint = Drona.Navy)
                }
                if (state.activeFilterCount > 0) {
                    Box(
                        Modifier.align(Alignment.TopEnd).padding(0.dp).size(18.dp).clip(CircleShape).background(Drona.Orange),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("${state.activeFilterCount}", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Active filter chip (not in Table view, where the header carries it)
        val risk = state.risk
        if (risk != null && state.view != PortfolioView.Table) {
            Row(
                Modifier
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Drona.Sky)
                    .clickable(role = Role.Button, onClickLabel = "Remove risk filter", onClick = onClearRisk)
                    .padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("Risk: ${risk.name}", style = DronaType.Body.copy(color = Drona.Navy, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp))
                Icon(Icons.Outlined.Close, contentDescription = null, tint = Drona.Navy, modifier = Modifier.size(13.dp))
            }
        }

        // "10 of 313 · Miles, high to low"
        val countText = when {
            state.loading -> "Loading…"
            state.fleets.isEmpty() -> "0 results"
            else -> "${Fmt.count(state.fleets.size)} of ${Fmt.count(state.totalRecords)}"
        }
        Text(
            "$countText · ${state.sort.label}",
            style = DronaType.Small,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(bottom = 10.dp),
        )

        when {
            state.loading && state.fleets.isEmpty() -> LoadingBox(height = 200.dp)
            state.error != null && state.fleets.isEmpty() -> ErrorBox("Couldn't load fleets. ${state.error}", onRetry)
            state.fleets.isEmpty() -> EmptyNote(
                if (state.search.isNotBlank() || state.risk != null) "No fleets match your search or filters."
                else "No fleets for this insurer.",
            )
            else -> FleetList(state, onLoadMore, onRetry, onOpenFleet)
        }
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit, placeholder: String, modifier: Modifier) {
    Row(
        modifier.height(44.dp).clip(RoundedCornerShape(16.dp)).background(Drona.Bg).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Outlined.Search, contentDescription = null, tint = Drona.Muted, modifier = Modifier.size(16.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(placeholder, style = DronaType.Body.copy(color = Drona.Muted, fontSize = 13.5.sp))
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = DronaType.Body.copy(fontSize = 13.5.sp),
                cursorBrush = SolidColor(Drona.Navy),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            Icon(
                Icons.Outlined.Close, contentDescription = "Clear search", tint = Drona.Muted,
                modifier = Modifier.size(18.dp).clip(CircleShape).clickable(role = Role.Button) { onChange("") },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FleetList(
    state: PortfolioState,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onOpenFleet: (PortfolioFleet) -> Unit,
) {
    val listState = rememberLazyListState()
    InfiniteScroll(listState, state.fleets.size, onLoadMore)
    val tableScroll = rememberScrollState()

    val areaShape = RoundedCornerShape(16.dp)
    val areaModifier = Modifier
        .fillMaxWidth()
        .heightIn(max = LIST_AREA_MAX)
        .then(if (state.view == PortfolioView.Cards) Modifier else Modifier.clip(areaShape).background(Drona.Bg))

    LazyColumn(state = listState, modifier = areaModifier) {
        when (state.view) {
            PortfolioView.Cards -> items(state.fleets, key = { it.id }) { f ->
                FleetCard(f, onOpenFleet)
            }
            PortfolioView.Compact -> itemsIndexed(state.fleets, key = { _, f -> f.id }) { i, f ->
                CompactRow(f, first = i == 0, onOpenFleet)
            }
            PortfolioView.Table -> {
                stickyHeader(key = "header") { TableHeader(tableScroll, state) }
                items(state.fleets, key = { it.id }) { f -> TableRow(f, tableScroll, onOpenFleet) }
            }
        }
        item(key = "footer") { ListFooter(state, onRetry) }
    }
}

/** Calls [onLoadMore] when the last few rows become visible (the prototype's "Loading more…" sentinel). */
@Composable
private fun InfiniteScroll(listState: LazyListState, itemCount: Int, onLoadMore: () -> Unit) {
    val nearEnd by remember {
        derivedStateOf {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= listState.layoutInfo.totalItemsCount - 3
        }
    }
    LaunchedEffect(listState, itemCount) {
        snapshotFlow { nearEnd }.distinctUntilChanged().filter { it }.collect { onLoadMore() }
    }
}

@Composable
private fun ListFooter(state: PortfolioState, onRetry: () -> Unit) {
    when {
        state.loadingMore -> Row(
            Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 18.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(color = Drona.Navy, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
            Text("  Loading more fleets…", style = DronaType.Small.copy(fontSize = 12.5.sp))
        }
        state.error != null -> ErrorBox("Couldn't load more fleets. ${state.error}", onRetry)
        state.page >= state.totalPages && state.fleets.size > PAGE_HINT -> Text(
            "All ${Fmt.count(state.fleets.size)} fleets loaded",
            style = DronaType.Small.copy(fontSize = 12.sp),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp),
        )
        else -> Spacer(Modifier.height(4.dp))
    }
}

private const val PAGE_HINT = 10

// ---------------------------------------------------------------- Cards view (`.fleet`)

@Composable
private fun FleetCard(f: PortfolioFleet, onOpen: (PortfolioFleet) -> Unit) {
    var expanded by rememberSaveable(f.id) { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Drona.Bg)
            .padding(14.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Open fleet") { onOpen(f) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ScoreCircle(f.score)
            Text(f.name, style = DronaType.BodyBold.copy(fontSize = 13.5.sp), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            RiskPill(f.risk)
        }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Stat(Fmt.count(f.miles), "Miles", Modifier.weight(1f))
            Stat(Fmt.fixed(f.eventsPerMile, 4), "Events / mile", Modifier.weight(1f))
            Stat(Fmt.count(f.vehicles), "Vehicles", Modifier.weight(1f))
        }
        if (expanded) {
            Column(Modifier.padding(top = 8.dp)) {
                DashedDivider()
                DetailRow("Linked devices", Fmt.count(f.linkedDevices))
                DetailRow("Installed devices", Fmt.count(f.installedDevices))
                DetailRow("Total devices", Fmt.count(f.totalDevices))
                DetailRow("Devices to provision", Fmt.count(f.devicesToProvision), highlight = (f.devicesToProvision ?: 0) > 0)
                DetailRow("Drivers", Fmt.count(f.drivers))
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(role = Role.Button) { expanded = !expanded }
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Details", style = DronaType.Body.copy(color = Drona.Blue, fontWeight = FontWeight.SemiBold, fontSize = 12.sp))
            Icon(
                Icons.Outlined.KeyboardArrowDown, contentDescription = if (expanded) "Hide details" else "Show details",
                tint = Drona.Blue, modifier = Modifier.size(16.dp).rotate(if (expanded) 180f else 0f),
            )
        }
    }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(Color.White).padding(horizontal = 8.dp, vertical = 7.dp)) {
        Text(value, style = DronaType.BodyBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(label, style = DronaType.Tiny, maxLines = 1, modifier = Modifier.padding(top = 1.dp))
    }
}

@Composable
private fun DetailRow(label: String, value: String, highlight: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Text(label, style = DronaType.Body.copy(fontSize = 12.5.sp), modifier = Modifier.weight(1f))
        Text(value, style = DronaType.Body.copy(fontSize = 12.5.sp, color = if (highlight) Drona.Red else Drona.Ink, fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal))
    }
}

@Composable
private fun DashedDivider() {
    androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(1.dp)) {
        drawLine(
            color = Color(0xFFD9E0E8),
            start = androidx.compose.ui.geometry.Offset(0f, 0f),
            end = androidx.compose.ui.geometry.Offset(size.width, 0f),
            strokeWidth = 1.dp.toPx(),
            pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
        )
    }
    Spacer(Modifier.height(6.dp))
}

// ---------------------------------------------------------------- Compact view (`.crow`)

@Composable
private fun CompactRow(f: PortfolioFleet, first: Boolean, onOpen: (PortfolioFleet) -> Unit) {
    Column {
        if (!first) Box(Modifier.fillMaxWidth().height(1.dp).background(Drona.Line))
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClickLabel = "Open fleet") { onOpen(f) }
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ScoreChip(f.score)
            Column(Modifier.weight(1f)) {
                Text(f.name, style = DronaType.BodyBold.copy(fontSize = 13.5.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${Fmt.count(f.miles)} mi · ${Fmt.fixed(f.eventsPerMile, 4)} ev/mi · ${Fmt.count(f.vehicles)} vehicles",
                    style = DronaType.Small, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            RiskPill(f.risk)
        }
    }
}

// ---------------------------------------------------------------- Table view (`.tbl`)

private data class Col(val label: String, val width: Dp, val numeric: Boolean, val cell: @Composable (PortfolioFleet) -> Unit)

private val FIRST_COL_WIDTH = 150.dp

@Composable
private fun NumText(text: String, color: Color = Drona.Ink, bold: Boolean = false) {
    Text(text, style = DronaType.Body.copy(fontSize = 12.5.sp, color = color, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal), maxLines = 1)
}

/** Columns follow the web's Portfolio table (no garage column, no colour on total devices). */
private val COLUMNS = listOf(
    Col("Score", 64.dp, false) { ScoreChip(it.score) },
    Col("Risk", 84.dp, false) { RiskPill(it.risk) },
    Col("Miles", 92.dp, true) { NumText(Fmt.count(it.miles)) },
    Col("Events / mile", 100.dp, true) { NumText(Fmt.fixed(it.eventsPerMile, 4)) },
    Col("Vehicles", 76.dp, true) { NumText(Fmt.count(it.vehicles)) },
    Col("Drivers", 70.dp, true) { NumText(Fmt.count(it.drivers)) },
    Col("Linked devices", 108.dp, true) { NumText(Fmt.count(it.linkedDevices)) },
    Col("Installed devices", 118.dp, true) { NumText(Fmt.count(it.installedDevices)) },
    Col("Total devices", 100.dp, true) { NumText(Fmt.count(it.totalDevices)) },
    Col("To provision", 96.dp, true) {
        val n = it.devicesToProvision ?: 0
        NumText(Fmt.count(it.devicesToProvision), color = if (n > 0) Drona.Red else Drona.Ink, bold = n > 0)
    },
    Col("Fleet ID", 112.dp, false) { NumText(it.orgCode ?: Fmt.NA) },
)

@Composable
private fun TableHeader(scroll: ScrollState, state: PortfolioState) {
    val sortCol = when (state.sort.apiKey) {
        "fleet_score" -> "Score"
        "miles_last_30_days" -> "Miles"
        "events_per_mile" -> "Events / mile"
        "total_devices" -> "Total devices"
        "devices_to_provision" -> "To provision"
        "fleet_name" -> "Fleet"
        else -> null
    }
    val arrow = if (state.sort.descending) " ▼" else " ▲"
    Row(Modifier.fillMaxWidth().background(Drona.TableHead)) {
        HeaderCell("Fleet" + if (sortCol == "Fleet") arrow else "", FIRST_COL_WIDTH, false, sortCol == "Fleet")
        Row(Modifier.horizontalScroll(scroll)) {
            COLUMNS.forEach { c ->
                val label = c.label + when {
                    c.label == sortCol -> arrow
                    c.label == "Risk" && state.risk != null -> ": ${state.risk.name}"
                    else -> ""
                }
                HeaderCell(label, c.width, c.numeric, c.label == sortCol || (c.label == "Risk" && state.risk != null))
            }
        }
    }
}

@Composable
private fun HeaderCell(text: String, width: Dp, numeric: Boolean, on: Boolean) {
    Text(
        text,
        style = DronaType.Small.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = if (on) Drona.Navy else Drona.Muted),
        textAlign = if (numeric) TextAlign.End else TextAlign.Start,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.width(width).padding(horizontal = 10.dp, vertical = 10.dp),
    )
}

@Composable
private fun TableRow(f: PortfolioFleet, scroll: ScrollState, onOpen: (PortfolioFleet) -> Unit) {
    Column(Modifier.clickable(role = Role.Button, onClickLabel = "Open fleet") { onOpen(f) }) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Drona.Line))
        Row(verticalAlignment = Alignment.CenterVertically) {
            // First column stays pinned while the rest scrolls sideways, as in the prototype.
            Row(
                Modifier.width(FIRST_COL_WIDTH).padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Text(f.name, style = DronaType.BodyBold.copy(fontSize = 12.5.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(Modifier.width(1.dp).height(36.dp).background(Drona.Line))
            Row(Modifier.horizontalScroll(scroll), verticalAlignment = Alignment.CenterVertically) {
                COLUMNS.forEach { c ->
                    Box(
                        Modifier.width(c.width).padding(horizontal = 10.dp, vertical = 10.dp),
                        contentAlignment = if (c.numeric) Alignment.CenterEnd else Alignment.CenterStart,
                    ) { c.cell(f) }
                }
            }
        }
    }
}
