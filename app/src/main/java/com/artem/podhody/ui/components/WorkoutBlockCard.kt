package com.artem.podhody.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.artem.podhody.domain.Formatters
import com.artem.podhody.domain.model.SetData
import com.artem.podhody.ui.theme.PodhodyTheme
import com.artem.podhody.ui.theme.TabularNumberStyle
import com.artem.podhody.ui.theme.blockAccentColor
import com.artem.podhody.ui.viewmodel.BlockUiItem
import com.artem.podhody.ui.viewmodel.ExerciseUiItem
import kotlin.math.abs

private val FullBlockShape = RoundedCornerShape(16.dp)
private val TopBlockShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
private val BottomBlockShape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
private val PillShape = RoundedCornerShape(8.dp)

@Composable
fun BlockHeaderRow(
    block: BlockUiItem,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    isFirstBlock: Boolean,
    onToggleCollapse: () -> Unit,
    onEditBlock: () -> Unit,
    onMoveBlockUp: () -> Unit,
    onMoveBlockDown: () -> Unit,
    onDeleteBlock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PodhodyTheme.colors
    val accent = blockAccentColor(block.colorIndex)
    var menuExpanded by remember { mutableStateOf(false) }

    val topGap = if (isFirstBlock) 0.dp else 12.dp
    val roundBottom = block.isCollapsed

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = topGap)
            .blockCardPart(
                bgColor = colors.blockSurface,
                borderColor = colors.blockBorder,
                accentColor = accent,
                roundTop = true,
                roundBottom = roundBottom
            )
            .clickable(onClick = onToggleCollapse)
            .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (block.isCollapsed) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = block.title,
                color = colors.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val summaryParts = buildList {
                add("${block.exercises.size} упр")
                if (block.summary.totalWorkingSets > 0) {
                    add("${block.summary.totalWorkingSets} подх")
                }
                if (block.summary.totalVolume > 0.5) {
                    add(Formatters.formatVolumeKg(block.summary.totalVolume))
                }
            }
            Text(
                text = summaryParts.joinToString(" · "),
                style = TabularNumberStyle.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    color = colors.textSecondary
                )
            )
        }

        // Mini block delta pill (supports both weighted tonnage delta & bodyweight up/down count)
        val delta = block.summary.volumeDelta
        when {
            delta != null && abs(delta) > 0.5 -> {
                val isUp = delta > 0
                Box(
                    modifier = Modifier
                        .clip(PillShape)
                        .background(if (isUp) colors.upContainer else colors.downContainer)
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${if (isUp) "▲" else "▼"} ${Formatters.formatSignedVolume(delta)} кг",
                        style = TabularNumberStyle.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isUp) colors.up else colors.down
                        )
                    )
                }
                Spacer(modifier = Modifier.width(2.dp))
            }
            block.summary.upCount > 0 || block.summary.downCount > 0 -> {
                val isUp = block.summary.upCount >= block.summary.downCount
                val badgeText = if (isUp) "▲ ${block.summary.upCount}" else "▼ ${block.summary.downCount}"
                Box(
                    modifier = Modifier
                        .clip(PillShape)
                        .background(if (isUp) colors.upContainer else colors.downContainer)
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = TabularNumberStyle.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isUp) colors.up else colors.down
                        )
                    )
                }
                Spacer(modifier = Modifier.width(2.dp))
            }
        }

        Box {
            IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Меню блока",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (menuExpanded) {
                DropdownMenu(
                    expanded = true,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Переименовать и цвет") },
                        onClick = {
                            menuExpanded = false
                            onEditBlock()
                        }
                    )
                    if (canMoveUp) {
                        DropdownMenuItem(
                            text = { Text("Поднять выше") },
                            onClick = {
                                menuExpanded = false
                                onMoveBlockUp()
                            }
                        )
                    }
                    if (canMoveDown) {
                        DropdownMenuItem(
                            text = { Text("Опустить ниже") },
                            onClick = {
                                menuExpanded = false
                                onMoveBlockDown()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Удалить блок", color = colors.down) },
                        onClick = {
                            menuExpanded = false
                            onDeleteBlock()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun BlockEmptyRow(
    colorIndex: Int,
    modifier: Modifier = Modifier
) {
    val colors = PodhodyTheme.colors
    val accent = blockAccentColor(colorIndex)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .blockCardPart(
                bgColor = colors.blockSurface,
                borderColor = colors.blockBorder,
                accentColor = accent,
                roundTop = false,
                roundBottom = false
            )
            .padding(start = 18.dp, end = 12.dp, top = 4.dp, bottom = 4.dp)
    ) {
        Text(
            text = "Пока нет упражнений — добавьте первое",
            color = colors.textMuted,
            fontSize = 13.sp
        )
    }
}

@Composable
fun BlockExerciseRow(
    colorIndex: Int,
    exercise: ExerciseUiItem,
    onAddSetClick: () -> Unit,
    onEditSetClick: (SetData) -> Unit,
    onOpenHistory: () -> Unit,
    onRenameExercise: () -> Unit,
    onDeleteExercise: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PodhodyTheme.colors
    val accent = blockAccentColor(colorIndex)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .blockCardPart(
                bgColor = colors.blockSurface,
                borderColor = colors.blockBorder,
                accentColor = accent,
                roundTop = false,
                roundBottom = false
            )
            .padding(start = 14.dp, end = 10.dp, top = 4.dp, bottom = 4.dp)
    ) {
        ExerciseCard(
            item = exercise,
            onAddSetClick = onAddSetClick,
            onEditSetClick = onEditSetClick,
            onOpenHistory = onOpenHistory,
            onRenameExercise = onRenameExercise,
            onDeleteExercise = onDeleteExercise
        )
    }
}

@Composable
fun BlockFooterRow(
    colorIndex: Int,
    onAddExercise: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PodhodyTheme.colors
    val accent = blockAccentColor(colorIndex)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .blockCardPart(
                bgColor = colors.blockSurface,
                borderColor = colors.blockBorder,
                accentColor = accent,
                roundTop = false,
                roundBottom = true
            )
            .padding(start = 14.dp, end = 10.dp, top = 2.dp, bottom = 8.dp)
    ) {
        TextButton(
            onClick = onAddExercise,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = colors.primaryAccent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Добавить упражнение",
                color = colors.primaryAccent,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

private fun Modifier.blockCardPart(
    bgColor: Color,
    borderColor: Color,
    accentColor: Color,
    roundTop: Boolean,
    roundBottom: Boolean
): Modifier {
    val shape = when {
        roundTop && roundBottom -> FullBlockShape
        roundTop -> TopBlockShape
        roundBottom -> BottomBlockShape
        else -> RectangleShape
    }
    return this
        .clip(shape)
        .background(bgColor)
        .drawBehind {
            val accentW = 4.dp.toPx()
            val strokePx = 1.dp.toPx()
            val halfStroke = strokePx / 2f
            val r = 16.dp.toPx()
            val w = size.width
            val h = size.height

            // Left color accent bar (clipped cleanly by outer shape)
            drawRect(
                color = accentColor,
                topLeft = Offset.Zero,
                size = Size(accentW, h)
            )

            // Crisp outer border without horizontal seams between stitched rows
            when {
                roundTop && roundBottom -> {
                    val path = Path().apply {
                        moveTo(halfStroke, h - r)
                        lineTo(halfStroke, r)
                        arcTo(
                            rect = Rect(halfStroke, halfStroke, r * 2f, r * 2f),
                            startAngleDegrees = 180f,
                            sweepAngleDegrees = 90f,
                            forceMoveTo = false
                        )
                        lineTo(w - r, halfStroke)
                        arcTo(
                            rect = Rect(w - r * 2f, halfStroke, w - halfStroke, r * 2f),
                            startAngleDegrees = 270f,
                            sweepAngleDegrees = 90f,
                            forceMoveTo = false
                        )
                        lineTo(w - halfStroke, h - r)
                        arcTo(
                            rect = Rect(w - r * 2f, h - r * 2f, w - halfStroke, h - halfStroke),
                            startAngleDegrees = 0f,
                            sweepAngleDegrees = 90f,
                            forceMoveTo = false
                        )
                        lineTo(r, h - halfStroke)
                        arcTo(
                            rect = Rect(halfStroke, h - r * 2f, r * 2f, h - halfStroke),
                            startAngleDegrees = 90f,
                            sweepAngleDegrees = 90f,
                            forceMoveTo = false
                        )
                        close()
                    }
                    drawPath(path = path, color = borderColor, style = Stroke(width = strokePx))
                }

                roundTop -> {
                    val path = Path().apply {
                        moveTo(halfStroke, h)
                        lineTo(halfStroke, r)
                        arcTo(
                            rect = Rect(halfStroke, halfStroke, r * 2f, r * 2f),
                            startAngleDegrees = 180f,
                            sweepAngleDegrees = 90f,
                            forceMoveTo = false
                        )
                        lineTo(w - r, halfStroke)
                        arcTo(
                            rect = Rect(w - r * 2f, halfStroke, w - halfStroke, r * 2f),
                            startAngleDegrees = 270f,
                            sweepAngleDegrees = 90f,
                            forceMoveTo = false
                        )
                        lineTo(w - halfStroke, h)
                    }
                    drawPath(path = path, color = borderColor, style = Stroke(width = strokePx))
                }

                roundBottom -> {
                    val path = Path().apply {
                        moveTo(halfStroke, 0f)
                        lineTo(halfStroke, h - r)
                        arcTo(
                            rect = Rect(halfStroke, h - r * 2f, r * 2f, h - halfStroke),
                            startAngleDegrees = 180f,
                            sweepAngleDegrees = -90f,
                            forceMoveTo = false
                        )
                        lineTo(w - r, h - halfStroke)
                        arcTo(
                            rect = Rect(w - r * 2f, h - r * 2f, w - halfStroke, h - halfStroke),
                            startAngleDegrees = 90f,
                            sweepAngleDegrees = -90f,
                            forceMoveTo = false
                        )
                        lineTo(w - halfStroke, 0f)
                    }
                    drawPath(path = path, color = borderColor, style = Stroke(width = strokePx))
                }

                else -> {
                    drawLine(
                        color = borderColor,
                        start = Offset(halfStroke, 0f),
                        end = Offset(halfStroke, h),
                        strokeWidth = strokePx
                    )
                    drawLine(
                        color = borderColor,
                        start = Offset(w - halfStroke, 0f),
                        end = Offset(w - halfStroke, h),
                        strokeWidth = strokePx
                    )
                }
            }
        }
}
