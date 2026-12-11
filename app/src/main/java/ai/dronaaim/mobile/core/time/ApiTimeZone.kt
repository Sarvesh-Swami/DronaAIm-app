package ai.dronaaim.mobile.core.time

import java.time.Instant
import java.time.ZoneId

/**
 * The time zones the dashboard API accepts in its `timezone` field.
 * insurer-stats answers 400 for anything else: "timezone is required and must be one of: utc, ist, et, ct, mt, az, pt, ak, hi".
 */
enum class ApiTimeZone(val apiValue: String, val short: String, val label: String, val zoneId: ZoneId) {
    IST("ist", "IST", "India Standard Time", ZoneId.of("Asia/Kolkata")),
    UTC("utc", "UTC", "Coordinated Universal Time", ZoneId.of("UTC")),
    ET("et", "ET", "Eastern Time", ZoneId.of("America/New_York")),
    CT("ct", "CT", "Central Time", ZoneId.of("America/Chicago")),
    MT("mt", "MT", "Mountain Time", ZoneId.of("America/Denver")),
    AZ("az", "AZ", "Arizona Time", ZoneId.of("America/Phoenix")),
    PT("pt", "PT", "Pacific Time", ZoneId.of("America/Los_Angeles")),
    AK("ak", "AK", "Alaska Time", ZoneId.of("America/Anchorage")),
    HI("hi", "HI", "Hawaii Time", ZoneId.of("Pacific/Honolulu"));

    companion object {
        fun fromApiValue(value: String?): ApiTimeZone? = entries.firstOrNull { it.apiValue == value }

        /** The phone's time zone mapped to one the API accepts; UTC when nothing matches. */
        fun fromDevice(device: ZoneId = ZoneId.systemDefault(), now: Instant = Instant.now()): ApiTimeZone {
            val id = device.normalized().id
            ALIASES[id]?.let { return it }
            entries.firstOrNull { it.zoneId.id == id }?.let { return it }
            // Same offset now and half a year from now (so the daylight-saving rule matches too).
            val later = now.plusSeconds(182L * 24 * 3600)
            return entries.firstOrNull {
                it.zoneId.rules.getOffset(now) == device.rules.getOffset(now) &&
                    it.zoneId.rules.getOffset(later) == device.rules.getOffset(later)
            } ?: UTC
        }

        private val ALIASES = mapOf(
            "Asia/Calcutta" to IST,
            "Z" to UTC, "GMT" to UTC, "Etc/UTC" to UTC, "Etc/GMT" to UTC,
            "US/Eastern" to ET, "America/Detroit" to ET, "America/Toronto" to ET,
            "US/Central" to CT,
            "US/Mountain" to MT, "America/Edmonton" to MT,
            "US/Arizona" to AZ,
            "US/Pacific" to PT, "America/Vancouver" to PT,
            "US/Alaska" to AK,
            "US/Hawaii" to HI,
        )
    }
}
