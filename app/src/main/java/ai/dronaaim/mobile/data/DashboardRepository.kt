package ai.dronaaim.mobile.data

import ai.dronaaim.mobile.core.time.ApiTimeZone
import ai.dronaaim.mobile.core.time.DateRange
import ai.dronaaim.mobile.data.api.DronaApi
import ai.dronaaim.mobile.data.api.dto.DashboardRangeBody
import ai.dronaaim.mobile.data.api.dto.FleetListBody
import ai.dronaaim.mobile.data.api.dto.int
import ai.dronaaim.mobile.domain.DashboardStats
import ai.dronaaim.mobile.domain.EventBreakdown
import ai.dronaaim.mobile.domain.FleetPage
import ai.dronaaim.mobile.domain.FnolAlert
import ai.dronaaim.mobile.domain.Mappers
import ai.dronaaim.mobile.domain.RiskClass
import ai.dronaaim.mobile.domain.SafetyTrendPoint
import retrofit2.HttpException
import javax.inject.Inject
import javax.inject.Singleton

/** Sort options for Portfolio Performance. [apiKey] is the fleetList `sortKey`. */
enum class PortfolioSort(val label: String, val apiKey: String, val descending: Boolean) {
    MILES_DESC("Miles, high to low", "miles_last_30_days", true),
    SCORE_DESC("Safety score, high to low", "fleet_score", true),
    SCORE_ASC("Safety score, low to high", "fleet_score", false),
    EVENTS_PER_MILE_DESC("Events per mile, high to low", "events_per_mile", true),
    TOTAL_DEVICES_DESC("Total devices, high to low", "total_devices", true),
    TO_PROVISION_DESC("Devices to provision, high to low", "devices_to_provision", true),
    NAME_ASC("Fleet name, A to Z", "fleet_name", false),
}

data class PortfolioQuery(
    val search: String = "",
    val risk: RiskClass? = null,
    val sort: PortfolioSort = PortfolioSort.MILES_DESC,
)

@Singleton
class DashboardRepository @Inject constructor(private val api: DronaApi) {

    suspend fun stats(insurerId: String, range: DateRange, tz: ApiTimeZone): DashboardStats {
        val res = api.insurerStats(body(insurerId, range, tz, withTimeZone = true))
        return Mappers.stats(res.data ?: error(res.message ?: "No stats returned"))
    }

    suspend fun safetyTrend(insurerId: String, range: DateRange, tz: ApiTimeZone): List<SafetyTrendPoint> {
        val res = api.safetyScoreTrend(body(insurerId, range, tz, withTimeZone = true))
        return Mappers.trend(res.data.orEmpty())
    }

    suspend fun eventBreakdown(insurerId: String, range: DateRange, tz: ApiTimeZone): EventBreakdown {
        val res = api.eventBreakdown(body(insurerId, range, tz, withTimeZone = false))
        return Mappers.events(res.data ?: error(res.message ?: "No event data returned"))
    }

    /** Newest pending FNOL alerts. Deliberately not limited to the date range: urgent alerts always show. */
    suspend fun pendingFnol(insurerId: String, limit: Int): List<FnolAlert> {
        val res = api.pendingFnol(insurerId, page = 1, limit = limit)
        if (res.code() == 404) return emptyList()
        if (!res.isSuccessful) throw HttpException(res)
        val body = res.body() ?: return emptyList()
        return (body.data.ifEmpty { body.events }).map(Mappers::fnolAlert)
    }

    suspend fun fleetPage(
        insurerId: String,
        range: DateRange,
        tz: ApiTimeZone,
        query: PortfolioQuery,
        page: Int,
        pageSize: Int,
    ): FleetPage {
        val res = api.fleetList(
            page = page,
            limit = pageSize,
            body = FleetListBody(
                insurerId = insurerId,
                fromDate = range.fromMillis(tz),
                toDate = range.toMillis(tz),
                sortKey = query.sort.apiKey,
                sortOrder = if (query.sort.descending) "DESC" else "ASC",
                migrateSearch = query.search.trim().takeIf { it.isNotEmpty() },
                riskClass = query.risk?.name,
            ),
        )
        // fleetList answers 404 "No data found" for an empty result or a page past the end.
        if (res.code() == 404) return FleetPage(emptyList(), totalRecords = 0, totalPages = 0, page = page)
        if (!res.isSuccessful) throw HttpException(res)
        val body = res.body() ?: return FleetPage(emptyList(), 0, 0, page)
        return FleetPage(
            fleets = body.fleets.map(Mappers::fleet),
            totalRecords = body.response?.totalRecords.int() ?: body.fleets.size,
            totalPages = body.response?.pageSize.int() ?: page,
            page = page,
        )
    }

    private fun body(insurerId: String, range: DateRange, tz: ApiTimeZone, withTimeZone: Boolean) = DashboardRangeBody(
        insurerId = insurerId,
        fromDate = range.fromMillis(tz),
        toDate = range.toMillis(tz),
        timezone = if (withTimeZone) tz.apiValue else null,
    )
}
