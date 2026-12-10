package com.artem.podhody.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.artem.podhody.domain.Formatters
import com.artem.podhody.ui.theme.PodhodyTheme
import com.artem.podhody.ui.theme.TabularNumberStyle
import com.artem.podhody.ui.viewmodel.RestTimerState

@Composable
fun RestTimerBar(
    state: RestTimerState,
    onSelectPreset: (Int) -> Unit,
    onToggleRunning: () -> Unit,
    onAdjustSeconds: (Int) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PodhodyTheme.colors
    val presets = listOf(60, 90, 120, 180)
    val progress = if (state.totalSeconds > 0) {
        (state.remainingSeconds.toFloat() / state.totalSeconds.toFloat()).coerceIn(0f, 1f)
    } else 0f

    AnimatedVisibility(
        visible = state.isExpanded,
        enter = expandVertically(),
        exit = shrinkVertically(),
        modifier = modifier
    ) {
        Surface(
            color = colors.blockSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, colors.blockBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Таймер отдыха",
                            color = colors.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = Formatters.formatTimerSeconds(state.remainingSeconds),
                            style = TabularNumberStyle.copy(
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (state.remainingSeconds == 0) colors.up else colors.textPrimary
                            )
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SmallTimerActionChip(
                            label = "-15с",
                            onClick = { onAdjustSeconds(-15) }
                        )
                        SmallTimerActionChip(
                            label = "+15с",
                            onClick = { onAdjustSeconds(15) }
                        )
                        Surface(
                            color = colors.primaryAccent,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onToggleRunning() }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (state.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (state.isRunning) "Пауза" else "Старт",
                                    tint = colors.onPrimaryAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onReset,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Сброс",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = colors.primaryAccent,
                    trackColor = colors.exerciseSurface
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { sec ->
                        val selected = state.totalSeconds == sec && state.remainingSeconds > 0
                        Surface(
                            color = if (selected) colors.primaryAccent.copy(alpha = 0.16f) else colors.exerciseSurface,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(
                                1.dp,
                                if (selected) colors.primaryAccent.copy(alpha = 0.6f) else colors.chipBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSelectPreset(sec) }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 6.dp)
                            ) {
                                Text(
                                    text = "${sec}с",
                                    style = TabularNumberStyle.copy(
                                        fontSize = 12.sp,
                                        color = if (selected) colors.primaryAccent else colors.textSecondary
                                    )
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
private fun SmallTimerActionChip(
    label: String,
    onClick: () -> Unit
) {
    val colors = PodhodyTheme.colors
    Surface(
        color = colors.exerciseSurface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, colors.chipBorder),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
    ) {
        Text(
            text = label,
            style = TabularNumberStyle.copy(
                fontSize = 12.sp,
                color = colors.textPrimary
            ),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
        )
    }
}
