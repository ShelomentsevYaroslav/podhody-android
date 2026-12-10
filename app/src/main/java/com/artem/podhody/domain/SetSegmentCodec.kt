package com.artem.podhody.domain

import com.artem.podhody.domain.model.SetSegment

object SetSegmentCodec {

    fun encode(segments: List<SetSegment>): String {
        if (segments.isEmpty()) return ""
        return segments
            .filter { it.reps > 0 }
            .joinToString(";") { seg ->
                val w = seg.weightKg
                val weightPart = if (w != null && w > 0.0) Formatters.formatWeight(w) else ""
                "$weightPart:${seg.reps}"
            }
    }

    fun decode(raw: String): List<SetSegment> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()
        val result = ArrayList<SetSegment>()
        for (token in trimmed.split(';')) {
            val parts = token.split(':')
            if (parts.size != 2) continue
            val weight = Formatters.parseWeightInput(parts[0])
            val reps = parts[1].trim().toIntOrNull() ?: continue
            if (reps > 0) {
                result.add(SetSegment(weightKg = weight, reps = reps))
            }
        }
        return result
    }
}
