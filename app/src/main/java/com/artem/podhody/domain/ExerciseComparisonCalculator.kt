package com.artem.podhody.domain

import com.artem.podhody.domain.model.BlockComparisonSummary
import com.artem.podhody.domain.model.ExerciseComparison
import com.artem.podhody.domain.model.ProgressTrend
import com.artem.podhody.domain.model.SetData
import com.artem.podhody.domain.model.SetDelta
import com.artem.podhody.domain.model.WeekComparisonSummary
import kotlin.math.abs

object ExerciseComparisonCalculator {

    private const val WEIGHT_EPSILON = 0.05
    private const val VOLUME_EPSILON = 0.5

    fun compareExercise(
        currentSets: List<SetData>,
        previousSets: List<SetData>
    ): ExerciseComparison {
        val currentWorking = currentSets.filter { !it.isWarmup && it.reps > 0 }
        val previousWorking = previousSets.filter { !it.isWarmup && it.reps > 0 }

        val allWorking = currentWorking + previousWorking
        val isBodyweight = allWorking.isNotEmpty() && allWorking.all { it.maxWeightKg == null }

        val currentVolume = currentWorking.sumOf { it.volume }
        val previousVolume = previousWorking.sumOf { it.volume }
        val currentTotalReps = currentWorking.sumOf { it.totalReps }
        val previousTotalReps = previousWorking.sumOf { it.totalReps }
        val currentBestReps = currentWorking.maxOfOrNull { it.totalReps } ?: 0
        val previousBestReps = previousWorking.maxOfOrNull { it.totalReps } ?: 0

        val currentMaxWeight = currentWorking
            .mapNotNull { it.maxWeightKg }
            .maxOrNull()
        val previousMaxWeight = previousWorking
            .mapNotNull { it.maxWeightKg }
            .maxOrNull()

        if (currentWorking.isEmpty() && previousWorking.isEmpty()) {
            return ExerciseComparison(
                trend = ProgressTrend.NO_PREVIOUS,
                isBodyweight = false,
                currentMaxWeight = null,
                previousMaxWeight = null,
                maxWeightDelta = null,
                currentVolume = 0.0,
                previousVolume = 0.0,
                volumeDelta = null,
                currentTotalReps = 0,
                previousTotalReps = 0,
                totalRepsDelta = null,
                currentBestReps = 0,
                previousBestReps = 0,
                bestRepsDelta = null,
                previousWorkingSets = emptyList(),
                perSetDeltas = emptyList(),
                primaryBadgeText = "Нет подходов",
                secondaryBadgeText = null
            )
        }

        if (currentWorking.isEmpty()) {
            return ExerciseComparison(
                trend = ProgressTrend.PENDING,
                isBodyweight = isBodyweight,
                currentMaxWeight = null,
                previousMaxWeight = previousMaxWeight,
                maxWeightDelta = null,
                currentVolume = 0.0,
                previousVolume = previousVolume,
                volumeDelta = null,
                currentTotalReps = 0,
                previousTotalReps = previousTotalReps,
                totalRepsDelta = null,
                currentBestReps = 0,
                previousBestReps = previousBestReps,
                bestRepsDelta = null,
                previousWorkingSets = previousWorking,
                perSetDeltas = previousWorking.mapIndexed { idx, prev ->
                    SetDelta(
                        index = idx + 1,
                        current = null,
                        previous = prev,
                        weightDelta = null,
                        repsDelta = null,
                        trend = ProgressTrend.PENDING
                    )
                },
                primaryBadgeText = "Ждёт подходов",
                secondaryBadgeText = null
            )
        }

        if (previousWorking.isEmpty()) {
            return ExerciseComparison(
                trend = ProgressTrend.NO_PREVIOUS,
                isBodyweight = isBodyweight,
                currentMaxWeight = currentMaxWeight,
                previousMaxWeight = null,
                maxWeightDelta = null,
                currentVolume = currentVolume,
                previousVolume = 0.0,
                volumeDelta = null,
                currentTotalReps = currentTotalReps,
                previousTotalReps = 0,
                totalRepsDelta = null,
                currentBestReps = currentBestReps,
                previousBestReps = 0,
                bestRepsDelta = null,
                previousWorkingSets = emptyList(),
                perSetDeltas = currentWorking.mapIndexed { idx, cur ->
                    SetDelta(
                        index = idx + 1,
                        current = cur,
                        previous = null,
                        weightDelta = null,
                        repsDelta = null,
                        trend = ProgressTrend.NO_PREVIOUS
                    )
                },
                primaryBadgeText = "Первая запись",
                secondaryBadgeText = null
            )
        }

        val perSetDeltas = computePerSetDeltas(currentWorking, previousWorking)

        if (isBodyweight) {
            val totalRepsDelta = currentTotalReps - previousTotalReps
            val bestRepsDelta = currentBestReps - previousBestReps

            val trend = when {
                totalRepsDelta == 0 && bestRepsDelta == 0 -> ProgressTrend.SAME
                (totalRepsDelta > 0 && bestRepsDelta >= 0) ||
                    (totalRepsDelta >= 0 && bestRepsDelta > 0) -> ProgressTrend.UP
                (totalRepsDelta > 0 && bestRepsDelta < 0) ||
                    (totalRepsDelta < 0 && bestRepsDelta > 0) -> ProgressTrend.MIXED
                else -> ProgressTrend.DOWN
            }

            val primary = when {
                trend == ProgressTrend.SAME -> "Без изменений"
                totalRepsDelta != 0 -> "${Formatters.formatSignedInt(totalRepsDelta)} повт"
                else -> "${Formatters.formatSignedInt(bestRepsDelta)} макс"
            }
            val secondary = if (totalRepsDelta != 0 && bestRepsDelta != 0) {
                "${Formatters.formatSignedInt(bestRepsDelta)} макс"
            } else {
                null
            }

            return ExerciseComparison(
                trend = trend,
                isBodyweight = true,
                currentMaxWeight = null,
                previousMaxWeight = null,
                maxWeightDelta = null,
                currentVolume = 0.0,
                previousVolume = 0.0,
                volumeDelta = null,
                currentTotalReps = currentTotalReps,
                previousTotalReps = previousTotalReps,
                totalRepsDelta = totalRepsDelta,
                currentBestReps = currentBestReps,
                previousBestReps = previousBestReps,
                bestRepsDelta = bestRepsDelta,
                previousWorkingSets = previousWorking,
                perSetDeltas = perSetDeltas,
                primaryBadgeText = primary,
                secondaryBadgeText = secondary
            )
        } else {
            val curMax = currentMaxWeight ?: 0.0
            val prevMax = previousMaxWeight ?: 0.0
            val maxWeightDelta = curMax - prevMax
            val volumeDelta = currentVolume - previousVolume
            val totalRepsDelta = currentTotalReps - previousTotalReps
            val bestRepsDelta = currentBestReps - previousBestReps

            val hasMaxWeightChange = abs(maxWeightDelta) > WEIGHT_EPSILON
            val hasVolumeChange = abs(volumeDelta) > VOLUME_EPSILON

            val trend = when {
                !hasMaxWeightChange && !hasVolumeChange -> ProgressTrend.SAME
                maxWeightDelta > WEIGHT_EPSILON && volumeDelta >= -VOLUME_EPSILON -> ProgressTrend.UP
                maxWeightDelta >= -WEIGHT_EPSILON && volumeDelta > VOLUME_EPSILON -> ProgressTrend.UP
                (maxWeightDelta > WEIGHT_EPSILON && volumeDelta < -VOLUME_EPSILON) ||
                    (maxWeightDelta < -WEIGHT_EPSILON && volumeDelta > VOLUME_EPSILON) -> ProgressTrend.MIXED
                else -> ProgressTrend.DOWN
            }

            val primary = when {
                trend == ProgressTrend.SAME -> "Без изменений"
                hasMaxWeightChange -> "${Formatters.formatSignedWeight(maxWeightDelta)} кг макс"
                else -> "${Formatters.formatSignedVolume(volumeDelta)} кг объём"
            }

            val secondary = if (hasMaxWeightChange && hasVolumeChange) {
                "${Formatters.formatSignedVolume(volumeDelta)} кг объём"
            } else {
                null
            }

            return ExerciseComparison(
                trend = trend,
                isBodyweight = false,
                currentMaxWeight = currentMaxWeight,
                previousMaxWeight = previousMaxWeight,
                maxWeightDelta = maxWeightDelta,
                currentVolume = currentVolume,
                previousVolume = previousVolume,
                volumeDelta = volumeDelta,
                currentTotalReps = currentTotalReps,
                previousTotalReps = previousTotalReps,
                totalRepsDelta = totalRepsDelta,
                currentBestReps = currentBestReps,
                previousBestReps = previousBestReps,
                bestRepsDelta = bestRepsDelta,
                previousWorkingSets = previousWorking,
                perSetDeltas = perSetDeltas,
                primaryBadgeText = primary,
                secondaryBadgeText = secondary
            )
        }
    }

    private fun computePerSetDeltas(
        currentWorking: List<SetData>,
        previousWorking: List<SetData>
    ): List<SetDelta> {
        val count = maxOf(currentWorking.size, previousWorking.size)
        return (0 until count).map { i ->
            val cur = currentWorking.getOrNull(i)
            val prev = previousWorking.getOrNull(i)
            when {
                cur != null && prev != null -> {
                    if (!cur.isDynamic && !prev.isDynamic) {
                        val curW = cur.weightKg ?: 0.0
                        val prevW = prev.weightKg ?: 0.0
                        val wDelta = curW - prevW
                        val rDelta = cur.reps - prev.reps
                        val wChanged = abs(wDelta) > WEIGHT_EPSILON
                        val rChanged = rDelta != 0

                        val trend = when {
                            !wChanged && !rChanged -> ProgressTrend.SAME
                            (wDelta > WEIGHT_EPSILON && rDelta >= 0) ||
                                (wDelta >= -WEIGHT_EPSILON && rDelta > 0) -> ProgressTrend.UP
                            (wDelta > WEIGHT_EPSILON && rDelta < 0) ||
                                (wDelta < -WEIGHT_EPSILON && rDelta > 0) -> ProgressTrend.MIXED
                            else -> ProgressTrend.DOWN
                        }
                        SetDelta(
                            index = i + 1,
                            current = cur,
                            previous = prev,
                            weightDelta = if (cur.weightKg != null || prev.weightKg != null) wDelta else null,
                            repsDelta = rDelta,
                            volumeDelta = null,
                            trend = trend
                        )
                    } else if (cur.maxWeightKg == null && prev.maxWeightKg == null) {
                        val rDelta = cur.totalReps - prev.totalReps
                        val trend = when {
                            rDelta > 0 -> ProgressTrend.UP
                            rDelta < 0 -> ProgressTrend.DOWN
                            else -> ProgressTrend.SAME
                        }
                        SetDelta(
                            index = i + 1,
                            current = cur,
                            previous = prev,
                            weightDelta = null,
                            repsDelta = rDelta,
                            volumeDelta = null,
                            trend = trend
                        )
                    } else {
                        val curMax = cur.maxWeightKg ?: 0.0
                        val prevMax = prev.maxWeightKg ?: 0.0
                        val wDelta = curMax - prevMax
                        val vDelta = cur.volume - prev.volume
                        val rDelta = cur.totalReps - prev.totalReps
                        val wChanged = abs(wDelta) > WEIGHT_EPSILON
                        val vChanged = abs(vDelta) > VOLUME_EPSILON

                        val trend = when {
                            !wChanged && !vChanged -> ProgressTrend.SAME
                            wDelta > WEIGHT_EPSILON && vDelta >= -VOLUME_EPSILON -> ProgressTrend.UP
                            wDelta >= -WEIGHT_EPSILON && vDelta > VOLUME_EPSILON -> ProgressTrend.UP
                            (wDelta > WEIGHT_EPSILON && vDelta < -VOLUME_EPSILON) ||
                                (wDelta < -WEIGHT_EPSILON && vDelta > VOLUME_EPSILON) -> ProgressTrend.MIXED
                            else -> ProgressTrend.DOWN
                        }
                        SetDelta(
                            index = i + 1,
                            current = cur,
                            previous = prev,
                            weightDelta = wDelta,
                            repsDelta = rDelta,
                            volumeDelta = vDelta,
                            trend = trend
                        )
                    }
                }
                cur != null && prev == null -> SetDelta(
                    index = i + 1,
                    current = cur,
                    previous = null,
                    weightDelta = null,
                    repsDelta = null,
                    trend = ProgressTrend.UP
                )
                else -> SetDelta(
                    index = i + 1,
                    current = null,
                    previous = prev,
                    weightDelta = null,
                    repsDelta = null,
                    trend = ProgressTrend.PENDING
                )
            }
        }
    }

    fun summarizeBlock(
        comparisons: List<ExerciseComparison>,
        workingSetsCount: Int
    ): BlockComparisonSummary {
        val totalVolume = comparisons.sumOf { it.currentVolume }
        val comparedWithPrev = comparisons.filter {
            it.trend == ProgressTrend.UP ||
                it.trend == ProgressTrend.DOWN ||
                it.trend == ProgressTrend.SAME ||
                it.trend == ProgressTrend.MIXED
        }
        val volumeDelta = if (comparedWithPrev.any { it.volumeDelta != null }) {
            comparedWithPrev.sumOf { it.volumeDelta ?: 0.0 }
        } else {
            null
        }
        return BlockComparisonSummary(
            totalVolume = totalVolume,
            volumeDelta = volumeDelta,
            totalWorkingSets = workingSetsCount,
            upCount = comparedWithPrev.count { it.trend == ProgressTrend.UP },
            mixedCount = comparedWithPrev.count { it.trend == ProgressTrend.MIXED },
            sameCount = comparedWithPrev.count { it.trend == ProgressTrend.SAME },
            downCount = comparedWithPrev.count { it.trend == ProgressTrend.DOWN }
        )
    }

    fun summarizeWeek(
        blockSummaries: List<BlockComparisonSummary>
    ): WeekComparisonSummary {
        val totalVolume = blockSummaries.sumOf { it.totalVolume }
        val volumeDelta = if (blockSummaries.any { it.volumeDelta != null }) {
            blockSummaries.sumOf { it.volumeDelta ?: 0.0 }
        } else {
            null
        }
        return WeekComparisonSummary(
            totalVolume = totalVolume,
            volumeDelta = volumeDelta,
            totalWorkingSets = blockSummaries.sumOf { it.totalWorkingSets },
            upCount = blockSummaries.sumOf { it.upCount },
            mixedCount = blockSummaries.sumOf { it.mixedCount },
            sameCount = blockSummaries.sumOf { it.sameCount },
            downCount = blockSummaries.sumOf { it.downCount }
        )
    }
}
