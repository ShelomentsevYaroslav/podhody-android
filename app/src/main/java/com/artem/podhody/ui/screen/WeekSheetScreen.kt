package com.artem.podhody.ui.screen

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.artem.podhody.data.entity.WeekEntity
import com.artem.podhody.domain.Formatters
import com.artem.podhody.domain.model.SetData
import com.artem.podhody.domain.model.SetSegment
import com.artem.podhody.ui.components.AddEditBlockDialog
import com.artem.podhody.ui.components.AddEditExerciseDialog
import com.artem.podhody.ui.components.BlockEmptyRow
import com.artem.podhody.ui.components.BlockExerciseRow
import com.artem.podhody.ui.components.BlockFooterRow
import com.artem.podhody.ui.components.BlockHeaderRow
import com.artem.podhody.ui.components.ConfirmDeleteDialog
import com.artem.podhody.ui.components.ExerciseHistorySheet
import com.artem.podhody.ui.components.QuickSetEntrySheet
import com.artem.podhody.ui.components.RenameWeekDialog
import com.artem.podhody.ui.components.RestTimerBar
import com.artem.podhody.ui.components.WeekPickerSheet
import com.artem.podhody.ui.theme.PodhodyTheme
import com.artem.podhody.ui.theme.TabularNumberStyle
import com.artem.podhody.ui.viewmodel.BlockUiItem
import com.artem.podhody.ui.viewmodel.ExerciseUiItem
import com.artem.podhody.ui.viewmodel.MainViewModel
import com.artem.podhody.ui.viewmodel.RestTimerState
import com.artem.podhody.ui.viewmodel.SheetListItem
import com.artem.podhody.ui.viewmodel.WeekSheetUiState
import kotlin.math.abs
import kotlinx.coroutines.flow.StateFlow

private data class SetEntrySheetTarget(
    val exerciseId: Long,
    val exerciseName: String,
    val editingSet: SetData?,
    val prefillWeight: Double?,
    val prefillReps: Int,
    val prefillExtraSegments: List<SetSegment>,
    val previousWorkingSets: List<SetData>,
    val workingSetsSoFar: Int,
    val previousHintSet: SetData?,
    val savedCountInSession: Int = 0
)

private data class HistorySheetTarget(
    val canonicalKey: String,
    val displayName: String
)

private sealed interface DeleteConfirmTarget {
    data class Week(val week: WeekEntity) : DeleteConfirmTarget
    data class Block(val block: BlockUiItem) : DeleteConfirmTarget
    data class Exercise(val exercise: ExerciseUiItem) : DeleteConfirmTarget
}

@Composable
fun WeekSheetScreen(
    viewModel: MainViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    val colors = PodhodyTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()

    var showWeekPicker by remember { mutableStateOf(false) }
    var renameWeekTarget by remember { mutableStateOf<WeekEntity?>(null) }

    var showAddBlockDialog by remember { mutableStateOf(false) }
    var editBlockTarget by remember { mutableStateOf<BlockUiItem?>(null) }

    var addExerciseBlockId by remember { mutableStateOf<Long?>(null) }
    var renameExerciseTarget by remember { mutableStateOf<ExerciseUiItem?>(null) }

    var setEntryTarget by remember { mutableStateOf<SetEntrySheetTarget?>(null) }
    var historyTarget by remember { mutableStateOf<HistorySheetTarget?>(null) }
    var deleteConfirmTarget by remember { mutableStateOf<DeleteConfirmTarget?>(null) }

    // Reset scroll position when switching weeks
    LaunchedEffect(uiState.currentWeek?.id) {
        if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
            listState.scrollToItem(0)
        }
    }

    // Isolated timer completion effect so WeekSheetScreen doesn't recompose every second
    TimerCompletionEffect(
        timerStateFlow = viewModel.timerState,
        snackbarHostState = snackbarHostState
    )

    Scaffold(
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            NotebookTopBar(
                currentWeekTitle = uiState.currentWeek?.title ?: "Неделя 1",
                isDarkTheme = uiState.isDarkTheme,
                timerStateFlow = viewModel.timerState,
                onOpenWeekPicker = { showWeekPicker = true },
                onToggleTimer = { viewModel.toggleTimerExpanded() },
                onToggleTheme = { viewModel.toggleDarkTheme() }
            )
        },
        floatingActionButton = {
            if (uiState.blocks.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { showAddBlockDialog = true },
                    containerColor = colors.primaryAccent,
                    contentColor = colors.onPrimaryAccent,
                    modifier = Modifier.navigationBarsPadding()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Добавить блок"
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            RestTimerBarHost(
                timerStateFlow = viewModel.timerState,
                onSelectPreset = { viewModel.selectTimerPreset(it) },
                onToggleRunning = { viewModel.toggleTimerRunning() },
                onAdjustSeconds = { viewModel.adjustTimerSeconds(it) },
                onReset = { viewModel.resetTimer() }
            )

            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = colors.primaryAccent)
                    }
                }

                uiState.blocks.isEmpty() -> {
                    EmptyWeekOnboarding(
                        weekTitle = uiState.currentWeek?.title ?: "Неделя 1",
                        hasOtherWeeks = uiState.weeks.size > 1,
                        onCreateBlock = { showAddBlockDialog = true },
                        onLoadSample = { viewModel.seedSampleProgram() }
                    )
                }

                else -> {
                    WeekSummaryStrip(
                        uiState = uiState,
                        onCreateNextWeek = { viewModel.createNextWeekFromCurrent() }
                    )

                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 6.dp,
                            bottom = 96.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        items(
                            items = uiState.flatItems,
                            key = { it.key },
                            contentType = { it.contentType }
                        ) { item ->
                            when (item) {
                                is SheetListItem.BlockHeader -> {
                                    val block = item.block
                                    BlockHeaderRow(
                                        block = block,
                                        canMoveUp = item.canMoveUp,
                                        canMoveDown = item.canMoveDown,
                                        isFirstBlock = item.isFirstBlock,
                                        onToggleCollapse = {
                                            viewModel.toggleBlockCollapsed(block.id, block.isCollapsed)
                                        },
                                        onEditBlock = { editBlockTarget = block },
                                        onMoveBlockUp = { viewModel.moveBlock(block.id, moveUp = true) },
                                        onMoveBlockDown = { viewModel.moveBlock(block.id, moveUp = false) },
                                        onDeleteBlock = {
                                            deleteConfirmTarget = DeleteConfirmTarget.Block(block)
                                        }
                                    )
                                }

                                is SheetListItem.BlockEmpty -> {
                                    BlockEmptyRow(colorIndex = item.colorIndex)
                                }

                                is SheetListItem.ExerciseRow -> {
                                    val ex = item.exercise
                                    BlockExerciseRow(
                                        colorIndex = item.colorIndex,
                                        exercise = ex,
                                        onAddSetClick = {
                                            val lastSet = ex.sets.lastOrNull()
                                            val workingCount = ex.sets.count { !it.isWarmup }
                                            val prevSets = ex.comparison.previousWorkingSets
                                            val prevHint = prevSets.getOrNull(workingCount)
                                            setEntryTarget = SetEntrySheetTarget(
                                                exerciseId = ex.id,
                                                exerciseName = ex.name,
                                                editingSet = null,
                                                prefillWeight = lastSet?.weightKg
                                                    ?: prevSets.firstOrNull()?.weightKg,
                                                prefillReps = lastSet?.reps
                                                    ?: prevHint?.reps
                                                    ?: prevSets.firstOrNull()?.reps
                                                    ?: 10,
                                                prefillExtraSegments = lastSet?.extraSegments
                                                    ?: prevHint?.extraSegments
                                                    ?: emptyList(),
                                                previousWorkingSets = prevSets,
                                                workingSetsSoFar = workingCount,
                                                previousHintSet = prevHint,
                                                savedCountInSession = 0
                                            )
                                        },
                                        onEditSetClick = { set ->
                                            val workingIdx = ex.sets
                                                .filter { !it.isWarmup }
                                                .indexOfFirst { it.id == set.id }
                                            val prevSets = ex.comparison.previousWorkingSets
                                            val prevHint = if (workingIdx >= 0) {
                                                prevSets.getOrNull(workingIdx)
                                            } else null
                                            setEntryTarget = SetEntrySheetTarget(
                                                exerciseId = ex.id,
                                                exerciseName = ex.name,
                                                editingSet = set,
                                                prefillWeight = set.weightKg,
                                                prefillReps = set.reps,
                                                prefillExtraSegments = set.extraSegments,
                                                previousWorkingSets = prevSets,
                                                workingSetsSoFar = workingIdx.coerceAtLeast(0),
                                                previousHintSet = prevHint,
                                                savedCountInSession = 0
                                            )
                                        },
                                        onOpenHistory = {
                                            historyTarget = HistorySheetTarget(
                                                canonicalKey = ex.canonicalKey,
                                                displayName = ex.name
                                            )
                                        },
                                        onRenameExercise = { renameExerciseTarget = ex },
                                        onDeleteExercise = {
                                            deleteConfirmTarget = DeleteConfirmTarget.Exercise(ex)
                                        }
                                    )
                                }

                                is SheetListItem.BlockFooter -> {
                                    BlockFooterRow(
                                        colorIndex = item.colorIndex,
                                        onAddExercise = { addExerciseBlockId = item.blockId }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // --- Dialogs and Bottom Sheets ---

    if (showWeekPicker) {
        WeekPickerSheet(
            weeks = uiState.weeks,
            currentWeekId = uiState.currentWeek?.id,
            onSelectWeek = { viewModel.selectWeek(it) },
            onCreateNextWeek = { viewModel.createNextWeekFromCurrent() },
            onRenameWeek = { renameWeekTarget = it },
            onDeleteWeek = { week ->
                deleteConfirmTarget = DeleteConfirmTarget.Week(week)
            },
            onDismiss = { showWeekPicker = false }
        )
    }

    renameWeekTarget?.let { week ->
        RenameWeekDialog(
            week = week,
            onDismiss = { renameWeekTarget = null },
            onConfirm = { newTitle ->
                viewModel.renameWeek(week.id, newTitle)
                renameWeekTarget = null
            }
        )
    }

    if (showAddBlockDialog) {
        AddEditBlockDialog(
            initialTitle = "День ${uiState.blocks.size + 1}",
            initialColorIndex = uiState.blocks.size % 7,
            isEditing = false,
            onDismiss = { showAddBlockDialog = false },
            onConfirm = { title, colorIdx ->
                viewModel.addBlock(title, colorIdx)
                showAddBlockDialog = false
            }
        )
    }

    editBlockTarget?.let { block ->
        AddEditBlockDialog(
            initialTitle = block.title,
            initialColorIndex = block.colorIndex,
            isEditing = true,
            onDismiss = { editBlockTarget = null },
            onConfirm = { title, colorIdx ->
                viewModel.updateBlock(block.id, title, colorIdx)
                editBlockTarget = null
            }
        )
    }

    addExerciseBlockId?.let { blockId ->
        AddEditExerciseDialog(
            initialName = "",
            isEditing = false,
            userHistoryNames = uiState.exerciseNameSuggestions,
            onDismiss = { addExerciseBlockId = null },
            onConfirm = { name ->
                viewModel.addExercise(blockId, name)
                addExerciseBlockId = null
            }
        )
    }

    renameExerciseTarget?.let { ex ->
        AddEditExerciseDialog(
            initialName = ex.name,
            isEditing = true,
            userHistoryNames = uiState.exerciseNameSuggestions,
            onDismiss = { renameExerciseTarget = null },
            onConfirm = { name ->
                viewModel.renameExercise(ex.id, name)
                renameExerciseTarget = null
            }
        )
    }

    setEntryTarget?.let { target ->
        QuickSetEntrySheet(
            exerciseName = target.exerciseName,
            editingSet = target.editingSet,
            prefillWeight = target.prefillWeight,
            prefillReps = target.prefillReps,
            prefillExtraSegments = target.prefillExtraSegments,
            previousHintSet = target.previousHintSet,
            savedCountInSession = target.savedCountInSession,
            onDismiss = { setEntryTarget = null },
            onSave = { weightKg, reps, isWarmup, extraSegments, addAnother ->
                val editing = target.editingSet
                if (editing != null) {
                    viewModel.updateSet(editing.id, weightKg, reps, isWarmup, extraSegments)
                    setEntryTarget = null
                } else {
                    viewModel.addSet(target.exerciseId, weightKg, reps, isWarmup, extraSegments)
                    if (addAnother) {
                        val nextWorkingIdx = target.workingSetsSoFar + (if (isWarmup) 0 else 1)
                        val nextHint = target.previousWorkingSets.getOrNull(nextWorkingIdx)
                        setEntryTarget = target.copy(
                            editingSet = null,
                            prefillWeight = weightKg,
                            prefillReps = reps,
                            prefillExtraSegments = extraSegments,
                            workingSetsSoFar = nextWorkingIdx,
                            previousHintSet = nextHint,
                            savedCountInSession = target.savedCountInSession + 1
                        )
                    } else {
                        setEntryTarget = null
                    }
                }
            },
            onDelete = target.editingSet?.let { editing ->
                {
                    viewModel.deleteSet(editing.id)
                    setEntryTarget = null
                }
            }
        )
    }

    historyTarget?.let { target ->
        val historyFlow = remember(target.canonicalKey) {
            viewModel.loadExerciseHistory(target.canonicalKey)
        }
        val history by historyFlow.collectAsState(initial = emptyList())
        ExerciseHistorySheet(
            exerciseName = target.displayName,
            history = history,
            onDismiss = { historyTarget = null }
        )
    }

    deleteConfirmTarget?.let { target ->
        val (title, message) = when (target) {
            is DeleteConfirmTarget.Week ->
                "Удалить неделю?" to "Неделя «${target.week.title}» и все её блоки, упражнения и подходы будут удалены безвозвратно."
            is DeleteConfirmTarget.Block ->
                "Удалить блок?" to "Блок «${target.block.title}» и все упражнения в нём будут удалены."
            is DeleteConfirmTarget.Exercise ->
                "Удалить упражнение?" to "Упражнение «${target.exercise.name}» и его подходы на этой неделе будут удалены."
        }
        ConfirmDeleteDialog(
            title = title,
            message = message,
            onDismiss = { deleteConfirmTarget = null },
            onConfirm = {
                when (target) {
                    is DeleteConfirmTarget.Week -> viewModel.deleteWeek(target.week.id)
                    is DeleteConfirmTarget.Block -> viewModel.deleteBlock(target.block.id)
                    is DeleteConfirmTarget.Exercise -> viewModel.deleteExercise(target.exercise.id)
                }
                deleteConfirmTarget = null
            }
        )
    }
}

@Composable
private fun TimerCompletionEffect(
    timerStateFlow: StateFlow<RestTimerState>,
    snackbarHostState: SnackbarHostState
) {
    val timerState by timerStateFlow.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(timerState.completedPulseId) {
        if (timerState.completedPulseId > 0) {
            triggerRestDoneVibration(context)
            snackbarHostState.showSnackbar("Отдых завершён — пора к подходу!")
        }
    }
}

@Composable
private fun RestTimerBarHost(
    timerStateFlow: StateFlow<RestTimerState>,
    onSelectPreset: (Int) -> Unit,
    onToggleRunning: () -> Unit,
    onAdjustSeconds: (Int) -> Unit,
    onReset: () -> Unit
) {
    val timerState by timerStateFlow.collectAsState()
    RestTimerBar(
        state = timerState,
        onSelectPreset = onSelectPreset,
        onToggleRunning = onToggleRunning,
        onAdjustSeconds = onAdjustSeconds,
        onReset = onReset
    )
}

@Composable
private fun NotebookTopBar(
    currentWeekTitle: String,
    isDarkTheme: Boolean,
    timerStateFlow: StateFlow<RestTimerState>,
    onOpenWeekPicker: () -> Unit,
    onToggleTimer: () -> Unit,
    onToggleTheme: () -> Unit
) {
    val colors = PodhodyTheme.colors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f, fill = false)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.blockSurface)
                .border(1.dp, colors.blockBorder, RoundedCornerShape(12.dp))
                .clickable(onClick = onOpenWeekPicker)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                text = currentWeekTitle,
                color = colors.textPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Выбрать неделю",
                tint = colors.primaryAccent,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TimerHeaderButton(
                timerStateFlow = timerStateFlow,
                onToggleTimer = onToggleTimer
            )

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.blockSurface)
                    .border(1.dp, colors.blockBorder, RoundedCornerShape(10.dp))
                    .clickable(onClick = onToggleTheme)
                    .padding(8.dp)
            ) {
                Icon(
                    imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = "Сменить тему",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun TimerHeaderButton(
    timerStateFlow: StateFlow<RestTimerState>,
    onToggleTimer: () -> Unit
) {
    val colors = PodhodyTheme.colors
    val timerState by timerStateFlow.collectAsState()
    val timerActive = timerState.isRunning ||
        (timerState.remainingSeconds in 1 until timerState.totalSeconds)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (timerState.isExpanded || timerActive) {
                    colors.primaryAccent.copy(alpha = 0.16f)
                } else colors.blockSurface
            )
            .border(
                1.dp,
                if (timerActive) colors.primaryAccent else colors.blockBorder,
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onToggleTimer)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Timer,
            contentDescription = "Таймер отдыха",
            tint = if (timerActive || timerState.isExpanded) colors.primaryAccent else colors.textSecondary,
            modifier = Modifier.size(18.dp)
        )
        if (timerActive) {
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = Formatters.formatTimerSeconds(timerState.remainingSeconds),
                style = TabularNumberStyle.copy(
                    fontSize = 13.sp,
                    color = colors.primaryAccent
                )
            )
        }
    }
}

@Composable
private fun WeekSummaryStrip(
    uiState: WeekSheetUiState,
    onCreateNextWeek: () -> Unit
) {
    val colors = PodhodyTheme.colors
    val summary = uiState.weekSummary

    Surface(
        color = colors.blockSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, colors.blockBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (summary.totalVolume > 0.5) {
                            "Итого: ${Formatters.formatVolumeKg(summary.totalVolume)}"
                        } else {
                            "Подходов: ${summary.totalWorkingSets}"
                        },
                        style = TabularNumberStyle.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                    )
                    val delta = summary.volumeDelta
                    if (delta != null && abs(delta) > 0.5) {
                        val isUp = delta > 0
                        Text(
                            text = "${if (isUp) "▲" else "▼"} ${Formatters.formatSignedVolume(delta)} кг",
                            style = TabularNumberStyle.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isUp) colors.up else colors.down
                            )
                        )
                    }
                }
                if (summary.upCount + summary.downCount + summary.mixedCount > 0) {
                    val parts = buildList {
                        if (summary.upCount > 0) add("▲ ${summary.upCount} в плюс")
                        if (summary.downCount > 0) add("▼ ${summary.downCount} ниже")
                        if (summary.mixedCount > 0) add("± ${summary.mixedCount} смеш.")
                    }
                    Text(
                        text = parts.joinToString(" · "),
                        color = colors.textSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.primaryAccent.copy(alpha = 0.14f))
                    .border(1.dp, colors.primaryAccent.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                    .clickable(onClick = onCreateNextWeek)
                    .padding(horizontal = 9.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = colors.primaryAccent,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = "Новая неделя",
                    color = colors.primaryAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun EmptyWeekOnboarding(
    weekTitle: String,
    hasOtherWeeks: Boolean,
    onCreateBlock: () -> Unit,
    onLoadSample: () -> Unit
) {
    val colors = PodhodyTheme.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = colors.blockSurface,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, colors.blockBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = colors.primaryAccent.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.FitnessCenter,
                            contentDescription = null,
                            tint = colors.primaryAccent,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Text(
                    text = "$weekTitle пуста",
                    color = colors.textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Создайте свой первый тренировочный блок (например, «День 1 · Грудь») или загрузите готовый пример программы на 3 дня с готовым сравнением недель.",
                    color = colors.textSecondary,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = onCreateBlock,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryAccent,
                        contentColor = colors.onPrimaryAccent
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Создать блок", fontWeight = FontWeight.Bold)
                }

                if (!hasOtherWeeks) {
                    OutlinedButton(
                        onClick = onLoadSample,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Попробовать с примером (3 дня)",
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

private fun triggerRestDoneVibration(context: Context) {
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator?.vibrate(
                VibrationEffect.createOneShot(250L, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        } else {
            @Suppress("DEPRECATION")
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            vibrator?.vibrate(
                VibrationEffect.createOneShot(250L, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        }
    } catch (_: Exception) {
        // Ignore on devices without vibrator
    }
}
