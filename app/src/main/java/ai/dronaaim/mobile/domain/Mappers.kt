package ai.dronaaim.mobile.domain

import ai.dronaaim.mobile.data.api.dto.EventBreakdownDto
import ai.dronaaim.mobile.data.api.dto.EventStatDto
import ai.dronaaim.mobile.data.api.dto.FleetDto
import ai.dronaaim.mobile.data.api.dto.FnolEventDto
import ai.dronaaim.mobile.data.api.dto.InsurerStatsDto
import ai.dronaaim.mobile.data.api.dto.SafetyTrendPointDto
import ai.dronaaim.mobile.data.api.dto.UserInfoDto
import ai.dronaaim.mobile.data.api.dto.double
import ai.dronaaim.mobile.data.api.dto.int
import ai.dronaaim.mobile.data.api.dto.long
import ai.dronaaim.mobile.data.api.dto.text
import java.time.Instant
import java.time.LocalDate

/** API responses to screen models. Pure functions, covered by unit tests. */
object Mappers {

    const val ROLE_SUPER_INSURER = "insurerSuperUser"

    fun userProfile(dto: UserInfoDto): UserProfile {
        val name = dto.fullName?.trim()?.takeIf { it.isNotEmpty() }
            ?: listOfNotNull(dto.firstName, dto.lastName).joinToString(" ").trim().ifEmpty { dto.emailId ?: "User" }
        val orgs = dto.orgRoleAndScoreMapping
            .filter { it.role == ROLE_SUPER_INSURER && !it.insurerId.isNullOrBlank() }
            .distinctBy { it.insurerId }
            .map { role ->
                val id = role.insurerId!!
                InsurerOrg(id = id, name = role.name?.trim()?.takeIf { it.isNotEmpty() } ?: id, active = role.orgStatus != "inactive")
            }
        return UserProfile(
            fullName = name,
            email = dto.emailId,
            photoUrl = dto.signedUrl?.takeIf { it.startsWith("http") },
            superInsurerOrgs = orgs,
        )
    }

    fun stats(dto: InsurerStatsDto) = DashboardStats(
        totalFleets = dto.totalFleets.int(),
        totalVehicles = dto.totalVehicles.int(),
        activeVehicles = dto.totalActiveVehicles.int(),
        inactiveVehicles = dto.totalInactiveVehicles.int(),
        totalDrivers = dto.totalDrivers.int(),
        assignedDevices = dto.assignedDevices.int(),
        totalDevices = dto.totalDevices.int(),
        deviceCompliancePct = dto.deviceCompliance.double(),
    )

    fun trend(points: List<SafetyTrendPointDto>): List<SafetyTrendPoint> = points.mapNotNull { p ->
        val date = p.date?.take(10)?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return@mapNotNull null
        val score = p.avgSafetyScore.double() ?: return@mapNotNull null
        SafetyTrendPoint(date, score)
    }.sortedBy { it.date }

    fun events(dto: EventBreakdownDto): EventBreakdown {
        fun slice(key: String, label: String, s: EventStatDto?) =
            EventSlice(key, label, s?.count.int() ?: 0, s?.percentage.double() ?: 0.0)
        // Same order as the prototype's Events Breakdown card.
        val slices = listOf(
            slice("speed", EventTypes.SPEEDING, dto.speed),
            slice("accelerate", EventTypes.HARSH_ACCELERATION, dto.accelerate),
            slice("turn", EventTypes.HARSH_CORNERING, dto.turn),
            slice("brake", EventTypes.HARSH_BRAKING, dto.brake),
            slice("shock", EventTypes.IMPACT, dto.shock),
            slice("severeShock", EventTypes.SEVERE_IMPACT, dto.severeShock),
            slice("panicButton", EventTypes.SOS, dto.panicButton),
        )
        return EventBreakdown(dto.totalEvents.int(), slices)
    }

    fun fnolAlert(dto: FnolEventDto): FnolAlert {
        val label = EventTypes.label(dto.eventType)
        val vehicle = listOf(dto.customVehicleCode, dto.licensePlate, dto.vehicleId)
            .firstNotNullOfOrNull { it.text()?.takeUnless { v -> v.equals("NA", ignoreCase = true) } } ?: "NA"
        return FnolAlert(
            eventId = dto.eventId.text() ?: "",
            typeLabel = label,
            severe = EventTypes.isSevere(label),
            fleetName = dto.fleetName?.trim()?.takeIf { it.isNotEmpty() } ?: "NA",
            vehicle = vehicle,
            occurredAt = dto.timestampMillis.long()?.let(Instant::ofEpochMilli),
        )
    }

    fun fleet(dto: FleetDto) = PortfolioFleet(
        id = dto.fleetId.text() ?: dto.orgCode.orEmpty(),
        name = dto.fleetName?.trim()?.takeIf { it.isNotEmpty() } ?: "NA",
        orgCode = dto.orgCode,
        score = dto.fleetScore.double()?.let { Math.round(it).toInt() },
        miles = dto.milesLast30Days.double(),
        eventsPerMile = dto.eventsPerMile.double(),
        vehicles = dto.totalVehicles.int(),
        drivers = dto.totalDrivers.int(),
        linkedDevices = dto.assignedDevices.int(),
        installedDevices = dto.installedDevices.int(),
        totalDevices = dto.totalDevices.int(),
        devicesToProvision = dto.devicesToProvision.int(),
    )
}
