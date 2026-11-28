package com.arzabc.school.ui.components

import android.net.Uri
import android.view.ViewTreeObserver
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.arzabc.school.R
import com.arzabc.school.data.Dates
import com.arzabc.school.data.Homework
import com.arzabc.school.data.HomeworkPhoto
import com.arzabc.school.data.Lesson
import com.arzabc.school.data.MAX_HOMEWORK_PHOTOS
import java.io.File
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun EditHomeworkSheet(
    date: LocalDate,
    period: Int,
    lesson: Lesson?,
    existing: Homework?,
    existingPhotos: List<HomeworkPhoto>,
    photoFile: (String) -> File,
    onDismiss: () -> Unit,
    customSubject: String = "",
    onSave: (
        homework: Homework,
        keepFileNames: List<String>,
        newUris: List<Uri>,
    ) -> Unit,
    onDelete: (Homework) -> Unit,
) {
    var description by remember(existing) { mutableStateOf(existing?.description.orEmpty()) }
    var isDone by remember(existing) { mutableStateOf(existing?.isDone ?: false) }
    var subject by remember(lesson, existing, customSubject) {
        mutableStateOf(
            lesson?.subject
                ?: existing?.subject?.takeIf { it.isNotBlank() }
                ?: customSubject,
        )
    }
    var drafts by remember(existing?.id) {
        mutableStateOf<List<PhotoDraft>>(existingPhotos.map { PhotoDraft.Saved(it.fileName) })
    }
    var previewIndex by remember { mutableStateOf<Int?>(null) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val view = LocalView.current
    var isKeyboardOpen by remember { mutableStateOf(false) }

    DisposableEffect(view) {
        val listener = ViewTreeObserver.OnGlobalLayoutListener {
            val insets = ViewCompat.getRootWindowInsets(view)
            val imeByInsets = insets?.isVisible(WindowInsetsCompat.Type.ime()) == true

            val rect = android.graphics.Rect()
            view.getWindowVisibleDisplayFrame(rect)
            val screenHeight = view.rootView.height
            val keypadHeight = screenHeight - rect.bottom
            val imeByFrame = keypadHeight > screenHeight * 0.15

            isKeyboardOpen = imeByInsets || imeByFrame
        }
        view.viewTreeObserver.addOnGlobalLayoutListener(listener)
        onDispose {
            view.viewTreeObserver.removeOnGlobalLayoutListener(listener)
        }
    }

    var isSubjectFocused by remember { mutableStateOf(false) }
    var isDescFocused by remember { mutableStateOf(false) }
    val isImeActive = isKeyboardOpen || isDescFocused || isSubjectFocused

    LaunchedEffect(isKeyboardOpen) {
        if (!isKeyboardOpen) {
            focusManager.clearFocus()
            isSubjectFocused = false
            isDescFocused = false
        }
    }

    BackHandler(enabled = isImeActive) {
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    fun addUris(uris: List<Uri>) {
        val room = MAX_HOMEWORK_PHOTOS - drafts.size
        if (room <= 0) return
        drafts = drafts + uris.take(room).map { PhotoDraft.Picked(it) }
    }

    val multiPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(MAX_HOMEWORK_PHOTOS),
    ) { uris -> addUris(uris) }
    val singlePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri -> if (uri != null) addUris(listOf(uri)) }
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture(),
    ) { success ->
        val file = pendingCameraFile
        val uri = pendingCameraUri
        pendingCameraFile = null
        pendingCameraUri = null
        if (success && uri != null && file != null && file.length() > 0L) {
            addUris(listOf(uri))
        } else {
            file?.delete()
        }
    }

    fun pickPhotos() {
        val remaining = MAX_HOMEWORK_PHOTOS - drafts.size
        when {
            remaining <= 0 -> Unit
            remaining == 1 -> singlePicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
            else -> multiPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
        }
    }

    fun takePhoto() {
        if (drafts.size >= MAX_HOMEWORK_PHOTOS) return
        val dir = File(context.cacheDir, "camera").apply {
            mkdirs()
            val cutoff = System.currentTimeMillis() - 3_600_000L
            listFiles()?.forEach { old -> if (old.lastModified() < cutoff) old.delete() }
        }
        val file = runCatching { File.createTempFile("shot_", ".jpg", dir) }.getOrNull() ?: return
        val uri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        }.getOrNull() ?: run {
            file.delete()
            return
        }
        pendingCameraFile = file
        pendingCameraUri = uri
        cameraLauncher.launch(uri)
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (isImeActive) {
                focusManager.clearFocus()
                keyboardController?.hide()
            } else {
                onDismiss()
            }
        },
        properties = ModalBottomSheetDefaults.properties(
            shouldDismissOnBackPress = !isImeActive,
        ),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                },
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp),
            ) {
                Text(stringResource(R.string.homework_sheet_title), fontSize = 22.sp)
                val lessonLine = when {
                    lesson != null -> stringResource(R.string.homework_sheet_subtitle, period, lesson.subject)
                    subject.isNotBlank() -> subject
                    else -> stringResource(R.string.lesson_n, period)
                }
                val dateLine = stringResource(
                    R.string.date_with_weekday,
                    Dates.weekdayName(date),
                    Dates.formatFull(date),
                )
                Text(
                    text = "$lessonLine\n$dateLine",
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
                )
                if (lesson == null) {
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text(stringResource(R.string.label_subject)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { isSubjectFocused = it.isFocused },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    )
                    Spacer(Modifier.height(8.dp))
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(stringResource(R.string.label_assignment)) },
                    placeholder = { Text(stringResource(R.string.hint_assignment)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .onFocusChanged { isDescFocused = it.isFocused },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.photos_count_header, drafts.size, MAX_HOMEWORK_PHOTOS))
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    drafts.forEachIndexed { index, draft ->
                        HomeworkPhotoThumb(
                            draft = draft,
                            photoFile = photoFile,
                            onClick = { previewIndex = index },
                            onRemove = { drafts = drafts.filterIndexed { i, _ -> i != index } },
                        )
                    }
                    if (drafts.size < MAX_HOMEWORK_PHOTOS) {
                        OutlinedButton(onClick = ::takePhoto) {
                            Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.photo_camera))
                        }
                        OutlinedButton(onClick = ::pickPhotos) {
                            Icon(Icons.Outlined.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.photo_gallery))
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { isDone = !isDone }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = isDone, onCheckedChange = { isDone = it })
                    Text(stringResource(R.string.done))
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        onSave(
                            Homework(
                                id = existing?.id ?: 0,
                                epochDay = date.toEpochDay(),
                                period = period,
                                description = description.trim(),
                                isDone = isDone,
                                subject = if (lesson == null) subject.trim() else "",
                            ),
                            drafts.filterIsInstance<PhotoDraft.Saved>().map { it.fileName },
                            drafts.filterIsInstance<PhotoDraft.Picked>().map { it.uri },
                        )
                        onDismiss()
                    },
                    enabled = description.isNotBlank() || drafts.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.save_homework))
                }
                if (existing != null) {
                    TextButton(
                        onClick = {
                            onDelete(existing)
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.erase_homework))
                    }
                }
            }
        }
    }

    val startIdx = previewIndex
    if (startIdx != null && drafts.isNotEmpty()) {
        val safeInitial = startIdx.coerceIn(0, drafts.lastIndex)
        val pagerState = rememberPagerState(initialPage = safeInitial) { drafts.size }
        Dialog(
            onDismissRequest = { previewIndex = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    val draft = drafts.getOrNull(page)
                    if (draft != null) {
                        val large = rememberDecodedThumb(draft, photoFile, maxPx = 2048)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { previewIndex = null },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (large != null) {
                                Image(
                                    bitmap = large,
                                    contentDescription = stringResource(R.string.cd_homework_photo),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(16.dp),
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1} / ${drafts.size}",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(
                            onClick = {
                                val removeAt = pagerState.currentPage
                                val updated = drafts.filterIndexed { i, _ -> i != removeAt }
                                drafts = updated
                                if (updated.isEmpty()) {
                                    previewIndex = null
                                } else {
                                    previewIndex = removeAt.coerceAtMost(updated.lastIndex)
                                }
                            },
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f)),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = stringResource(R.string.photo_delete_action),
                                tint = Color.White,
                            )
                        }
                        IconButton(
                            onClick = { previewIndex = null },
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f)),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.photo_close_cd),
                                tint = Color.White,
                            )
                        }
                    }
                }
            }
        }
    }
}
