package ai.dronaaim.mobile.data.api.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive

// Shapes taken from live forge responses (Dec 2026), not only the Postman docs: several fields differ from the docs.

/** `{ "success": true, "data": ... }`, used by the /dashboard endpoints. */
@Serializable
data class ApiEnvelope<T>(
    val success: Boolean = false,
    val data: T? = null,
    val message: String? = null,
)

// ---------- requests ----------

/** Body for insurer-stats, safety-score-trend and event-breakdown. Dates are epoch milliseconds. */
@Serializable
data class DashboardRangeBody(
    val insurerId: String,
    val fromDate: Long,
    val toDate: Long,
    /** Required by insurer-stats and safety-score-trend (undocumented); event-breakdown doesn't take it, so it's left out there. */
    val timezone: String? = null,
)

/** Body for fleet/fleetList. Unset (null) filters are not sent: the JSON config drops nulls. */
@Serializable
data class FleetListBody(
    val insurerId: String,
    val fromDate: Long,
    val toDate: Long,
    val sortKey: String,
    val sortOrder: String,
    /** Smart search on fleet name and code. */
    val migrateSearch: String? = null,
    /** "LOW", "MEDIUM" or "HIGH": events per mile under 0.05, up to 0.15, above 0.15. */
    val riskClass: String? = null,
)

// ---------- responses ----------

@Serializable
data class UserInfoDto(
    val userId: String? = null,
    val cognitoId: String? = null,
    val emailId: String? = null,
    val firstName: String? = null,
    val lastName: String? = null,
    val fullName: String? = null,
    /** Pre-signed URL of the profile photo; may be empty. */
    val signedUrl: String? = null,
    val orgRoleAndScoreMapping: List<OrgRoleDto> = emptyList(),
)

@Serializable
data class OrgRoleDto(
    val name: String? = null,
    /** e.g. insurerSuperUser, insurer, fleetManagerSuperUser. */
    val role: String? = null,
    /** Insurer code, e.g. INS1001. Present on insurer and fleet roles alike. */
    val insurerId: String? = null,
    val orgStatus: String? = null,
)

@Serializable
data class InsurerStatsDto(
    val totalFleets: JsonPrimitive? = null,
    val totalVehicles: JsonPrimitive? = null,
    val totalActiveVehicles: JsonPrimitive? = null,
    val totalInactiveVehicles: JsonPrimitive? = null,
    val totalDevices: JsonPrimitive? = null,
    val assignedDevices: JsonPrimitive? = null,
    val totalDrivers: JsonPrimitive? = null,
    val avgSafetyScore: JsonPrimitive? = null,
    val deviceCompliance: JsonPrimitive? = null,
)

@Serializable
data class SafetyTrendPointDto(
    /** "2026-11-11" (the docs say epoch ms; the API sends a date). */
    val date: String? = null,
    @SerialName("avg_safety_score") val avgSafetyScore: JsonPrimitive? = null,
    @SerialName("trip_count") val tripCount: JsonPrimitive? = null,
    val dronamAIMScore: JsonPrimitive? = null,
)

@Serializable
data class EventStatDto(
    val count: JsonPrimitive? = null,
    val percentage: JsonPrimitive? = null,
)

@Serializable
data class EventBreakdownDto(
    val totalEvents: JsonPrimitive? = null,
    val speed: EventStatDto? = null,
    val turn: EventStatDto? = null,
    val brake: EventStatDto? = null,
    val accelerate: EventStatDto? = null,
    val shock: EventStatDto? = null,
    val severeShock: EventStatDto? = null,
    val panicButton: EventStatDto? = null,
)

@Serializable
data class FleetListResponseDto(
    val response: FleetPageInfoDto? = null,
    val fleets: List<FleetDto> = emptyList(),
)

@Serializable
data class FleetPageInfoDto(
    val totalRecords: JsonPrimitive? = null,
    /** Despite the name, this is the number of pages. */
    val pageSize: JsonPrimitive? = null,
    val currentPage: JsonPrimitive? = null,
)

@Serializable
data class FleetDto(
    @SerialName("fleet_id") val fleetId: JsonPrimitive? = null,
    @SerialName("fleet_name") val fleetName: String? = null,
    @SerialName("org_code") val orgCode: String? = null,
    @SerialName("fleet_score") val fleetScore: JsonPrimitive? = null,
    @SerialName("miles_last_30_days") val milesLast30Days: JsonPrimitive? = null,
    @SerialName("events_per_mile") val eventsPerMile: JsonPrimitive? = null,
    @SerialName("total_vehicles") val totalVehicles: JsonPrimitive? = null,
    @SerialName("total_drivers") val totalDrivers: JsonPrimitive? = null,
    @SerialName("assigned_devices") val assignedDevices: JsonPrimitive? = null,
    @SerialName("installed_devices") val installedDevices: JsonPrimitive? = null,
    @SerialName("total_devices") val totalDevices: JsonPrimitive? = null,
    @SerialName("devices_to_provision") val devicesToProvision: JsonPrimitive? = null,
)

/** decision-pending. A normal page has `data`; an empty result comes back as `{ "totalRecords": 0, "events": [] }`. */
@Serializable
data class FnolPendingDto(
    val totalRecords: JsonPrimitive? = null,
    val data: List<FnolEventDto> = emptyList(),
    val events: List<FnolEventDto> = emptyList(),
)

@Serializable
data class FnolEventDto(
    val eventId: JsonPrimitive? = null,
    /** Raw device type, e.g. "SmartShock". Mapped to a label with EventTypes. */
    val eventType: String? = null,
    @SerialName("ts_in_milli_seconds") val timestampMillis: JsonPrimitive? = null,
    val vehicleId: JsonPrimitive? = null,
    val customVehicleCode: JsonPrimitive? = null,
    val licensePlate: JsonPrimitive? = null,
    val fleetName: String? = null,
    val fleetId: String? = null,
)
