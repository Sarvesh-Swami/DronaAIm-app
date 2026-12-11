package ai.dronaaim.mobile.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ai.dronaaim.mobile.domain.FnolAlert
import ai.dronaaim.mobile.domain.PortfolioFleet
import ai.dronaaim.mobile.ui.theme.Drona
import ai.dronaaim.mobile.ui.theme.DronaType
import java.time.LocalDate

/** Where a tap on the dashboard leads. Most targets are later screens; the host shows a placeholder for now. */
sealed interface DashboardTarget {
    data object Fleets : DashboardTarget
    data object Devices : DashboardTarget
    data object Notifications : DashboardTarget
    data class Fleet(val fleet: PortfolioFleet) : DashboardTarget
    data class Alert(val alert: FnolAlert) : DashboardTarget
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onNavigate: (DashboardTarget) -> Unit,
    onSignedOut: () -> Unit,
    bottomPadding: androidx.compose.ui.unit.Dp,
    vm: DashboardViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    var sheet by remember { mutableStateOf<PortfolioSheet?>(null) }
    var showRange by remember { mutableStateOf(false) }
    var showProfile by remember { mutableStateOf(false) }

    LaunchedEffect(state.sessionExpired) { if (state.sessionExpired) vm.signOut() }
    LaunchedEffect(state.signedOut) { if (state.signedOut) onSignedOut() }

    Column(Modifier.fillMaxSize().background(Drona.Bg)) {
        BrandBar(
            profile = state.profile,
            insurer = state.insurer,
            timeZone = state.timeZone,
            onSelectInsurer = vm::selectInsurer,
            onSelectTimeZone = vm::selectTimeZone,
            onBell = { onNavigate(DashboardTarget.Notifications) },
            onAvatar = { showProfile = true },
        )

        PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = vm::refresh, modifier = Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 18.dp, end = 18.dp, top = 16.dp),
            ) {
                Text("Fleet Risk Intelligence", style = DronaType.PageTitle)
                Text(
                    "Real-time monitoring and predictive risk assessment",
                    style = DronaType.PageSub,
                    modifier = Modifier.padding(top = 2.dp, bottom = 12.dp),
                )
                state.headerError?.let {
                    Text(it, style = DronaType.Small.copy(color = Drona.Red), modifier = Modifier.padding(bottom = 8.dp))
                }

                AlertCarousel(state.alerts, onOpen = { onNavigate(DashboardTarget.Alert(it)) }, onRetry = vm::retryCards)

                KpiGrid(
                    state.stats,
                    onFleets = { onNavigate(DashboardTarget.Fleets) },
                    onDevices = { onNavigate(DashboardTarget.Devices) },
                    onRetry = vm::retryCards,
                )

                PortfolioCard(
                    state = state.portfolio,
                    range = state.range,
                    onRange = { showRange = true },
                    onSearch = vm::onSearch,
                    onOpenMenu = { sheet = PortfolioSheet.Menu },
                    onClearRisk = { vm.setRisk(null) },
                    onLoadMore = vm::loadMore,
                    onRetry = vm::reloadPortfolio,
                    onOpenFleet = { onNavigate(DashboardTarget.Fleet(it)) },
                )

                SafetyScoreCard(
                    section = state.trend,
                    range = state.range,
                    orgName = state.insurer?.name.orEmpty(),
                    onRange = { showRange = true },
                    onRetry = vm::retryCards,
                )

                EventsBreakdownCard(state.events, state.range, onRetry = vm::retryCards)

                DeviceComplianceCard(state.stats, onDevices = { onNavigate(DashboardTarget.Devices) }, onRetry = vm::retryCards)

                Spacer(Modifier.height(bottomPadding + 16.dp))
            }
        }
    }

    // ---------- sheets ----------
    when (sheet) {
        PortfolioSheet.Menu -> PortfolioMenuSheet(
            state = state.portfolio,
            onDismiss = { sheet = null },
            onView = { vm.setView(it); sheet = null },
            onOpen = { sheet = it },
            onClearFilters = { vm.setRisk(null); sheet = null },
        )
        PortfolioSheet.Sort -> SortSheet(state.portfolio.sort, onDismiss = { sheet = null }) { vm.setSort(it); sheet = null }
        PortfolioSheet.Filter -> RiskFilterSheet(state.portfolio.risk, onDismiss = { sheet = null }) { vm.setRisk(it); sheet = null }
        null -> Unit
    }

    val range = state.range
    if (showRange && range != null) {
        DateRangeSheet(
            current = range,
            today = LocalDate.now(state.timeZone.zoneId),
            onDismiss = { showRange = false },
            onApply = { vm.setRange(it); showRange = false },
        )
    }

    if (showProfile) {
        ProfileSheet(
            profile = state.profile,
            insurerName = state.insurer?.name,
            onDismiss = { showProfile = false },
            onSignOut = { showProfile = false; vm.signOut() },
        )
    }
}
