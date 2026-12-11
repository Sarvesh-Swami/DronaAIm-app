package ai.dronaaim.mobile.domain

/**
 * Turns raw event types from the devices and the API ("SmartShock", "overspeed", "PanicButton", ...) into the
 * labels the web portal shows. Ported from the web app's mapping so both apps name events the same way.
 */
object EventTypes {
    const val SPEEDING = "Speeding"
    const val HARSH_CORNERING = "Harsh Cornering"
    const val HARSH_BRAKING = "Harsh Braking"
    const val HARSH_ACCELERATION = "Harsh Acceleration"
    const val IMPACT = "Impact"
    const val SEVERE_IMPACT = "Severe Impact"
    const val SOS = "SOS"
    const val NOT_APPLICABLE = "Not Applicable"

    private val exact = mapOf(
        "Accelerate" to HARSH_ACCELERATION, "Brake" to HARSH_BRAKING, "Turn" to HARSH_CORNERING,
        "Speed" to SPEEDING, "Shock" to IMPACT, "Severe Shock" to SEVERE_IMPACT, "SevereShock" to SEVERE_IMPACT,
        "PanicButton" to SOS, "IgnitionOff" to NOT_APPLICABLE, "IgnitionOn" to NOT_APPLICABLE,
        "ManualBackup" to NOT_APPLICABLE,
        "SmartBrake" to HARSH_BRAKING, "SmartTurn" to HARSH_CORNERING, "SmartAccelerate" to HARSH_ACCELERATION,
        "SmartShock" to IMPACT, "SmartSpeed" to SPEEDING, "SmartSpeeding" to SPEEDING,
        "OverSpeed" to SPEEDING, "OverSpeeding" to SPEEDING, "ADAS" to SPEEDING, "Adas" to SPEEDING,
    )

    private val lower = mapOf(
        "harsh braking" to HARSH_BRAKING, "harsh cornering" to HARSH_CORNERING,
        "harsh acceleration" to HARSH_ACCELERATION, "severe shock" to SEVERE_IMPACT,
        "severe impact" to SEVERE_IMPACT, "severe_impact" to SEVERE_IMPACT, "severeimpact" to SEVERE_IMPACT,
        "speeding" to SPEEDING, "sos" to SOS, "impact" to IMPACT,
        "smartbrake" to HARSH_BRAKING, "smartturn" to HARSH_CORNERING, "smartaccelerate" to HARSH_ACCELERATION,
        "smartaccelarate" to HARSH_ACCELERATION, "smartshock" to IMPACT, "smartspeed" to SPEEDING,
        "smartspeeding" to SPEEDING, "smartsspeed" to SPEEDING, "overspeed" to SPEEDING,
        "overspeeding" to SPEEDING, "over speed" to SPEEDING, "over speeding" to SPEEDING,
        "over_speed" to SPEEDING, "over_speeding" to SPEEDING, "adas" to SPEEDING, "adas event" to SPEEDING,
        "adas_event" to SPEEDING, "adasevent" to SPEEDING,
    )

    fun label(raw: String?): String {
        if (raw.isNullOrBlank()) return "Event"
        exact[raw]?.let { return it }
        val key = raw.lowercase().trim()
        lower[key]?.let { return it }
        if ("overspeed" in key || "speed" in key || "adas" in key) return SPEEDING
        return raw
    }

    /** The prototype marks Severe Impact as SEVERE and every other alert as MAJOR. */
    fun isSevere(label: String): Boolean = label == SEVERE_IMPACT
}
