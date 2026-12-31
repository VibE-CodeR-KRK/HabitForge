package com.example.habitforge.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.habitforge.logic.HabitRules
import com.example.habitforge.logic.HabitTemplate
import com.example.habitforge.logic.HabitType
import com.example.habitforge.ui.components.AddHabitSheet
import com.example.habitforge.ui.components.HabitDetailSheet
import com.example.habitforge.ui.components.LevelUpBanner
import com.example.habitforge.ui.components.RelapseDialog
import com.example.habitforge.ui.components.formatReminderTime
import com.example.habitforge.viewmodel.HabitCardState
import com.example.habitforge.viewmodel.HomeUiState

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onToggleHabitToday: (Long) -> Unit,
    onAddTemplate: (HabitTemplate, Int, Int) -> Unit,
    onAddCustom: (String, String, HabitType, Int, Int) -> Unit,
    onLogRelapse: (Long, String) -> Unit,
    onUpdateReminder: (Long, Int, Int, Boolean) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onTogglePrivacyLock: () -> Unit,
    onDismissLevelUp: () -> Unit,
    onDismissResetBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddSheet by remember { mutableStateOf(false) }
    var selectedDetailHabitId by remember { mutableStateOf<Long?>(null) }
    var relapseTargetHabit by remember { mutableStateOf<HabitCardState?>(null) }

    val selectedDetailHabit = uiState.allHabits.firstOrNull { it.id == selectedDetailHabitId }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
        ) {
            item(key = "header") {
                HomeHeaderRow(
                    privacyLockEnabled = uiState.privacyLockEnabled,
                    hasQuitHabits = uiState.quitHabits.isNotEmpty(),
                    onTogglePrivacyLock = onTogglePrivacyLock
                )
            }

            item(key = "level_up") {
                LevelUpBanner(
                    message = uiState.levelUpBannerMessage,
                    level = uiState.level,
                    onDismiss = onDismissLevelUp
                )
            }

            item(key = "hero_xp") {
                HeroXpProgressCard(uiState = uiState)
            }

            if (uiState.neutralResetBanner != null) {
                item(key = "reset_banner") {
                    NeutralResetBanner(
                        message = uiState.neutralResetBanner,
                        onDismiss = onDismissResetBanner
                    )
                }
            }

            if (!uiState.isLoading && uiState.allHabits.isEmpty()) {
                item(key = "empty_state") {
                    EmptyHabitsCard(onAddClick = { showAddSheet = true })
                }
            }

            if (uiState.buildHabits.isNotEmpty()) {
                item(key = "build_header") {
                    SectionLabel(
                        title = stringResource(R.string.section_build),
                        count = "${uiState.buildHabits.count { it.completedToday }}/${uiState.buildHabits.size}"
                    )
                }
                items(uiState.buildHabits, key = { "habit_${it.id}" }) { habit ->
                    HabitRowCard(
                        habit = habit,
                        maskPrivate = uiState.privacyLockEnabled,
                        onToggle = { onToggleHabitToday(habit.id) },
                        onClick = { selectedDetailHabitId = habit.id },
                        onRelapseClick = null
                    )
                }
            }

            if (uiState.quitHabits.isNotEmpty()) {
                item(key = "quit_header") {
                    SectionLabel(
                        title = stringResource(R.string.section_quit),
                        count = "${uiState.quitHabits.count { it.completedToday }}/${uiState.quitHabits.size}"
                    )
                }
                items(uiState.quitHabits, key = { "habit_${it.id}" }) { habit ->
                    HabitRowCard(
                        habit = habit,
                        maskPrivate = uiState.privacyLockEnabled,
                        onToggle = { onToggleHabitToday(habit.id) },
                        onClick = { selectedDetailHabitId = habit.id },
                        onRelapseClick = { relapseTargetHabit = habit }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddSheet = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 18.dp)
                .testTag("add_habit_fab")
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = stringResource(R.string.add_habit_cd),
                modifier = Modifier.size(26.dp)
            )
        }
    }

    if (showAddSheet) {
        AddHabitSheet(
            onDismiss = { showAddSheet = false },
            onAddTemplate = onAddTemplate,
            onAddCustom = onAddCustom
        )
    }

    if (selectedDetailHabit != null) {
        HabitDetailSheet(
            habit = selectedDetailHabit,
            maskPrivate = uiState.privacyLockEnabled,
            onDismiss = { selectedDetailHabitId = null },
            onUpdateReminder = { h, m, enabled ->
                onUpdateReminder(selectedDetailHabit.id, h, m, enabled)
            },
            onRequestRelapse = { relapseTargetHabit = selectedDetailHabit },
            onDelete = { onDeleteHabit(selectedDetailHabit.id) }
        )
    }

    val target = relapseTargetHabit
    if (target != null) {
        val visibleName = if (target.isPrivate && uiState.privacyLockEnabled) "this private habit" else target.name
        RelapseDialog(
            displayName = visibleName,
            currentTotalXp = uiState.totalXp,
            onConfirmRelapse = { note ->
                onLogRelapse(target.id, note)
                relapseTargetHabit = null
            },
            onDismiss = { relapseTargetHabit = null }
        )
    }
}

@Composable
private fun HomeHeaderRow(
    privacyLockEnabled: Boolean,
    hasQuitHabits: Boolean,
    onTogglePrivacyLock: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
    ) {
        Column {
            Text(
                text = "HABITFORGE",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                letterSpacing = 0.8.sp
            )
            Text(
                text = "100% on-device • zero cloud",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (hasQuitHabits) {
            Surface(
                onClick = onTogglePrivacyLock,
                color = if (privacyLockEnabled) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                contentColor = if (privacyLockEnabled) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    1.dp,
                    if (privacyLockEnabled) MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                    else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.testTag("privacy_lock_toggle_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = if (privacyLockEnabled) Icons.Filled.Lock else Icons.Filled.LockOpen,
                        contentDescription = stringResource(
                            if (privacyLockEnabled) R.string.privacy_lock_disable_cd
                            else R.string.privacy_lock_enable_cd
                        ),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (privacyLockEnabled) "LOCKED" else "VISIBLE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroXpProgressCard(uiState: HomeUiState) {
    val animatedLevelProgress by animateFloatAsState(
        targetValue = uiState.levelProgress,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "xp_progress"
    )
    val animatedTodayProgress by animateFloatAsState(
        targetValue = uiState.todayFraction,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "today_progress"
    )

    val gradientBrush = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
            MaterialTheme.colorScheme.surfaceContainer
        )
    )

    Surface(
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_xp_card")
    ) {
        Column(
            modifier = Modifier
                .background(gradientBrush)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "LVL",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${uiState.level}",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Column {
                        Text(
                            text = "${uiState.totalXp} XP",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${uiState.xpInLevel}/100 XP to Level ${uiState.level + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    color = if (uiState.allDoneBonusClaimed) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = if (uiState.allDoneBonusClaimed) "BONUS ✓" else "+${HabitRules.DAILY_ALL_COMPLETE_BONUS_XP} XP SWEEP",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (uiState.allDoneBonusClaimed) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // XP Level Bar
            LinearProgressIndicator(
                progress = { animatedLevelProgress },
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(8.dp))
            )

            // Today's completion bar
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "TODAY'S COMPLETION",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${uiState.doneToday} / ${uiState.totalToday}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                LinearProgressIndicator(
                    progress = { animatedTodayProgress },
                    color = if (uiState.totalToday > 0 && uiState.doneToday == uiState.totalToday) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .testTag("today_completion_progress_bar")
                )
            }
        }
    }
}

@Composable
private fun NeutralResetBanner(
    message: String,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(visible = true, enter = fadeIn(), exit = fadeOut()) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("neutral_reset_banner")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.RestartAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "$message XP and level unchanged.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Dismiss reset message",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(
    title: String,
    count: String
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, start = 2.dp, end = 2.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = count,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun HabitRowCard(
    habit: HabitCardState,
    maskPrivate: Boolean,
    onToggle: () -> Unit,
    onClick: () -> Unit,
    onRelapseClick: (() -> Unit)?
) {
    val visibleName = if (habit.isPrivate && maskPrivate) {
        stringResource(R.string.private_habit_masked)
    } else {
        habit.name
    }
    val visibleEmoji = if (habit.isPrivate && maskPrivate) "🔒" else habit.emoji
    val checkScale by animateFloatAsState(
        targetValue = if (habit.completedToday) 1.06f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "check_scale"
    )

    Surface(
        color = if (habit.completedToday) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            width = 1.dp,
            color = if (habit.completedToday) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("habit_card_${habit.id}")
    ) {
        Column(
            modifier = Modifier.padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Text(text = visibleEmoji, fontSize = 22.sp)
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = visibleName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (habit.isPrivate) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "Private habit",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (habit.showFlame) {
                                Icon(
                                    imageVector = Icons.Filled.LocalFireDepartment,
                                    contentDescription = "Flame streak",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = "${habit.currentStreak}d streak",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (habit.showFlame) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }

                        if (habit.reminderEnabled) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = formatReminderTime(habit.reminderHour, habit.reminderMinute),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // 48dp+ touch target check button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .scale(checkScale)
                        .background(
                            if (habit.completedToday) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                        .clickable(onClick = onToggle)
                        .testTag("habit_check_${habit.id}")
                ) {
                    if (habit.completedToday) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = stringResource(R.string.habit_check_done_cd),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    } else {
                        Text(
                            text = "+10",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Quit habit clean-day milestone strip + relapse button
            if (habit.type == HabitType.QUIT) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.32f))
                        .padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${habit.cleanDuration.formattedCompact} clean • Next milestone: ${habit.nextMilestoneDays}d",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        LinearProgressIndicator(
                            progress = { habit.cleanMilestoneProgress },
                            color = MaterialTheme.colorScheme.secondary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                    if (onRelapseClick != null) {
                        TextButton(
                            onClick = onRelapseClick,
                            modifier = Modifier.testTag("relapse_button_${habit.id}")
                        ) {
                            Text(
                                text = stringResource(R.string.action_relapse),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyHabitsCard(onAddClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("empty_habits_card")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(28.dp)
        ) {
            Text(text = "🔥", fontSize = 44.sp)
            Text(
                text = stringResource(R.string.empty_habits_title),
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = stringResource(R.string.empty_habits_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onAddClick,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("empty_add_habit_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.empty_habits_action))
            }
        }
    }
}
