package com.artem.podhody.ui.viewmodel

import android.app.Application
import android.os.SystemClock
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.artem.podhody.data.dao.PreviousWeekSetRow
import com.artem.podhody.data.db.AppDatabase
import com.artem.podhody.data.entity.WeekEntity
import com.artem.podhody.data.prefs.UserPreferences
import com.artem.podhody.data.repository.WorkoutRepository
import com.artem.podhody.domain.ExerciseComparisonCalculator
import com.artem.podhody.domain.Formatters
import com.artem.podhody.domain.SetSegmentCodec
import com.artem.podhody.domain.model.BlockComparisonSummary
import com.artem.podhody.domain.model.ExerciseComparison
import com.artem.podhody.domain.model.ExerciseHistoryPoint
import com.artem.podhody.domain.model.SetData
import com.artem.podhody.domain.model.SetSegment
import com.artem.podhody.domain.model.WeekComparisonSummary
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class SetChipModel(
    val set: SetData,
    val label: String,
    val isWarmup: Boolean,
    val isDynamic: Boolean
)

@Immutable
data class ExerciseUiItem(
    val id: Long,
    val blockId: Long,
    val canonicalKey: String,
    val name: String,
    val sortOrder: Int,
    val sets: List<SetData>,
    val chips: List<SetChipModel>,
    val previousSetsText: String,
    val comparison: ExerciseComparison
)

@Immutable
data class BlockUiItem(
    val id: Long,
    val weekId: Long,
    val title: String,
    val colorIndex: Int,
    val sortOrder: Int,
    val isCollapsed: Boolean,
    val exercises: List<ExerciseUiItem>,
    val summary: BlockComparisonSummary
)

@Immutable
sealed interface SheetListItem {
    val key: String
    val contentType: String

    @Immutable
    data class BlockHeader(
        val block: BlockUiItem,
        val canMoveUp: Boolean,
        val canMoveDown: Boolean,
        val isFirstBlock: Boolean
    ) : SheetListItem {
        override val key: String = "bh_${block.id}"
        override val contentType: String = "block_header"
    }

    @Immutable
    data class BlockEmpty(
        val blockId: Long,
        val colorIndex: Int
    ) : SheetListItem {
        override val key: String = "be_$blockId"
        override val contentType: String = "block_empty"
    }

    @Immutable
    data class ExerciseRow(
        val blockId: Long,
        val colorIndex: Int,
        val exercise: ExerciseUiItem
    ) : SheetListItem {
        override val key: String = "ex_${exercise.id}"
        override val contentType: String = "exercise"
    }

    @Immutable
    data class BlockFooter(
        val blockId: Long,
        val colorIndex: Int
    ) : SheetListItem {
        override val key: String = "bf_$blockId"
        override val contentType: String = "block_footer"
    }
}

@Immutable
data class WeekSheetUiState(
    val isLoading: Boolean = true,
    val weeks: List<WeekEntity> = emptyList(),
    val currentWeek: WeekEntity? = null,
    val blocks: List<BlockUiItem> = emptyList(),
    val flatItems: List<SheetListItem> = emptyList(),
    val weekSummary: WeekComparisonSummary = WeekComparisonSummary(
        totalVolume = 0.0,
        volumeDelta = null,
        totalWorkingSets = 0,
        upCount = 0,
        mixedCount = 0,
        sameCount = 0,
        downCount = 0
    ),
    val exerciseNameSuggestions: List<String> = emptyList(),
    val isDarkTheme: Boolean = true
)

@Immutable
data class RestTimerState(
    val isExpanded: Boolean = false,
    val isRunning: Boolean = false,
    val totalSeconds: Int = 90,
    val remainingSeconds: Int = 90,
    val completedPulseId: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: WorkoutRepository

    private val selectedWeekId = MutableStateFlow<Long?>(null)
    private val _timerState = MutableStateFlow(RestTimerState())
    val timerState: StateFlow<RestTimerState> = _timerState.asStateFlow()

    private val isCreatingWeek = AtomicBoolean(false)
    private val isSeedingSample = AtomicBoolean(false)

    private var timerJob: Job? = null
    private var timerDeadlineMs: Long = 0L

    val uiState: StateFlow<WeekSheetUiState>

    init {
        val db = AppDatabase.getInstance(application)
        val prefs = UserPreferences(application)
        repository = WorkoutRepository(db.workoutDao(), prefs)

        viewModelScope.launch {
            repository.ensureInitialWeek()
        }

        val weeksFlow = repository.observeAllWeeks().distinctUntilChanged()
        val distinctNamesFlow = repository.observeDistinctExerciseNames().distinctUntilChanged()
        val darkThemeFlow = repository.isDarkTheme.distinctUntilChanged()

        val activeWeekFlow = combine(weeksFlow, selectedWeekId) { weeks, selId ->
            if (weeks.isEmpty()) null
            else weeks.firstOrNull { it.id == selId } ?: weeks.first()
        }.distinctUntilChanged()

        val weekContentFlow = activeWeekFlow.flatMapLatest { week ->
            if (week == null) {
                flowOf(WeekContentBundle(null, emptyList(), emptyList(), emptyList(), emptyList()))
            } else {
                combine(
                    repository.observeBlocksForWeek(week.id).distinctUntilChanged(),
                    repository.observeExercisesForWeek(week.id).distinctUntilChanged(),
                    repository.observeSetsForWeek(week.id).distinctUntilChanged(),
                    repository.observeSetsBeforeWeek(week.weekNumber).distinctUntilChanged()
                ) { blocks, exercises, sets, prevRows ->
                    WeekContentBundle(week, blocks, exercises, sets, prevRows)
                }
            }
        }

        uiState = combine(
            weeksFlow,
            weekContentFlow,
            distinctNamesFlow,
            darkThemeFlow
        ) { weeks, bundle, distinctNames, isDark ->
            buildUiState(weeks, bundle, distinctNames, isDark)
        }
            .flowOn(Dispatchers.Default)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = WeekSheetUiState(isLoading = true)
            )
    }

    private fun buildUiState(
        weeks: List<WeekEntity>,
        bundle: WeekContentBundle,
        distinctNames: List<String>,
        isDark: Boolean
    ): WeekSheetUiState {
        val currentWeek = bundle.week
        val setsByExercise = bundle.sets.groupBy { it.exerciseId }
        val exercisesByBlock = bundle.exercises.groupBy { it.blockId }

        val prevSetsByKey = resolvePreviousWorkingSets(bundle.previousRows)

        val blockUiItems = bundle.blocks.map { block ->
            val blockExercises = exercisesByBlock[block.id].orEmpty()
            var blockWorkingSetCount = 0

            val exerciseItems = blockExercises.map { ex ->
                val currentSets = setsByExercise[ex.id].orEmpty().map { s ->
                    SetData(
                        id = s.id,
                        order = s.setOrder,
                        weightKg = s.weightKg,
                        reps = s.reps,
                        isWarmup = s.isWarmup,
                        extraSegments = SetSegmentCodec.decode(s.extraSegments)
                    )
                }
                blockWorkingSetCount += currentSets.count { !it.isWarmup && it.reps > 0 }
                val previousSets = prevSetsByKey[ex.canonicalKey].orEmpty()
                val comparison = ExerciseComparisonCalculator.compareExercise(
                    currentSets = currentSets,
                    previousSets = previousSets
                )

                var workingNum = 0
                val chips = currentSets.map { set ->
                    val label = if (set.isWarmup) {
                        "Р ${Formatters.formatSetShort(set)}"
                    } else {
                        workingNum += 1
                        "$workingNum: ${Formatters.formatSetShort(set)}"
                    }
                    SetChipModel(
                        set = set,
                        label = label,
                        isWarmup = set.isWarmup,
                        isDynamic = set.isDynamic
                    )
                }

                val previousSetsText = if (comparison.previousWorkingSets.isNotEmpty()) {
                    "Прошлая: ${Formatters.formatPreviousSetsLine(comparison.previousWorkingSets)}"
                } else ""

                ExerciseUiItem(
                    id = ex.id,
                    blockId = ex.blockId,
                    canonicalKey = ex.canonicalKey,
                    name = ex.name,
                    sortOrder = ex.sortOrder,
                    sets = currentSets,
                    chips = chips,
                    previousSetsText = previousSetsText,
                    comparison = comparison
                )
            }

            val summary = ExerciseComparisonCalculator.summarizeBlock(
                comparisons = exerciseItems.map { it.comparison },
                workingSetsCount = blockWorkingSetCount
            )

            BlockUiItem(
                id = block.id,
                weekId = block.weekId,
                title = block.title,
                colorIndex = block.colorIndex,
                sortOrder = block.sortOrder,
                isCollapsed = block.isCollapsed,
                exercises = exerciseItems,
                summary = summary
            )
        }

        val flatItems = ArrayList<SheetListItem>(blockUiItems.size * 4)
        blockUiItems.forEachIndexed { index, block ->
            flatItems.add(
                SheetListItem.BlockHeader(
                    block = block,
                    canMoveUp = index > 0,
                    canMoveDown = index < blockUiItems.lastIndex,
                    isFirstBlock = index == 0
                )
            )
            if (!block.isCollapsed) {
                if (block.exercises.isEmpty()) {
                    flatItems.add(
                        SheetListItem.BlockEmpty(
                            blockId = block.id,
                            colorIndex = block.colorIndex
                        )
                    )
                } else {
                    block.exercises.forEach { ex ->
                        flatItems.add(
                            SheetListItem.ExerciseRow(
                                blockId = block.id,
                                colorIndex = block.colorIndex,
                                exercise = ex
                            )
                        )
                    }
                }
                flatItems.add(
                    SheetListItem.BlockFooter(
                        blockId = block.id,
                        colorIndex = block.colorIndex
                    )
                )
            }
        }

        val weekSummary = ExerciseComparisonCalculator.summarizeWeek(
            blockSummaries = blockUiItems.map { it.summary }
        )

        return WeekSheetUiState(
            isLoading = false,
            weeks = weeks,
            currentWeek = currentWeek,
            blocks = blockUiItems,
            flatItems = flatItems,
            weekSummary = weekSummary,
            exerciseNameSuggestions = distinctNames,
            isDarkTheme = isDark
        )
    }

    private fun resolvePreviousWorkingSets(
        rows: List<PreviousWeekSetRow>
    ): Map<String, List<SetData>> {
        if (rows.isEmpty()) return emptyMap()
        val result = HashMap<String, List<SetData>>()
        val byKey = rows.groupBy { it.canonicalKey }
        for ((key, keyRows) in byKey) {
            val byWeek = keyRows.groupBy { it.weekNumber }
            val latestWeekNumWithWorking = byWeek.entries
                .sortedByDescending { it.key }
                .firstOrNull { (_, weekRows) ->
                    weekRows.any { !it.isWarmup && it.reps > 0 }
                }?.key ?: continue

            val chosenRows = byWeek[latestWeekNumWithWorking].orEmpty()
            val latestExerciseId = chosenRows
                .filter { !it.isWarmup && it.reps > 0 }
                .maxOfOrNull { it.exerciseId } ?: continue

            result[key] = chosenRows
                .filter { it.exerciseId == latestExerciseId }
                .sortedWith(compareBy({ it.setOrder }, { it.setId }))
                .map { r ->
                    SetData(
                        id = r.setId,
                        order = r.setOrder,
                        weightKg = r.weightKg,
                        reps = r.reps,
                        isWarmup = r.isWarmup,
                        extraSegments = SetSegmentCodec.decode(r.extraSegments)
                    )
                }
        }
        return result
    }

    fun selectWeek(weekId: Long) {
        selectedWeekId.value = weekId
    }

    fun createNextWeekFromCurrent() {
        if (!isCreatingWeek.compareAndSet(false, true)) return
        val sourceWeekId = uiState.value.currentWeek?.id ?: uiState.value.weeks.firstOrNull()?.id
        viewModelScope.launch {
            try {
                val newId = if (sourceWeekId != null) {
                    repository.createNextWeekFrom(sourceWeekId)
                } else {
                    repository.createBlankWeek()
                }
                selectedWeekId.value = newId
            } finally {
                isCreatingWeek.set(false)
            }
        }
    }

    fun renameWeek(weekId: Long, newTitle: String) {
        viewModelScope.launch {
            repository.renameWeek(weekId, newTitle)
        }
    }

    fun deleteWeek(weekId: Long) {
        viewModelScope.launch {
            repository.deleteWeek(weekId)
            if (selectedWeekId.value == weekId) {
                selectedWeekId.value = null
            }
        }
    }

    fun addBlock(title: String, colorIndex: Int) {
        val weekId = uiState.value.currentWeek?.id ?: return
        viewModelScope.launch {
            repository.addBlock(weekId, title, colorIndex)
        }
    }

    fun updateBlock(blockId: Long, title: String, colorIndex: Int) {
        viewModelScope.launch {
            repository.updateBlock(blockId, title, colorIndex)
        }
    }

    fun toggleBlockCollapsed(blockId: Long, currentlyCollapsed: Boolean) {
        viewModelScope.launch {
            repository.setBlockCollapsed(blockId, !currentlyCollapsed)
        }
    }

    fun moveBlock(blockId: Long, moveUp: Boolean) {
        viewModelScope.launch {
            repository.swapBlockOrder(blockId, moveUp)
        }
    }

    fun deleteBlock(blockId: Long) {
        viewModelScope.launch {
            repository.deleteBlock(blockId)
        }
    }

    fun addExercise(blockId: Long, name: String) {
        viewModelScope.launch {
            repository.addExercise(blockId, name)
        }
    }

    fun renameExercise(exerciseId: Long, newName: String) {
        viewModelScope.launch {
            repository.renameExercise(exerciseId, newName)
        }
    }

    fun deleteExercise(exerciseId: Long) {
        viewModelScope.launch {
            repository.deleteExercise(exerciseId)
        }
    }

    fun addSet(
        exerciseId: Long,
        weightKg: Double?,
        reps: Int,
        isWarmup: Boolean,
        extraSegments: List<SetSegment> = emptyList()
    ) {
        viewModelScope.launch {
            repository.addSet(exerciseId, weightKg, reps, isWarmup, extraSegments)
        }
    }

    fun updateSet(
        setId: Long,
        weightKg: Double?,
        reps: Int,
        isWarmup: Boolean,
        extraSegments: List<SetSegment> = emptyList()
    ) {
        viewModelScope.launch {
            repository.updateSet(setId, weightKg, reps, isWarmup, extraSegments)
        }
    }

    fun deleteSet(setId: Long) {
        viewModelScope.launch {
            repository.deleteSet(setId)
        }
    }

    fun seedSampleProgram() {
        if (!isSeedingSample.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
                val createdWeekId = repository.seedSampleProgram()
                selectedWeekId.value = createdWeekId
            } finally {
                isSeedingSample.set(false)
            }
        }
    }

    fun toggleDarkTheme() {
        val current = uiState.value.isDarkTheme
        viewModelScope.launch {
            repository.setDarkTheme(!current)
        }
    }

    fun loadExerciseHistory(canonicalKey: String): Flow<List<ExerciseHistoryPoint>> {
        return repository.observeExerciseHistory(canonicalKey).map { rows ->
            rows.groupBy { it.weekId }
                .values
                .sortedBy { it.first().weekNumber }
                .map { weekRows ->
                    val first = weekRows.first()
                    val allSets = weekRows
                        .sortedWith(compareBy({ it.exerciseId }, { it.setOrder }, { it.setId }))
                        .map { r ->
                            SetData(
                                id = r.setId,
                                order = r.setOrder,
                                weightKg = r.weightKg,
                                reps = r.reps,
                                isWarmup = r.isWarmup,
                                extraSegments = SetSegmentCodec.decode(r.extraSegments)
                            )
                        }
                    val working = allSets.filter { !it.isWarmup && it.reps > 0 }
                    val warmup = allSets.filter { it.isWarmup }
                    val isBodyweight = working.isNotEmpty() && working.all { it.maxWeightKg == null }
                    val maxWeight = working.mapNotNull { it.maxWeightKg }.maxOrNull()
                    val totalVolume = working.sumOf { it.volume }
                    val totalReps = working.sumOf { it.totalReps }
                    val bestReps = working.maxOfOrNull { it.totalReps } ?: 0

                    ExerciseHistoryPoint(
                        weekId = first.weekId,
                        weekNumber = first.weekNumber,
                        weekTitle = first.weekTitle,
                        createdAtMillis = first.createdAtMillis,
                        workingSets = working,
                        warmupSets = warmup,
                        maxWeight = maxWeight,
                        totalVolume = totalVolume,
                        totalReps = totalReps,
                        bestReps = bestReps,
                        isBodyweight = isBodyweight
                    )
                }
        }.flowOn(Dispatchers.Default)
    }

    // --- Rest Timer ---

    fun toggleTimerExpanded() {
        _timerState.value = _timerState.value.copy(isExpanded = !_timerState.value.isExpanded)
    }

    fun selectTimerPreset(seconds: Int) {
        val clamped = seconds.coerceIn(15, 600)
        _timerState.value = _timerState.value.copy(
            totalSeconds = clamped,
            remainingSeconds = clamped,
            isRunning = false
        )
        startTimerInternal()
    }

    fun toggleTimerRunning() {
        val cur = _timerState.value
        if (cur.isRunning) {
            timerJob?.cancel()
            _timerState.value = cur.copy(isRunning = false)
        } else {
            val baseRemaining = if (cur.remainingSeconds <= 0) cur.totalSeconds else cur.remainingSeconds
            _timerState.value = cur.copy(remainingSeconds = baseRemaining)
            startTimerInternal()
        }
    }

    fun adjustTimerSeconds(delta: Int) {
        val cur = _timerState.value
        val newRemaining = (cur.remainingSeconds + delta).coerceIn(5, 900)
        val newTotal = maxOf(cur.totalSeconds, newRemaining)
        _timerState.value = cur.copy(remainingSeconds = newRemaining, totalSeconds = newTotal)
        if (cur.isRunning) {
            timerDeadlineMs = SystemClock.elapsedRealtime() + newRemaining * 1000L
        }
    }

    fun resetTimer() {
        timerJob?.cancel()
        val cur = _timerState.value
        _timerState.value = cur.copy(
            isRunning = false,
            remainingSeconds = cur.totalSeconds
        )
    }

    private fun startTimerInternal() {
        timerJob?.cancel()
        val startRemaining = _timerState.value.remainingSeconds
        if (startRemaining <= 0) return
        timerDeadlineMs = SystemClock.elapsedRealtime() + startRemaining * 1000L
        _timerState.value = _timerState.value.copy(isRunning = true)

        timerJob = viewModelScope.launch {
            while (true) {
                val leftMs = timerDeadlineMs - SystemClock.elapsedRealtime()
                val leftSec = ((leftMs + 999L) / 1000L).toInt().coerceAtLeast(0)
                if (leftSec <= 0) {
                    val cur = _timerState.value
                    _timerState.value = cur.copy(
                        isRunning = false,
                        remainingSeconds = 0,
                        completedPulseId = cur.completedPulseId + 1
                    )
                    break
                } else {
                    if (_timerState.value.remainingSeconds != leftSec) {
                        _timerState.value = _timerState.value.copy(remainingSeconds = leftSec)
                    }
                    delay(200L)
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }

    private data class WeekContentBundle(
        val week: WeekEntity?,
        val blocks: List<com.artem.podhody.data.entity.WorkoutBlockEntity>,
        val exercises: List<com.artem.podhody.data.entity.ExerciseEntity>,
        val sets: List<com.artem.podhody.data.entity.SetEntryEntity>,
        val previousRows: List<PreviousWeekSetRow>
    )
}
