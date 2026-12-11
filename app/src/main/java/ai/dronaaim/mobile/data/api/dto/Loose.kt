package ai.dronaaim.mobile.data.api.dto

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive

/*
 * The API is loose about scalar types: the same field can be a number in one response and a string in the next
 * (fleet_score is 99, total_devices is "19", insurer-stats sends every count as a string).
 * Fields like that are read as JsonPrimitive and converted with these helpers, so a type change never breaks parsing.
 */

/** Trimmed text, or null for JSON null, "" and whitespace. */
fun JsonPrimitive?.text(): String? =
    this?.takeUnless { it is JsonNull }?.content?.trim()?.takeIf { it.isNotEmpty() }

/** Number from "98.40" or 98.4; null when missing or not a number (for example "NA"). */
fun JsonPrimitive?.double(): Double? = text()?.toDoubleOrNull()

fun JsonPrimitive?.int(): Int? = double()?.toInt()

fun JsonPrimitive?.long(): Long? = text()?.toLongOrNull() ?: double()?.toLong()
