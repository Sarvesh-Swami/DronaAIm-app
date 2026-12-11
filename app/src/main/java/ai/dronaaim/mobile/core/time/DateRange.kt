package ai.dronaaim.mobile.core.time

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** An inclusive range of calendar days, like the web's "From 11/11/2026 To 12/11/2026 (31 days Selected)". */
data class DateRange(val from: LocalDate, val to: LocalDate) {

    init {
        require(!to.isBefore(from)) { "to ($to) is before from ($from)" }
    }

    val days: Int get() = (ChronoUnit.DAYS.between(from, to) + 1).toInt()

    /** Start of the first day, in epoch milliseconds, in the given zone. */
    fun fromMillis(tz: ApiTimeZone): Long = from.atStartOfDay(tz.zoneId).toInstant().toEpochMilli()

    /** 23:59:59 on the last day, in epoch milliseconds, in the given zone (the format the API was tested with). */
    fun toMillis(tz: ApiTimeZone): Long = to.plusDays(1).atStartOfDay(tz.zoneId).toInstant().toEpochMilli() - 1_000

    /** "11 Nov – 11 Dec", with the start year added when the range crosses a year. */
    fun shortLabel(): String {
        val start = if (from.year != to.year) from.format(DAY_MONTH_YEAR) else from.format(DAY_MONTH)
        return "$start – ${to.format(DAY_MONTH)}"
    }

    companion object {
        const val DEFAULT_DAYS = 31L

        /** The web's default: the last 31 days, ending today. */
        fun lastDays(days: Long, today: LocalDate): DateRange = DateRange(today.minusDays(days - 1), today)

        fun thisMonth(today: LocalDate): DateRange = DateRange(today.withDayOfMonth(1), today)

        private val DAY_MONTH = DateTimeFormatter.ofPattern("d MMM", Locale.US)
        private val DAY_MONTH_YEAR = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US)
    }
}
