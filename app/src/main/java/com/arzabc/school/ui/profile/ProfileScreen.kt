package com.arzabc.school.ui.profile

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arzabc.school.BuildConfig
import com.arzabc.school.R
import com.arzabc.school.data.AppLanguage
import com.arzabc.school.data.BackupPayload
import com.arzabc.school.data.SchoolYear
import com.arzabc.school.ui.components.isGlassStyle
import com.arzabc.school.ui.theme.Appearance
import com.arzabc.school.ui.theme.ColorSeed
import com.arzabc.school.ui.theme.LocalGlassTokens
import com.arzabc.school.ui.theme.ThemeBrightness
import com.arzabc.school.ui.theme.UiStyle
import com.arzabc.school.ui.theme.glassSurface
import java.time.LocalDate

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
    onExportBackupJson: () -> String = { "{}" },
    onParseBackupJson: (String) -> BackupPayload? = { null },
    onRestoreBackup: (BackupPayload) -> Unit = {},
    onCheckUpdate: () -> Unit,
) {
    val context = LocalContext.current
    var showStyleSheet by remember { mutableStateOf(false) }
    var showThemeSheet by remember { mutableStateOf(false) }
    var showSeedSheet by remember { mutableStateOf(false) }
    var showSchoolDaysSheet by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var pendingRestore by remember { mutableStateOf<BackupPayload?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val ok = runCatching {
            val json = onExportBackupJson()
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                true
            } ?: false
        }.getOrDefault(false)
        val msg = if (ok) R.string.backup_saved else R.string.backup_save_failed
        Toast.makeText(context, context.getString(msg), Toast.LENGTH_SHORT).show()
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val raw = runCatching {
            context.contentResolver.openInputStream(uri)
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
        }.getOrNull()
        val parsed = raw?.let(onParseBackupJson)
        if (parsed != null) {
            pendingRestore = parsed
        } else {
            Toast.makeText(context, context.getString(R.string.backup_read_failed), Toast.LENGTH_SHORT).show()
        }
    }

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
                text = stringResource(R.string.profile_subtitle),
                fontSize = 16.sp,
                color = subColor,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.nav_profile),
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
                            text = stringResource(R.string.profile_app_title),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = userTitleColor,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.profile_version, BuildConfig.VERSION_NAME),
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
                    text = stringResource(R.string.profile_section_schedule),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sectionColor,
                    modifier = Modifier.padding(start = 8.dp, top = 4.dp, bottom = 2.dp),
                )
            }

            item {
                SettingsActionCard(
                    icon = Icons.Outlined.AutoAwesome,
                    title = stringResource(R.string.profile_bells_wizard),
                    subtitle = stringResource(R.string.profile_bells_wizard_sub),
                    onClick = onOpenBellsWizard,
                )
            }

            item {
                SettingsActionCard(
                    icon = Icons.Outlined.Notifications,
                    title = stringResource(R.string.profile_bells_manual),
                    subtitle = stringResource(R.string.profile_bells_manual_sub),
                    onClick = onOpenBells,
                )
            }

            item {
                SettingsActionCard(
                    icon = Icons.Outlined.CalendarMonth,
                    title = stringResource(R.string.menu_week),
                    subtitle = stringResource(
                        if (schoolDays == 5) R.string.week_five_days else R.string.week_six_days,
                    ),
                    onClick = { showSchoolDaysSheet = true },
                )
            }

            item {
                SettingsActionCard(
                    icon = Icons.Outlined.DateRange,
                    title = stringResource(R.string.profile_school_year),
                    subtitle = stringResource(
                        R.string.profile_school_year_sub,
                        schoolYear.start.year,
                        schoolYear.end.year,
                    ),
                    onClick = onOpenSchoolYear,
                )
            }

            // Section: Передача расписания и резервная копия
            item {
                Text(
                    text = stringResource(R.string.profile_section_share),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sectionColor,
                    modifier = Modifier.padding(start = 8.dp, top = 6.dp, bottom = 2.dp),
                )
            }

            item {
                SettingsActionCard(
                    icon = Icons.Outlined.Share,
                    title = stringResource(R.string.menu_share_day),
                    subtitle = stringResource(R.string.profile_share_day_sub),
                    onClick = onShareDay,
                )
            }

            item {
                SettingsActionCard(
                    icon = Icons.Outlined.Share,
                    title = stringResource(R.string.menu_share_week),
                    subtitle = stringResource(R.string.profile_share_week_sub),
                    onClick = onShareWeek,
                )
            }

            item {
                SettingsActionCard(
                    icon = Icons.Outlined.FileDownload,
                    title = stringResource(R.string.menu_import_schedule),
                    subtitle = stringResource(R.string.profile_import_sub),
                    onClick = onImportSchedule,
                )
            }

            item {
                SettingsActionCard(
                    icon = Icons.Outlined.FileUpload,
                    title = stringResource(R.string.profile_backup_export),
                    subtitle = stringResource(R.string.profile_backup_export_sub),
                    onClick = {
                        exportLauncher.launch("diary-backup-${LocalDate.now()}.json")
                    },
                )
            }

            item {
                SettingsActionCard(
                    icon = Icons.Outlined.Restore,
                    title = stringResource(R.string.profile_backup_import),
                    subtitle = stringResource(R.string.profile_backup_import_sub),
                    onClick = {
                        importLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                    },
                )
            }

            // Section: Приложение
            item {
                Text(
                    text = stringResource(R.string.profile_section_system),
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
                    title = stringResource(R.string.profile_theme_title),
                    subtitle = stringResource(
                        when (appearance.brightness) {
                            ThemeBrightness.Light -> R.string.theme_light
                            ThemeBrightness.Dark -> R.string.theme_dark
                            ThemeBrightness.System -> R.string.theme_follow_system
                        },
                    ),
                    onClick = { showThemeSheet = true },
                )
            }

            item {
                val seedSubtitle = if (appearance.style == UiStyle.Glass) {
                    stringResource(R.string.profile_seed_glass_note)
                } else {
                    stringResource(
                        when (appearance.seed) {
                            ColorSeed.Purple -> R.string.profile_seed_purple_full
                            ColorSeed.Indigo -> R.string.seed_indigo
                            ColorSeed.Teal -> R.string.seed_teal
                            ColorSeed.Coral -> R.string.seed_coral
                            ColorSeed.Wallpaper -> R.string.profile_seed_wallpaper_full
                        },
                    )
                }
                SettingsActionCard(
                    icon = Icons.Outlined.ColorLens,
                    title = stringResource(R.string.profile_seed_title),
                    subtitle = seedSubtitle,
                    onClick = { showSeedSheet = true },
                )
            }

            item {
                SettingsActionCard(
                    icon = Icons.Outlined.Language,
                    title = stringResource(R.string.profile_language_title),
                    subtitle = stringResource(
                        if (language == AppLanguage.Russian) R.string.language_russian else R.string.language_english,
                    ),
                    onClick = { showLanguageSheet = true },
                )
            }

            item {
                SettingsActionCard(
                    icon = Icons.Outlined.SystemUpdate,
                    title = stringResource(R.string.menu_update),
                    subtitle = stringResource(R.string.profile_update_sub),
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

    pendingRestore?.let { payload ->
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            title = { Text(stringResource(R.string.backup_restore_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.backup_restore_body,
                        payload.lessons.size,
                        payload.homework.size,
                    ),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRestoreBackup(payload)
                        pendingRestore = null
                        Toast.makeText(
                            context,
                            context.getString(R.string.backup_restored),
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                ) {
                    Text(stringResource(R.string.backup_restore_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestore = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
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
