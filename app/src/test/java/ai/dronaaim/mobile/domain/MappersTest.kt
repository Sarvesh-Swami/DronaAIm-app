package ai.dronaaim.mobile.domain

import ai.dronaaim.mobile.data.api.dto.EventBreakdownDto
import ai.dronaaim.mobile.data.api.dto.FleetListResponseDto
import ai.dronaaim.mobile.data.api.dto.FnolPendingDto
import ai.dronaaim.mobile.data.api.dto.InsurerStatsDto
import ai.dronaaim.mobile.data.api.dto.SafetyTrendPointDto
import ai.dronaaim.mobile.data.api.dto.UserInfoDto
import ai.dronaaim.mobile.data.api.dto.ApiEnvelope
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

/** Parses response shapes copied from live forge calls (names and numbers made up) and checks the mapping. */
class MappersTest {

    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false; coerceInputValues = true; isLenient = true }

    @Test
    fun `risk class follows the events-per-mile rule`() {
        assertNull(RiskClass.fromEventsPerMile(null))
        assertEquals(RiskClass.LOW, RiskClass.fromEventsPerMile(0.0072))
        assertEquals(RiskClass.LOW, RiskClass.fromEventsPerMile(0.0499))
        assertEquals(RiskClass.MEDIUM, RiskClass.fromEventsPerMile(0.05))
        assertEquals(RiskClass.MEDIUM, RiskClass.fromEventsPerMile(0.0572))
        assertEquals(RiskClass.MEDIUM, RiskClass.fromEventsPerMile(0.15))
        assertEquals(RiskClass.HIGH, RiskClass.fromEventsPerMile(0.1501))
    }

    @Test
    fun `insurer stats strings become numbers`() {
        val body = """{"success":true,"data":{"totalFleets":"313","totalVehicles":"826","totalActiveVehicles":"756",
            "totalInactiveVehicles":"70","totalDevices":"609","assignedDevices":"64","totalDrivers":"29",
            "avgSafetyScore":"98.40","deviceCompliance":"10.51"}}"""
        val env = json.decodeFromString<ApiEnvelope<InsurerStatsDto>>(body)
        val s = Mappers.stats(env.data!!)
        assertEquals(313, s.totalFleets)
        assertEquals(756, s.activeVehicles)
        assertEquals(545, s.unassignedDevices)
        assertEquals(10.51, s.deviceCompliancePct!!, 1e-9)
    }

    @Test
    fun `trend parses date strings and sorts`() {
        val body = """{"success":true,"data":[
            {"date":"2026-11-12","avg_safety_score":"98.5","trip_count":"1799","dronamAIMScore":"98.8"},
            {"date":"2026-11-11","avg_safety_score":"98.1","trip_count":"1746","dronamAIMScore":"98.7"},
            {"date":"bad","avg_safety_score":"97"}]}"""
        val env = json.decodeFromString<ApiEnvelope<List<SafetyTrendPointDto>>>(body)
        val t = Mappers.trend(env.data!!)
        assertEquals(2, t.size)
        assertEquals(LocalDate.of(2026, 11, 11), t.first().date)
        assertEquals(98.5, t.last().score, 1e-9)
    }

    @Test
    fun `event breakdown keeps prototype order and labels`() {
        val body = """{"success":true,"data":{"totalEvents":32839,"turn":{"count":67,"percentage":0.2},
            "brake":{"count":38,"percentage":0.12},"shock":{"count":487,"percentage":1.48},
            "speed":{"count":31877,"percentage":97.07},"accelerate":{"count":1,"percentage":0},
            "panicButton":{"count":369,"percentage":1.12},"severeShock":{"count":0,"percentage":0}}}"""
        val e = Mappers.events(json.decodeFromString<ApiEnvelope<EventBreakdownDto>>(body).data!!)
        assertEquals(32839, e.totalEvents)
        assertEquals(
            listOf("Speeding", "Harsh Acceleration", "Harsh Cornering", "Harsh Braking", "Impact", "Severe Impact", "SOS"),
            e.slices.map { it.label },
        )
        assertEquals(97.07, e.slices.first().percentage, 1e-9)
    }

    @Test
    fun `fleet list handles numbers sent as strings or numbers`() {
        val body = """{"response":{"totalRecords":313,"pageSize":32,"currentPage":1},"fleets":[
            {"fleet_id":"954","fleet_name":"ACME TRUCKING LLC","org_code":"FID10000001","fleet_score":99,
             "miles_last_30_days":"127351.81","events_per_mile":"0.0072","total_devices":"19","assigned_devices":"16",
             "installed_devices":"19","total_vehicles":"17","total_drivers":"0","devices_to_provision":"0",
             "garage_address":"1 MAIN ST, Dayton, OH, 45416"}]}"""
        val dto = json.decodeFromString<FleetListResponseDto>(body)
        val f = Mappers.fleet(dto.fleets.single())
        assertEquals("954", f.id)
        assertEquals(99, f.score)
        assertEquals(127351.81, f.miles!!, 1e-9)
        assertEquals(16, f.linkedDevices)
        assertEquals(RiskClass.LOW, f.risk)
    }

    @Test
    fun `pending fnol maps type, severity and NA vehicle`() {
        val body = """{"message":"Events","count":2,"totalRecords":487,"data":[
            {"eventId":1010564986,"eventType":"SmartShock","ts_in_milli_seconds":"1796967165000","vehicleId":"NA",
             "vin":"NA","fleetName":"ACME INDUSTRIES LLC","licensePlate":null,"customVehicleCode":null},
            {"eventId":2,"eventType":"SevereShock","ts_in_milli_seconds":"1796967165000","vehicleId":"V-12",
             "fleetName":" "}]}"""
        val dto = json.decodeFromString<FnolPendingDto>(body)
        val a = Mappers.fnolAlert(dto.data[0])
        assertEquals("Impact", a.typeLabel)
        assertEquals(false, a.severe)
        assertEquals("NA", a.vehicle)
        assertEquals(Instant.ofEpochMilli(1796967165000), a.occurredAt)
        val b = Mappers.fnolAlert(dto.data[1])
        assertTrue(b.severe)
        assertEquals("V-12", b.vehicle)
        assertEquals("NA", b.fleetName)
    }

    @Test
    fun `empty pending fnol uses the events key`() {
        val dto = json.decodeFromString<FnolPendingDto>("""{"totalRecords":0,"events":[]}""")
        assertTrue(dto.data.isEmpty() && dto.events.isEmpty())
    }

    @Test
    fun `user profile keeps only super insurer orgs, once each`() {
        val body = """{"fullName":"Test User","emailId":"t@example.com","signedUrl":"","orgRoleAndScoreMapping":[
            {"name":"Alpha Underwriters","role":"insurer","insurerId":"INS1"},
            {"name":"Alpha Underwriters","role":"insurerSuperUser","insurerId":"INS1","orgStatus":"active"},
            {"name":"Beta Underwriters","role":"insurerSuperUser","insurerId":"INS2","orgStatus":"inactive"},
            {"name":"Some Fleet","role":"fleetManagerSuperUser","insurerId":"INS1"}]}"""
        val p = Mappers.userProfile(json.decodeFromString<UserInfoDto>(body))
        assertEquals(listOf("INS1", "INS2"), p.superInsurerOrgs.map { it.id })
        assertEquals(false, p.superInsurerOrgs[1].active)
        assertNull(p.photoUrl)
        assertEquals("TU", p.initials)
    }

    @Test
    fun `event type labels match the web`() {
        assertEquals("Speeding", EventTypes.label("overspeed"))
        assertEquals("Speeding", EventTypes.label("adas event"))
        assertEquals("Harsh Braking", EventTypes.label("SmartBrake"))
        assertEquals("SOS", EventTypes.label("PanicButton"))
        assertEquals("Severe Impact", EventTypes.label("severe_impact"))
        assertEquals("Mystery", EventTypes.label("Mystery"))
    }
}
