package com.artem.podhody.data.repository

import com.artem.podhody.data.dao.HistorySetRow
import com.artem.podhody.data.dao.PreviousWeekSetRow
import com.artem.podhody.data.dao.WorkoutDao
import com.artem.podhody.data.entity.ExerciseEntity
import com.artem.podhody.data.entity.SetEntryEntity
import com.artem.podhody.data.entity.WeekEntity
import com.artem.podhody.data.entity.WorkoutBlockEntity
import com.artem.podhody.data.entity.normalizeExerciseName
import com.artem.podhody.data.prefs.UserPreferences
import com.artem.podhody.domain.SetSegmentCodec
import com.artem.podhody.domain.model.SetSegment
import kotlinx.coroutines.flow.Flow

class WorkoutRepository(
    private val dao: WorkoutDao,
    private val prefs: UserPreferences
) {
    val isDarkTheme: Flow<Boolean> = prefs.isDarkTheme

    suspend fun setDarkTheme(isDark: Boolean) = prefs.setDarkTheme(isDark)

    fun observeAllWeeks(): Flow<List<WeekEntity>> = dao.observeAllWeeks()

    fun observeBlocksForWeek(weekId: Long): Flow<List<WorkoutBlockEntity>> =
        dao.observeBlocksForWeek(weekId)

    fun observeExercisesForWeek(weekId: Long): Flow<List<ExerciseEntity>> =
        dao.observeExercisesForWeek(weekId)

    fun observeSetsForWeek(weekId: Long): Flow<List<SetEntryEntity>> =
        dao.observeSetsForWeek(weekId)

    fun observeSetsBeforeWeek(weekNumber: Int): Flow<List<PreviousWeekSetRow>> =
        dao.observeSetsBeforeWeek(weekNumber)

    fun observeDistinctExerciseNames(): Flow<List<String>> =
        dao.observeDistinctExerciseNames()

    fun observeExerciseHistory(canonicalKey: String): Flow<List<HistorySetRow>> =
        dao.observeExerciseHistory(canonicalKey)

    suspend fun ensureInitialWeek(): Long = dao.ensureInitialWeek()

    suspend fun createNextWeekFrom(sourceWeekId: Long): Long =
        dao.createNextWeekFrom(sourceWeekId)

    suspend fun createBlankWeek(): Long {
        val nextNum = dao.getMaxWeekNumber() + 1
        return dao.insertWeek(
            WeekEntity(
                weekNumber = nextNum,
                title = "Неделя $nextNum",
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun renameWeek(weekId: Long, newTitle: String) {
        val week = dao.getWeekById(weekId) ?: return
        val trimmed = newTitle.trim()
        if (trimmed.isNotEmpty()) {
            dao.updateWeek(week.copy(title = trimmed))
        }
    }

    suspend fun deleteWeek(weekId: Long) {
        dao.deleteWeekById(weekId)
        dao.ensureInitialWeek()
    }

    suspend fun addBlock(weekId: Long, title: String, colorIndex: Int): Long {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return -1L
        val nextSort = dao.getMaxBlockSortOrder(weekId) + 1
        return dao.insertBlock(
            WorkoutBlockEntity(
                weekId = weekId,
                title = trimmed,
                colorIndex = colorIndex,
                sortOrder = nextSort
            )
        )
    }

    suspend fun updateBlock(blockId: Long, title: String, colorIndex: Int) {
        val existing = dao.getBlockById(blockId) ?: return
        val trimmed = title.trim()
        if (trimmed.isNotEmpty()) {
            dao.updateBlock(existing.copy(title = trimmed, colorIndex = colorIndex))
        }
    }

    suspend fun setBlockCollapsed(blockId: Long, collapsed: Boolean) =
        dao.setBlockCollapsed(blockId, collapsed)

    suspend fun swapBlockOrder(blockId: Long, moveUp: Boolean) =
        dao.swapBlockOrder(blockId, moveUp)

    suspend fun deleteBlock(blockId: Long) =
        dao.deleteBlockById(blockId)

    suspend fun addExercise(blockId: Long, name: String): Long {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return -1L
        val nextSort = dao.getMaxExerciseSortOrder(blockId) + 1
        return dao.insertExercise(
            ExerciseEntity(
                blockId = blockId,
                canonicalKey = normalizeExerciseName(trimmed),
                name = trimmed,
                sortOrder = nextSort
            )
        )
    }

    suspend fun renameExercise(exerciseId: Long, newName: String) {
        val existing = dao.getExerciseById(exerciseId) ?: return
        val trimmed = newName.trim()
        if (trimmed.isNotEmpty()) {
            dao.updateExercise(
                existing.copy(
                    name = trimmed,
                    canonicalKey = normalizeExerciseName(trimmed)
                )
            )
        }
    }

    suspend fun deleteExercise(exerciseId: Long) =
        dao.deleteExerciseById(exerciseId)

    suspend fun addSet(
        exerciseId: Long,
        weightKg: Double?,
        reps: Int,
        isWarmup: Boolean,
        extraSegments: List<SetSegment> = emptyList()
    ): Long {
        val nextOrder = dao.getMaxSetOrder(exerciseId) + 1
        return dao.insertSet(
            SetEntryEntity(
                exerciseId = exerciseId,
                setOrder = nextOrder,
                weightKg = weightKg,
                reps = reps.coerceAtLeast(1),
                isWarmup = isWarmup,
                extraSegments = SetSegmentCodec.encode(extraSegments)
            )
        )
    }

    suspend fun updateSet(
        setId: Long,
        weightKg: Double?,
        reps: Int,
        isWarmup: Boolean,
        extraSegments: List<SetSegment> = emptyList()
    ) {
        val existing = dao.getSetById(setId) ?: return
        dao.updateSet(
            existing.copy(
                weightKg = weightKg,
                reps = reps.coerceAtLeast(1),
                isWarmup = isWarmup,
                extraSegments = SetSegmentCodec.encode(extraSegments)
            )
        )
    }

    suspend fun deleteSet(setId: Long) =
        dao.deleteSetById(setId)

    suspend fun seedSampleProgram(): Long =
        dao.seedSampleProgram()
}
