package com.artem.podhody.domain

import com.artem.podhody.domain.model.ProgressTrend
import com.artem.podhody.domain.model.SetData
import com.artem.podhody.domain.model.SetSegment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseComparisonCalculatorTest {

    @Test
    fun `weighted exercise with higher max weight and volume returns UP`() {
        val prev = listOf(
            SetData(weightKg = 80.0, reps = 10),
            SetData(weightKg = 80.0, reps = 9),
            SetData(weightKg = 80.0, reps = 8)
        )
        val cur = listOf(
            SetData(weightKg = 82.5, reps = 10),
            SetData(weightKg = 82.5, reps = 9),
            SetData(weightKg = 82.5, reps = 8)
        )

        val result = ExerciseComparisonCalculator.compareExercise(cur, prev)

        assertFalse(result.isBodyweight)
        assertEquals(ProgressTrend.UP, result.trend)
        assertEquals(2.5, result.maxWeightDelta!!, 0.01)
        assertEquals(67.5, result.volumeDelta!!, 0.01)
        assertEquals("+2.5 кг макс", result.primaryBadgeText)
        assertEquals(3, result.perSetDeltas.size)
        assertEquals(ProgressTrend.UP, result.perSetDeltas[0].trend)
    }

    @Test
    fun `warmup sets are excluded from comparison and working index alignment`() {
        val prev = listOf(
            SetData(weightKg = 40.0, reps = 15, isWarmup = true),
            SetData(weightKg = 80.0, reps = 10, isWarmup = false),
            SetData(weightKg = 80.0, reps = 8, isWarmup = false)
        )
        val cur = listOf(
            SetData(weightKg = 40.0, reps = 12, isWarmup = true),
            SetData(weightKg = 50.0, reps = 8, isWarmup = true),
            SetData(weightKg = 80.0, reps = 10, isWarmup = false),
            SetData(weightKg = 80.0, reps = 9, isWarmup = false)
        )

        val result = ExerciseComparisonCalculator.compareExercise(cur, prev)

        assertEquals(ProgressTrend.UP, result.trend)
        assertEquals(2, result.previousWorkingSets.size)
        assertEquals(2, result.perSetDeltas.size)
        // Working set #1 is 80x10 vs 80x10 -> SAME; Working set #2 is 80x9 vs 80x8 -> UP
        assertEquals(ProgressTrend.SAME, result.perSetDeltas[0].trend)
        assertEquals(ProgressTrend.UP, result.perSetDeltas[1].trend)
        assertEquals(1, result.perSetDeltas[1].repsDelta)
        assertEquals("+80 кг объём", result.primaryBadgeText)
    }

    @Test
    fun `heavier weight with lower total volume returns MIXED`() {
        val prev = listOf(
            SetData(weightKg = 80.0, reps = 12),
            SetData(weightKg = 80.0, reps = 12),
            SetData(weightKg = 80.0, reps = 12)
        ) // vol = 2880, max = 80
        val cur = listOf(
            SetData(weightKg = 90.0, reps = 6),
            SetData(weightKg = 90.0, reps = 6),
            SetData(weightKg = 90.0, reps = 6)
        ) // vol = 1620, max = 90

        val result = ExerciseComparisonCalculator.compareExercise(cur, prev)

        assertEquals(ProgressTrend.MIXED, result.trend)
        assertEquals(10.0, result.maxWeightDelta!!, 0.01)
        assertTrue(result.volumeDelta!! < 0)
    }

    @Test
    fun `lower weight and lower volume returns DOWN`() {
        val prev = listOf(
            SetData(weightKg = 60.0, reps = 10),
            SetData(weightKg = 60.0, reps = 10)
        )
        val cur = listOf(
            SetData(weightKg = 55.0, reps = 10),
            SetData(weightKg = 55.0, reps = 9)
        )

        val result = ExerciseComparisonCalculator.compareExercise(cur, prev)

        assertEquals(ProgressTrend.DOWN, result.trend)
        assertEquals("-5 кг макс", result.primaryBadgeText)
    }

    @Test
    fun `identical working sets return SAME`() {
        val prev = listOf(SetData(weightKg = 70.0, reps = 8))
        val cur = listOf(SetData(weightKg = 70.0, reps = 8))

        val result = ExerciseComparisonCalculator.compareExercise(cur, prev)

        assertEquals(ProgressTrend.SAME, result.trend)
        assertEquals("Без изменений", result.primaryBadgeText)
        assertNull(result.secondaryBadgeText)
    }

    @Test
    fun `bodyweight exercise compares total and best reps`() {
        val prev = listOf(
            SetData(weightKg = null, reps = 10),
            SetData(weightKg = null, reps = 9),
            SetData(weightKg = null, reps = 8)
        )
        val cur = listOf(
            SetData(weightKg = null, reps = 11),
            SetData(weightKg = null, reps = 10),
            SetData(weightKg = null, reps = 9)
        )

        val result = ExerciseComparisonCalculator.compareExercise(cur, prev)

        assertTrue(result.isBodyweight)
        assertEquals(ProgressTrend.UP, result.trend)
        assertEquals(3, result.totalRepsDelta)
        assertEquals(1, result.bestRepsDelta)
        assertEquals("+3 повт", result.primaryBadgeText)
        assertEquals("+1 макс", result.secondaryBadgeText)
    }

    @Test
    fun `empty current sets with previous sets returns PENDING`() {
        val prev = listOf(SetData(weightKg = 100.0, reps = 5))
        val result = ExerciseComparisonCalculator.compareExercise(emptyList(), prev)

        assertEquals(ProgressTrend.PENDING, result.trend)
        assertEquals(1, result.previousWorkingSets.size)
        assertEquals("Ждёт подходов", result.primaryBadgeText)
    }

    @Test
    fun `first time recording sets returns NO_PREVIOUS`() {
        val cur = listOf(SetData(weightKg = 50.0, reps = 12))
        val result = ExerciseComparisonCalculator.compareExercise(cur, emptyList())

        assertEquals(ProgressTrend.NO_PREVIOUS, result.trend)
        assertEquals("Первая запись", result.primaryBadgeText)
    }

    @Test
    fun `parseWeightInput handles comma dot bounds and invalid strings`() {
        assertEquals(82.5, Formatters.parseWeightInput("82,5")!!, 0.001)
        assertEquals(82.5, Formatters.parseWeightInput(" 82.5 ")!!, 0.001)
        assertEquals(2000.0, Formatters.parseWeightInput("2000")!!, 0.001)
        assertNull(Formatters.parseWeightInput(""))
        assertNull(Formatters.parseWeightInput("0"))
        assertNull(Formatters.parseWeightInput("-10"))
        assertNull(Formatters.parseWeightInput("2000.5"))
        assertNull(Formatters.parseWeightInput("80.5.1"))
        assertNull(Formatters.parseWeightInput("abc"))
        assertNull(Formatters.parseWeightInput("NaN"))
        assertNull(Formatters.parseWeightInput("Infinity"))
    }

    @Test
    fun `sanitizeWeightInput filters invalid characters and extra separators`() {
        assertEquals("82,5", Formatters.sanitizeWeightInput("82,5abc"))
        assertEquals("82.51", Formatters.sanitizeWeightInput("82.5.1"))
        assertEquals("123456", Formatters.sanitizeWeightInput("1234567"))
    }

    @Test
    fun `formatShortDate formats millis into non-empty Russian date`() {
        val formatted = Formatters.formatShortDate(1733904000000L)
        assertTrue(formatted.isNotBlank())
    }

    @Test
    fun `dynamic drop set formats weighted mixed and bodyweight stages`() {
        val weighted = SetData(
            weightKg = 50.0,
            reps = 8,
            extraSegments = listOf(SetSegment(45.0, 2))
        )
        assertEquals("50×8 + 45×2", Formatters.formatSetShort(weighted))
        assertEquals(490.0, weighted.volume, 0.01)
        assertEquals(10, weighted.totalReps)
        assertEquals(50.0, weighted.maxWeightKg!!, 0.01)

        val mixedDrop = SetData(
            weightKg = 10.0,
            reps = 8,
            extraSegments = listOf(SetSegment(null, 4))
        )
        assertEquals("10×8 + б/в×4", Formatters.formatSetShort(mixedDrop))

        val bwDrop = SetData(
            weightKg = null,
            reps = 8,
            extraSegments = listOf(SetSegment(null, 4))
        )
        assertEquals("8 + 4 повт", Formatters.formatSetShort(bwDrop))
    }

    @Test
    fun `dynamic drop sets compare tonnage and max weight accurately`() {
        val prev = listOf(
            SetData(weightKg = 50.0, reps = 8, extraSegments = listOf(SetSegment(45.0, 2))) // 490
        )
        val curUp = listOf(
            SetData(weightKg = 50.0, reps = 9, extraSegments = listOf(SetSegment(45.0, 3))) // 585
        )
        val upResult = ExerciseComparisonCalculator.compareExercise(curUp, prev)
        assertEquals(ProgressTrend.UP, upResult.trend)
        assertEquals(95.0, upResult.volumeDelta!!, 0.01)
        assertEquals(95.0, upResult.perSetDeltas[0].volumeDelta!!, 0.01)

        val curDown = listOf(
            SetData(weightKg = 50.0, reps = 6, extraSegments = listOf(SetSegment(40.0, 2))) // 380
        )
        val downResult = ExerciseComparisonCalculator.compareExercise(curDown, prev)
        assertEquals(ProgressTrend.DOWN, downResult.trend)
        assertEquals(-110.0, downResult.volumeDelta!!, 0.01)
    }

    @Test
    fun `dynamic bodyweight set and warmup dynamic set behave properly`() {
        val prev = listOf(
            SetData(weightKg = null, reps = 8, extraSegments = listOf(SetSegment(null, 3))) // 11 reps
        )
        val cur = listOf(
            SetData(weightKg = null, reps = 5, isWarmup = true, extraSegments = listOf(SetSegment(null, 5))),
            SetData(weightKg = null, reps = 8, extraSegments = listOf(SetSegment(null, 5))) // 13 reps
        )
        val result = ExerciseComparisonCalculator.compareExercise(cur, prev)
        assertTrue(result.isBodyweight)
        assertEquals(ProgressTrend.UP, result.trend)
        assertEquals(2, result.totalRepsDelta)
        assertEquals(1, result.perSetDeltas.size)
        assertEquals(2, result.perSetDeltas[0].repsDelta)
    }

    @Test
    fun `block and week summaries aggregate correctly`() {
        val c1 = ExerciseComparisonCalculator.compareExercise(
            currentSets = listOf(SetData(weightKg = 85.0, reps = 10)),
            previousSets = listOf(SetData(weightKg = 80.0, reps = 10))
        )
        val c2 = ExerciseComparisonCalculator.compareExercise(
            currentSets = listOf(SetData(weightKg = 40.0, reps = 8)),
            previousSets = listOf(SetData(weightKg = 45.0, reps = 8))
        )

        val block = ExerciseComparisonCalculator.summarizeBlock(listOf(c1, c2), workingSetsCount = 2)
        assertEquals(1170.0, block.totalVolume, 0.01)
        assertNotNull(block.volumeDelta)
        assertEquals(10.0, block.volumeDelta!!, 0.01)
        assertEquals(1, block.upCount)
        assertEquals(1, block.downCount)

        val week = ExerciseComparisonCalculator.summarizeWeek(listOf(block))
        assertEquals(1170.0, week.totalVolume, 0.01)
        assertEquals(2, week.totalWorkingSets)
        assertEquals(1, week.upCount)
        assertEquals(1, week.downCount)
    }
}
