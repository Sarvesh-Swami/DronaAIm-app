package ai.dronaaim.mobile.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ai.dronaaim.mobile.core.time.ApiTimeZone
import ai.dronaaim.mobile.core.time.DateRange
import ai.dronaaim.mobile.data.ApiErrors
import ai.dronaaim.mobile.data.DashboardRepository
import ai.dronaaim.mobile.data.PortfolioQuery
import ai.dronaaim.mobile.data.PortfolioSort
import ai.dronaaim.mobile.data.UserRepository
import ai.dronaaim.mobile.data.session.SessionStore
import ai.dronaaim.mobile.domain.DashboardStats
import ai.dronaaim.mobile.domain.EventBreakdown
import ai.dronaaim.mobile.domain.FnolAlert
import ai.dronaaim.mobile.domain.InsurerOrg
import ai.dronaaim.mobile.domain.PortfolioFleet
import ai.dronaaim.mobile.domain.RiskClass
import ai.dronaaim.mobile.domain.SafetyTrendPoint
import ai.dronaaim.mobile.domain.UserProfile
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/** Each dashboard card loads on its own, so one failed call doesn't hide the rest. */
sealed interface Section<out T> {
    data object Loading : Section<Nothing>
    data class Ready<T>(val data: T) : Section<T>
    data class Failed(val message: String) : Section<Nothing>
}

enum class PortfolioView(val label: String) { Table("Table"), Compact("Compact"), Cards("Cards") }

data class PortfolioState(
    val search: String = "",
    val risk: RiskClass? = null,
    val sort: PortfolioSort = PortfolioSort.MILES_DESC,
    val view: PortfolioView = PortfolioView.Cards,
    val fleets: List<PortfolioFleet> = emptyList(),
    val totalRecords: Int = 0,
    val page: Int = 0,
    val totalPages: Int = 0,
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val error: String? = null,
) {
    val canLoadMore: Boolean get() = !loading && !loadingMore && error == null && page < totalPages
    val activeFilterCount: Int get() = if (risk != null) 1 else 0
}

data class DashboardUiState(
    val profile: UserProfile? = null,
    val insurer: InsurerOrg? = null,
    val timeZone: ApiTimeZone = ApiTimeZone.UTC,
    val range: DateRange? = null,
    val stats: Section<DashboardStats> = Section.Loading,
    val trend: Section<List<SafetyTrendPoint>> = Section.Loading,
    val events: Section<EventBreakdown> = Section.Loading,
    val alerts: Section<List<FnolAlert>> = Section.Loading,
    val portfolio: PortfolioState = PortfolioState(),
    val refreshing: Boolean = false,
    val headerError: String? = null,
    /** The token couldn't be refreshed: the screen signs out and returns to login. */
    val sessionExpired: Boolean = false,
    val signedOut: Boolean = false,
)

private data class LoadKey(val insurerId: String, val tz: ApiTimeZone, val range: DateRange)

@OptIn(FlowPreview::class)
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val repo: DashboardRepository,
    private val users: UserRepository,
    private val session: SessionStore,
) : ViewModel() {

    private val _state = MutableStateFlow(DashboardUiState())
    val state: StateFlow<DashboardUiState> = _state.asStateFlow()

    /** null until the time zone is known; then the default range is "the last 31 days" in that zone. */
    private val range = MutableStateFlow<DateRange?>(null)
    private val searchText = MutableStateFlow("")

    private var cardsJob: Job? = null
    private var portfolioJob: Job? = null
    private var key: LoadKey? = null

    init {
        loadProfile()

        viewModelScope.launch {
            session.timeZone.collect { tz ->
                _state.update { it.copy(timeZone = tz) }
                if (range.value == null) range.value = DateRange.lastDays(DateRange.DEFAULT_DAYS, LocalDate.now(tz.zoneId))
            }
        }

        // Reload everything when the insurer, time zone or date range changes.
        viewModelScope.launch {
            combine(session.selectedInsurerId.filterNotNull(), session.timeZone, range.filterNotNull()) { id, tz, r ->
                LoadKey(id, tz, r)
            }.distinctUntilChanged().collect { k ->
                key = k
                _state.update { s -> s.copy(range = k.range, insurer = s.profile?.orgFor(k.insurerId) ?: s.insurer) }
                loadCards(k)
                reloadPortfolio()
            }
        }

        // Search as you type, after a short pause.
        viewModelScope.launch {
            searchText.drop(1).debounce(SEARCH_DEBOUNCE_MS).distinctUntilChanged().collect { reloadPortfolio() }
        }
    }

    // ---------- header ----------

    private fun loadProfile() {
        viewModelScope.launch {
            ApiErrors.attempt { users.profile() }
                .onSuccess { profile ->
                    val id = session.currentInsurerId()
                    _state.update { it.copy(profile = profile, insurer = id?.let { i -> profile.orgFor(i) }, headerError = null) }
                }
                .onFailure { e -> fail(e) { it.copy(headerError = ApiErrors.message(e)) } }
        }
    }

    fun selectInsurer(org: InsurerOrg) {
        viewModelScope.launch { session.setInsurer(org.id) }
    }

    fun selectTimeZone(tz: ApiTimeZone) {
        viewModelScope.launch { session.setTimeZone(tz) }
    }

    fun setRange(r: DateRange) {
        range.value = r
    }

    fun refresh() {
        val k = key ?: return
        _state.update { it.copy(refreshing = true) }
        if (_state.value.profile == null) loadProfile()
        loadCards(k)
        reloadPortfolio()
    }

    fun signOut() {
        viewModelScope.launch {
            users.signOut()
            _state.update { it.copy(signedOut = true) }
        }
    }

    // ---------- cards ----------

    private fun loadCards(k: LoadKey) {
        cardsJob?.cancel()
        _state.update {
            it.copy(stats = Section.Loading, trend = Section.Loading, events = Section.Loading, alerts = it.alerts.takeIf { a -> a is Section.Ready } ?: Section.Loading)
        }
        cardsJob = viewModelScope.launch {
            coroutineScope {
                launch { loadSection({ repo.stats(k.insurerId, k.range, k.tz) }) { s, v -> s.copy(stats = v) } }
                launch { loadSection({ repo.safetyTrend(k.insurerId, k.range, k.tz) }) { s, v -> s.copy(trend = v) } }
                launch { loadSection({ repo.eventBreakdown(k.insurerId, k.range, k.tz) }) { s, v -> s.copy(events = v) } }
                launch { loadSection({ repo.pendingFnol(k.insurerId, ALERT_COUNT) }) { s, v -> s.copy(alerts = v) } }
            }
            _state.update { it.copy(refreshing = false) }
        }
    }

    fun retryCards() {
        key?.let(::loadCards)
    }

    private suspend fun <T> loadSection(call: suspend () -> T, apply: (DashboardUiState, Section<T>) -> DashboardUiState) {
        ApiErrors.attempt { call() }
            .onSuccess { v -> _state.update { apply(it, Section.Ready(v)) } }
            .onFailure { e -> fail(e) { apply(it, Section.Failed(ApiErrors.message(e))) } }
    }

    // ---------- portfolio ----------

    fun onSearch(text: String) {
        _state.update { it.copy(portfolio = it.portfolio.copy(search = text)) }
        searchText.value = text
    }

    fun setRisk(risk: RiskClass?) {
        if (_state.value.portfolio.risk == risk) return
        _state.update { it.copy(portfolio = it.portfolio.copy(risk = risk)) }
        reloadPortfolio()
    }

    fun setSort(sort: PortfolioSort) {
        if (_state.value.portfolio.sort == sort) return
        _state.update { it.copy(portfolio = it.portfolio.copy(sort = sort)) }
        reloadPortfolio()
    }

    fun setView(view: PortfolioView) {
        _state.update { it.copy(portfolio = it.portfolio.copy(view = view)) }
    }

    fun reloadPortfolio() {
        val k = key ?: return
        portfolioJob?.cancel()
        _state.update { it.copy(portfolio = it.portfolio.copy(loading = true, loadingMore = false, error = null)) }
        portfolioJob = viewModelScope.launch { fetchPage(k, page = 1) }
    }

    /** Infinite scroll: called when the last rows come into view. */
    fun loadMore() {
        val k = key ?: return
        val p = _state.value.portfolio
        if (!p.canLoadMore) return
        _state.update { it.copy(portfolio = it.portfolio.copy(loadingMore = true)) }
        portfolioJob = viewModelScope.launch { fetchPage(k, page = p.page + 1) }
    }

    private suspend fun fetchPage(k: LoadKey, page: Int) {
        val p = _state.value.portfolio
        val query = PortfolioQuery(search = p.search, risk = p.risk, sort = p.sort)
        ApiErrors.attempt { repo.fleetPage(k.insurerId, k.range, k.tz, query, page, PAGE_SIZE) }
            .onSuccess { result ->
                _state.update { s ->
                    // Distinct ids: list keys must be unique, and a page can repeat a row if data shifts between calls.
                    val merged = (if (page == 1) result.fleets else s.portfolio.fleets + result.fleets).distinctBy { it.id }
                    s.copy(
                        portfolio = s.portfolio.copy(
                            fleets = merged,
                            totalRecords = result.totalRecords,
                            totalPages = result.totalPages,
                            page = page,
                            loading = false,
                            loadingMore = false,
                        ),
                    )
                }
            }
            .onFailure { e ->
                fail(e) { s -> s.copy(portfolio = s.portfolio.copy(loading = false, loadingMore = false, error = ApiErrors.message(e))) }
            }
    }

    private fun fail(e: Throwable, apply: (DashboardUiState) -> DashboardUiState) {
        _state.update { s -> apply(s).let { if (ApiErrors.isSessionExpired(e)) it.copy(sessionExpired = true) else it } }
    }

    private fun UserProfile.orgFor(id: String): InsurerOrg? = superInsurerOrgs.firstOrNull { it.id == id }

    companion object {
        const val PAGE_SIZE = 10
        /** The prototype's alert carousel shows the four newest pending alerts. */
        const val ALERT_COUNT = 4
        private const val SEARCH_DEBOUNCE_MS = 350L
    }
}
