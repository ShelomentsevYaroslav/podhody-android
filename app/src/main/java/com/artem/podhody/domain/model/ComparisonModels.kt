package com.artem.podhody.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class SetSegment(
    val weightKg: Double?,
    val reps: Int
)

@Immutable
data class SetData(
    val id: Long = 0,
    val order: Int = 0,
    val weightKg: Double?,
    val reps: Int,
    val isWarmup: Boolean = false,
    val extraSegments: List<SetSegment> = emptyList()
) {
    val allSegments: List<SetSegment>
        get() = if (extraSegments.isEmpty()) {
            listOf(SetSegment(weightKg, reps))
        } else {
            buildList(1 + extraSegments.size) {
                add(SetSegment(weightKg, reps))
                addAll(extraSegments)
            }
        }

    val isDynamic: Boolean
        get() = extraSegments.isNotEmpty()

    val totalReps: Int
        get() = reps + extraSegments.sumOf { it.reps }

    val maxWeightKg: Double?
        get() {
            var maxW: Double? = null
            val primary = weightKg
            if (primary != null && primary > 0.0) {
                maxW = primary
            }
            for (seg in extraSegments) {
                val w = seg.weightKg
                if (w != null && w > 0.0 && (maxW == null || w > maxW)) {
                    maxW = w
                }
            }
            return maxW
        }

    val volume: Double
        get() {
            var total = (weightKg ?: 0.0) * reps
            for (seg in extraSegments) {
                total += (seg.weightKg ?: 0.0) * seg.reps
            }
            return total
        }
}

enum class ProgressTrend {
    UP,
    DOWN,
    SAME,
    MIXED,
    PENDING,
    NO_PREVIOUS
}

@Immutable
data class SetDelta(
    val index: Int,
    val current: SetData?,
    val previous: SetData?,
    val weightDelta: Double?,
    val repsDelta: Int?,
    val volumeDelta: Double? = null,
    val trend: ProgressTrend
)

@Immutable
data class ExerciseComparison(
    val trend: ProgressTrend,
    val isBodyweight: Boolean,
    val currentMaxWeight: Double?,
    val previousMaxWeight: Double?,
    val maxWeightDelta: Double?,
    val currentVolume: Double,
    val previousVolume: Double,
    val volumeDelta: Double?,
    val currentTotalReps: Int,
    val previousTotalReps: Int,
    val totalRepsDelta: Int?,
    val currentBestReps: Int,
    val previousBestReps: Int,
    val bestRepsDelta: Int?,
    val previousWorkingSets: List<SetData>,
    val perSetDeltas: List<SetDelta>,
    val primaryBadgeText: String,
    val secondaryBadgeText: String?
)

@Immutable
data class BlockComparisonSummary(
    val totalVolume: Double,
    val volumeDelta: Double?,
    val totalWorkingSets: Int,
    val upCount: Int,
    val mixedCount: Int,
    val sameCount: Int,
    val downCount: Int
)

@Immutable
data class WeekComparisonSummary(
    val totalVolume: Double,
    val volumeDelta: Double?,
    val totalWorkingSets: Int,
    val upCount: Int,
    val mixedCount: Int,
    val sameCount: Int,
    val downCount: Int
)

@Immutable
data class ExerciseHistoryPoint(
    val weekId: Long,
    val weekNumber: Int,
    val weekTitle: String,
    val createdAtMillis: Long,
    val workingSets: List<SetData>,
    val warmupSets: List<SetData>,
    val maxWeight: Double?,
    val totalVolume: Double,
    val totalReps: Int,
    val bestReps: Int,
    val isBodyweight: Boolean
)
