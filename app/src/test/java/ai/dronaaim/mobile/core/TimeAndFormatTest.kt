package ai.dronaaim.mobile.core

import ai.dronaaim.mobile.core.format.Fmt
import ai.dronaaim.mobile.core.time.ApiTimeZone
import ai.dronaaim.mobile.core.time.DateRange
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class TimeAndFormatTest {

    @Test
    fun `default range is 31 days ending today, like the web`() {
        val r = DateRange.lastDays(DateRange.DEFAULT_DAYS, LocalDate.of(2026, 12, 11))
        assertEquals(LocalDate.of(2026, 11, 11), r.from)
        assertEquals(31, r.days)
        assertEquals("11 Nov – 11 Dec", r.shortLabel())
    }

    @Test
    fun `range millis match the values tested against the live API`() {
        val r = DateRange(LocalDate.of(2026, 11, 11), LocalDate.of(2026, 12, 11))
        assertEquals(1794355200000, r.fromMillis(ApiTimeZone.UTC))
        assertEquals(1797033599000, r.toMillis(ApiTimeZone.UTC))
    }

    @Test
    fun `range label shows the start year when crossing years`() {
        assertEquals("15 Dec 2025 – 10 Jan", DateRange(LocalDate.of(2025, 12, 15), LocalDate.of(2026, 1, 10)).shortLabel())
    }

    @Test
    fun `device zones map to API zones`() {
        val now = Instant.parse("2026-12-11T00:00:00Z")
        assertEquals(ApiTimeZone.IST, ApiTimeZone.fromDevice(ZoneId.of("Asia/Calcutta"), now))
        assertEquals(ApiTimeZone.ET, ApiTimeZone.fromDevice(ZoneId.of("America/New_York"), now))
        assertEquals(ApiTimeZone.ET, ApiTimeZone.fromDevice(ZoneId.of("America/Indiana/Indianapolis"), now))
        assertEquals(ApiTimeZone.AZ, ApiTimeZone.fromDevice(ZoneId.of("America/Phoenix"), now))
        assertEquals(ApiTimeZone.UTC, ApiTimeZone.fromDevice(ZoneId.of("Europe/London"), now))
        assertEquals(ApiTimeZone.UTC, ApiTimeZone.fromDevice(ZoneId.of("Asia/Tokyo"), now))
    }

    @Test
    fun `numbers format like the web`() {
        assertEquals("127,352", Fmt.count(127351.81))
        assertEquals("NA", Fmt.count(null))
        assertEquals("0.0072", Fmt.fixed(0.0072, 4))
        assertEquals("10.51%", Fmt.percent(10.51))
        assertEquals("89.5%", Fmt.percent(89.49, 1))
    }

    @Test
    fun `ago reads like the prototype`() {
        val now = Instant.parse("2026-12-11T12:00:00Z")
        assertEquals("5 min ago", Fmt.ago(now.minusSeconds(300), now))
        assertEquals("1 hour ago", Fmt.ago(now.minusSeconds(3600), now))
        assertEquals("8 hours ago", Fmt.ago(now.minusSeconds(8 * 3600), now))
        assertEquals("2 days ago", Fmt.ago(now.minusSeconds(48 * 3600), now))
    }
}
