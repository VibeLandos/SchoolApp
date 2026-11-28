package com.arzabc.school.ui.diary

import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Grade
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.arzabc.school.R
import com.arzabc.school.data.BellSchedule
import com.arzabc.school.data.Dates
import com.arzabc.school.data.Grade
import com.arzabc.school.data.Homework
import com.arzabc.school.data.HomeworkPhoto
import com.arzabc.school.data.Lesson
import com.arzabc.school.data.NowStatus
import com.arzabc.school.data.SubjectIcon
import com.arzabc.school.data.WeekBells
import com.arzabc.school.data.nowStatus
import com.arzabc.school.ui.FeatureFlags
import com.arzabc.school.ui.components.BlobShape
import com.arzabc.school.ui.components.GlassAddPill
import com.arzabc.school.ui.components.HeroBannerCard
import com.arzabc.school.ui.components.Md3LessonCard
import com.arzabc.school.ui.components.Md3TopHeader
import com.arzabc.school.ui.components.SubjectIconBadge
import com.arzabc.school.ui.components.SubjectIconPickerSheet
import com.arzabc.school.ui.components.isGlassStyle
import com.arzabc.school.ui.theme.LocalGlassTokens
import com.arzabc.school.ui.theme.glassSurface
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DiaryScreen(
    selectedDate: LocalDate,
    weekDates: List<LocalDate>,
    lessons: List<Lesson>,
    homework: List<Homework>,
    photos: List<HomeworkPhoto>,
    grades: List<Grade>,
    weekBells: WeekBells,
    schoolDays: Int,
    onSelectDate: (LocalDate) -> Unit,
    onShiftWeek: (Int) -> Unit,
    onGoToToday: () -> Unit,
    onEditLesson: (date: LocalDate, period: Int, lesson: Lesson?) -> Unit,
    onDeleteLesson: (Lesson) -> Unit,
    onAddHomework: (lesson: Lesson, date: LocalDate) -> Unit,
    onPickHomeworkDate: (Lesson) -> Unit,
    onOpenHomework: (Homework) -> Unit,
    onToggleHomework: (Homework) -> Unit,
    onSaveGrade: (Grade) -> Unit,
    onDeleteGrade: (Grade) -> Unit,
    onAddLesson: (date: LocalDate) -> Unit,
    onOpenNow: () -> Unit,
    onOpenProfile: () -> Unit,
    subjectIcons: Map<String, String> = emptyMap(),
    onSetSubjectIcon: (subject: String, iconKey: String) -> Unit = { _, _ -> },
) {
    val lessonsByDay = remember(lessons) { lessons.groupBy { it.dayOfWeek } }
    val photosByHomework = remember(photos) { photos.groupBy { it.homeworkId } }
    var clock by remember { mutableStateOf(LocalTime.now() to LocalDate.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            clock = LocalTime.now() to LocalDate.now()
            delay(15_000)
        }
    }

    val (time, today) = clock
    val todaySchool = remember(today, schoolDays) { Dates.clampToSchoolWeek(today, schoolDays) }
    val todayStatus = remember(clock, lessons, weekBells, schoolDays) {
        nowStatus(today, time, lessons, weekBells.forDay(today.dayOfWeek.value), schoolDays)
    }

    val startPage = Dates.dayIndex(selectedDate, schoolDays)
    val pagerState = rememberPagerState(
        initialPage = startPage,
        pageCount = { weekDates.size.coerceAtLeast(1) },
    )
    val pagerScope = rememberCoroutineScope()
    val weekDatesState = rememberUpdatedState(weekDates)
    val onSelectDateState = rememberUpdatedState(onSelectDate)

    LaunchedEffect(selectedDate) {
        val target = Dates.dayIndex(selectedDate, schoolDays)
        if (pagerState.currentPage != target && !pagerState.isScrollInProgress) {
            pagerState.scrollToPage(target)
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page ->
                val date = weekDatesState.value.getOrNull(page) ?: return@collect
                onSelectDateState.value(date)
            }
    }

    val locale = Locale.getDefault()
    val headerSubtitle = remember(selectedDate, locale) {
        try {
            val pattern = DateTimeFormatter.ofPattern("EEEE, d MMMM", locale)
            selectedDate.format(pattern).replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(locale) else it.toString()
            }
        } catch (_: Exception) {
            Dates.weekdayName(selectedDate) + ", " + Dates.formatDayMonth(selectedDate)
        }
    }

    var activeLessonForMenu by remember { mutableStateOf<Pair<Lesson, LocalDate>?>(null) }
    var activeGradePickerLesson by remember { mutableStateOf<Triple<Lesson, LocalDate, Grade?>?>(null) }
    var activeIconPickerSubject by remember { mutableStateOf<String?>(null) }
    val glass = isGlassStyle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (glass) Color.Transparent else MaterialTheme.colorScheme.background),
    ) {
        Column(Modifier.fillMaxSize()) {
            Md3TopHeader(
                subtitle = headerSubtitle,
                title = stringResource(R.string.nav_diary),
                onAvatarClick = onOpenProfile,
            )

            WeekNavigationBar(
                weekDates = weekDates,
                showTodayChip = selectedDate != todaySchool,
                onPrevWeek = { onShiftWeek(-1) },
                onNextWeek = { onShiftWeek(1) },
                onGoToToday = onGoToToday,
            )

            // Day chips
            Md3WeekDayChips(
                selectedDate = selectedDate,
                weekDates = weekDates,
                today = today,
                onSelectDate = { date ->
                    onSelectDate(date)
                    val target = Dates.dayIndex(date, schoolDays)
                    pagerScope.launch { pagerState.animateScrollToPage(target) }
                },
            )

            Spacer(Modifier.height(4.dp))

            // Swipeable Pages
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                beyondBoundsPageCount = 0,
            ) { page ->
                val date = weekDates.getOrNull(page) ?: selectedDate
                DiaryDayPage(
                    date = date,
                    today = today,
                    schoolDays = schoolDays,
                    lessons = lessonsByDay[Dates.schoolDayOfWeek(date)].orEmpty(),
                    homework = homework,
                    photosByHomework = photosByHomework,
                    grades = grades,
                    bells = weekBells.forDay(Dates.schoolDayOfWeek(date)),
                    todayStatus = if (date == today) todayStatus else null,
                    subjectIcons = subjectIcons,
                    onPickIcon = { s -> activeIconPickerSubject = s },
                    onLessonClick = { lesson -> activeLessonForMenu = lesson to date },
                    onOpenHomework = onOpenHomework,
                    onToggleHomework = onToggleHomework,
                    onOpenNow = onOpenNow,
                    onAddLesson = { onAddLesson(date) },
                )
            }
        }

        // Floating Action Button to add lesson
        if (glass) {
            GlassAddPill(
                label = stringResource(R.string.add_lesson),
                onClick = { onAddLesson(selectedDate) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 92.dp),
            )
        } else {
            FloatingActionButton(
                onClick = { onAddLesson(selectedDate) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 16.dp),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = RoundedCornerShape(18.dp),
            ) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add_lesson))
            }
        }
    }

    // Action dialog when a lesson is clicked
    activeLessonForMenu?.let { (lesson, date) ->
        val existingGrade = grades.firstOrNull {
            it.subject.equals(lesson.subject, ignoreCase = true) && it.epochDay == date.toEpochDay()
        }
        val existingHw = homework.firstOrNull {
            it.epochDay == date.toEpochDay() && it.period == lesson.period
        }

        LessonActionDialog(
            lesson = lesson,
            date = date,
            existingGrade = existingGrade,
            existingHomework = existingHw,
            subjectIcons = subjectIcons,
            onDismiss = { activeLessonForMenu = null },
            onPickIcon = {
                activeLessonForMenu = null
                activeIconPickerSubject = lesson.subject
            },
            onOpenHomework = {
                activeLessonForMenu = null
                if (existingHw != null) {
                    onOpenHomework(existingHw)
                } else {
                    onAddHomework(lesson, date)
                }
            },
            onPickHomeworkDate = {
                activeLessonForMenu = null
                onPickHomeworkDate(lesson)
            },
            onPickGrade = {
                activeLessonForMenu = null
                activeGradePickerLesson = Triple(lesson, date, existingGrade)
            },
            onEditLesson = {
                activeLessonForMenu = null
                onEditLesson(date, lesson.period, lesson)
            },
            onDeleteLesson = {
                activeLessonForMenu = null
                onDeleteLesson(lesson)
            },
        )
    }

    // Quick grade picker dialog (kept in code, hidden from UI when GRADES_UI_ENABLED is false)
    if (FeatureFlags.GRADES_UI_ENABLED) {
        activeGradePickerLesson?.let { (lesson, date, existingGrade) ->
            QuickGradePickerDialog(
                subject = lesson.subject,
                existingGrade = existingGrade,
                onDismiss = { activeGradePickerLesson = null },
                onSelectGrade = { value ->
                    activeGradePickerLesson = null
                    onSaveGrade(
                        Grade(
                            id = existingGrade?.id ?: 0,
                            subject = lesson.subject,
                            value = value,
                            epochDay = date.toEpochDay(),
                            comment = "",
                        ),
                    )
                },
                onDeleteGrade = {
                    activeGradePickerLesson = null
                    if (existingGrade != null) {
                        onDeleteGrade(existingGrade)
                    }
                },
            )
        }
    }

    // Subject icon picker bottom sheet
    activeIconPickerSubject?.let { subject ->
        SubjectIconPickerSheet(
            subject = subject,
            currentIcon = SubjectIcon.resolve(subject, subjectIcons),
            onDismiss = { activeIconPickerSubject = null },
            onConfirm = { newIcon ->
                onSetSubjectIcon(subject, newIcon.key)
                activeIconPickerSubject = null
            },
        )
    }
}

@Composable
private fun WeekNavigationBar(
    weekDates: List<LocalDate>,
    showTodayChip: Boolean,
    onPrevWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onGoToToday: () -> Unit,
) {
    if (weekDates.isEmpty()) return
    val glass = isGlassStyle()
    val tokens = LocalGlassTokens.current
    val scheme = MaterialTheme.colorScheme
    val fg = if (glass) tokens.textSecondary else scheme.onSurfaceVariant
    val accent = if (glass) tokens.accent else scheme.primary
    val rangeLabel = remember(weekDates) { Dates.weekRangeLabel(weekDates) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(
            onClick = onPrevWeek,
            modifier = Modifier.size(36.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.cd_prev_week),
                tint = fg,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = rangeLabel,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = fg,
            )
            if (showTodayChip) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (glass) tokens.accent.copy(alpha = 0.16f) else scheme.secondaryContainer)
                        .clickable(onClick = onGoToToday)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.diary_today_chip),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (glass) accent else scheme.onSecondaryContainer,
                    )
                }
            }
        }

        IconButton(
            onClick = onNextWeek,
            modifier = Modifier.size(36.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = stringResource(R.string.cd_next_week),
                tint = fg,
            )
        }
    }
}

@Composable
private fun Md3WeekDayChips(
    selectedDate: LocalDate,
    weekDates: List<LocalDate>,
    today: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = isGlassStyle()
    val tokens = LocalGlassTokens.current
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        weekDates.forEach { date ->
            val isSelected = date == selectedDate
            val isToday = date == today
            val shape = RoundedCornerShape(16.dp)

            val bg = when {
                isSelected && glass && tokens.darkChrome -> Color.White.copy(alpha = 0.22f)
                isSelected && glass -> Color.White.copy(alpha = 0.92f)
                isSelected -> scheme.secondaryContainer
                glass -> tokens.subtle
                else -> scheme.surfaceContainerLow
            }

            val fg = when {
                isSelected && glass && tokens.darkChrome -> Color.White
                isSelected && glass -> Color(0xFF111111)
                isSelected -> scheme.onSecondaryContainer
                glass -> tokens.textSecondary
                else -> scheme.onSurfaceVariant
            }

            val accentColor = if (glass) tokens.accent else scheme.primary
            val borderColor = when {
                isSelected && glass -> if (tokens.darkChrome) Color.White.copy(alpha = 0.6f) else Color.White
                isSelected -> scheme.primary
                glass -> tokens.border
                else -> Color.Transparent
            }
            val borderWidth = if (isSelected) 1.5.dp else if (glass) 1.dp else 0.dp

            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .clip(shape)
                    .background(bg)
                    .border(
                        width = borderWidth,
                        color = borderColor,
                        shape = shape,
                    )
                    .clickable { onSelectDate(date) }
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = Dates.weekdayShort(date).uppercase(),
                    color = if (isToday && !isSelected) accentColor else fg,
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = date.dayOfMonth.toString(),
                    color = if (isToday && !isSelected) accentColor else fg,
                    fontSize = 14.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun DiaryDayPage(
    date: LocalDate,
    today: LocalDate,
    schoolDays: Int,
    lessons: List<Lesson>,
    homework: List<Homework>,
    photosByHomework: Map<Long, List<HomeworkPhoto>>,
    grades: List<Grade>,
    bells: BellSchedule,
    todayStatus: NowStatus?,
    subjectIcons: Map<String, String>,
    onPickIcon: (String) -> Unit,
    onLessonClick: (Lesson) -> Unit,
    onOpenHomework: (Homework) -> Unit,
    onToggleHomework: (Homework) -> Unit,
    onOpenNow: () -> Unit,
    onAddLesson: () -> Unit,
) {
    val ordered = remember(lessons) { lessons.sortedBy { it.period } }
    val lessonPeriods = remember(ordered) { ordered.map { it.period }.toSet() }
    val dayHomework = remember(homework, date) { homework.filter { it.epochDay == date.toEpochDay() } }
    val dayHwByPeriod = remember(dayHomework) { dayHomework.associateBy { it.period } }
    val extraDayTasks = remember(dayHomework, lessonPeriods) {
        dayHomework.filter { it.period !in lessonPeriods || it.subject.isNotBlank() }
            .sortedBy { it.period }
    }
    val count = ordered.size
    val isToday = date == today
    val countText = pluralStringResource(R.plurals.lesson_count, count, count)

    val heroTitle = when {
        isToday && count == 0 -> stringResource(R.string.diary_hero_today_none)
        isToday -> "${stringResource(R.string.diary_today_chip)}: $countText"
        count == 0 -> stringResource(R.string.diary_empty_day)
        else -> "${Dates.weekdayName(date)}: $countText"
    }

    val hwShort = stringResource(R.string.hw_short_label)
    val heroSubtitle = when {
        isToday && todayStatus is NowStatus.InLesson -> {
            val curr = todayStatus.current
            val roomStr = if (curr.room.isNotBlank()) " (${curr.room})" else ""
            stringResource(R.string.diary_hero_in_lesson, curr.subject, roomStr)
        }
        isToday && todayStatus is NowStatus.InBreak -> {
            stringResource(R.string.diary_hero_break, todayStatus.next.subject)
        }
        isToday && todayStatus is NowStatus.Before && ordered.isNotEmpty() -> {
            stringResource(R.string.diary_hero_before, todayStatus.first.subject, todayStatus.minutes)
        }
        isToday && todayStatus is NowStatus.After -> {
            val nextSchoolDate = Dates.shiftSchoolDay(date, 1, schoolDays)
            val nextSchoolHw = homework.firstOrNull { it.epochDay == nextSchoolDate.toEpochDay() && !it.isDone }
            if (nextSchoolHw != null) {
                val subj = nextSchoolHw.subject.ifBlank { hwShort }
                if (nextSchoolDate == date.plusDays(1)) {
                    stringResource(R.string.diary_hw_tomorrow, subj, nextSchoolHw.description)
                } else {
                    stringResource(
                        R.string.diary_hw_next_day,
                        Dates.weekdayName(nextSchoolDate),
                        subj,
                        nextSchoolHw.description,
                    )
                }
            } else {
                stringResource(R.string.diary_hero_all_done)
            }
        }
        else -> {
            val dayHw = dayHomework.firstOrNull { !it.isDone }
            if (dayHw != null) {
                "${dayHw.subject.ifBlank { hwShort }}: ${dayHw.description}"
            } else if (ordered.isNotEmpty()) {
                val start = bells.of(ordered.first().period).start
                if (start.isNotBlank()) {
                    stringResource(R.string.diary_hero_starts_at, start)
                } else {
                    stringResource(R.string.diary_hero_total, count)
                }
            } else {
                stringResource(R.string.diary_hero_free_day)
            }
        }
    }

    val bannerOpensNow = isToday && (
        todayStatus is NowStatus.InLesson ||
            todayStatus is NowStatus.InBreak ||
            todayStatus is NowStatus.Before
        )
    val activePeriod = if (isToday) (todayStatus as? NowStatus.InLesson)?.current?.period else null

    val glass = isGlassStyle()
    val tokens = LocalGlassTokens.current
    val scheme = MaterialTheme.colorScheme

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = if (glass) 156.dp else 100.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Hero Banner Card
        item {
            HeroBannerCard(
                title = heroTitle,
                subtitle = heroSubtitle,
                onClick = if (bannerOpensNow) onOpenNow else null,
            )
            Spacer(Modifier.height(4.dp))
        }

        if (ordered.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(R.string.diary_empty_title),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (glass) tokens.text else scheme.onSurface,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.diary_empty_subtitle),
                        fontSize = 15.sp,
                        color = if (glass) tokens.textSecondary else scheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(18.dp))
                    FilledTonalButton(
                        onClick = onAddLesson,
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.add_lesson), fontSize = 15.sp)
                    }
                }
            }
        } else {
            items(ordered, key = { it.period }) { lesson ->
                val slot = bells.of(lesson.period)
                val time = slot.start.ifBlank { "№${lesson.period}" }
                val hw = dayHwByPeriod[lesson.period]?.takeIf { it.subject.isBlank() }
                val photoCount = if (hw != null) photosByHomework[hw.id]?.size ?: 0 else 0
                val fallbackRoom = if (lesson.room.isNotBlank()) {
                    stringResource(R.string.diary_room_full, lesson.room)
                } else {
                    ""
                }
                val gradeForLesson = if (FeatureFlags.GRADES_UI_ENABLED) {
                    grades.firstOrNull {
                        it.subject.equals(lesson.subject, ignoreCase = true) && it.epochDay == date.toEpochDay()
                    }
                } else {
                    null
                }
                val subjectIcon = remember(lesson.subject, subjectIcons) {
                    SubjectIcon.resolve(lesson.subject, subjectIcons)
                }

                Md3LessonCard(
                    time = time,
                    endTime = slot.end,
                    subject = lesson.subject,
                    room = lesson.room,
                    homeworkText = hw?.description.orEmpty(),
                    homeworkDone = hw?.isDone == true,
                    photoCount = photoCount,
                    isHappeningNow = lesson.period == activePeriod,
                    onToggleHomework = hw?.let { { onToggleHomework(it) } },
                    homeworkOrRoom = fallbackRoom,
                    grade = gradeForLesson?.value,
                    icon = subjectIcon,
                    onIconClick = { onPickIcon(lesson.subject) },
                    onClick = { onLessonClick(lesson) },
                )
            }
        }

        if (extraDayTasks.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.diary_extra_tasks_header),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (glass) tokens.accent else scheme.primary,
                    modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 2.dp),
                )
            }
            items(extraDayTasks, key = { "extra-${it.id}" }) { hw ->
                val subject = hw.subject.ifBlank { stringResource(R.string.lesson_n, hw.period) }
                val photoCount = photosByHomework[hw.id]?.size ?: 0
                val cardMod = if (glass) {
                    Modifier.fillMaxWidth().glassSurface(tokens, 24.dp)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(scheme.surfaceContainer)
                }
                val accent = if (glass) tokens.accent else scheme.primary
                val mainText = if (glass) tokens.text else scheme.onSurface
                val subText = if (glass) tokens.textSecondary else scheme.onSurfaceVariant
                Row(
                    modifier = cardMod
                        .clickable { onOpenHomework(hw) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SubjectIconBadge(
                        icon = SubjectIcon.resolve(subject, subjectIcons),
                        size = 42.dp,
                        iconSize = 22.dp,
                        shape = RoundedCornerShape(14.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = subject,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = mainText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (hw.description.isNotBlank()) {
                            Text(
                                text = hw.description,
                                fontSize = 14.sp,
                                textDecoration = if (hw.isDone) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (hw.isDone) subText.copy(alpha = 0.65f) else subText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (photoCount > 0) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.padding(top = 2.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PhotoCamera,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = pluralStringResource(R.plurals.photo_count, photoCount, photoCount),
                                    fontSize = 12.sp,
                                    color = accent,
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable { onToggleHomework(hw) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(if (hw.isDone) accent else Color.Transparent)
                                .border(
                                    width = if (hw.isDone) 0.dp else 1.8.dp,
                                    color = if (hw.isDone) Color.Transparent else if (glass) tokens.border else scheme.outline,
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (hw.isDone) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = if (glass) Color.White else scheme.onPrimary,
                                    modifier = Modifier.size(13.dp),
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
private fun LessonActionDialog(
    lesson: Lesson,
    date: LocalDate,
    existingGrade: Grade?,
    existingHomework: Homework?,
    subjectIcons: Map<String, String>,
    onDismiss: () -> Unit,
    onPickIcon: () -> Unit,
    onOpenHomework: () -> Unit,
    onPickHomeworkDate: () -> Unit,
    onPickGrade: () -> Unit,
    onEditLesson: () -> Unit,
    onDeleteLesson: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(32.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = lesson.subject,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            val dateShort = "${Dates.weekdayName(date)}, ${Dates.formatDayMonth(date)}"
            val roomSubtitle = if (lesson.room.isNotBlank()) {
                stringResource(R.string.diary_room_period, lesson.room, lesson.period)
            } else {
                stringResource(R.string.lesson_n, lesson.period)
            }
            Text(
                text = "$roomSubtitle · $dateShort",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp, bottom = 20.dp),
            )

            // 1. Homework button
            FilledTonalButton(
                onClick = onOpenHomework,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
            ) {
                Icon(Icons.AutoMirrored.Outlined.Assignment, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(
                        if (existingHomework != null) R.string.diary_edit_hw else R.string.add_homework,
                    ),
                    fontSize = 16.sp,
                )
            }

            Spacer(Modifier.height(10.dp))

            // 1b. Homework on another week date
            OutlinedButton(
                onClick = onPickHomeworkDate,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
            ) {
                Icon(Icons.Outlined.DateRange, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.diary_pick_hw_other_day), fontSize = 15.sp)
            }

            if (FeatureFlags.GRADES_UI_ENABLED) {
                Spacer(Modifier.height(10.dp))

                // 2. Grade button
                FilledTonalButton(
                    onClick = onPickGrade,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(Icons.Filled.Grade, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (existingGrade != null) "Оценка: ${existingGrade.value} (изменить)" else "Поставить оценку",
                        fontSize = 16.sp,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // 3. Subject icon button
            val currentIcon = remember(lesson.subject, subjectIcons) {
                SubjectIcon.resolve(lesson.subject, subjectIcons)
            }
            FilledTonalButton(
                onClick = onPickIcon,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
            ) {
                Icon(
                    painter = painterResource(id = currentIcon.iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.diary_icon_action),
                    fontSize = 16.sp,
                )
            }

            Spacer(Modifier.height(10.dp))

            // 4. Edit lesson button
            OutlinedButton(
                onClick = onEditLesson,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
            ) {
                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.edit_lesson), fontSize = 16.sp)
            }

            Spacer(Modifier.height(10.dp))

            // 5. Delete lesson button
            TextButton(
                onClick = onDeleteLesson,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.diary_delete_lesson), fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun QuickGradePickerDialog(
    subject: String,
    existingGrade: Grade?,
    onDismiss: () -> Unit,
    onSelectGrade: (Int) -> Unit,
    onDeleteGrade: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(32.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Оценка",
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subject,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 20.dp),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                listOf(5, 4, 3, 2).forEach { gradeNum ->
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(BlobShape)
                            .background(
                                if (existingGrade?.value == gradeNum) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                },
                            )
                            .clickable { onSelectGrade(gradeNum) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = gradeNum.toString(),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (existingGrade?.value == gradeNum) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            },
                        )
                    }
                }
            }

            if (existingGrade != null) {
                Spacer(Modifier.height(20.dp))
                TextButton(
                    onClick = onDeleteGrade,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("Удалить оценку", fontSize = 15.sp)
                }
            }
        }
    }
}
