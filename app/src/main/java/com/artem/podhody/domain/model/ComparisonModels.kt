package com.artem.podhody.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class SetData(
    val id: Long = 0,
    val order: Int = 0,
    val weightKg: Double?,
    val reps: Int,
    val isWarmup: Boolean = false
)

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
