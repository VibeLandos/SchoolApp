package com.arzabc.school.ui.profile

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForwardIos
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arzabc.school.BuildConfig
import com.arzabc.school.R
import com.arzabc.school.data.AppLanguage
import com.arzabc.school.data.SchoolYear
import com.arzabc.school.ui.components.isGlassStyle
import com.arzabc.school.ui.theme.Appearance
import com.arzabc.school.ui.theme.ColorSeed
import com.arzabc.school.ui.theme.LocalGlassTokens
import com.arzabc.school.ui.theme.ThemeBrightness
import com.arzabc.school.ui.theme.UiStyle
import com.arzabc.school.ui.theme.glassSurface

@Composable
fun ProfileScreen(
    appearance: Appearance,
    onStyle: (UiStyle) -> Unit,
    onBrightness: (ThemeBrightness) -> Unit,
    onSeed: (ColorSeed) -> Unit,
    language: AppLanguage,
    onLanguage: (AppLanguage) -> Unit,
    schoolDays: Int,
    onSchoolDays: (Int) -> Unit,
    schoolYear: SchoolYear,
    onOpenBells: () -> Unit,
    onOpenBellsWizard: () -> Unit = {},
    onOpenSchoolYear: () -> Unit,
    onShareDay: () -> Unit,
    onShareWeek: () -> Unit,
    onImportSchedule: () -> Unit,
    onCheckUpdate: () -> Unit,
) {
    var showStyleSheet by remember { mutableStateOf(false) }
    var showThemeSheet by remember { mutableStateOf(false) }
    var showSeedSheet by remember { mutableStateOf(false) }
    var showSchoolDaysSheet by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    val glass = isGlassStyle()
    val tokens = LocalGlassTokens.current
    val scheme = MaterialTheme.colorScheme
    val titleColor = if (glass) tokens.text else scheme.onSurface
    val subColor = if (glass) tokens.textSecondary else scheme.onSurfaceVariant
    val sectionColor = if (glass) tokens.accent else scheme.primary

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (glass) Color.Transparent else scheme.background),
    ) {
        // Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 24.dp, end = 20.dp, top = 8.dp, bottom = 12.dp),
        ) {
            Text(
                text = "Настройки и профиль",
                fontSize = 16.sp,
                color = subColor,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Профиль",
                fontSize = 40.sp,
                lineHeight = 48.sp,
                fontWeight = FontWeight.Normal,
                color = titleColor,
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = if (glass) 112.dp else 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // User Card
            item {
                val userCardMod = if (glass) {
                    Modifier.fillMaxWidth().glassSurface(tokens, 32.dp)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(32.dp))
                        .background(scheme.primaryContainer)
                }
                val userTitleColor = if (glass) tokens.text else scheme.onPrimaryContainer
                val userSubColor = if (glass) tokens.textSecondary else scheme.onPrimaryContainer.copy(alpha = 0.8f)
                Row(
                    modifier = userCardMod.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (glass) tokens.accent else scheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_subject_diary),
                            contentDescription = null,
                            modifier = Modifier.size(36.dp),
                            tint = if (glass) Color.White else scheme.onPrimary,
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "Школьный дневник",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = userTitleColor,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Версия ${BuildConfig.VERSION_NAME}",
                            fontSize = 15.sp,
                            color = userSubColor,
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
            }

            // Section: Расписание и звонки
            item {
                Text(
                    text = "Расписание",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sectionColor,
                    modifier = Modifier.padding(start = 8.dp, top = 4.dp, bottom = 2.dp),
                )
            }

            item {
                SettingsActionCard(
                    icon = Icons.Outlined.AutoAwesome,
                    title = "Мастер настройки звонков",
                    subtitle = "Генератор расписания звонков на неделю",
                    onClick = onOpenBellsWizard,
                )
            }

            item {
                SettingsActionCard(
                    icon = Icons.Outlined.Notifications,
                    title = "Расписание звонков",
                    subtitle = "Ручная настройка уроков и перемен",
                    onClick = onOpenBells,
                )
            }

            item {
                SettingsActionCard(
                    icon = Icons.Outlined.CalendarMonth,
                    title = "Учебная неделя",
                    subtitle = if (schoolDays == 5) "5 дней · пн–пт" else "6 дней · пн–сб",
                    onClick = { showSchoolDaysSheet = true },
                )
            }

            item {
                SettingsActionCard(
                    icon = Icons.Outlined.DateRange,
                    title = "Учебный год",
                    subtitle = "${schoolYear.start.year}–${schoolYear.end.year} уч. год",
                    onClick = onOpenSchoolYear,
                )
            }

            // Section: Передача расписания
            item {
                Text(
                    text = "Обмен расписанием",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sectionColor,
                    modifier = Modifier.padding(start = 8.dp, top = 6.dp, bottom = 2.dp),
                )
            }

            item {
                SettingsActionCard(
                    icon = Icons.Outlined.Share,
                    title = "Поделиться днем",
                    subtitle = "Отправить уроки выбранного дня",
                    onClick = onShareDay,
                )
            }

            item {
                SettingsActionCard(
                    icon = Icons.Outlined.Share,
                    title = "Поделиться неделей",
                    subtitle = "Отправить текст расписания",
                    onClick = onShareWeek,
                )
            }

            item {
                SettingsActionCard(
                    icon = Icons.Outlined.FileDownload,
                    title = "Вставить расписание",
                    subtitle = "Импортировать день или неделю",
                    onClick = onImportSchedule,
                )
            }

            // Section: Приложение
            item {
                Text(
                    text = "Оформление и система",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sectionColor,
                    modifier = Modifier.padding(start = 8.dp, top = 6.dp, bottom = 2.dp),
                )
            }

            item {
                SettingsActionCard(
                    icon = Icons.Outlined.BlurOn,
                    title = stringResource(R.string.profile_style_title),
                    subtitle = stringResource(
                        if (appearance.style == UiStyle.Glass) R.string.theme_glass else R.string.theme_material,
                    ),
                    onClick = { showStyleSheet = true },
                )
            }

            item {
                SettingsActionCard(
                    icon = Icons.Outlined.Palette,
                    title = "Тема оформления",
                    subtitle = when (appearance.brightness) {
                        ThemeBrightness.Light -> "Светлая"
                        ThemeBrightness.Dark -> "Тёмная"
                        ThemeBrightness.System -> "Как в системе"
                    },
                    onClick = { showThemeSheet = true },
                )
            }

            item {
                val seedSubtitle = if (appearance.style == UiStyle.Glass) {
                    stringResource(R.string.profile_seed_glass_note)
                } else {
                    when (appearance.seed) {
                        ColorSeed.Purple -> "Фиолетовая (MD3)"
                        ColorSeed.Indigo -> "Индиго"
                        ColorSeed.Teal -> "Морская волна"
                        ColorSeed.Coral -> "Коралловая"
                        ColorSeed.Wallpaper -> "Цвета обоев (Material You)"
                    }
                }
                SettingsActionCard(
                    icon = Icons.Outlined.ColorLens,
                    title = "Цветовая гамма",
                    subtitle = seedSubtitle,
                    onClick = { showSeedSheet = true },
                )
            }

            item {
                SettingsActionCard(
                    icon = Icons.Outlined.Language,
                    title = "Язык интерфейса",
                    subtitle = if (language == AppLanguage.Russian) "Русский" else "English",
                    onClick = { showLanguageSheet = true },
                )
            }

            item {
                SettingsActionCard(
                    icon = Icons.Outlined.SystemUpdate,
                    title = "Проверить обновления",
                    subtitle = "Проверка новых версий на GitHub",
                    onClick = onCheckUpdate,
                )
            }
        }
    }

    if (showStyleSheet) {
        UiStyleSelectionSheet(
            current = appearance.style,
            onSelect = onStyle,
            onDismiss = { showStyleSheet = false },
        )
    }

    if (showThemeSheet) {
        ThemeSelectionSheet(
            current = appearance.brightness,
            onSelect = onBrightness,
            onDismiss = { showThemeSheet = false },
        )
    }

    if (showSeedSheet) {
        ColorSeedSelectionSheet(
            current = appearance.seed,
            onSelect = onSeed,
            onDismiss = { showSeedSheet = false },
        )
    }

    if (showSchoolDaysSheet) {
        SchoolDaysSelectionSheet(
            current = schoolDays,
            onSelect = onSchoolDays,
            onDismiss = { showSchoolDaysSheet = false },
        )
    }

    if (showLanguageSheet) {
        LanguageSelectionSheet(
            current = language,
            onSelect = onLanguage,
            onDismiss = { showLanguageSheet = false },
        )
    }
}

@Composable
private fun SettingsActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = isGlassStyle()
    val tokens = LocalGlassTokens.current
    val scheme = MaterialTheme.colorScheme
    val cardMod = if (glass) {
        modifier.fillMaxWidth().glassSurface(tokens, 24.dp)
    } else {
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(scheme.surfaceContainer)
    }
    Row(
        modifier = cardMod
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (glass) tokens.subtle else scheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (glass) tokens.accent else scheme.onSecondaryContainer,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                color = if (glass) tokens.text else scheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 14.sp,
                color = if (glass) tokens.textSecondary else scheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowForwardIos,
            contentDescription = null,
            tint = (if (glass) tokens.textSecondary else scheme.onSurfaceVariant).copy(alpha = 0.6f),
            modifier = Modifier.size(14.dp),
        )
    }
}
