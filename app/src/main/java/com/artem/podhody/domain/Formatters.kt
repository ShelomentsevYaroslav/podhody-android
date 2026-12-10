package com.artem.podhody.domain

import com.artem.podhody.domain.model.SetData
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

object Formatters {

    const val MAX_WEIGHT_KG = 2000.0

    private val shortDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("d MMM", Locale("ru"))

    fun sanitizeWeightInput(raw: String): String {
        val sb = StringBuilder(6)
        var hasDecimalSep = false
        for (ch in raw) {
            when {
                ch.isDigit() -> sb.append(ch)
                (ch == '.' || ch == ',') && !hasDecimalSep -> {
                    hasDecimalSep = true
                    sb.append(ch)
                }
            }
            if (sb.length >= 6) break
        }
        return sb.toString()
    }

    fun parseWeightInput(raw: String): Double? {
        val normalized = raw.trim().replace(',', '.')
        if (normalized.isEmpty()) return null
        val parsed = normalized.toDoubleOrNull() ?: return null
        return if (parsed.isFinite() && parsed > 0.0 && parsed <= MAX_WEIGHT_KG) parsed else null
    }

    fun formatWeight(weightKg: Double): String {
        val rounded = (weightKg * 100.0).roundToInt() / 100.0
        val intPart = rounded.toInt()
        return if (abs(rounded - intPart) < 0.005) {
            intPart.toString()
        } else {
            val oneDecimal = (rounded * 10.0).roundToInt() / 10.0
            if (abs(rounded - oneDecimal) < 0.005) {
                oneDecimal.toString()
            } else {
                rounded.toString()
            }
        }
    }

    fun formatSignedWeight(delta: Double): String {
        val sign = if (delta >= 0.0) "+" else "-"
        return "$sign${formatWeight(abs(delta))}"
    }

    fun formatSignedVolume(delta: Double): String {
        val sign = if (delta >= 0.0) "+" else "-"
        return "$sign${formatGroupedNumber(abs(delta).roundToInt())}"
    }

    fun formatSignedInt(delta: Int): String {
        return if (delta >= 0) "+$delta" else delta.toString()
    }

    fun formatVolumeKg(volume: Double): String {
        return "${formatGroupedNumber(volume.roundToInt())} кг"
    }

    fun formatGroupedNumber(value: Int): String {
        val str = value.toString()
        if (str.length <= 3) return str
        val sb = StringBuilder()
        var count = 0
        for (i in str.length - 1 downTo 0) {
            sb.append(str[i])
            count++
            if (count % 3 == 0 && i != 0 && str[i - 1] != '-') {
                sb.append(' ')
            }
        }
        return sb.reverse().toString()
    }

    fun formatSetShort(set: SetData): String {
        if (!set.isDynamic) {
            val w = set.weightKg
            return if (w != null && w > 0.0) {
                "${formatWeight(w)}×${set.reps}"
            } else {
                "${set.reps} повт"
            }
        }

        val segments = set.allSegments
        val allBodyweight = segments.all { (it.weightKg ?: 0.0) <= 0.0 }
        return if (allBodyweight) {
            "${segments.joinToString(" + ") { it.reps.toString() }} повт"
        } else {
            segments.joinToString(" + ") { seg ->
                val w = seg.weightKg
                if (w != null && w > 0.0) {
                    "${formatWeight(w)}×${seg.reps}"
                } else {
                    "б/в×${seg.reps}"
                }
            }
        }
    }

    fun formatPreviousSetsLine(sets: List<SetData>): String {
        if (sets.isEmpty()) return ""
        return sets.joinToString(" · ") { formatSetShort(it) }
    }

    fun formatTimerSeconds(totalSeconds: Int): String {
        val clamped = totalSeconds.coerceAtLeast(0)
        val mins = clamped / 60
        val secs = clamped % 60
        return "%d:%02d".format(Locale.US, mins, secs)
    }

    fun formatShortDate(millis: Long): String {
        return Instant.ofEpochMilli(millis)
            .atZone(ZoneId.systemDefault())
            .format(shortDateFormatter)
    }
}
