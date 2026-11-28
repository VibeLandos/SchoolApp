package com.arzabc.school.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.arzabc.school.R
import com.arzabc.school.data.AppLanguage
import com.arzabc.school.data.Dates
import com.arzabc.school.data.Homework
import com.arzabc.school.data.Lesson
import com.arzabc.school.data.SchoolCatalog
import com.arzabc.school.ui.components.AppUpdateDialog
import com.arzabc.school.ui.components.CenteredChoiceDialog
import com.arzabc.school.ui.components.EditHomeworkSheet
import com.arzabc.school.ui.components.EditLessonSheet
import com.arzabc.school.ui.components.ImportScheduleSheet
import com.arzabc.school.ui.components.PickHomeworkDateSheet
import com.arzabc.school.ui.components.PickTaskSubjectSheet
import com.arzabc.school.ui.components.SchoolYearSheet
import com.arzabc.school.ui.components.isGlassStyle
import com.arzabc.school.ui.diary.DiaryScreen
import com.arzabc.school.ui.grades.GradesScreen
import com.arzabc.school.ui.homework.HomeworkListScreen
import com.arzabc.school.ui.menu.AppDrawer
import com.arzabc.school.ui.menu.BellScheduleSheet
import com.arzabc.school.ui.now.NowScreen
import com.arzabc.school.ui.profile.ProfileScreen
import com.arzabc.school.ui.tasks.TasksScreen
import com.arzabc.school.ui.theme.Appearance
import com.arzabc.school.ui.theme.ColorSeed
import com.arzabc.school.ui.theme.GlassWallpaper
import com.arzabc.school.ui.theme.LocalGlassTokens
import com.arzabc.school.ui.theme.ThemeBrightness
import com.arzabc.school.ui.theme.UiStyle
import com.arzabc.school.ui.theme.glassSurface
import com.arzabc.school.update.GitHubUpdate
import com.arzabc.school.update.RemoteRelease
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private object Routes {
    const val Diary = "diary"
    const val Tasks = "tasks"
    const val Grades = "grades"
    const val Profile = "profile"
}

private sealed interface Editor {
    data class LessonSlot(
        val date: LocalDate,
        val period: Int,
        val existing: Lesson?,
    ) : Editor

    data class HomeworkSlot(
        val date: LocalDate,
        val period: Int,
        val lesson: Lesson?,
        val existing: Homework?,
        val customSubject: String = "",
    ) : Editor

    data class HomeworkDatePick(val lesson: Lesson) : Editor
    data class HomeworkAddChoice(val date: LocalDate) : Editor
    data class HomeworkSubjectPick(val date: LocalDate) : Editor

    data class Bells(val startWithWizard: Boolean = false) : Editor
    data object Year : Editor
    data object Import : Editor
    data object Update : Editor
}

@Composable
fun SchoolApp(
    viewModel: SchoolViewModel = viewModel(),
    appearance: Appearance,
    onStyle: (UiStyle) -> Unit,
    onBrightness: (ThemeBrightness) -> Unit,
    onSeed: (ColorSeed) -> Unit,
    language: AppLanguage,
    onLanguage: (AppLanguage) -> Unit,
) {
    val ui by viewModel.uiState.collectAsState()
    val glass = isGlassStyle()
    val context = LocalContext.current
    val shareDayTitle = stringResource(R.string.menu_share_day)
    val shareWeekTitle = stringResource(R.string.menu_share_week)
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    var editor by remember { mutableStateOf<Editor?>(null) }
    var launchUpdate by remember { mutableStateOf<RemoteRelease?>(null) }
    var lastDiaryTapAt by remember { mutableLongStateOf(0L) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val menuScope = rememberCoroutineScope()
    val openMenu: () -> Unit = { menuScope.launch { drawerState.open() } }
    val closeMenu: () -> Unit = { menuScope.launch { drawerState.close() } }
    val drawerShowing = drawerState.isOpen || drawerState.targetValue == DrawerValue.Open
    val openTasks = remember(ui.homework) { ui.homework.count { !it.isDone } }

    LaunchedEffect(Unit) {
        val remote = withContext(Dispatchers.IO) {
            runCatching { GitHubUpdate.fetchLatest() }.getOrNull()
        }
        if (remote != null && GitHubUpdate.isNewer(remote)) {
            launchUpdate = remote
        }
    }

    fun go(target: String) {
        navController.navigate(target) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun addLessonForSelected() {
        val date = ui.selectedDate
        val used = ui.lessons
            .filter { it.dayOfWeek == Dates.schoolDayOfWeek(date) }
            .map { it.period }
            .toSet()
        editor = Editor.LessonSlot(date, SchoolCatalog.nextFreePeriod(used), null)
    }

    fun openHomeworkDates(lesson: Lesson) {
        editor = Editor.HomeworkDatePick(lesson)
    }

    fun openHomeworkFor(lesson: Lesson, date: LocalDate) {
        val existing = ui.homework.find {
            it.epochDay == date.toEpochDay() && it.period == lesson.period
        }
        editor = Editor.HomeworkSlot(date, lesson.period, lesson, existing)
    }

    fun openHomework(homework: Homework) {
        val date = LocalDate.ofEpochDay(homework.epochDay)
        val lesson = if (homework.subject.isNotBlank()) {
            null
        } else {
            ui.lessons.find {
                it.dayOfWeek == Dates.schoolDayOfWeek(date) && it.period == homework.period
            }
        }
        editor = Editor.HomeworkSlot(date, homework.period, lesson, homework)
    }

    fun nextHomeworkPeriod(date: LocalDate): Int {
        val day = Dates.schoolDayOfWeek(date)
        val used = ui.lessons.filter { it.dayOfWeek == day }.map { it.period }.toSet() +
            ui.homework.filter { it.epochDay == date.toEpochDay() }.map { it.period }.toSet()
        return SchoolCatalog.nextFreePeriod(used)
    }

    BackHandler(enabled = drawerShowing || (route != null && route != Routes.Diary)) {
        if (drawerShowing) {
            closeMenu()
        } else if (route != Routes.Diary) {
            go(Routes.Diary)
        }
    }

    Box(Modifier.fillMaxSize()) {
        if (glass) {
            GlassWallpaper(dark = LocalGlassTokens.current.darkChrome)
        }
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = drawerShowing,
            drawerContent = {
                AppDrawer(
                    appearance = appearance,
                    onStyle = onStyle,
                    onBrightness = onBrightness,
                    onSeed = onSeed,
                    language = language,
                    onLanguage = { next ->
                        onLanguage(next)
                        closeMenu()
                    },
                    schoolDays = ui.schoolDays,
                    onSchoolDays = viewModel::setSchoolDays,
                    onOpenBells = {
                        closeMenu()
                        editor = Editor.Bells()
                    },
                    onShareDay = {
                        closeMenu()
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, viewModel.shareDayText())
                        }
                        context.startActivity(Intent.createChooser(send, shareDayTitle))
                    },
                    onShareWeek = {
                        closeMenu()
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, viewModel.shareWeekText())
                        }
                        context.startActivity(Intent.createChooser(send, shareWeekTitle))
                    },
                    onImportSchedule = {
                        closeMenu()
                        editor = Editor.Import
                    },
                    onCheckUpdate = {
                        closeMenu()
                        editor = Editor.Update
                    },
                )
            },
        ) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = if (glass) Color.Transparent else MaterialTheme.colorScheme.surface,
                bottomBar = {
                    if (!glass) {
                        MaterialNavBar(
                            route = route,
                            openTasks = openTasks,
                            onDiary = {
                                val now = System.currentTimeMillis()
                                val onDiary = route == Routes.Diary
                                go(Routes.Diary)
                                if (onDiary && now - lastDiaryTapAt < 500L) viewModel.goToToday()
                                lastDiaryTapAt = now
                            },
                            onTasks = { go(Routes.Tasks) },
                            onGrades = { go(Routes.Grades) },
                            onProfile = { go(Routes.Profile) },
                        )
                    }
                },
            ) { padding ->
                NavHost(
                    navController = navController,
                    startDestination = Routes.Diary,
                    modifier = Modifier
                        .padding(padding)
                        .then(if (glass) Modifier.padding(bottom = 96.dp) else Modifier),
                ) {
                    composable(Routes.Diary) {
                        DiaryScreen(
                            selectedDate = ui.selectedDate,
                            weekDates = ui.weekDates,
                            lessons = ui.lessons,
                            homework = ui.homework,
                            grades = ui.grades,
                            weekBells = ui.weekBells,
                            schoolDays = ui.schoolDays,
                            onSelectDate = viewModel::selectDate,
                            onEditLesson = { date, period, lesson ->
                                editor = Editor.LessonSlot(date, period, lesson)
                            },
                            onDeleteLesson = viewModel::deleteLesson,
                            onAddHomework = { lesson, date ->
                                openHomeworkFor(lesson, date)
                            },
                            onOpenHomework = ::openHomework,
                            onSaveGrade = viewModel::saveGrade,
                            onDeleteGrade = viewModel::deleteGrade,
                            onAddLesson = { date ->
                                val used = ui.lessons
                                    .filter { it.dayOfWeek == Dates.schoolDayOfWeek(date) }
                                    .map { it.period }
                                    .toSet()
                                editor = Editor.LessonSlot(
                                    date,
                                    SchoolCatalog.nextFreePeriod(used),
                                    null,
                                )
                            },
                            onOpenProfile = { go(Routes.Profile) },
                            subjectIcons = ui.subjectIcons,
                            onSetSubjectIcon = viewModel::setSubjectIcon,
                        )
                    }
                    composable(Routes.Tasks) {
                        TasksScreen(
                            homework = ui.homework,
                            lessons = ui.lessons,
                            onToggleHomework = viewModel::toggleHomework,
                            onOpenHomework = ::openHomework,
                            onAddHomework = { editor = Editor.HomeworkAddChoice(ui.taskDate) },
                            onOpenProfile = { go(Routes.Profile) },
                            subjectIcons = ui.subjectIcons,
                            onSetSubjectIcon = viewModel::setSubjectIcon,
                        )
                    }
                    if (FeatureFlags.GRADES_UI_ENABLED) {
                        composable(Routes.Grades) {
                            GradesScreen(
                                grades = ui.grades,
                                lessons = ui.lessons,
                                onSaveGrade = viewModel::saveGrade,
                                onDeleteGrade = viewModel::deleteGrade,
                                onOpenProfile = { go(Routes.Profile) },
                                subjectIcons = ui.subjectIcons,
                                onSetSubjectIcon = viewModel::setSubjectIcon,
                            )
                        }
                    }
                    composable(Routes.Profile) {
                        ProfileScreen(
                            appearance = appearance,
                            onStyle = onStyle,
                            onBrightness = onBrightness,
                            onSeed = onSeed,
                            language = language,
                            onLanguage = onLanguage,
                            schoolDays = ui.schoolDays,
                            onSchoolDays = viewModel::setSchoolDays,
                            schoolYear = ui.schoolYear,
                            onOpenBells = { editor = Editor.Bells() },
                            onOpenBellsWizard = { editor = Editor.Bells(startWithWizard = true) },
                            onOpenSchoolYear = { editor = Editor.Year },
                            onShareDay = {
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, viewModel.shareDayText())
                                }
                                context.startActivity(Intent.createChooser(send, shareDayTitle))
                            },
                            onShareWeek = {
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, viewModel.shareWeekText())
                                }
                                context.startActivity(Intent.createChooser(send, shareWeekTitle))
                            },
                            onImportSchedule = { editor = Editor.Import },
                            onCheckUpdate = { editor = Editor.Update },
                        )
                    }
                }
            }
            if (glass) {
                Column(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    GlassTabBar(
                        route = route,
                        openTasks = openTasks,
                        onDiary = {
                            val now = System.currentTimeMillis()
                            val onDiary = route == Routes.Diary
                            go(Routes.Diary)
                            if (onDiary && now - lastDiaryTapAt < 500L) viewModel.goToToday()
                            lastDiaryTapAt = now
                        },
                        onTasks = { go(Routes.Tasks) },
                        onGrades = { go(Routes.Grades) },
                        onProfile = { go(Routes.Profile) },
                    )
                }
            }
        }

        when (val current = editor) {
            is Editor.LessonSlot -> {
                val day = Dates.schoolDayOfWeek(current.date)
                EditLessonSheet(
                    date = current.date,
                    period = current.period,
                    existing = current.existing,
                    usedPeriods = ui.lessons
                        .filter { it.dayOfWeek == day && it.id != current.existing?.id }
                        .map { it.period }
                        .toSet(),
                    bells = ui.weekBells.forDay(day),
                    onDismiss = { editor = null },
                    onSave = viewModel::saveLesson,
                    onDelete = viewModel::deleteLesson,
                    subjectIcons = ui.subjectIcons,
                    onSetSubjectIcon = viewModel::setSubjectIcon,
                )
            }
            is Editor.HomeworkSlot -> EditHomeworkSheet(
                date = current.date,
                period = current.period,
                lesson = current.lesson,
                existing = current.existing,
                existingPhotos = ui.photos.filter { it.homeworkId == current.existing?.id },
                photoFile = viewModel::photoFile,
                customSubject = current.customSubject,
                onDismiss = { editor = null },
                onSave = { homework, keepFileNames, newUris ->
                    viewModel.saveHomework(homework, keepFileNames, newUris)
                },
                onDelete = viewModel::deleteHomework,
            )
            is Editor.HomeworkDatePick -> {
                val lesson = current.lesson
                PickHomeworkDateSheet(
                    subject = lesson.subject,
                    period = lesson.period,
                    dates = Dates.datesForHomeworkPick(lesson.dayOfWeek),
                    markedEpochDays = ui.homework
                        .filter { hw ->
                            hw.period == lesson.period &&
                                LocalDate.ofEpochDay(hw.epochDay).dayOfWeek.value == lesson.dayOfWeek
                        }
                        .map { it.epochDay }
                        .toSet(),
                    onPick = { date -> openHomeworkFor(lesson, date) },
                    onDismiss = { editor = null },
                )
            }
            is Editor.HomeworkAddChoice -> CenteredChoiceDialog(
                title = stringResource(R.string.add_homework),
                subtitle = stringResource(
                    R.string.date_with_weekday,
                    Dates.weekdayName(current.date),
                    Dates.formatFull(current.date),
                ),
                onDismiss = { editor = null },
            ) {
                FilledTonalButton(
                    onClick = { editor = Editor.HomeworkSubjectPick(current.date) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.pick_hw_from_schedule))
                }
                Spacer(Modifier.size(8.dp))
                FilledTonalButton(
                    onClick = {
                        editor = Editor.HomeworkSlot(
                            date = current.date,
                            period = nextHomeworkPeriod(current.date),
                            lesson = null,
                            existing = null,
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.pick_hw_type_name))
                }
            }
            is Editor.HomeworkSubjectPick -> PickTaskSubjectSheet(
                date = current.date,
                lessons = ui.lessons.filter {
                    it.dayOfWeek == Dates.schoolDayOfWeek(current.date)
                },
                onPickLesson = { lesson -> openHomeworkFor(lesson, current.date) },
                onDismiss = { editor = null },
            )
            is Editor.Bells -> BellScheduleSheet(
                weekBells = ui.weekBells,
                schoolDays = ui.schoolDays,
                startWithWizard = current.startWithWizard,
                onChange = viewModel::setWeekBells,
                onDismiss = { editor = null },
            )
            Editor.Year -> SchoolYearSheet(
                year = ui.schoolYear,
                onDismiss = { editor = null },
                onSave = { year ->
                    viewModel.setSchoolYear(year)
                    editor = null
                },
            )
            Editor.Import -> ImportScheduleSheet(
                onDismiss = { editor = null },
                onImport = viewModel::importScheduleText,
            )
            Editor.Update -> AppUpdateDialog(onDismiss = { editor = null })
            null -> Unit
        }
        launchUpdate?.let { release ->
            if (editor !is Editor.Update) {
                AppUpdateDialog(
                    knownRelease = release,
                    onDismiss = { launchUpdate = null },
                )
            }
        }
    }
}

@Composable
private fun MaterialNavBar(
    route: String?,
    openTasks: Int,
    onDiary: () -> Unit,
    onTasks: () -> Unit,
    onGrades: () -> Unit,
    onProfile: () -> Unit,
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        NavigationBarItem(
            selected = route == Routes.Diary,
            onClick = onDiary,
            icon = { Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null) },
            label = { Text(stringResource(R.string.nav_diary)) },
        )
        NavigationBarItem(
            selected = route == Routes.Tasks,
            onClick = onTasks,
            icon = {
                BadgedBox(badge = { if (openTasks > 0) Badge { Text(openTasks.toString()) } }) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null)
                }
            },
            label = { Text(stringResource(R.string.nav_tasks)) },
        )
        if (FeatureFlags.GRADES_UI_ENABLED) {
            NavigationBarItem(
                selected = route == Routes.Grades,
                onClick = onGrades,
                icon = { Icon(Icons.Outlined.Star, contentDescription = null) },
                label = { Text(stringResource(R.string.nav_grades)) },
            )
        }
        NavigationBarItem(
            selected = route == Routes.Profile,
            onClick = onProfile,
            icon = { Icon(Icons.Outlined.Person, contentDescription = null) },
            label = { Text(stringResource(R.string.nav_profile)) },
        )
    }
}

@Composable
private fun GlassTabBar(
    route: String?,
    openTasks: Int,
    onDiary: () -> Unit,
    onTasks: () -> Unit,
    onGrades: () -> Unit,
    onProfile: () -> Unit,
) {
    val tokens = LocalGlassTokens.current
    Row(
        Modifier
            .glassSurface(tokens, 36.dp)
            .padding(5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        GlassTab(Icons.AutoMirrored.Outlined.MenuBook, stringResource(R.string.nav_diary), route == Routes.Diary, onDiary)
        GlassTab(
            Icons.Outlined.CheckCircle,
            stringResource(R.string.nav_tasks),
            route == Routes.Tasks,
            onTasks,
            badge = openTasks,
        )
        if (FeatureFlags.GRADES_UI_ENABLED) {
            GlassTab(Icons.Outlined.Star, stringResource(R.string.nav_grades), route == Routes.Grades, onGrades)
        }
        GlassTab(Icons.Outlined.Person, stringResource(R.string.nav_profile), route == Routes.Profile, onProfile)
    }
}

@Composable
private fun GlassTab(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    badge: Int = 0,
) {
    val tokens = LocalGlassTokens.current
    val shape = RoundedCornerShape(28.dp)
    Row(
        Modifier
            .clip(shape)
            .then(
                if (selected) {
                    val selectedBg = if (tokens.darkChrome) {
                        Color.White.copy(alpha = 0.20f)
                    } else {
                        Color.White.copy(alpha = 0.92f)
                    }
                    Modifier.background(selectedBg, shape)
                } else {
                    Modifier
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) tokens.text else tokens.textSecondary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            label,
            color = if (selected) tokens.text else tokens.textSecondary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
        if (badge > 0) {
            Box(
                Modifier
                    .padding(start = 6.dp)
                    .size(18.dp)
                    .background(tokens.accent, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(badge.toString(), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun GlassAddPill(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val tokens = LocalGlassTokens.current
    Row(
        modifier
            .glassSurface(tokens, 22.dp)
            .clickable(onClick = onClick)
            .padding(start = 12.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(24.dp)
                .background(tokens.accent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
        }
        Text(
            text = label,
            color = tokens.text,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}
