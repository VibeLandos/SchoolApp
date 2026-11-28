package com.arzabc.school.ui.now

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arzabc.school.R
import com.arzabc.school.data.Dates
import com.arzabc.school.data.Homework
import com.arzabc.school.data.Lesson
import com.arzabc.school.data.NowStatus
import com.arzabc.school.data.SchoolYear
import com.arzabc.school.data.SubjectIcon
import com.arzabc.school.data.TimedLesson
import com.arzabc.school.data.WeekBells
import com.arzabc.school.data.formatCountdownHms
import com.arzabc.school.data.formatHm
import com.arzabc.school.data.lessonSpanProgress
import com.arzabc.school.data.nowStatus
import com.arzabc.school.data.secondsUntil
import com.arzabc.school.data.spanProgress
import com.arzabc.school.data.timedLessonsForDay
import com.arzabc.school.ui.components.LessonProgressRing
import com.arzabc.school.ui.components.Md3TopHeader
import com.arzabc.school.ui.components.SubjectIconBadge
import com.arzabc.school.ui.components.isGlassStyle
import com.arzabc.school.ui.theme.LocalGlassTokens
import com.arzabc.school.ui.theme.glassSurface
import java.time.LocalDate
import java.time.LocalTime
import java.time.Period
import kotlinx.coroutines.delay

@Composable
fun NowScreen(
    lessons: List<Lesson>,
    homework: List<Homework>,
    weekBells: WeekBells,
    schoolDays: Int,
    schoolYear: SchoolYear,
    subjectIcons: Map<String, String> = emptyMap(),
    onOpenHomework: (Homework) -> Unit = {},
    onAddHomeworkForPeriod: (date: LocalDate, period: Int) -> Unit = { _, _ -> },
    onEditSchoolYear: () -> Unit = {},
    onOpenDiary: () -> Unit = {},
    onOpenTasks: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
) {
    var today by remember { mutableStateOf(LocalDate.now()) }
    var time by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            today = LocalDate.now()
            time = LocalTime.now()
            delay(1_000)
        }
    }

    val bells = remember(weekBells, today) { weekBells.forDay(today.dayOfWeek.value) }
    val status = remember(today, time, lessons, bells, schoolDays) {
        nowStatus(today, time, lessons, bells, schoolDays)
    }
    val todayLessons = remember(today, lessons, bells, schoolDays) {
        timedLessonsForDay(today, lessons, bells, schoolDays)
    }
    val todayHomeworkByPeriod = remember(today, homework) {
        homework.filter { it.epochDay == today.toEpochDay() }.associateBy { it.period }
    }
    val glass = isGlassStyle()
    val currentPeriod = (status as? NowStatus.InLesson)?.current?.period

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (glass) Color.Transparent else MaterialTheme.colorScheme.background),
    ) {
        Md3TopHeader(
            subtitle = stringResource(
                R.string.date_with_weekday,
                Dates.weekdayName(today),
                Dates.formatDayMonth(today),
            ),
            title = stringResource(R.string.nav_now),
            onAvatarClick = onOpenProfile,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = if (glass) 112.dp else 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                NowHeroCard(
                    status = status,
                    time = time,
                    onOpenDiary = onOpenDiary,
                    onOpenTasks = onOpenTasks,
                )
            }

            if (todayLessons.isNotEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.now_today_lessons),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (glass) LocalGlassTokens.current.accent else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 8.dp, top = 6.dp, bottom = 2.dp),
                    )
                }
                items(todayLessons, key = { it.period }) { item ->
                    val hw = todayHomeworkByPeriod[item.period]
                    LessonNowCard(
                        item = item,
                        homework = hw,
                        icon = SubjectIcon.resolve(item.subject, subjectIcons),
                        progress = lessonSpanProgress(item, time),
                        happening = item.period == currentPeriod,
                        onClick = {
                            if (hw != null) {
                                onOpenHomework(hw)
                            } else {
                                onAddHomeworkForPeriod(today, item.period)
                            }
                        },
                    )
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                YearCountdownCard(
                    today = today,
                    year = schoolYear,
                    onClick = onEditSchoolYear,
                )
            }
        }
    }
}

@Composable
private fun NowHeroCard(
    status: NowStatus,
    time: LocalTime,
    onOpenDiary: () -> Unit,
    onOpenTasks: () -> Unit,
) {
    val glass = isGlassStyle()
    val tokens = LocalGlassTokens.current
    val scheme = MaterialTheme.colorScheme
    val cardModifier = if (glass) {
        Modifier
            .fillMaxWidth()
            .glassSurface(tokens, 32.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(scheme.primaryContainer)
    }
    val primaryText = if (glass) tokens.text else scheme.onPrimaryContainer
    val secondaryText = if (glass) tokens.textSecondary else scheme.onPrimaryContainer.copy(alpha = 0.8f)

    Box(
        modifier = cardModifier.padding(horizontal = 24.dp, vertical = 22.dp),
        contentAlignment = Alignment.Center,
    ) {
        when (status) {
            NowStatus.Sunday -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.now_sunday),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color = primaryText,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(14.dp))
                FilledTonalButton(onClick = onOpenDiary, shape = RoundedCornerShape(16.dp)) {
                    Text(stringResource(R.string.now_open_diary))
                }
            }

            NowStatus.NoLessons -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.now_no_lessons),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color = primaryText,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.now_no_lessons_hint),
                    fontSize = 14.sp,
                    color = secondaryText,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(14.dp))
                FilledTonalButton(onClick = onOpenDiary, shape = RoundedCornerShape(16.dp)) {
                    Text(stringResource(R.string.now_open_diary))
                }
            }

            is NowStatus.After -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                LessonProgressRing(progress = 1f, diameter = 140.dp, stroke = 8.dp) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = if (glass) tokens.accent else scheme.primary,
                        modifier = Modifier.size(44.dp),
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.now_done),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = primaryText,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.now_last_bell, status.lastEnd),
                    fontSize = 15.sp,
                    color = secondaryText,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(14.dp))
                FilledTonalButton(onClick = onOpenTasks, shape = RoundedCornerShape(16.dp)) {
                    Text(stringResource(R.string.now_open_tasks))
                }
            }

            is NowStatus.Before -> ActiveCountdownHero(
                progress = 0f,
                countdown = formatCountdownHms(secondsUntil(time, status.first.start)),
                caption = stringResource(R.string.now_until_start),
                title = stringResource(R.string.now_in_lesson, status.first.period, status.first.subject),
                subtitle = lessonMeta(status.first),
                untilDayEndMinutes = status.untilDayEnd,
                primaryText = primaryText,
                secondaryText = secondaryText,
            )

            is NowStatus.InLesson -> ActiveCountdownHero(
                progress = spanProgress(status.current.start, status.current.end, time),
                countdown = formatCountdownHms(secondsUntil(time, status.current.end)),
                caption = stringResource(R.string.now_until_bell),
                title = stringResource(R.string.now_in_lesson, status.current.period, status.current.subject),
                subtitle = lessonMeta(status.current),
                untilDayEndMinutes = status.untilDayEnd,
                primaryText = primaryText,
                secondaryText = secondaryText,
            )

            is NowStatus.InBreak -> ActiveCountdownHero(
                progress = spanProgress(status.breakStart, status.next.start, time),
                countdown = formatCountdownHms(secondsUntil(time, status.next.start)),
                caption = stringResource(R.string.now_until_break_end),
                title = stringResource(R.string.now_break),
                subtitle = stringResource(
                    R.string.now_next_lesson,
                    status.next.period,
                    status.next.subject,
                    formatHm(status.next.start),
                    formatHm(status.next.end),
                ),
                untilDayEndMinutes = status.untilDayEnd,
                primaryText = primaryText,
                secondaryText = secondaryText,
            )
        }
    }
}

@Composable
private fun ActiveCountdownHero(
    progress: Float,
    countdown: String,
    caption: String,
    title: String,
    subtitle: String,
    untilDayEndMinutes: Int,
    primaryText: Color,
    secondaryText: Color,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LessonProgressRing(progress = progress, diameter = 188.dp, stroke = 10.dp) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = countdown,
                    fontSize = if (countdown.length > 5) 28.sp else 36.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = primaryText,
                    maxLines = 1,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = caption,
                    fontSize = 13.sp,
                    color = secondaryText,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            color = primaryText,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            fontSize = 15.sp,
            color = secondaryText,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (untilDayEndMinutes > 0) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.now_until_day_end, formatDurationMinutes(untilDayEndMinutes)),
                fontSize = 13.sp,
                color = secondaryText,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun LessonNowCard(
    item: TimedLesson,
    homework: Homework?,
    icon: SubjectIcon,
    progress: Float,
    happening: Boolean,
    onClick: () -> Unit,
) {
    val glass = isGlassStyle()
    val tokens = LocalGlassTokens.current
    val scheme = MaterialTheme.colorScheme
    val done = progress >= 1f && !happening
    val shape = RoundedCornerShape(28.dp)

    val containerModifier = when {
        glass && happening -> Modifier
            .glassSurface(tokens, 28.dp)
            .border(1.5.dp, tokens.accent, shape)
        glass -> Modifier.glassSurface(tokens, 28.dp)
        happening -> Modifier
            .clip(shape)
            .background(scheme.primaryContainer)
            .border(1.5.dp, scheme.primary, shape)
        else -> Modifier
            .clip(shape)
            .background(scheme.surfaceContainer)
    }

    val titleColor = when {
        glass -> tokens.text
        happening -> scheme.onPrimaryContainer
        else -> scheme.onSurface
    }
    val subColor = when {
        glass -> tokens.textSecondary
        happening -> scheme.onPrimaryContainer.copy(alpha = 0.8f)
        else -> scheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (done) 0.65f else 1f)
            .then(containerModifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LessonProgressRing(progress = progress, diameter = 44.dp, stroke = 3.5.dp) {
            if (done) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = if (glass) tokens.accent else scheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            } else {
                Text(
                    text = item.period.toString(),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = titleColor,
                )
            }
        }

        SubjectIconBadge(
            icon = icon,
            size = 46.dp,
            iconSize = 24.dp,
            shape = RoundedCornerShape(14.dp),
        )

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = item.subject,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (happening) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (glass) tokens.accent else scheme.primary)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.now_current),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (glass) Color.White else scheme.onPrimary,
                        )
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = lessonMeta(item),
                fontSize = 14.sp,
                color = subColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (homework != null && homework.description.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.now_hw_prefix, homework.description),
                    fontSize = 13.sp,
                    color = subColor,
                    textDecoration = if (homework.isDone) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun YearCountdownCard(
    today: LocalDate,
    year: SchoolYear,
    onClick: () -> Unit,
) {
    val glass = isGlassStyle()
    val tokens = LocalGlassTokens.current
    val scheme = MaterialTheme.colorScheme
    val ended = !today.isBefore(year.end)
    val untilStart = today.isBefore(year.start)
    val target = when {
        ended -> year.end
        untilStart -> year.start
        else -> year.end
    }
    val period = Period.between(today, target).let { if (it.isNegative) Period.ZERO else it }
    val months = period.years * 12 + period.months
    val label = if (untilStart) {
        stringResource(R.string.year_until_start)
    } else {
        stringResource(R.string.year_until_end)
    }
    val remainingText = if (ended) {
        stringResource(R.string.year_ended)
    } else if (months > 0) {
        stringResource(R.string.year_months_days, months, period.days)
    } else {
        stringResource(R.string.year_days_only, period.days)
    }
    val shape = RoundedCornerShape(28.dp)
    val containerMod = if (glass) {
        Modifier.glassSurface(tokens, 28.dp)
    } else {
        Modifier
            .clip(shape)
            .background(scheme.surfaceContainer)
    }
    val titleColor = if (glass) tokens.text else scheme.onSurface
    val mutedColor = if (glass) tokens.textSecondary else scheme.onSurfaceVariant
    val accentColor = if (glass) tokens.accent else scheme.primary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(containerMod)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (glass) tokens.subtle else scheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.DateRange,
                contentDescription = null,
                tint = if (glass) tokens.accent else scheme.onSecondaryContainer,
                modifier = Modifier.size(22.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label.uppercase(),
                color = accentColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.4.sp,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = remainingText,
                fontSize = 19.sp,
                fontWeight = FontWeight.Medium,
                color = titleColor,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(
                    R.string.year_range,
                    Dates.formatDayMonth(year.start),
                    Dates.formatFull(year.end),
                ),
                fontSize = 13.sp,
                color = mutedColor,
            )
        }
    }
}

@Composable
private fun lessonMeta(lesson: TimedLesson): String {
    val range = "${formatHm(lesson.start)}–${formatHm(lesson.end)}"
    return if (lesson.room.isNotBlank()) {
        "$range · ${stringResource(R.string.room_short, lesson.room)}"
    } else {
        range
    }
}

@Composable
private fun formatDurationMinutes(totalMinutes: Int): String {
    val hours = totalMinutes / 60
    val mins = totalMinutes % 60
    return if (hours > 0) {
        stringResource(R.string.now_hours_minutes, hours, mins)
    } else {
        stringResource(R.string.now_minutes, mins)
    }
}
