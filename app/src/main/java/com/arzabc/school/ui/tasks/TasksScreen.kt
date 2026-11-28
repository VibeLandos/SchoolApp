package com.arzabc.school.ui.tasks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arzabc.school.R
import com.arzabc.school.data.Dates
import com.arzabc.school.data.Homework
import com.arzabc.school.data.HomeworkPhoto
import com.arzabc.school.data.Lesson
import com.arzabc.school.data.SubjectIcon
import com.arzabc.school.data.subjectFor
import com.arzabc.school.ui.components.GlassAddPill
import com.arzabc.school.ui.components.Md3TopHeader
import com.arzabc.school.ui.components.SubjectIconBadge
import com.arzabc.school.ui.components.SubjectIconPickerSheet
import com.arzabc.school.ui.components.isGlassStyle
import com.arzabc.school.ui.theme.LocalGlassTokens
import com.arzabc.school.ui.theme.glassSurface
import java.time.LocalDate
import kotlinx.coroutines.delay

enum class TasksFilter {
    All,
    Active,
    Today,
    Overdue,
    Done,
}

@Composable
fun TasksScreen(
    homework: List<Homework>,
    lessons: List<Lesson>,
    photos: List<HomeworkPhoto> = emptyList(),
    onToggleHomework: (Homework) -> Unit,
    onOpenHomework: (Homework) -> Unit,
    onAddHomework: () -> Unit,
    onClearCompleted: () -> Unit = {},
    onOpenProfile: () -> Unit,
    subjectIcons: Map<String, String> = emptyMap(),
    onSetSubjectIcon: (subject: String, iconKey: String) -> Unit = { _, _ -> },
) {
    var filter by remember { mutableStateOf(TasksFilter.All) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var confirmClearDone by remember { mutableStateOf(false) }
    var iconPickerSubject by remember { mutableStateOf<String?>(null) }

    var today by remember { mutableStateOf(LocalDate.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            today = LocalDate.now()
            delay(60_000)
        }
    }
    val todayEpoch = today.toEpochDay()
    val photosByHomework = remember(photos) { photos.groupBy { it.homeworkId } }

    val overdueCount = remember(homework, todayEpoch) {
        homework.count { it.epochDay < todayEpoch && !it.isDone }
    }

    val filteredHomework = remember(homework, lessons, filter, searchQuery, todayEpoch) {
        val base = when (filter) {
            TasksFilter.All -> homework.sortedWith(
                compareBy<Homework> { it.isDone }
                    .thenBy { if (it.isDone) -it.epochDay else it.epochDay }
                    .thenBy { it.period },
            )
            TasksFilter.Active -> homework.filter { !it.isDone }
                .sortedWith(compareBy<Homework> { it.epochDay }.thenBy { it.period })
            TasksFilter.Today -> homework.filter { it.epochDay == todayEpoch }
                .sortedWith(compareBy<Homework> { it.isDone }.thenBy { it.period })
            TasksFilter.Overdue -> homework.filter { it.epochDay < todayEpoch && !it.isDone }
                .sortedWith(compareBy<Homework> { it.epochDay }.thenBy { it.period })
            TasksFilter.Done -> homework.filter { it.isDone }
                .sortedWith(compareByDescending<Homework> { it.epochDay }.thenBy { it.period })
        }
        val query = searchQuery.trim()
        if (query.isEmpty()) {
            base
        } else {
            base.filter { item ->
                val subj = subjectFor(item, lessons).orEmpty()
                item.description.contains(query, ignoreCase = true) ||
                    subj.contains(query, ignoreCase = true)
            }
        }
    }

    val totalCount = homework.size
    val doneCount = remember(homework) { homework.count { it.isDone } }
    val remainingCount = totalCount - doneCount
    val glass = isGlassStyle()
    val tokens = LocalGlassTokens.current
    val scheme = MaterialTheme.colorScheme

    val animatedProgress by animateFloatAsState(
        targetValue = if (totalCount > 0) doneCount.toFloat() / totalCount else 0f,
        label = "tasks_progress",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (glass) Color.Transparent else scheme.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Md3TopHeader(
                subtitle = pluralStringResource(R.plurals.task_remaining, remainingCount, remainingCount),
                title = stringResource(R.string.tasks_title),
                onAvatarClick = onOpenProfile,
                extraActions = {
                    IconButton(
                        onClick = {
                            if (searchOpen) {
                                searchQuery = ""
                            }
                            searchOpen = !searchOpen
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (glass) tokens.subtle else scheme.surfaceContainerHigh),
                    ) {
                        Icon(
                            imageVector = if (searchOpen) Icons.Filled.Close else Icons.Outlined.Search,
                            contentDescription = stringResource(R.string.tasks_search_cd),
                            tint = if (glass) tokens.text else scheme.onSurface,
                        )
                    }
                },
            )

            AnimatedVisibility(visible = searchOpen) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.tasks_search_hint)) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = null)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }

            // Filter Chips
            val chipSelectedBg = when {
                glass && tokens.darkChrome -> Color.White.copy(alpha = 0.22f)
                glass -> Color.White.copy(alpha = 0.92f)
                else -> scheme.secondaryContainer
            }
            val chipSelectedFg = when {
                glass && tokens.darkChrome -> Color.White
                glass -> Color(0xFF111111)
                else -> scheme.onSecondaryContainer
            }
            val chipUnselectedBg = if (glass) tokens.subtle else Color.Transparent
            val chipUnselectedFg = if (glass) tokens.textSecondary else scheme.onSurfaceVariant
            val chipColors = FilterChipDefaults.filterChipColors(
                containerColor = chipUnselectedBg,
                labelColor = chipUnselectedFg,
                selectedContainerColor = chipSelectedBg,
                selectedLabelColor = chipSelectedFg,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = filter == TasksFilter.All,
                    onClick = { filter = TasksFilter.All },
                    label = { Text(stringResource(R.string.filter_all), fontSize = 14.sp) },
                    shape = RoundedCornerShape(12.dp),
                    colors = chipColors,
                )
                FilterChip(
                    selected = filter == TasksFilter.Active,
                    onClick = { filter = TasksFilter.Active },
                    label = { Text(stringResource(R.string.tasks_filter_active), fontSize = 14.sp) },
                    shape = RoundedCornerShape(12.dp),
                    colors = chipColors,
                )
                FilterChip(
                    selected = filter == TasksFilter.Today,
                    onClick = { filter = TasksFilter.Today },
                    label = { Text(stringResource(R.string.tasks_filter_today), fontSize = 14.sp) },
                    shape = RoundedCornerShape(12.dp),
                    colors = chipColors,
                )
                FilterChip(
                    selected = filter == TasksFilter.Overdue,
                    onClick = { filter = TasksFilter.Overdue },
                    label = {
                        val label = stringResource(R.string.tasks_filter_overdue)
                        Text(if (overdueCount > 0) "$label ($overdueCount)" else label, fontSize = 14.sp)
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = chipColors,
                )
                FilterChip(
                    selected = filter == TasksFilter.Done,
                    onClick = { filter = TasksFilter.Done },
                    label = { Text(stringResource(R.string.tasks_filter_done), fontSize = 14.sp) },
                    shape = RoundedCornerShape(12.dp),
                    colors = chipColors,
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = if (glass) 156.dp else 96.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Progress Card
                item {
                    val progressMod = if (glass) {
                        Modifier.fillMaxWidth().glassSurface(tokens, 32.dp)
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(32.dp))
                            .background(scheme.primaryContainer)
                    }
                    val heroFg = if (glass) tokens.text else scheme.onPrimaryContainer
                    val heroSub = if (glass) tokens.textSecondary else scheme.onPrimaryContainer.copy(alpha = 0.8f)
                    Box(
                        modifier = progressMod.padding(horizontal = 24.dp, vertical = 18.dp),
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (totalCount > 0 && remainingCount == 0) {
                                            stringResource(R.string.tasks_all_done_banner)
                                        } else {
                                            stringResource(R.string.tasks_progress, doneCount, totalCount)
                                        },
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = heroFg,
                                    )
                                    if (totalCount > 0 && remainingCount == 0) {
                                        Text(
                                            text = stringResource(R.string.tasks_progress, doneCount, totalCount),
                                            fontSize = 13.sp,
                                            color = heroSub,
                                        )
                                    }
                                }
                                if (doneCount > 0) {
                                    TextButton(
                                        onClick = { confirmClearDone = true },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteSweep,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(stringResource(R.string.tasks_clear_done), fontSize = 13.sp)
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (glass) tokens.subtle else scheme.surfaceContainerHigh),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(animatedProgress.coerceIn(0f, 1f))
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (glass) tokens.accent else scheme.primary),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }

                if (filteredHomework.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            val emptyText = if (searchQuery.isNotBlank()) {
                                stringResource(R.string.tasks_empty_search)
                            } else {
                                when (filter) {
                                    TasksFilter.All -> stringResource(R.string.tasks_empty_day)
                                    TasksFilter.Active -> stringResource(R.string.tasks_empty_active)
                                    TasksFilter.Today -> stringResource(R.string.tasks_empty_today)
                                    TasksFilter.Overdue -> stringResource(R.string.tasks_empty_overdue)
                                    TasksFilter.Done -> stringResource(R.string.tasks_empty_done)
                                }
                            }
                            Text(
                                text = emptyText,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (glass) tokens.text else scheme.onSurface,
                            )
                        }
                    }
                } else {
                    items(filteredHomework, key = { it.id }) { item ->
                        val date = LocalDate.ofEpochDay(item.epochDay)
                        val isOverdue = item.epochDay < todayEpoch && !item.isDone
                        val dateLabel = when {
                            item.epochDay == todayEpoch -> stringResource(R.string.tasks_today)
                            item.epochDay == todayEpoch + 1 -> stringResource(R.string.tasks_tomorrow)
                            isOverdue -> "${stringResource(R.string.overdue)} · ${Dates.formatDayMonth(date)}"
                            else -> Dates.formatDayMonth(date)
                        }
                        val subjectName = subjectFor(item, lessons)
                            ?: stringResource(R.string.lesson_n, item.period)
                        val photoCount = photosByHomework[item.id]?.size ?: 0
                        val taskCardMod = if (glass) {
                            Modifier.fillMaxWidth().glassSurface(tokens, 28.dp)
                        } else {
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(28.dp))
                                .background(scheme.surfaceContainer)
                        }
                        val activeAccent = if (glass) tokens.accent else scheme.primary

                        Row(
                            modifier = taskCardMod
                                .alpha(if (item.isDone) 0.72f else 1f)
                                .clickable { onOpenHomework(item) }
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // Circular Checkbox
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(if (item.isDone) activeAccent else Color.Transparent)
                                    .border(
                                        width = if (item.isDone) 0.dp else 2.dp,
                                        color = if (item.isDone) Color.Transparent else if (glass) tokens.border else scheme.outline,
                                        shape = CircleShape,
                                    )
                                    .clickable { onToggleHomework(item) },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (item.isDone) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = if (glass) Color.White else scheme.onPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }

                            Spacer(Modifier.width(14.dp))

                            SubjectIconBadge(
                                icon = SubjectIcon.resolve(subjectName, subjectIcons),
                                size = 44.dp,
                                iconSize = 24.dp,
                                shape = RoundedCornerShape(14.dp),
                                onClick = { iconPickerSubject = subjectName },
                            )

                            Spacer(Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                val titleText = when {
                                    item.description.isNotBlank() -> item.description
                                    photoCount > 0 -> stringResource(R.string.tasks_photo_only, photoCount)
                                    else -> stringResource(R.string.tasks_no_description)
                                }
                                Text(
                                    text = titleText,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Medium,
                                    textDecoration = if (item.isDone) TextDecoration.LineThrough else TextDecoration.None,
                                    color = if (item.isDone) {
                                        if (glass) tokens.textSecondary else scheme.onSurfaceVariant
                                    } else {
                                        if (glass) tokens.text else scheme.onSurface
                                    },
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(2.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "$subjectName · $dateLabel",
                                        fontSize = 14.sp,
                                        color = if (isOverdue) {
                                            scheme.error
                                        } else if (glass) {
                                            tokens.textSecondary
                                        } else {
                                            scheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.weight(1f, fill = false),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (photoCount > 0 && item.description.isNotBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.PhotoCamera,
                                                contentDescription = null,
                                                tint = activeAccent,
                                                modifier = Modifier.size(13.dp),
                                            )
                                            Text(
                                                text = photoCount.toString(),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = activeAccent,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Extended Floating Action Button
        if (glass) {
            GlassAddPill(
                label = stringResource(R.string.add_homework),
                onClick = onAddHomework,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 92.dp),
            )
        } else {
            ExtendedFloatingActionButton(
                onClick = onAddHomework,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 16.dp),
                containerColor = scheme.primaryContainer,
                contentColor = scheme.onPrimaryContainer,
                shape = RoundedCornerShape(16.dp),
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.tasks_add_btn), fontSize = 16.sp, fontWeight = FontWeight.Medium) },
            )
        }
    }

    if (confirmClearDone) {
        AlertDialog(
            onDismissRequest = { confirmClearDone = false },
            title = { Text(stringResource(R.string.tasks_clear_done_title)) },
            text = { Text(stringResource(R.string.tasks_clear_done_body, doneCount)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClearDone = false
                        onClearCompleted()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = scheme.error),
                ) {
                    Text(stringResource(R.string.tasks_delete_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearDone = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    iconPickerSubject?.let { subj ->
        SubjectIconPickerSheet(
            subject = subj,
            currentIcon = SubjectIcon.resolve(subj, subjectIcons),
            onDismiss = { iconPickerSubject = null },
            onConfirm = { icon ->
                onSetSubjectIcon(subj, icon.key)
                iconPickerSubject = null
            },
        )
    }
}
