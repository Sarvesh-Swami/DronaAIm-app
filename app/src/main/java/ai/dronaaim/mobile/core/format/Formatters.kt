package ai.dronaaim.mobile.core.format

import java.text.NumberFormat
import java.time.Duration
import java.time.Instant
import java.util.Locale
import kotlin.math.roundToLong

/** Number and time formatting shared by the screens. Missing values always show as "NA", as on the web. */
object Fmt {
    const val NA = "NA"

    private fun grouped(maxFraction: Int) = NumberFormat.getNumberInstance(Locale.US).apply {
        maximumFractionDigits = maxFraction
        minimumFractionDigits = 0
    }

    /** 826 -> "826", 127351.81 -> "127,352". */
    fun count(n: Number?): String = n?.let { grouped(0).format(it.toDouble().roundToLong()) } ?: NA

    /** Fixed decimals, e.g. events per mile 0.0072 -> "0.0072". */
    fun fixed(n: Double?, decimals: Int): String = n?.let { String.format(Locale.US, "%.${decimals}f", it) } ?: NA

    /** Up to [maxDecimals] decimals, no trailing zeros: 10.51 -> "10.51", 97.0 -> "97". */
    fun decimal(n: Double?, maxDecimals: Int = 2): String = n?.let { grouped(maxDecimals).format(it) } ?: NA

    fun percent(n: Double?, maxDecimals: Int = 2): String = n?.let { decimal(it, maxDecimals) + "%" } ?: NA

    /** "5 min ago", "8 hours ago", "2 days ago", as in the prototype's ago(). */
    fun ago(at: Instant?, now: Instant = Instant.now()): String {
        if (at == null) return NA
        val minutes = Duration.between(at, now).toMinutes().coerceAtLeast(0)
        if (minutes < 60) return "$minutes min ago"
        val hours = Math.round(minutes / 60.0)
        if (hours < 24) return if (hours == 1L) "1 hour ago" else "$hours hours ago"
        val days = Math.round(hours / 24.0)
        return if (days == 1L) "1 day ago" else "$days days ago"
    }
}
