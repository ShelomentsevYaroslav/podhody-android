package com.artem.podhody.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.artem.podhody.domain.Formatters
import com.artem.podhody.domain.model.ProgressTrend
import com.artem.podhody.domain.model.SetData
import com.artem.podhody.domain.model.SetDelta
import com.artem.podhody.ui.theme.PodhodyTheme
import com.artem.podhody.ui.theme.TabularNumberStyle
import com.artem.podhody.ui.viewmodel.ExerciseUiItem
import kotlin.math.abs

private val ExerciseCardShape = RoundedCornerShape(12.dp)
private val ChipShape = RoundedCornerShape(8.dp)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseCard(
    item: ExerciseUiItem,
    onAddSetClick: () -> Unit,
    onEditSetClick: (SetData) -> Unit,
    onOpenHistory: () -> Unit,
    onRenameExercise: () -> Unit,
    onDeleteExercise: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PodhodyTheme.colors
    var menuExpanded by remember { mutableStateOf(false) }
    var breakdownExpanded by remember(item.id) { mutableStateOf(false) }

    val comparison = item.comparison
    val canExpandBreakdown = comparison.perSetDeltas.isNotEmpty() &&
        (comparison.trend == ProgressTrend.UP ||
            comparison.trend == ProgressTrend.DOWN ||
            comparison.trend == ProgressTrend.SAME ||
            comparison.trend == ProgressTrend.MIXED)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(ExerciseCardShape)
            .background(colors.exerciseSurface)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        // Top row: Exercise title (tap for history) + Delta Pill + overflow menu
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(ChipShape)
                    .clickable(onClick = onOpenHistory)
                    .padding(vertical = 2.dp, horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.name,
                    color = colors.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Icon(
                    imageVector = Icons.Rounded.Timeline,
                    contentDescription = "История",
                    tint = colors.textMuted,
                    modifier = Modifier.size(15.dp)
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            DeltaPill(
                trend = comparison.trend,
                primaryText = comparison.primaryBadgeText,
                secondaryText = comparison.secondaryBadgeText,
                expandable = canExpandBreakdown,
                expanded = breakdownExpanded,
                onClick = {
                    if (canExpandBreakdown) {
                        breakdownExpanded = !breakdownExpanded
                    }
                }
            )

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Меню упражнения",
                        tint = colors.textMuted,
                        modifier = Modifier.size(17.dp)
                    )
                }
                if (menuExpanded) {
                    DropdownMenu(
                        expanded = true,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("История и график") },
                            onClick = {
                                menuExpanded = false
                                onOpenHistory()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Переименовать") },
                            onClick = {
                                menuExpanded = false
                                onRenameExercise()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Удалить упражнение", color = colors.down) },
                            onClick = {
                                menuExpanded = false
                                onDeleteExercise()
                            }
                        )
                    }
                }
            }
        }

        // Pre-formatted previous week reference line
        if (item.previousSetsText.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = item.previousSetsText,
                style = TabularNumberStyle.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    color = colors.textSecondary
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Expandable per-set comparison breakdown
        AnimatedVisibility(visible = breakdownExpanded && canExpandBreakdown) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .clip(ChipShape)
                    .background(colors.blockSurface)
                    .border(1.dp, colors.blockBorder, ChipShape)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Сравнение по подходам",
                    color = colors.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
                comparison.perSetDeltas.forEach { delta ->
                    PerSetDeltaRow(delta = delta)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Lightweight set chips + quick add chip
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item.chips.forEach { chip ->
                SetChip(
                    label = chip.label,
                    isWarmup = chip.isWarmup,
                    isDynamic = chip.isDynamic,
                    onClick = { onEditSetClick(chip.set) }
                )
            }

            // Inline "+" chip
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(ChipShape)
                    .background(colors.primaryAccent.copy(alpha = 0.14f))
                    .border(1.dp, colors.primaryAccent.copy(alpha = 0.45f), ChipShape)
                    .clickable(onClick = onAddSetClick)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Добавить подход",
                    tint = colors.primaryAccent,
                    modifier = Modifier.size(15.dp)
                )
                if (item.chips.isEmpty()) {
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "Подход",
                        color = colors.primaryAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun SetChip(
    label: String,
    isWarmup: Boolean,
    isDynamic: Boolean,
    onClick: () -> Unit
) {
    val colors = PodhodyTheme.colors
    val bg = if (isWarmup) colors.warmupContainer else colors.chipSurface
    val border = when {
        isWarmup -> colors.warmup.copy(alpha = 0.55f)
        isDynamic -> colors.primaryAccent.copy(alpha = 0.5f)
        else -> colors.chipBorder
    }
    val fg = if (isWarmup) colors.warmup else colors.textPrimary

    Box(
        modifier = Modifier
            .clip(ChipShape)
            .background(bg)
            .border(1.dp, border, ChipShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = TabularNumberStyle.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = fg
            )
        )
    }
}

@Composable
private fun DeltaPill(
    trend: ProgressTrend,
    primaryText: String,
    secondaryText: String?,
    expandable: Boolean,
    expanded: Boolean,
    onClick: () -> Unit
) {
    val colors = PodhodyTheme.colors
    val (bg, fg, prefix) = when (trend) {
        ProgressTrend.UP -> Triple(colors.upContainer, colors.up, "▲ ")
        ProgressTrend.DOWN -> Triple(colors.downContainer, colors.down, "▼ ")
        ProgressTrend.MIXED -> Triple(colors.mixedContainer, colors.mixed, "± ")
        ProgressTrend.SAME -> Triple(colors.neutralContainer, colors.neutral, "= ")
        ProgressTrend.PENDING -> Triple(colors.neutralContainer, colors.textSecondary, "")
        ProgressTrend.NO_PREVIOUS -> Triple(colors.neutralContainer, colors.textMuted, "")
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(ChipShape)
            .background(bg)
            .then(if (expandable) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "$prefix$primaryText",
                style = TabularNumberStyle.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = fg
                )
            )
            if (secondaryText != null) {
                Text(
                    text = secondaryText,
                    style = TabularNumberStyle.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Normal,
                        color = fg.copy(alpha = 0.85f)
                    )
                )
            }
        }
        if (expandable) {
            Spacer(modifier = Modifier.width(2.dp))
            Icon(
                imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun PerSetDeltaRow(delta: SetDelta) {
    val colors = PodhodyTheme.colors
    val curText = delta.current?.let { Formatters.formatSetShort(it) } ?: "—"
    val prevText = delta.previous?.let { Formatters.formatSetShort(it) } ?: "—"

    val (badgeText, badgeColor) = when {
        delta.current != null && delta.previous == null -> "новый" to colors.up
        delta.current == null && delta.previous != null -> "пропущен" to colors.textMuted
        else -> {
            val parts = mutableListOf<String>()
            val wDelta = delta.weightDelta
            if (wDelta != null && abs(wDelta) > 0.05) {
                parts.add("${Formatters.formatSignedWeight(wDelta)} кг")
            }
            val vDelta = delta.volumeDelta
            val hasDynamic = delta.current?.isDynamic == true || delta.previous?.isDynamic == true
            if (hasDynamic && vDelta != null && abs(vDelta) > 0.5) {
                parts.add("${Formatters.formatSignedVolume(vDelta)} кг объём")
            } else {
                val rDelta = delta.repsDelta
                if (rDelta != null && rDelta != 0) {
                    parts.add("${Formatters.formatSignedInt(rDelta)} повт")
                }
            }
            val txt = if (parts.isEmpty()) "=" else parts.joinToString(", ")
            val col: Color = when (delta.trend) {
                ProgressTrend.UP -> colors.up
                ProgressTrend.DOWN -> colors.down
                ProgressTrend.MIXED -> colors.mixed
                else -> colors.textSecondary
            }
            txt to col
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "#${delta.index}: $curText  (было $prevText)",
            style = TabularNumberStyle.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                color = colors.textPrimary
            )
        )
        Text(
            text = badgeText,
            style = TabularNumberStyle.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = badgeColor
            )
        )
    }
}
