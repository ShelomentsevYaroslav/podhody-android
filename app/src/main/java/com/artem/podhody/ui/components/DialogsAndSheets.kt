package com.artem.podhody.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.artem.podhody.data.entity.WeekEntity
import com.artem.podhody.domain.ExerciseCatalog
import com.artem.podhody.domain.Formatters
import com.artem.podhody.domain.model.ExerciseHistoryPoint
import com.artem.podhody.domain.model.SetData
import com.artem.podhody.domain.model.SetSegment
import com.artem.podhody.ui.theme.BlockAccentColors
import com.artem.podhody.ui.theme.PodhodyTheme
import com.artem.podhody.ui.theme.TabularNumberStyle

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = PodhodyTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.blockSurface,
        title = {
            Text(
                text = title,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = message,
                color = colors.textSecondary,
                fontSize = 14.sp
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.down,
                    contentColor = Color.White
                )
            ) {
                Text("Удалить", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена", color = colors.textSecondary)
            }
        }
    )
}

private data class EditableStage(
    val weightText: String,
    val repsText: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickSetEntrySheet(
    exerciseName: String,
    editingSet: SetData?,
    prefillWeight: Double?,
    prefillReps: Int,
    prefillExtraSegments: List<SetSegment>,
    previousHintSet: SetData?,
    savedCountInSession: Int,
    onDismiss: () -> Unit,
    onSave: (
        weightKg: Double?,
        reps: Int,
        isWarmup: Boolean,
        extraSegments: List<SetSegment>,
        addAnother: Boolean
    ) -> Unit,
    onDelete: (() -> Unit)?
) {
    val colors = PodhodyTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = LocalHapticFeedback.current

    var weightText by remember(editingSet, prefillWeight) {
        val w = editingSet?.weightKg ?: prefillWeight
        mutableStateOf(if (w != null && w > 0.0) Formatters.formatWeight(w) else "")
    }
    var repsText by remember(editingSet, prefillReps) {
        val r = editingSet?.reps ?: prefillReps.coerceAtLeast(1)
        mutableStateOf(r.toString())
    }
    var isWarmup by remember(editingSet) {
        mutableStateOf(editingSet?.isWarmup ?: false)
    }
    var extraStages by remember(editingSet, prefillExtraSegments) {
        val src = editingSet?.extraSegments ?: prefillExtraSegments
        mutableStateOf(
            src.map { seg ->
                val w = seg.weightKg
                EditableStage(
                    weightText = if (w != null && w > 0.0) Formatters.formatWeight(w) else "",
                    repsText = seg.reps.coerceAtLeast(1).toString()
                )
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.blockSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (editingSet == null) "Новый подход" else "Редактировать подход",
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = exerciseName,
                        color = colors.textPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (editingSet != null && onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Удалить подход",
                            tint = colors.down
                        )
                    }
                }
            }

            if (savedCountInSession > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.upContainer)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "✓ Добавлено подходов: $savedCountInSession",
                        style = TabularNumberStyle.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.up
                        )
                    )
                }
            }

            if (previousHintSet != null) {
                Text(
                    text = "На прошлой неделе этот подход: ${Formatters.formatSetShort(previousHintSet)}",
                    style = TabularNumberStyle.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        color = colors.textSecondary
                    )
                )
            }

            // Weight input + steppers
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StepperButton(
                    label = "-2.5",
                    onClick = {
                        val cur = Formatters.parseWeightInput(weightText) ?: 0.0
                        val next = (cur - 2.5).coerceAtLeast(0.0)
                        weightText = if (next > 0.0) Formatters.formatWeight(next) else ""
                    }
                )
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = Formatters.sanitizeWeightInput(it) },
                    label = { Text("Вес, кг (пусто = свой вес)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = TabularNumberStyle.copy(fontSize = 16.sp, color = colors.textPrimary),
                    modifier = Modifier.weight(1f)
                )
                StepperButton(
                    label = "+2.5",
                    onClick = {
                        val cur = Formatters.parseWeightInput(weightText) ?: 0.0
                        val next = (cur + 2.5).coerceAtMost(Formatters.MAX_WEIGHT_KG)
                        weightText = Formatters.formatWeight(next)
                    }
                )
            }

            // Reps input + steppers
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StepperButton(
                    label = "-1",
                    onClick = {
                        val cur = repsText.toIntOrNull() ?: 1
                        repsText = (cur - 1).coerceAtLeast(1).toString()
                    }
                )
                OutlinedTextField(
                    value = repsText,
                    onValueChange = { raw ->
                        if (raw.all { it.isDigit() } && raw.length <= 3) {
                            repsText = raw
                        }
                    },
                    label = { Text("Повторения") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = TabularNumberStyle.copy(fontSize = 16.sp, color = colors.textPrimary),
                    modifier = Modifier.weight(1f)
                )
                StepperButton(
                    label = "+1",
                    onClick = {
                        val cur = repsText.toIntOrNull() ?: 0
                        repsText = (cur + 1).coerceAtMost(999).toString()
                    }
                )
            }

            // Warmup toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isWarmup) colors.warmupContainer else colors.exerciseSurface)
                    .clickable { isWarmup = !isWarmup }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Разминочный подход (Р)",
                        color = if (isWarmup) colors.warmup else colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Не учитывается в тоннаже и сравнении недель",
                        color = colors.textSecondary,
                        fontSize = 11.sp
                    )
                }
                Switch(
                    checked = isWarmup,
                    onCheckedChange = { isWarmup = it }
                )
            }

            val parsedReps = repsText.toIntOrNull()
            val repsValid = parsedReps != null && parsedReps > 0
            val parsedWeight = Formatters.parseWeightInput(weightText)

            // Dynamic drop-set stages
            if (extraStages.isNotEmpty()) {
                val previewExtra = extraStages.mapNotNull { st ->
                    val r = st.repsText.toIntOrNull()
                    if (r != null && r > 0) {
                        SetSegment(Formatters.parseWeightInput(st.weightText), r)
                    } else null
                }
                val previewSet = SetData(
                    weightKg = parsedWeight,
                    reps = (parsedReps ?: 0).coerceAtLeast(1),
                    isWarmup = isWarmup,
                    extraSegments = previewExtra
                )
                val previewText = buildString {
                    append("Динамический: ")
                    append(Formatters.formatSetShort(previewSet))
                    if (previewSet.volume > 0.5) {
                        append(" · ")
                        append(Formatters.formatVolumeKg(previewSet.volume))
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.primaryAccent.copy(alpha = 0.12f))
                        .border(1.dp, colors.primaryAccent.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = previewText,
                        style = TabularNumberStyle.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primaryAccent
                        )
                    )
                }

                extraStages.forEachIndexed { idx, stage ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.exerciseSurface)
                            .border(1.dp, colors.blockBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Сброс · ступень ${idx + 2}",
                                color = colors.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            IconButton(
                                onClick = {
                                    extraStages = extraStages.toMutableList().apply { removeAt(idx) }
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Удалить ступень",
                                    tint = colors.down,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StepperButton(
                                label = "-2.5",
                                onClick = {
                                    val cur = Formatters.parseWeightInput(stage.weightText) ?: 0.0
                                    val next = (cur - 2.5).coerceAtLeast(0.0)
                                    val newText = if (next > 0.0) Formatters.formatWeight(next) else ""
                                    extraStages = extraStages.toMutableList().apply {
                                        this[idx] = stage.copy(weightText = newText)
                                    }
                                }
                            )
                            OutlinedTextField(
                                value = stage.weightText,
                                onValueChange = { raw ->
                                    val clean = Formatters.sanitizeWeightInput(raw)
                                    extraStages = extraStages.toMutableList().apply {
                                        this[idx] = stage.copy(weightText = clean)
                                    }
                                },
                                label = { Text("Вес, кг (пусто = б/в)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                textStyle = TabularNumberStyle.copy(fontSize = 15.sp, color = colors.textPrimary),
                                modifier = Modifier.weight(1f)
                            )
                            StepperButton(
                                label = "+2.5",
                                onClick = {
                                    val cur = Formatters.parseWeightInput(stage.weightText) ?: 0.0
                                    val next = (cur + 2.5).coerceAtMost(Formatters.MAX_WEIGHT_KG)
                                    extraStages = extraStages.toMutableList().apply {
                                        this[idx] = stage.copy(weightText = Formatters.formatWeight(next))
                                    }
                                }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StepperButton(
                                label = "-1",
                                onClick = {
                                    val cur = stage.repsText.toIntOrNull() ?: 1
                                    val next = (cur - 1).coerceAtLeast(1).toString()
                                    extraStages = extraStages.toMutableList().apply {
                                        this[idx] = stage.copy(repsText = next)
                                    }
                                }
                            )
                            OutlinedTextField(
                                value = stage.repsText,
                                onValueChange = { raw ->
                                    if (raw.all { it.isDigit() } && raw.length <= 3) {
                                        extraStages = extraStages.toMutableList().apply {
                                            this[idx] = stage.copy(repsText = raw)
                                        }
                                    }
                                },
                                label = { Text("Повторения") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                textStyle = TabularNumberStyle.copy(fontSize = 15.sp, color = colors.textPrimary),
                                modifier = Modifier.weight(1f)
                            )
                            StepperButton(
                                label = "+1",
                                onClick = {
                                    val cur = stage.repsText.toIntOrNull() ?: 0
                                    val next = (cur + 1).coerceAtMost(999).toString()
                                    extraStages = extraStages.toMutableList().apply {
                                        this[idx] = stage.copy(repsText = next)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            if (extraStages.size < 5) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.exerciseSurface)
                        .border(1.dp, colors.chipBorder, RoundedCornerShape(10.dp))
                        .clickable {
                            val prevWeight = if (extraStages.isEmpty()) {
                                parsedWeight
                            } else {
                                Formatters.parseWeightInput(extraStages.last().weightText)
                            }
                            val prevReps = if (extraStages.isEmpty()) {
                                parsedReps ?: 8
                            } else {
                                extraStages.last().repsText.toIntOrNull() ?: 4
                            }
                            val suggestedWeight = if (prevWeight != null && prevWeight > 0.0) {
                                val step = if (prevWeight > 20.0) 5.0 else 2.5
                                val next = (prevWeight - step).coerceAtLeast(0.0)
                                if (next > 0.0) Formatters.formatWeight(next) else ""
                            } else ""
                            val suggestedReps = if (prevReps <= 4) "2" else "4"
                            extraStages = extraStages + EditableStage(
                                weightText = suggestedWeight,
                                repsText = suggestedReps
                            )
                        }
                        .padding(vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = colors.primaryAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (extraStages.isEmpty()) {
                            "Добавить сброс (напр. 50×8 + 45×2)"
                        } else {
                            "Ещё ступень сброса"
                        },
                        color = colors.primaryAccent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            val parsedExtraSegments = extraStages.map { st ->
                val r = st.repsText.toIntOrNull() ?: 0
                SetSegment(Formatters.parseWeightInput(st.weightText), r)
            }
            val stagesValid = parsedExtraSegments.all { it.reps > 0 }
            val allValid = repsValid && stagesValid

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (editingSet == null) {
                    OutlinedButton(
                        onClick = {
                            if (allValid) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSave(parsedWeight, parsedReps!!, isWarmup, parsedExtraSegments, true)
                            }
                        },
                        enabled = allValid,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Сохранить и +1", fontWeight = FontWeight.SemiBold)
                    }
                }
                Button(
                    onClick = {
                        if (allValid) {
                            onSave(parsedWeight, parsedReps!!, isWarmup, parsedExtraSegments, false)
                        }
                    },
                    enabled = allValid,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryAccent,
                        contentColor = colors.onPrimaryAccent
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Сохранить", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun StepperButton(
    label: String,
    onClick: () -> Unit
) {
    val colors = PodhodyTheme.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.exerciseSurface)
            .border(1.dp, colors.chipBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp)
    ) {
        Text(
            text = label,
            style = TabularNumberStyle.copy(
                fontSize = 14.sp,
                color = colors.textPrimary
            )
        )
    }
}

@Composable
fun AddEditBlockDialog(
    initialTitle: String,
    initialColorIndex: Int,
    isEditing: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (title: String, colorIndex: Int) -> Unit
) {
    val colors = PodhodyTheme.colors
    var title by remember(initialTitle) { mutableStateOf(initialTitle) }
    var colorIndex by remember(initialColorIndex) { mutableIntStateOf(initialColorIndex) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.blockSurface,
        title = {
            Text(
                text = if (isEditing) "Настройки блока" else "Новый блок тренировок",
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Название (напр. День 1 · Грудь)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Цвет метки блока",
                        color = colors.textSecondary,
                        fontSize = 12.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        BlockAccentColors.forEachIndexed { idx, accentColor ->
                            val selected = idx == colorIndex
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(accentColor)
                                    .then(
                                        if (selected) {
                                            Modifier.border(2.5.dp, colors.textPrimary, CircleShape)
                                        } else Modifier
                                    )
                                    .clickable { colorIndex = idx }
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color(0xFF0E1014),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = title.trim()
                    if (trimmed.isNotEmpty()) {
                        onConfirm(trimmed, colorIndex)
                    }
                },
                enabled = title.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primaryAccent,
                    contentColor = colors.onPrimaryAccent
                )
            ) {
                Text(if (isEditing) "Сохранить" else "Создать", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена", color = colors.textSecondary)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditExerciseDialog(
    initialName: String,
    isEditing: Boolean,
    userHistoryNames: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (name: String) -> Unit
) {
    val colors = PodhodyTheme.colors
    var name by remember(initialName) { mutableStateOf(initialName) }

    val suggestions = remember(name, userHistoryNames) {
        ExerciseCatalog.suggestExercises(name, userHistoryNames, limit = 8)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.blockSurface,
        title = {
            Text(
                text = if (isEditing) "Переименовать упражнение" else "Добавить упражнение",
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Название упражнения") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
                if (suggestions.isNotEmpty()) {
                    Text(
                        text = "Подсказки",
                        color = colors.textSecondary,
                        fontSize = 12.sp
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        suggestions.forEach { suggestion ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.exerciseSurface)
                                    .border(1.dp, colors.chipBorder, RoundedCornerShape(8.dp))
                                    .clickable { name = suggestion }
                                    .padding(horizontal = 9.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = suggestion,
                                    color = colors.textPrimary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isNotEmpty()) {
                        onConfirm(trimmed)
                    }
                },
                enabled = name.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primaryAccent,
                    contentColor = colors.onPrimaryAccent
                )
            ) {
                Text(if (isEditing) "Сохранить" else "Добавить", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена", color = colors.textSecondary)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeekPickerSheet(
    weeks: List<WeekEntity>,
    currentWeekId: Long?,
    onSelectWeek: (Long) -> Unit,
    onCreateNextWeek: () -> Unit,
    onRenameWeek: (WeekEntity) -> Unit,
    onDeleteWeek: (WeekEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = PodhodyTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.blockSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Недели программы",
                color = colors.textPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Button(
                onClick = {
                    onCreateNextWeek()
                    onDismiss()
                },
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
                Text("Новая неделя (скопировать блоки)", fontWeight = FontWeight.Bold)
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
            ) {
                items(weeks, key = { it.id }) { week ->
                    val isCurrent = week.id == currentWeekId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isCurrent) colors.primaryAccent.copy(alpha = 0.14f)
                                else colors.exerciseSurface
                            )
                            .border(
                                1.dp,
                                if (isCurrent) colors.primaryAccent.copy(alpha = 0.7f) else colors.blockBorder,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                onSelectWeek(week.id)
                                onDismiss()
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = week.title,
                                color = if (isCurrent) colors.primaryAccent else colors.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Создана ${Formatters.formatShortDate(week.createdAtMillis)}",
                                color = colors.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                        IconButton(onClick = { onRenameWeek(week) }) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Переименовать",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (weeks.size > 1) {
                            IconButton(onClick = { onDeleteWeek(week) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Удалить",
                                    tint = colors.down,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RenameWeekDialog(
    week: WeekEntity,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val colors = PodhodyTheme.colors
    var title by remember(week.id) { mutableStateOf(week.title) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.blockSurface,
        title = {
            Text("Название недели", color = colors.textPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = title.trim()
                    if (trimmed.isNotEmpty()) onConfirm(trimmed)
                },
                enabled = title.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primaryAccent,
                    contentColor = colors.onPrimaryAccent
                )
            ) {
                Text("Сохранить", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена", color = colors.textSecondary)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseHistorySheet(
    exerciseName: String,
    history: List<ExerciseHistoryPoint>,
    onDismiss: () -> Unit
) {
    val colors = PodhodyTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showVolumeChart by remember { mutableStateOf(false) }

    val workingWeeks = remember(history) {
        history.filter { it.workingSets.isNotEmpty() }
    }
    val isBodyweight = remember(workingWeeks) {
        workingWeeks.isNotEmpty() && workingWeeks.all { it.isBodyweight }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.blockSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                Text(
                    text = "История упражнения",
                    color = colors.textSecondary,
                    fontSize = 12.sp
                )
                Text(
                    text = exerciseName,
                    color = colors.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (workingWeeks.isEmpty()) {
                Surface(
                    color = colors.exerciseSurface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "По этому упражнению пока нет рабочих подходов",
                        color = colors.textSecondary,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                val recordText = if (isBodyweight) {
                    val bestReps = workingWeeks.maxOf { it.bestReps }
                    val maxTotalReps = workingWeeks.maxOf { it.totalReps }
                    "Рекорд: $bestReps повт за подход · $maxTotalReps повт за тренировку"
                } else {
                    val bestWeight = workingWeeks.mapNotNull { it.maxWeight }.maxOrNull() ?: 0.0
                    val bestVolume = workingWeeks.maxOf { it.totalVolume }
                    "Рекорд: ${Formatters.formatWeight(bestWeight)} кг · Макс. объём: ${Formatters.formatVolumeKg(bestVolume)}"
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.upContainer)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = recordText,
                        style = TabularNumberStyle.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.up
                        )
                    )
                }

                if (!isBodyweight && workingWeeks.size >= 2) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChartModeChip(
                            label = "Макс. вес",
                            selected = !showVolumeChart,
                            onClick = { showVolumeChart = false }
                        )
                        ChartModeChip(
                            label = "Тоннаж",
                            selected = showVolumeChart,
                            onClick = { showVolumeChart = true }
                        )
                    }
                }

                val chartValues = workingWeeks.map { point ->
                    when {
                        isBodyweight -> point.totalReps.toFloat()
                        showVolumeChart -> point.totalVolume.toFloat()
                        else -> (point.maxWeight ?: 0.0).toFloat()
                    }
                }
                val chartLabels = workingWeeks.map { "Н${it.weekNumber}" }

                if (chartValues.size >= 2) {
                    ProgressLineChart(
                        values = chartValues,
                        labels = chartLabels,
                        unit = if (isBodyweight) "повт" else "кг"
                    )
                }

                HorizontalDivider(color = colors.divider)

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                ) {
                    items(workingWeeks.reversed(), key = { it.weekId }) { point ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.exerciseSurface)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = point.weekTitle,
                                    color = colors.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (point.isBodyweight) {
                                        "${point.totalReps} повт"
                                    } else {
                                        "Макс ${Formatters.formatWeight(point.maxWeight ?: 0.0)} кг · ${Formatters.formatVolumeKg(point.totalVolume)}"
                                    },
                                    style = TabularNumberStyle.copy(
                                        fontSize = 12.sp,
                                        color = colors.primaryAccent
                                    )
                                )
                            }
                            Text(
                                text = Formatters.formatPreviousSetsLine(point.workingSets),
                                style = TabularNumberStyle.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = colors.textSecondary
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = PodhodyTheme.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) colors.primaryAccent.copy(alpha = 0.16f) else colors.exerciseSurface)
            .border(
                1.dp,
                if (selected) colors.primaryAccent else colors.chipBorder,
                RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = if (selected) colors.primaryAccent else colors.textSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun ProgressLineChart(
    values: List<Float>,
    labels: List<String>,
    unit: String
) {
    val colors = PodhodyTheme.colors
    val minVal = values.minOrNull() ?: 0f
    val maxVal = values.maxOrNull() ?: 0f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.exerciseSurface)
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Мин: ${Formatters.formatWeight(minVal.toDouble())} $unit",
                style = TabularNumberStyle.copy(fontSize = 11.sp, color = colors.textSecondary)
            )
            Text(
                text = "Макс: ${Formatters.formatWeight(maxVal.toDouble())} $unit",
                style = TabularNumberStyle.copy(fontSize = 11.sp, color = colors.primaryAccent)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        val lineColor = colors.primaryAccent
        val gridColor = colors.blockBorder
        val pointInnerColor = colors.blockSurface

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
        ) {
            val padX = 16.dp.toPx()
            val padY = 12.dp.toPx()
            val w = (size.width - padX * 2).coerceAtLeast(1f)
            val h = (size.height - padY * 2).coerceAtLeast(1f)
            val span = (maxVal - minVal).let { if (it < 0.01f) 1f else it }

            listOf(0f, 0.5f, 1f).forEach { frac ->
                val y = padY + h * frac
                drawLine(
                    color = gridColor,
                    start = Offset(padX, y),
                    end = Offset(size.width - padX, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val points = values.mapIndexed { idx, v ->
                val x = if (values.size == 1) padX + w / 2f
                else padX + (w * idx / (values.size - 1).toFloat())
                val norm = if (maxVal - minVal < 0.01f) 0.5f else (v - minVal) / span
                val y = padY + h * (1f - norm)
                Offset(x, y)
            }

            val path = Path().apply {
                points.forEachIndexed { idx, pt ->
                    if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                }
            }
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(
                    width = 2.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            points.forEach { pt ->
                drawCircle(
                    color = lineColor,
                    radius = 4.5.dp.toPx(),
                    center = pt
                )
                drawCircle(
                    color = pointInnerColor,
                    radius = 2.dp.toPx(),
                    center = pt
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (labels.size <= 6) {
                labels.forEach { lbl ->
                    Text(
                        text = lbl,
                        style = TabularNumberStyle.copy(fontSize = 10.sp, color = colors.textMuted)
                    )
                }
            } else {
                Text(
                    text = labels.first(),
                    style = TabularNumberStyle.copy(fontSize = 10.sp, color = colors.textMuted)
                )
                Text(
                    text = labels[labels.size / 2],
                    style = TabularNumberStyle.copy(fontSize = 10.sp, color = colors.textMuted)
                )
                Text(
                    text = labels.last(),
                    style = TabularNumberStyle.copy(fontSize = 10.sp, color = colors.textMuted)
                )
            }
        }
    }
}
