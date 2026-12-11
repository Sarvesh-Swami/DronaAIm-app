package ai.dronaaim.mobile.domain

import java.time.Instant
import java.time.LocalDate

/** An insurer the user can open the dashboard for (an `insurerSuperUser` role in userinfo). */
data class InsurerOrg(val id: String, val name: String, val active: Boolean)

data class UserProfile(
    val fullName: String,
    val email: String?,
    val photoUrl: String?,
    /** Only the insurers where the user is a Super Insurer: the dashboard APIs are for that role. */
    val superInsurerOrgs: List<InsurerOrg>,
) {
    val initials: String
        get() = fullName.split(' ').filter { it.isNotBlank() }.take(2)
            .joinToString("") { it.first().uppercase() }.ifEmpty { "?" }
}

/**
 * Risk class from events per mile. The rule comes from the fleetList `riskClass` filter docs:
 * under 0.05 is LOW, up to 0.15 is MEDIUM, above 0.15 is HIGH.
 */
enum class RiskClass {
    LOW, MEDIUM, HIGH;

    companion object {
        fun fromEventsPerMile(eventsPerMile: Double?): RiskClass? = when {
            eventsPerMile == null -> null
            eventsPerMile < 0.05 -> LOW
            eventsPerMile <= 0.15 -> MEDIUM
            else -> HIGH
        }
    }
}

data class DashboardStats(
    val totalFleets: Int?,
    val totalVehicles: Int?,
    val activeVehicles: Int?,
    val inactiveVehicles: Int?,
    val totalDrivers: Int?,
    val assignedDevices: Int?,
    val totalDevices: Int?,
    /** Assigned devices as a percentage of all devices, e.g. 10.51. */
    val deviceCompliancePct: Double?,
) {
    val unassignedDevices: Int?
        get() = if (totalDevices != null && assignedDevices != null) (totalDevices - assignedDevices).coerceAtLeast(0) else null
}

data class SafetyTrendPoint(val date: LocalDate, val score: Double)

/** One bar of Events Breakdown. [key] is the API's group name (speed, turn, ...). */
data class EventSlice(val key: String, val label: String, val count: Int, val percentage: Double)

data class EventBreakdown(val totalEvents: Int?, val slices: List<EventSlice>)

data class FnolAlert(
    val eventId: String,
    val typeLabel: String,
    val severe: Boolean,
    val fleetName: String,
    /** Vehicle code, plate or id; "NA" when the event isn't linked to a vehicle (as the web shows it). */
    val vehicle: String,
    val occurredAt: Instant?,
)

data class PortfolioFleet(
    val id: String,
    val name: String,
    val orgCode: String?,
    val score: Int?,
    val miles: Double?,
    val eventsPerMile: Double?,
    val vehicles: Int?,
    val drivers: Int?,
    val linkedDevices: Int?,
    val installedDevices: Int?,
    val totalDevices: Int?,
    val devicesToProvision: Int?,
) {
    val risk: RiskClass? get() = RiskClass.fromEventsPerMile(eventsPerMile)
}

data class FleetPage(val fleets: List<PortfolioFleet>, val totalRecords: Int, val totalPages: Int, val page: Int)
