package com.artem.podhody.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.artem.podhody.data.entity.ExerciseEntity
import com.artem.podhody.data.entity.SetEntryEntity
import com.artem.podhody.data.entity.WeekEntity
import com.artem.podhody.data.entity.WorkoutBlockEntity
import com.artem.podhody.data.entity.normalizeExerciseName
import kotlinx.coroutines.flow.Flow

data class PreviousWeekSetRow(
    val weekId: Long,
    val weekNumber: Int,
    val canonicalKey: String,
    val exerciseId: Long,
    val setId: Long,
    val setOrder: Int,
    val weightKg: Double?,
    val reps: Int,
    val isWarmup: Boolean,
    val extraSegments: String
)

data class HistorySetRow(
    val weekId: Long,
    val weekNumber: Int,
    val weekTitle: String,
    val createdAtMillis: Long,
    val exerciseId: Long,
    val setId: Long,
    val setOrder: Int,
    val weightKg: Double?,
    val reps: Int,
    val isWarmup: Boolean,
    val extraSegments: String
)

@Dao
interface WorkoutDao {

    @Query("SELECT * FROM weeks ORDER BY weekNumber DESC")
    fun observeAllWeeks(): Flow<List<WeekEntity>>

    @Query("SELECT * FROM weeks ORDER BY weekNumber ASC")
    suspend fun getAllWeeks(): List<WeekEntity>

    @Query("SELECT * FROM weeks WHERE id = :weekId LIMIT 1")
    suspend fun getWeekById(weekId: Long): WeekEntity?

    @Query("SELECT COUNT(*) FROM weeks")
    suspend fun getWeekCount(): Int

    @Query("SELECT COALESCE(MAX(weekNumber), 0) FROM weeks")
    suspend fun getMaxWeekNumber(): Int

    @Query("SELECT * FROM workout_blocks WHERE weekId = :weekId ORDER BY sortOrder ASC, id ASC")
    fun observeBlocksForWeek(weekId: Long): Flow<List<WorkoutBlockEntity>>

    @Query("SELECT * FROM workout_blocks WHERE weekId = :weekId ORDER BY sortOrder ASC, id ASC")
    suspend fun getBlocksForWeek(weekId: Long): List<WorkoutBlockEntity>

    @Query(
        """
        SELECT e.* FROM exercises e
        INNER JOIN workout_blocks b ON e.blockId = b.id
        WHERE b.weekId = :weekId
        ORDER BY b.sortOrder ASC, e.sortOrder ASC, e.id ASC
        """
    )
    fun observeExercisesForWeek(weekId: Long): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises WHERE blockId = :blockId ORDER BY sortOrder ASC, id ASC")
    suspend fun getExercisesForBlock(blockId: Long): List<ExerciseEntity>

    @Query(
        """
        SELECT s.* FROM set_entries s
        INNER JOIN exercises e ON s.exerciseId = e.id
        INNER JOIN workout_blocks b ON e.blockId = b.id
        WHERE b.weekId = :weekId
        ORDER BY s.setOrder ASC, s.id ASC
        """
    )
    fun observeSetsForWeek(weekId: Long): Flow<List<SetEntryEntity>>

    @Query("SELECT * FROM set_entries WHERE exerciseId = :exerciseId ORDER BY setOrder ASC, id ASC")
    suspend fun getSetsForExercise(exerciseId: Long): List<SetEntryEntity>

    @Query("SELECT DISTINCT name FROM exercises ORDER BY id DESC")
    fun observeDistinctExerciseNames(): Flow<List<String>>

    @Query(
        """
        SELECT w.id AS weekId, w.weekNumber AS weekNumber, e.canonicalKey AS canonicalKey,
               e.id AS exerciseId, s.id AS setId, s.setOrder AS setOrder,
               s.weightKg AS weightKg, s.reps AS reps, s.isWarmup AS isWarmup,
               s.extraSegments AS extraSegments
        FROM set_entries s
        INNER JOIN exercises e ON s.exerciseId = e.id
        INNER JOIN workout_blocks b ON e.blockId = b.id
        INNER JOIN weeks w ON b.weekId = w.id
        WHERE w.weekNumber < :currentWeekNumber
        ORDER BY w.weekNumber DESC, s.setOrder ASC, s.id ASC
        """
    )
    fun observeSetsBeforeWeek(currentWeekNumber: Int): Flow<List<PreviousWeekSetRow>>

    @Query(
        """
        SELECT w.id AS weekId, w.weekNumber AS weekNumber, w.title AS weekTitle,
               w.createdAtMillis AS createdAtMillis, e.id AS exerciseId,
               s.id AS setId, s.setOrder AS setOrder,
               s.weightKg AS weightKg, s.reps AS reps, s.isWarmup AS isWarmup,
               s.extraSegments AS extraSegments
        FROM set_entries s
        INNER JOIN exercises e ON s.exerciseId = e.id
        INNER JOIN workout_blocks b ON e.blockId = b.id
        INNER JOIN weeks w ON b.weekId = w.id
        WHERE e.canonicalKey = :canonicalKey
        ORDER BY w.weekNumber ASC, s.setOrder ASC, s.id ASC
        """
    )
    fun observeExerciseHistory(canonicalKey: String): Flow<List<HistorySetRow>>

    @Insert
    suspend fun insertWeek(week: WeekEntity): Long

    @Update
    suspend fun updateWeek(week: WeekEntity)

    @Query("DELETE FROM weeks WHERE id = :weekId")
    suspend fun deleteWeekById(weekId: Long)

    @Insert
    suspend fun insertBlock(block: WorkoutBlockEntity): Long

    @Update
    suspend fun updateBlock(block: WorkoutBlockEntity)

    @Query("SELECT * FROM workout_blocks WHERE id = :blockId LIMIT 1")
    suspend fun getBlockById(blockId: Long): WorkoutBlockEntity?

    @Query("DELETE FROM workout_blocks WHERE id = :blockId")
    suspend fun deleteBlockById(blockId: Long)

    @Query("UPDATE workout_blocks SET isCollapsed = :collapsed WHERE id = :blockId")
    suspend fun setBlockCollapsed(blockId: Long, collapsed: Boolean)

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM workout_blocks WHERE weekId = :weekId")
    suspend fun getMaxBlockSortOrder(weekId: Long): Int

    @Insert
    suspend fun insertExercise(exercise: ExerciseEntity): Long

    @Update
    suspend fun updateExercise(exercise: ExerciseEntity)

    @Query("SELECT * FROM exercises WHERE id = :exerciseId LIMIT 1")
    suspend fun getExerciseById(exerciseId: Long): ExerciseEntity?

    @Query("DELETE FROM exercises WHERE id = :exerciseId")
    suspend fun deleteExerciseById(exerciseId: Long)

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM exercises WHERE blockId = :blockId")
    suspend fun getMaxExerciseSortOrder(blockId: Long): Int

    @Insert
    suspend fun insertSet(setEntry: SetEntryEntity): Long

    @Update
    suspend fun updateSet(setEntry: SetEntryEntity)

    @Query("SELECT * FROM set_entries WHERE id = :setId LIMIT 1")
    suspend fun getSetById(setId: Long): SetEntryEntity?

    @Query("DELETE FROM set_entries WHERE id = :setId")
    suspend fun deleteSetById(setId: Long)

    @Query("SELECT COALESCE(MAX(setOrder), -1) FROM set_entries WHERE exerciseId = :exerciseId")
    suspend fun getMaxSetOrder(exerciseId: Long): Int

    @Transaction
    suspend fun ensureInitialWeek(): Long {
        if (getWeekCount() == 0) {
            return insertWeek(
                WeekEntity(
                    weekNumber = 1,
                    title = "Неделя 1",
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        }
        return -1L
    }

    @Transaction
    suspend fun swapBlockOrder(blockId: Long, moveUp: Boolean) {
        val current = getBlockById(blockId) ?: return
        val siblings = getBlocksForWeek(current.weekId).toMutableList()
        val index = siblings.indexOfFirst { it.id == blockId }
        if (index == -1) return
        val targetIndex = if (moveUp) index - 1 else index + 1
        if (targetIndex !in siblings.indices) return
        val tmp = siblings[index]
        siblings[index] = siblings[targetIndex]
        siblings[targetIndex] = tmp
        siblings.forEachIndexed { idx, block ->
            if (block.sortOrder != idx) {
                updateBlock(block.copy(sortOrder = idx))
            }
        }
    }

    @Transaction
    suspend fun createNextWeekFrom(sourceWeekId: Long): Long {
        val nextNumber = getMaxWeekNumber() + 1
        val newWeekId = insertWeek(
            WeekEntity(
                weekNumber = nextNumber,
                title = "Неделя $nextNumber",
                createdAtMillis = System.currentTimeMillis()
            )
        )
        val sourceBlocks = getBlocksForWeek(sourceWeekId)
        sourceBlocks.forEachIndexed { bIndex, block ->
            val newBlockId = insertBlock(
                WorkoutBlockEntity(
                    weekId = newWeekId,
                    title = block.title,
                    colorIndex = block.colorIndex,
                    sortOrder = bIndex,
                    isCollapsed = false
                )
            )
            val sourceExercises = getExercisesForBlock(block.id)
            sourceExercises.forEachIndexed { eIndex, ex ->
                insertExercise(
                    ExerciseEntity(
                        blockId = newBlockId,
                        canonicalKey = ex.canonicalKey,
                        name = ex.name,
                        sortOrder = eIndex
                    )
                )
            }
        }
        return newWeekId
    }

    @Transaction
    suspend fun seedSampleProgram(): Long {
        val allWeeks = getAllWeeks()
        val now = System.currentTimeMillis()
        val oneWeekMillis = 7L * 24L * 60L * 60L * 1000L

        val (w1Id, w2Id) = if (allWeeks.size == 1 && getBlocksForWeek(allWeeks[0].id).isEmpty()) {
            val onlyWeek = allWeeks[0]
            updateWeek(onlyWeek.copy(createdAtMillis = now - oneWeekMillis))
            val w2Num = onlyWeek.weekNumber + 1
            val createdW2 = insertWeek(
                WeekEntity(
                    weekNumber = w2Num,
                    title = "Неделя $w2Num",
                    createdAtMillis = now
                )
            )
            onlyWeek.id to createdW2
        } else {
            val existingMax = getMaxWeekNumber()
            val week1Number = existingMax + 1
            val week2Number = week1Number + 1
            val createdW1 = insertWeek(
                WeekEntity(
                    weekNumber = week1Number,
                    title = "Неделя $week1Number",
                    createdAtMillis = now - oneWeekMillis
                )
            )
            val createdW2 = insertWeek(
                WeekEntity(
                    weekNumber = week2Number,
                    title = "Неделя $week2Number",
                    createdAtMillis = now
                )
            )
            createdW1 to createdW2
        }

        data class SampleSet(
            val weight: Double?,
            val reps: Int,
            val warmup: Boolean = false,
            val extraSegments: String = ""
        )
        data class SampleExercise(
            val name: String,
            val w1Sets: List<SampleSet>,
            val w2Sets: List<SampleSet>
        )
        data class SampleBlock(
            val title: String,
            val colorIndex: Int,
            val exercises: List<SampleExercise>
        )

        val blocks = listOf(
            SampleBlock(
                title = "День 1 · Грудь и трицепс",
                colorIndex = 0,
                exercises = listOf(
                    SampleExercise(
                        name = "Жим штанги лёжа",
                        w1Sets = listOf(
                            SampleSet(50.0, 12, warmup = true),
                            SampleSet(80.0, 10),
                            SampleSet(80.0, 9),
                            SampleSet(80.0, 8)
                        ),
                        w2Sets = listOf(
                            SampleSet(50.0, 12, warmup = true),
                            SampleSet(82.5, 10),
                            SampleSet(82.5, 9),
                            SampleSet(82.5, 8)
                        )
                    ),
                    SampleExercise(
                        name = "Жим гантелей на наклонной",
                        w1Sets = listOf(
                            SampleSet(26.0, 10),
                            SampleSet(26.0, 10),
                            SampleSet(26.0, 9, extraSegments = "20:3")
                        ),
                        w2Sets = listOf(
                            SampleSet(28.0, 10),
                            SampleSet(28.0, 9),
                            SampleSet(26.0, 10, extraSegments = "20:4")
                        )
                    ),
                    SampleExercise(
                        name = "Французский жим на блоке",
                        w1Sets = listOf(
                            SampleSet(30.0, 12),
                            SampleSet(30.0, 12),
                            SampleSet(30.0, 11)
                        ),
                        w2Sets = listOf(
                            SampleSet(30.0, 12),
                            SampleSet(30.0, 11),
                            SampleSet(25.0, 12)
                        )
                    )
                )
            ),
            SampleBlock(
                title = "День 2 · Спина и бицепс",
                colorIndex = 2,
                exercises = listOf(
                    SampleExercise(
                        name = "Подтягивания",
                        w1Sets = listOf(
                            SampleSet(null, 10),
                            SampleSet(null, 9),
                            SampleSet(null, 8)
                        ),
                        w2Sets = listOf(
                            SampleSet(null, 11),
                            SampleSet(null, 10),
                            SampleSet(null, 9)
                        )
                    ),
                    SampleExercise(
                        name = "Тяга верхнего блока",
                        w1Sets = listOf(
                            SampleSet(55.0, 12),
                            SampleSet(60.0, 10),
                            SampleSet(60.0, 10)
                        ),
                        w2Sets = emptyList()
                    ),
                    SampleExercise(
                        name = "Подъём штанги на бицепс",
                        w1Sets = listOf(
                            SampleSet(30.0, 12),
                            SampleSet(35.0, 10),
                            SampleSet(35.0, 9)
                        ),
                        w2Sets = emptyList()
                    )
                )
            ),
            SampleBlock(
                title = "День 3 · Ноги и плечи",
                colorIndex = 4,
                exercises = listOf(
                    SampleExercise(
                        name = "Приседания со штангой",
                        w1Sets = listOf(
                            SampleSet(60.0, 10, warmup = true),
                            SampleSet(90.0, 8),
                            SampleSet(90.0, 8),
                            SampleSet(90.0, 7)
                        ),
                        w2Sets = emptyList()
                    ),
                    SampleExercise(
                        name = "Жим гантелей сидя",
                        w1Sets = listOf(
                            SampleSet(20.0, 10),
                            SampleSet(20.0, 10),
                            SampleSet(20.0, 9)
                        ),
                        w2Sets = emptyList()
                    )
                )
            )
        )

        blocks.forEachIndexed { bIdx, b ->
            val b1Id = insertBlock(WorkoutBlockEntity(weekId = w1Id, title = b.title, colorIndex = b.colorIndex, sortOrder = bIdx))
            val b2Id = insertBlock(WorkoutBlockEntity(weekId = w2Id, title = b.title, colorIndex = b.colorIndex, sortOrder = bIdx))
            b.exercises.forEachIndexed { eIdx, ex ->
                val key = normalizeExerciseName(ex.name)
                val e1Id = insertExercise(ExerciseEntity(blockId = b1Id, canonicalKey = key, name = ex.name, sortOrder = eIdx))
                val e2Id = insertExercise(ExerciseEntity(blockId = b2Id, canonicalKey = key, name = ex.name, sortOrder = eIdx))

                ex.w1Sets.forEachIndexed { sIdx, s ->
                    insertSet(
                        SetEntryEntity(
                            exerciseId = e1Id,
                            setOrder = sIdx,
                            weightKg = s.weight,
                            reps = s.reps,
                            isWarmup = s.warmup,
                            extraSegments = s.extraSegments
                        )
                    )
                }
                ex.w2Sets.forEachIndexed { sIdx, s ->
                    insertSet(
                        SetEntryEntity(
                            exerciseId = e2Id,
                            setOrder = sIdx,
                            weightKg = s.weight,
                            reps = s.reps,
                            isWarmup = s.warmup,
                            extraSegments = s.extraSegments
                        )
                    )
                }
            }
        }
        return w2Id
    }
}
