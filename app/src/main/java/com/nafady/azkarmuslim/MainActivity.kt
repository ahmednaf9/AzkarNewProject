package com.nafady.azkarmuslim

import android.content.Context
import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.documentfile.provider.DocumentFile
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Image as ImageSymbol
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

private val Green = Color(0xFF087A45)
private val DeepGreen = Color(0xFF063D2B)
private val PaleGreen = Color(0xFFFFF4D9)
private val Gold = Color(0xFFD8AE52)
private val AppBackground = Color(0xFFF3E8CF)

private fun String.toArabicDigits(): String = map { ch ->
    if (ch in '0'..'9') ('٠'.code + (ch - '0')).toChar() else ch
}.joinToString("")

private fun String.toEnglishDigits(): String = map { ch ->
    if (ch in '٠'..'٩') ('0'.code + (ch - '٠')).toChar() else ch
}.joinToString("")

private fun Int.toArabicDigits(): String = toString().toArabicDigits()

private data class Dhikr(val id: String, val text: String, val target: Int, val count: Int = 0, val isFavorite: Boolean = false)
private data class PhotoCategory(val id: String, val name: String, val builtIn: Boolean = false)
private data class PhotoDhikr(val id: String, val path: String, val target: Int, val count: Int = 0, val categoryId: String = "builtin_photos", val isFavorite: Boolean = false)
private data class AppSnapshot(val textItems: List<Dhikr>, val photoItems: List<PhotoDhikr>, val photoCategories: List<PhotoCategory>)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AzkarMuslimApp() }
    }
}

@Composable
private fun AzkarMuslimApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("azkar_muslim_v1", Context.MODE_PRIVATE) }
    val database = remember { AzkarDatabase(context) }
    var textItems by remember { mutableStateOf(database.loadTextItems(prefs)) }
    var photoItems by remember { mutableStateOf(database.loadPhotoItems(prefs)) }
    var photoCategories by remember { mutableStateOf(database.loadPhotoCategories()) }
    var selectedCategoryId by remember { mutableStateOf("") }
    var newCategoryName by remember { mutableStateOf("") }
    var renameCategoryId by remember { mutableStateOf<String?>(null) }
    var renameCategoryName by remember { mutableStateOf("") }
    var tab by remember { mutableIntStateOf(1) }
    var selectedText by remember { mutableIntStateOf(0) }
    var showingFavorites by remember { mutableStateOf(false) }
    var selectedPhoto by remember { mutableIntStateOf(0) }
    var editorOpen by remember { mutableStateOf(false) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var editText by remember { mutableStateOf("") }
    var editTarget by remember { mutableStateOf("٣٣") }
    var photoTargetDialog by remember { mutableStateOf(false) }
    var photoOrderDialog by remember { mutableStateOf(false) }
    var goToPhotoDialog by remember { mutableStateOf(false) }
    var movePhotoDialog by remember { mutableStateOf(false) }
    var deletePhotosDialog by remember { mutableStateOf(false) }
    var selectedDeletePhotoIds by remember { mutableStateOf(setOf<String>()) }
    var movePhotoTargetCategoryId by remember { mutableStateOf("") }
    var keepPhotoOriginal by remember { mutableStateOf(true) }
    var goToPhotoNumber by remember { mutableStateOf("") }
    var targetPhotoPosition by remember { mutableStateOf("") }
    var pendingPhotoPath by remember { mutableStateOf<String?>(null) }
    var targetPhotoValue by remember { mutableStateOf("٣") }
    var showSettings by remember { mutableStateOf(false) }
    var autoRestart by remember { mutableStateOf(prefs.getBoolean("auto_restart", true)) }
    var message by remember { mutableStateOf<String?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }
    var undoStack by remember { mutableStateOf(emptyList<AppSnapshot>()) }
    var redoStack by remember { mutableStateOf(emptyList<AppSnapshot>()) }
    var photoFullscreen by remember { mutableStateOf(false) }
    val activePhotoItems = if (showingFavorites) photoItems.filter { it.isFavorite } else photoItems.filter { it.categoryId == selectedCategoryId }
    val latestActivePhotoItems by rememberUpdatedState(activePhotoItems)

    fun currentSnapshot() = AppSnapshot(textItems.toList(), photoItems.toList(), photoCategories.toList())
    fun recordUndo() {
        undoStack = (undoStack + currentSnapshot()).takeLast(50)
        redoStack = emptyList()
    }
    fun applySnapshot(snapshot: AppSnapshot) {
        textItems = snapshot.textItems
        photoItems = snapshot.photoItems
        photoCategories = snapshot.photoCategories
        database.saveTexts(textItems)
        database.savePhotos(photoItems)
        database.savePhotoCategories(photoCategories)
        selectedText = selectedText.coerceIn(0, (textItems.size - 1).coerceAtLeast(0))
        selectedPhoto = selectedPhoto.coerceIn(0, (photoItems.size - 1).coerceAtLeast(0))
    }
    fun performUndo() {
        if (undoStack.isNotEmpty()) {
            redoStack = redoStack + currentSnapshot()
            val previous = undoStack.last()
            undoStack = undoStack.dropLast(1)
            applySnapshot(previous)
        }
    }
    fun performRedo() {
        if (redoStack.isNotEmpty()) {
            undoStack = (undoStack + currentSnapshot()).takeLast(50)
            val next = redoStack.last()
            redoStack = redoStack.dropLast(1)
            applySnapshot(next)
        }
    }

    fun saveTexts(list: List<Dhikr>) {
        recordUndo()
        textItems = list
        database.saveTexts(list)
        selectedText = selectedText.coerceIn(0, (list.size - 1).coerceAtLeast(0))
    }
    fun savePhotos(list: List<PhotoDhikr>) {
        recordUndo()
        photoItems = list
        database.savePhotos(list)
        selectedPhoto = selectedPhoto.coerceIn(0, (list.size - 1).coerceAtLeast(0))
    }
    fun saveActivePhotos(list: List<PhotoDhikr>) {
        savePhotos(photoItems.filterNot { it.categoryId == selectedCategoryId } + list.map { it.copy(categoryId = selectedCategoryId) })
    }
    fun refreshCategories() { photoCategories = database.loadPhotoCategories() }

    // Remove only the four folders that older builds created automatically.
    // Keep their photos by moving them into the general photo collection.
    LaunchedEffect(Unit) {
        database.removeLegacyDefaultCategories()
        photoItems = database.loadPhotoItems(prefs)
        photoCategories = database.loadPhotoCategories()
        selectedCategoryId = ""
    }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { treeUri: Uri? ->
        if (treeUri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(treeUri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                val folder = DocumentFile.fromTreeUri(context, treeUri)
                val imageFiles = folder?.listFiles()?.filter { file ->
                    file.isFile && (file.type?.startsWith("image/") == true || file.name?.substringAfterLast('.', "")?.lowercase() in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic"))
                }.orEmpty()
                val importedItems = mutableListOf<PhotoDhikr>()
                imageFiles.forEach { imageFile ->
                    try {
                        val destination = File(context.filesDir, "dhikr_${UUID.randomUUID()}.img")
                        context.contentResolver.openInputStream(imageFile.uri)?.use { input -> destination.outputStream().use { output -> input.copyTo(output) } }
                        if (destination.exists() && destination.length() > 0) importedItems.add(PhotoDhikr(UUID.randomUUID().toString(), destination.absolutePath, 3, categoryId = selectedCategoryId)) else destination.delete()
                    } catch (_: Exception) { }
                }
                if (importedItems.isNotEmpty()) {
                    val updated = activePhotoItems + importedItems
                    saveActivePhotos(updated)
                    selectedPhoto = updated.size - importedItems.size
                    message = "تم تحميل ${importedItems.size.toString().toArabicDigits()} صورة بنجاح"
                } else message = "لم يتم العثور على صور في المجلد المحدد"
            } catch (_: Exception) { message = "تعذر تحميل صور المجلد" }
        }
    }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            try {
                val destination = File(context.filesDir, "dhikr_${UUID.randomUUID()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input -> destination.outputStream().use { output -> input.copyTo(output) } }
                if (destination.exists() && destination.length() > 0) {
                    pendingPhotoPath = destination.absolutePath
                    targetPhotoValue = "٣"
                    photoTargetDialog = true
                } else message = "تعذر حفظ الصورة"
            } catch (_: Exception) { message = "تعذر قراءة الصورة" }
        }
    }

    // Import a user-selected set of images into the currently open photo category.
    // Copy every selected URI into app-private storage so the images remain available
    // after the picker grants temporary access only.
    val multiplePhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            val importedItems = mutableListOf<PhotoDhikr>()
            var failedCount = 0
            uris.forEach { uri ->
                var destination: File? = null
                try {
                    destination = File(context.filesDir, "dhikr_${UUID.randomUUID()}.img")
                    val copied = context.contentResolver.openInputStream(uri)?.use { input ->
                        destination.outputStream().use { output -> input.copyTo(output) }
                    }
                    if (copied != null && destination.exists() && destination.length() > 0) {
                        importedItems.add(PhotoDhikr(UUID.randomUUID().toString(), destination.absolutePath, 3, categoryId = selectedCategoryId))
                    } else {
                        destination.delete()
                        failedCount++
                    }
                } catch (_: Exception) {
                    destination?.delete()
                    failedCount++
                }
            }
            if (importedItems.isNotEmpty()) {
                val updated = activePhotoItems + importedItems
                saveActivePhotos(updated)
                selectedPhoto = updated.size - importedItems.size
                message = if (failedCount == 0) {
                    "تمت إضافة ${importedItems.size.toString().toArabicDigits()} صورة إلى القائمة الحالية"
                } else {
                    "تمت إضافة ${importedItems.size.toString().toArabicDigits()} صورة، وتعذر استيراد ${failedCount.toString().toArabicDigits()} صورة"
                }
            } else {
                message = "تعذر استيراد الصور المحددة"
            }
        }
    }


    val backupExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri: Uri? ->
        if (uri != null) {
            try {
                database.close()
                AppBackup.create(context, uri)
                message = "تم إنشاء النسخة الاحتياطية الكاملة بنجاح"
            } catch (e: Exception) {
                message = "تعذر إنشاء النسخة الاحتياطية: " + (e.message ?: "")
            }
        }
    }
    val backupImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                database.close()
                AppBackup.restore(context, uri)
                textItems = database.loadTextItems(prefs)
                photoItems = database.loadPhotoItems(prefs)
                photoCategories = database.loadPhotoCategories()
                autoRestart = prefs.getBoolean("auto_restart", true)
                selectedCategoryId = "builtin_photos"
                selectedPhoto = 0
                selectedText = 0
                showingFavorites = false
                tab = 1
                message = "تمت استعادة النسخة الاحتياطية بالكامل"
            } catch (e: Exception) {
                message = "تعذرت استعادة النسخة الاحتياطية: " + (e.message ?: "")
            }
        }
    }

    DisposableEffect(photoFullscreen) {
        val activityWindow = (context as? ComponentActivity)?.window
        val decorView = activityWindow?.decorView
        val previousVisibility = decorView?.systemUiVisibility ?: 0
        if (photoFullscreen && decorView != null) {
            decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                )
        }
        onDispose {
            if (decorView != null) decorView.systemUiVisibility = previousVisibility
        }
    }
    BackHandler(enabled = photoFullscreen) { photoFullscreen = false }

    MaterialTheme(colorScheme = lightColorScheme(primary = Green, secondary = DeepGreen, background = AppBackground, surface = Color(0xFFFFFBF1))) {
        Scaffold(containerColor = if (photoFullscreen) Color.Black else AppBackground, snackbarHost = { SnackbarHost(remember { SnackbarHostState() }) }) { padding ->
            if (photoFullscreen && tab == 1 && activePhotoItems.isNotEmpty()) {
                val fullIndex = selectedPhoto.coerceIn(activePhotoItems.indices)
                val fullItem = activePhotoItems[fullIndex]
                Box(
                    Modifier.fillMaxSize().background(Color.Black)
                        .pointerInput(selectedPhoto, activePhotoItems.size) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                val pointerId = down.id
                                var lastY = down.position.y
                                var totalY = 0f
                                var multiTouch = false
                                var changed = false
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    if (event.changes.count { it.pressed } > 1) {
                                        multiTouch = true
                                        break
                                    }
                                    val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                    val deltaY = change.position.y - lastY
                                    totalY += deltaY
                                    lastY = change.position.y
                                    if (!multiTouch && !changed && kotlin.math.abs(totalY) > 65f) {
                                        if (totalY < 0f && activePhotoItems.isNotEmpty()) selectedPhoto = (selectedPhoto + 1) % activePhotoItems.size
                                        else if (totalY > 0f && activePhotoItems.isNotEmpty()) selectedPhoto = (selectedPhoto - 1 + activePhotoItems.size) % activePhotoItems.size
                                        changed = true
                                    }
                                    if (!change.pressed) break
                                }
                            }
                        }
                        .pointerInput(selectedPhoto, photoItems.size) {
                            detectTapGestures(onDoubleTap = { photoFullscreen = false })
                        },
                    contentAlignment = Alignment.Center
                ) {
                    StoredPhoto(fullItem.path, Modifier.fillMaxSize())
                }
            } else {
            Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(DeepGreen, Color(0xFF176B49), AppBackground))).padding(padding).padding(horizontal = 12.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        Modifier.fillMaxWidth().background(DeepGreen, RoundedCornerShape(22.dp)).padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = { showSettings = true }) { Icon(Icons.Default.Settings, "الإعدادات", tint = Gold) }
                        Text("أذكاري المفضلة", fontSize = 27.sp, fontWeight = FontWeight.ExtraBold, color = Gold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { showingFavorites = !showingFavorites; selectedPhoto = 0 }) {
                                Icon(if (showingFavorites) Icons.Default.Star else Icons.Default.StarBorder, contentDescription = if (showingFavorites) "كل الصور" else "الصور المفضلة", tint = Gold)
                            }
                            Box {
                            IconButton(onClick = { menuExpanded = true }) { Icon(Icons.Default.MoreVert, contentDescription = "القائمة", tint = Gold) }
                            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("↶", fontSize = 24.sp, modifier = Modifier.clickable(enabled = undoStack.isNotEmpty()) { menuExpanded = false; performUndo() }.padding(horizontal = 18.dp), color = if (undoStack.isNotEmpty()) LocalContentColor.current else LocalContentColor.current.copy(alpha = 0.38f))
                                            Text("↷", fontSize = 24.sp, modifier = Modifier.clickable(enabled = redoStack.isNotEmpty()) { menuExpanded = false; performRedo() }.padding(horizontal = 18.dp), color = if (redoStack.isNotEmpty()) LocalContentColor.current else LocalContentColor.current.copy(alpha = 0.38f))
                                        }
                                    },
                                    onClick = { }
                                )
                                DropdownMenuItem(text = { Text("نسخ احتياطي كامل للبرنامج") }, onClick = { menuExpanded = false; backupExportLauncher.launch("Azkar_Backup.zip") })
                                DropdownMenuItem(text = { Text("استعادة نسخة احتياطية") }, onClick = { menuExpanded = false; backupImportLauncher.launch(arrayOf("application/zip", "application/octet-stream")) })
                                if (tab == 1) {
                                    DropdownMenuItem(text = { Text("تحميل مجلد صور كامل") }, leadingIcon = { Icon(Icons.Default.ImageSymbol, null) }, onClick = { menuExpanded = false; folderPicker.launch(null) })
                                    DropdownMenuItem(text = { Text("إضافة صورة") }, leadingIcon = { Icon(Icons.Default.Add, null) }, onClick = { menuExpanded = false; photoPicker.launch("image/*") })
                                    DropdownMenuItem(text = { Text("اختيار مجموعة صور") }, leadingIcon = { Icon(Icons.Default.ImageSymbol, null) }, onClick = { menuExpanded = false; multiplePhotoPicker.launch("image/*") })
                                    if (activePhotoItems.isNotEmpty()) {
                                        DropdownMenuItem(text = { Text("اختيار صور للحذف") }, leadingIcon = { Icon(Icons.Default.Delete, null) }, onClick = { menuExpanded = false; selectedDeletePhotoIds = emptySet(); deletePhotosDialog = true })
                                        DropdownMenuItem(text = { Text("حذف كل صور المجلد") }, leadingIcon = { Icon(Icons.Default.Delete, null) }, onClick = { menuExpanded = false; selectedDeletePhotoIds = activePhotoItems.map { it.id }.toSet(); deletePhotosDialog = true })
                                        val currentPhoto = activePhotoItems[selectedPhoto.coerceIn(0, activePhotoItems.lastIndex)]
                                        DropdownMenuItem(text = { Text("تعديل العدد") }, leadingIcon = { Icon(Icons.Default.Edit, null) }, onClick = { menuExpanded = false; targetPhotoValue = currentPhoto.target.toString().toArabicDigits(); pendingPhotoPath = currentPhoto.path; photoTargetDialog = true })
                                        DropdownMenuItem(text = { Text("تعديل مكان الصورة بالرقم") }, leadingIcon = { Icon(Icons.Default.Edit, null) }, onClick = { menuExpanded = false; targetPhotoPosition = (selectedPhoto + 1).toString().toArabicDigits(); photoOrderDialog = true })
                                        DropdownMenuItem(text = { Text("الانتقال إلى صورة برقمها") }, leadingIcon = { Icon(Icons.Default.ArrowForward, null) }, onClick = { menuExpanded = false; goToPhotoNumber = (selectedPhoto + 1).toString().toArabicDigits(); goToPhotoDialog = true })
                                        DropdownMenuItem(text = { Text("نقل الصورة إلى مجلد") }, leadingIcon = { Icon(Icons.Default.ArrowForward, null) }, onClick = { menuExpanded = false; movePhotoTargetCategoryId = photoCategories.firstOrNull { it.id != selectedCategoryId }?.id.orEmpty(); keepPhotoOriginal = true; movePhotoDialog = true })
                                        DropdownMenuItem(text = { Text("حذف الصورة") }, leadingIcon = { Icon(Icons.Default.Delete, null) }, onClick = { menuExpanded = false; saveActivePhotos(activePhotoItems.filterNot { it.id == currentPhoto.id }) })
                                    }
                                } else {
                                    DropdownMenuItem(text = { Text("إضافة ذكر") }, leadingIcon = { Icon(Icons.Default.Add, null) }, onClick = { menuExpanded = false; editingId = null; editText = ""; editTarget = "٣٣"; editorOpen = true })
                                    if ((if (showingFavorites) textItems.filter { it.isFavorite } else textItems).isNotEmpty()) {
                                        val shownTexts = if (showingFavorites) textItems.filter { it.isFavorite } else textItems
                                        val currentText = shownTexts[selectedText.coerceIn(0, shownTexts.lastIndex)]
                                        DropdownMenuItem(text = { Text("تعديل الذكر") }, leadingIcon = { Icon(Icons.Default.Edit, null) }, onClick = { menuExpanded = false; editingId = currentText.id; editText = currentText.text; editTarget = currentText.target.toString().toArabicDigits(); editorOpen = true })
                                        DropdownMenuItem(text = { Text("حذف الذكر") }, leadingIcon = { Icon(Icons.Default.Delete, null) }, onClick = { menuExpanded = false; saveTexts(textItems.filterNot { it.id == currentText.id }) })
                                    }
                                }
                            }
                        }
                    }
                }
                }
                Spacer(Modifier.height(10.dp))
                Card(Modifier.fillMaxSize(), shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFBF1)), border = BorderStroke(1.dp, Gold), elevation = CardDefaults.cardElevation(8.dp)) {
                    Column(Modifier.fillMaxSize().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            // RTL layout: the text tab and photo categories start from the right.
                            Row(
                                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.Start)
                            ) {
                                photoCategories.sortedBy { if (it.id == "builtin_photos") 0 else 1 }.forEach { category ->
                                    FilterChip(
                                        selected = selectedCategoryId == category.id,
                                        onClick = { tab = 1; showingFavorites = false; selectedCategoryId = category.id; selectedPhoto = 0 },
                                        label = {
                                            Text(
                                                category.name,
                                                maxLines = 2,
                                                softWrap = true,
                                                textAlign = TextAlign.Center,
                                                lineHeight = 14.sp,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        },
                                        modifier = Modifier.heightIn(min = 44.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        if (tab == 0) {
                            val visibleTextItems = if (showingFavorites) textItems.filter { it.isFavorite } else textItems
                            if (visibleTextItems.isEmpty()) EmptyState(if (showingFavorites) "لا توجد أذكار مفضلة" else "لا توجد أذكار مكتوبة", if (showingFavorites) "اضغط على النجمة بجانب الذكر لإضافته للمفضلة" else "أضف ذكراً جديداً للبدء")
                            else {
                                val index = selectedText.coerceIn(visibleTextItems.indices)
                                val item = visibleTextItems[index]
                                Box(Modifier.fillMaxWidth()) {
                                    Text("✦  ${(index + 1).toArabicDigits()} / ${visibleTextItems.size.toArabicDigits()}  ✦", color = DeepGreen, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.Center))

                                }
                                Spacer(Modifier.weight(1f))
                                Box(
                                    modifier = Modifier.fillMaxWidth().weight(2f).pointerInput(selectedText, visibleTextItems.size) {
                                        var dragDistance = 0f
                                        detectVerticalDragGestures(
                                            onVerticalDrag = { change, amount -> change.consume(); dragDistance += amount },
                                            onDragEnd = {
                                                if (dragDistance < -60f && visibleTextItems.isNotEmpty()) selectedText = (selectedText + 1) % visibleTextItems.size
                                                else if (dragDistance > 60f && visibleTextItems.isNotEmpty()) selectedText = (selectedText - 1 + visibleTextItems.size) % visibleTextItems.size
                                                dragDistance = 0f
                                            },
                                            onDragCancel = { dragDistance = 0f }
                                        )
                                    },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        IconButton(onClick = { saveTexts(textItems.map { if (it.id == item.id) it.copy(isFavorite = !it.isFavorite) else it }) }) {
                                            Icon(if (item.isFavorite) Icons.Default.Star else Icons.Default.StarBorder, contentDescription = "تبديل المفضلة", tint = if (item.isFavorite) Gold else Color.Gray, modifier = Modifier.size(32.dp))
                                        }
                                        Text(
                                        item.text,
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                                        textAlign = TextAlign.Center,
                                        fontSize = 25.sp,
                                        lineHeight = 38.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF151515)
                                    )
                                    }
                                }
                                Counter(item.count, item.target) {
                                    val next = textItems.toMutableList()
                                    val actualIndex = next.indexOfFirst { it.id == item.id }
                                    val count = item.count + 1
                                    if (count >= item.target) {
                                        next[actualIndex] = item.copy(count = 0)
                                        saveTexts(next)
                                        selectedText = if (visibleTextItems.isEmpty()) 0 else (index + 1) % visibleTextItems.size
                                    } else {
                                        next[actualIndex] = item.copy(count = count)
                                        saveTexts(next)
                                    }
                                }
                                Spacer(Modifier.weight(1f))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    OutlinedButton(onClick = { selectedText = (index - 1 + visibleTextItems.size) % visibleTextItems.size }, modifier=Modifier.weight(1f)) { Text("السابق") }
                                    OutlinedButton(onClick = { selectedText = (index + 1) % visibleTextItems.size }, modifier=Modifier.weight(1f)) { Text("التالي") }
                                }
                                OutlinedButton(
                                    onClick = { saveTexts(textItems.map { dhikr -> if (dhikr.id == item.id) dhikr.copy(count = 0) else dhikr }) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("تصفير العداد")
                                }
                            }
                        } else {
                            if (activePhotoItems.isEmpty()) {
                                EmptyState("لا توجد صور أذكار", "اختر صورة من هاتفك وأدخل عدد التكرار")
                                Button(onClick = { photoPicker.launch("image/*") }) { Icon(Icons.Default.Add, null); Text("اختيار صورة") }
                                OutlinedButton(onClick = { folderPicker.launch(null) }) { Icon(Icons.Default.ImageSymbol, null); Text("تحميل مجلد صور كامل") }
                                OutlinedButton(onClick = { multiplePhotoPicker.launch("image/*") }) { Icon(Icons.Default.ImageSymbol, null); Text("اختيار مجموعة صور") }
                            } else {
                                val index = selectedPhoto.coerceIn(activePhotoItems.indices)
                                val item = activePhotoItems[index]
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    Text("✦  ${(index + 1).toArabicDigits()} / ${activePhotoItems.size.toArabicDigits()}  ✦", color = Green, fontWeight = FontWeight.Bold)
                                    IconButton(
                                        onClick = { savePhotos(photoItems.map { photo -> if (photo.id == item.id) photo.copy(isFavorite = !photo.isFavorite) else photo }) },
                                        modifier = Modifier.align(Alignment.CenterEnd).size(36.dp)
                                    ) {
                                        Icon(if (item.isFavorite) Icons.Default.Star else Icons.Default.StarBorder, contentDescription = "تبديل المفضلة", tint = if (item.isFavorite) Gold else Color.Gray)
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Box(
                                    Modifier.weight(1f).fillMaxWidth().pointerInput(selectedPhoto, activePhotoItems.size) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                            val pointerId = down.id
                                            var totalDrag = 0f
                                            var lastY = down.position.y
                                            var tracking = true
                                            while (tracking) {
                                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                                if (event.changes.count { it.pressed } > 1) { tracking = false; continue }
                                                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                                totalDrag += change.position.y - lastY
                                                lastY = change.position.y
                                                if (!change.pressed) {
                                                    if (totalDrag < -60f && activePhotoItems.isNotEmpty()) selectedPhoto = (selectedPhoto + 1) % activePhotoItems.size
                                                    else if (totalDrag > 60f && activePhotoItems.isNotEmpty()) selectedPhoto = (selectedPhoto - 1 + activePhotoItems.size) % activePhotoItems.size
                                                    tracking = false
                                                }
                                            }
                                        }
                                    },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(Modifier.fillMaxSize().pointerInput(item.path) {
                                        detectTapGestures(onDoubleTap = { photoFullscreen = true })
                                    }) {
                                        StoredPhoto(item.path, Modifier.fillMaxSize())
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Counter(item.count, item.target) {
                                    val next = activePhotoItems.toMutableList(); val count = item.count + 1
                                    if (count >= item.target) {
                                        next[index] = item.copy(count = 0)
                                        saveActivePhotos(next)
                                        selectedPhoto = (index + 1) % activePhotoItems.size
                                    } else {
                                        next[index] = item.copy(count = count)
                                        saveActivePhotos(next)
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                            }
                        }
                    }
                }
            }
            }
        }

        if (editorOpen) AlertDialog(onDismissRequest = { editorOpen = false }, title = { Text(if (editingId == null) "إضافة ذكر جديد" else "تعديل الذكر") }, text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = editText, onValueChange = { editText = it }, label = { Text("نص الذكر") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                OutlinedTextField(value = editTarget, onValueChange = { editTarget = it.filter(Char::isDigit).toArabicDigits().take(7) }, label = { Text("عدد التكرار") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
            }
        }, confirmButton = { TextButton(onClick = {
            val target = editTarget.toEnglishDigits().toIntOrNull()?.coerceAtLeast(1)
            if (editText.isNotBlank() && target != null) {
                val list = textItems.toMutableList()
                if (editingId == null) { list.add(Dhikr(UUID.randomUUID().toString(), editText.trim(), target)); selectedText = list.lastIndex }
                else { val i=list.indexOfFirst { it.id == editingId }; if(i >= 0) list[i]=list[i].copy(text=editText.trim(), target=target, count=0) }
                saveTexts(list); editorOpen = false
            }
        }) { Text("حفظ") } }, dismissButton = { TextButton(onClick = { editorOpen = false }) { Text("إلغاء") } })

        if (photoTargetDialog) AlertDialog(onDismissRequest = { photoTargetDialog = false; pendingPhotoPath = null }, title = { Text("عدد مرات تكرار الصورة") }, text = {
            OutlinedTextField(value = targetPhotoValue, onValueChange = { targetPhotoValue=it.filter(Char::isDigit).toArabicDigits().take(7) }, label = { Text("العدد المطلوب") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        }, confirmButton = { TextButton(onClick = {
            val value=targetPhotoValue.toEnglishDigits().toIntOrNull()?.coerceAtLeast(1)
            val path=pendingPhotoPath
            if(value != null && path != null) {
                val list=activePhotoItems.toMutableList(); val existing=list.indexOfFirst { it.path == path }
                if(existing >= 0) list[existing]=list[existing].copy(target=value,count=0)
                else { list.add(PhotoDhikr(UUID.randomUUID().toString(),path,value, categoryId = selectedCategoryId)); selectedPhoto=list.lastIndex }
                saveActivePhotos(list); photoTargetDialog=false; pendingPhotoPath=null
            }
        }) { Text("حفظ") } }, dismissButton = { TextButton(onClick = { photoTargetDialog=false; pendingPhotoPath=null }) { Text("إلغاء") } })

        if (goToPhotoDialog) AlertDialog(
            onDismissRequest = { goToPhotoDialog = false },
            title = { Text("الانتقال إلى صورة برقمها") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("عدد الصور في هذه الخانة: ${activePhotoItems.size.toString().toArabicDigits()}")
                    OutlinedTextField(
                        value = goToPhotoNumber,
                        onValueChange = { goToPhotoNumber = it.filter(Char::isDigit).toArabicDigits().take(7) },
                        label = { Text("رقم الصورة") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val destination = goToPhotoNumber.toEnglishDigits().toIntOrNull()
                    if (destination != null && destination in 1..activePhotoItems.size) {
                        selectedPhoto = destination - 1
                        goToPhotoDialog = false
                    } else {
                        message = "اكتب رقماً من ١ إلى ${activePhotoItems.size.toString().toArabicDigits()}"
                    }
                }) { Text("انتقال") }
            },
            dismissButton = { TextButton(onClick = { goToPhotoDialog = false }) { Text("إلغاء") } }
        )

        if (movePhotoDialog) AlertDialog(
            onDismissRequest = { movePhotoDialog = false },
            title = { Text("نقل الصورة إلى مجلد") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("اختر المجلد الذي تريد وضع الصورة فيه:")
                    photoCategories.filter { it.id != selectedCategoryId }.forEach { category ->
                        Row(
                            Modifier.fillMaxWidth().clickable { movePhotoTargetCategoryId = category.id },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = movePhotoTargetCategoryId == category.id,
                                onClick = { movePhotoTargetCategoryId = category.id }
                            )
                            Text(category.name)
                        }
                    }
                    if (photoCategories.none { it.id != selectedCategoryId }) {
                        Text("أضف مجلداً آخر أولاً من الإعدادات.", color = Color.Gray)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("ماذا تريد أن تفعل بالصورة الأصلية؟", fontWeight = FontWeight.Bold)
                    Row(
                        Modifier.fillMaxWidth().clickable { keepPhotoOriginal = true },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = keepPhotoOriginal, onClick = { keepPhotoOriginal = true })
                        Text("الاحتفاظ بالأصل في المجلد القديم (نسخ)")
                    }
                    Row(
                        Modifier.fillMaxWidth().clickable { keepPhotoOriginal = false },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = !keepPhotoOriginal, onClick = { keepPhotoOriginal = false })
                        Text("حذفها من المجلد القديم (نقل)")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val current = activePhotoItems.getOrNull(selectedPhoto)
                    val targetId = movePhotoTargetCategoryId
                    if (current == null || targetId.isBlank() || targetId == selectedCategoryId) {
                        message = "اختر مجلداً آخر"
                    } else {
                        try {
                            val updated = photoItems.toMutableList()
                            if (keepPhotoOriginal) {
                                val source = File(current.path)
                                if (!source.exists()) throw IllegalStateException("missing source")
                                val extension = source.extension.takeIf { it.isNotBlank() } ?: "img"
                                val copied = File(context.filesDir, "dhikr_${UUID.randomUUID()}.$extension")
                                source.copyTo(copied, overwrite = false)
                                updated.add(current.copy(
                                    id = UUID.randomUUID().toString(),
                                    path = copied.absolutePath,
                                    categoryId = targetId
                                ))
                                message = "تم نسخ الصورة إلى المجلد الجديد مع الاحتفاظ بالأصل"
                            } else {
                                val index = updated.indexOfFirst { it.id == current.id }
                                if (index < 0) throw IllegalStateException("missing item")
                                updated[index] = current.copy(categoryId = targetId)
                                message = "تم نقل الصورة إلى المجلد الجديد"
                            }
                            savePhotos(updated)
                            // Keep the source folder on the same photo after copying.
                            // When moving (removing the source), select the next photo;
                            // if the moved photo was last, select the new last photo.
                            val remainingSourcePhotos = updated.filter {
                                if (showingFavorites) it.isFavorite else it.categoryId == selectedCategoryId
                            }
                            selectedPhoto = if (keepPhotoOriginal) {
                                remainingSourcePhotos.indexOfFirst { it.id == current.id }
                                    .takeIf { it >= 0 } ?: selectedPhoto.coerceIn(0, (remainingSourcePhotos.size - 1).coerceAtLeast(0))
                            } else {
                                selectedPhoto.coerceIn(0, (remainingSourcePhotos.size - 1).coerceAtLeast(0))
                            }
                            movePhotoDialog = false
                        } catch (_: Exception) {
                            message = "تعذر نقل أو نسخ الصورة"
                        }
                    }
                }, enabled = photoCategories.any { it.id != selectedCategoryId } && movePhotoTargetCategoryId.isNotBlank()) { Text("تنفيذ") }
            },
            dismissButton = {
                TextButton(onClick = { movePhotoDialog = false }) { Text("إلغاء") }
            }
        )

        if (photoOrderDialog) AlertDialog(
            onDismissRequest = { photoOrderDialog = false },
            title = { Text("تغيير ترتيب الصورة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("الصورة الحالية رقم ${(selectedPhoto + 1).toString().toArabicDigits()} من ${activePhotoItems.size.toString().toArabicDigits()}")
                    OutlinedTextField(
                        value = targetPhotoPosition,
                        onValueChange = { targetPhotoPosition = it.filter(Char::isDigit).toArabicDigits().take(6) },
                        label = { Text("الرقم الجديد للصورة") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("مثال: اكتب ٤ لنقل الصورة إلى المكان الرابع", color = Color.Gray, fontSize = 12.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val destination = targetPhotoPosition.toEnglishDigits().toIntOrNull()?.minus(1)
                    if (destination != null && destination in activePhotoItems.indices) {
                        val reordered = activePhotoItems.toMutableList()
                        val moved = reordered.removeAt(selectedPhoto.coerceIn(reordered.indices))
                        reordered.add(destination.coerceIn(0, reordered.size), moved)
                        saveActivePhotos(reordered)
                        selectedPhoto = destination
                        message = "تم تغيير ترتيب الصورة بنجاح"
                        photoOrderDialog = false
                    } else {
                        message = "اكتب رقماً من ١ إلى ${activePhotoItems.size.toString().toArabicDigits()}"
                    }
                }) { Text("حفظ الترتيب") }
            },
            dismissButton = { TextButton(onClick = { photoOrderDialog = false }) { Text("إلغاء") } }
        )


        if (deletePhotosDialog) AlertDialog(
            onDismissRequest = { deletePhotosDialog = false; selectedDeletePhotoIds = emptySet() },
            title = { Text("حذف صور من المجلد") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("حدد الصور التي تريد حذفها، أو اختر تحديد الكل. الصور المحددة: " + selectedDeletePhotoIds.size.toString().toArabicDigits() + " من " + activePhotoItems.size.toString().toArabicDigits())
                    Row(Modifier.fillMaxWidth().clickable {
                        selectedDeletePhotoIds = if (selectedDeletePhotoIds.size == activePhotoItems.size) emptySet() else activePhotoItems.map { it.id }.toSet()
                    }, verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = activePhotoItems.isNotEmpty() && selectedDeletePhotoIds.size == activePhotoItems.size,
                            onCheckedChange = { checked -> selectedDeletePhotoIds = if (checked) activePhotoItems.map { it.id }.toSet() else emptySet() }
                        )
                        Text("تحديد الكل")
                    }
                    Divider()
                    LazyColumn(Modifier.heightIn(max = 300.dp)) {
                        itemsIndexed(activePhotoItems, key = { _, photo -> photo.id }) { index, photo ->
                            Row(Modifier.fillMaxWidth().clickable {
                                selectedDeletePhotoIds = if (photo.id in selectedDeletePhotoIds) selectedDeletePhotoIds - photo.id else selectedDeletePhotoIds + photo.id
                            }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = photo.id in selectedDeletePhotoIds,
                                    onCheckedChange = { checked -> selectedDeletePhotoIds = if (checked) selectedDeletePhotoIds + photo.id else selectedDeletePhotoIds - photo.id }
                                )
                                StoredPhoto(photo.path, Modifier.size(48.dp))
                                Spacer(Modifier.width(10.dp))
                                Text("الصورة " + (index + 1).toString().toArabicDigits())
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = selectedDeletePhotoIds.isNotEmpty(), onClick = {
                    val idsToDelete = selectedDeletePhotoIds
                    saveActivePhotos(activePhotoItems.filterNot { it.id in idsToDelete })
                    selectedDeletePhotoIds = emptySet()
                    deletePhotosDialog = false
                    selectedPhoto = 0
                    message = "تم حذف الصور المحددة"
                }) { Text("حذف المحدد (" + selectedDeletePhotoIds.size.toString().toArabicDigits() + ")") }
            },
            dismissButton = {
                TextButton(onClick = { deletePhotosDialog = false; selectedDeletePhotoIds = emptySet() }) { Text("إلغاء") }
            }
        )

        if (showSettings) AlertDialog(onDismissRequest = { showSettings=false }, title = { Text("الإعدادات") }, text = {
            Column {
                Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) { Text("إعادة العداد تلقائياً بعد اكتمال العدد", Modifier.weight(1f)); Switch(autoRestart, { autoRestart=it; prefs.edit().putBoolean("auto_restart",it).apply() }) }
                Spacer(Modifier.height(12.dp))
                Text("النسخ الاحتياطي للبرنامج", fontWeight = FontWeight.Bold, color = DeepGreen)
                Button(onClick = { backupExportLauncher.launch("Azkar_Backup.zip") }, modifier = Modifier.fillMaxWidth()) { Text("إنشاء نسخة احتياطية كاملة") }
                OutlinedButton(onClick = { backupImportLauncher.launch(arrayOf("application/zip", "application/octet-stream")) }, modifier = Modifier.fillMaxWidth()) { Text("استعادة نسخة احتياطية") }
                Spacer(Modifier.height(12.dp))
                Text("إدارة خانات الصور", fontWeight = FontWeight.Bold, color = DeepGreen)
                OutlinedTextField(value = newCategoryName, onValueChange = { newCategoryName = it }, label = { Text("اسم الخانة الجديدة") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Button(onClick = {
                    val name = newCategoryName.trim()
                    if (name.isNotEmpty() && photoCategories.none { it.name.equals(name, true) }) {
                        val id = UUID.randomUUID().toString()
                        recordUndo()
                        database.addPhotoCategory(PhotoCategory(id, name))
                        if (photoCategories.isEmpty()) database.moveUnassignedPhotosToCategory(id)
                        refreshCategories()
                        selectedCategoryId = id
                        selectedPhoto = 0
                        tab = 1
                        newCategoryName = ""
                    }
                }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Add, null); Text("إضافة خانة") }
                photoCategories.filterNot { it.builtIn }.forEach { category ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(category.name, Modifier.weight(1f))
                        IconButton(onClick = { renameCategoryId = category.id; renameCategoryName = category.name }) { Icon(Icons.Default.Edit, "إعادة تسمية") }
                        IconButton(onClick = {
                            recordUndo()
                            database.deletePhotoCategory(category.id)
                            photoItems = photoItems.filterNot { it.categoryId == category.id }
                            database.savePhotos(photoItems)
                            if (selectedCategoryId == category.id) selectedCategoryId = "builtin_photos"
                            selectedPhoto = 0
                            refreshCategories()
                        }) { Icon(Icons.Default.Delete, "حذف") }
                    }
                }
            }
        }, confirmButton = { TextButton(onClick = { showSettings=false }) { Text("تم") } })

        if (renameCategoryId != null) AlertDialog(
            onDismissRequest = { renameCategoryId = null },
            title = { Text("إعادة تسمية الخانة") },
            text = { OutlinedTextField(value = renameCategoryName, onValueChange = { renameCategoryName = it }, label = { Text("اسم الخانة") }, singleLine = true) },
            confirmButton = { TextButton(onClick = {
                val id = renameCategoryId
                val name = renameCategoryName.trim()
                if (id != null && name.isNotEmpty()) { recordUndo(); database.renamePhotoCategory(id, name); refreshCategories() }
                renameCategoryId = null
            }) { Text("حفظ") } },
            dismissButton = { TextButton(onClick = { renameCategoryId = null }) { Text("إلغاء") } }
        )

        message?.let { msg -> AlertDialog(onDismissRequest={message=null}, title={Text("أذكاري المفضلة")}, text={Text(msg)}, confirmButton={TextButton(onClick={message=null}){Text("حسناً")}}) }
    }
}

@Composable
private fun Counter(count: Int, target: Int, onIncrement: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(70.dp)
            .clickable(onClick = onIncrement),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .background(Gold, CircleShape)
                .padding(4.dp)
                .background(DeepGreen, CircleShape)
                .padding(3.dp)
                .background(Color(0xFFFFF6DF), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(                text = (target - count).coerceAtLeast(0).toString().toArabicDigits(),
                fontSize = 21.sp,
                color = DeepGreen,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun EmptyState(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth().heightIn(min = 180.dp), horizontalAlignment=Alignment.CenterHorizontally, verticalArrangement=Arrangement.Center) {
        Text(title, fontSize=22.sp, color=Green, fontWeight=FontWeight.Bold)
        Spacer(Modifier.height(8.dp)); Text(subtitle, color=Color.Gray, textAlign=TextAlign.Center)
    }
}

@Composable
private fun StoredPhoto(path: String, modifier: Modifier = Modifier) {
    val bitmap by produceState<android.graphics.Bitmap?>(initialValue=null, key1=path) {
        value=withContext(Dispatchers.IO) { try { BitmapFactory.decodeFile(path) } catch (_: Exception) { null } }
    }
    var scale by remember(path) { mutableFloatStateOf(1f) }
    var offsetX by remember(path) { mutableFloatStateOf(0f) }
    var offsetY by remember(path) { mutableFloatStateOf(0f) }
    val zoomState = rememberTransformableState { zoomChange, panChange, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 5f)
        offsetX += panChange.x
        offsetY += panChange.y
        if (scale <= 1f) { offsetX = 0f; offsetY = 0f }
    }
    if(bitmap != null) Image(
        bitmap!!.asImageBitmap(),
        contentDescription = "صورة الذكر - يمكن تكبيرها بإصبعين",
        modifier = modifier.graphicsLayer(scaleX = scale, scaleY = scale, translationX = offsetX, translationY = offsetY).transformable(zoomState),
        contentScale = ContentScale.Fit
    )
    else Box(modifier.background(Color(0xFFF4F4F4), RoundedCornerShape(16.dp)), contentAlignment=Alignment.Center) { Text("تعذر عرض الصورة", color=Color.Gray) }
}

private fun loadLegacyTextItems(prefs: android.content.SharedPreferences): List<Dhikr> {
    val defaults = listOf(
        Dhikr("1", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ", 100),
        Dhikr("2", "سُبْحَانَ اللَّهِ الْعَظِيمِ", 100),
        Dhikr("3", "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ", 100),
        Dhikr("4", "الْحَمْدُ لِلَّهِ", 33),
        Dhikr("5", "اللَّهُ أَكْبَرُ", 33),
        Dhikr("6", "أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ", 100),
        Dhikr("7", "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ", 10),
        Dhikr("8", "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ", 100)
    )
    return try { prefs.getString("texts", null)?.let { raw -> val a=JSONArray(raw); (0 until a.length()).map { val o=a.getJSONObject(it); Dhikr(o.optString("id",UUID.randomUUID().toString()),o.getString("text"),o.getInt("target"),o.optInt("count",0),o.optBoolean("isFavorite",false)) } } ?: defaults } catch (_: Exception) { defaults }
}

private fun loadLegacyPhotoItems(prefs: android.content.SharedPreferences): List<PhotoDhikr> = try {
    prefs.getString("photos", null)?.let { raw -> val a=JSONArray(raw); (0 until a.length()).map { val o=a.getJSONObject(it); PhotoDhikr(o.getString("id"),o.getString("path"),o.getInt("target"),o.optInt("count",0)) } } ?: emptyList()
} catch (_: Exception) { emptyList() }


/**
 * SQLite-backed storage. Each dhikr is stored as its own row instead of one
 * growing SharedPreferences JSON value. Existing installations are migrated.
 */
private class AzkarDatabase(context: Context) :
    SQLiteOpenHelper(context.applicationContext, "azkar_library.db", null, 5) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE text_dhikr (
                id TEXT PRIMARY KEY NOT NULL,
                text TEXT NOT NULL,
                target INTEGER NOT NULL,
                count INTEGER NOT NULL,
                is_favorite INTEGER NOT NULL DEFAULT 0
            )""".trimIndent()
        )
        db.execSQL(
            """CREATE TABLE photo_dhikr (
                id TEXT PRIMARY KEY NOT NULL,
                path TEXT NOT NULL,
                target INTEGER NOT NULL,
                count INTEGER NOT NULL,
                category_id TEXT NOT NULL DEFAULT '',
                is_favorite INTEGER NOT NULL DEFAULT 0
            )""".trimIndent()
        )
        db.execSQL("CREATE TABLE photo_categories (id TEXT PRIMARY KEY NOT NULL, name TEXT NOT NULL, built_in INTEGER NOT NULL DEFAULT 0, sort_order INTEGER NOT NULL DEFAULT 0)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE photo_dhikr ADD COLUMN category_id TEXT NOT NULL DEFAULT 'builtin_photos'")
            db.execSQL("CREATE TABLE photo_categories (id TEXT PRIMARY KEY NOT NULL, name TEXT NOT NULL, built_in INTEGER NOT NULL DEFAULT 0, sort_order INTEGER NOT NULL DEFAULT 0)")
        }
        if (oldVersion < 3) db.execSQL("ALTER TABLE text_dhikr ADD COLUMN is_favorite INTEGER NOT NULL DEFAULT 0")
        if (oldVersion < 4) db.execSQL("ALTER TABLE photo_dhikr ADD COLUMN is_favorite INTEGER NOT NULL DEFAULT 0")
        if (oldVersion < 5) {
            db.delete("photo_categories", "id = ?", arrayOf("builtin_photos"))
            db.update("photo_dhikr", ContentValues().apply { put("category_id", "") }, "category_id = ?", arrayOf("builtin_photos"))
        }
    }

    fun loadPhotoCategories(): List<PhotoCategory> {
        val result = mutableListOf<PhotoCategory>()
        readableDatabase.query("photo_categories", arrayOf("id", "name", "built_in"), null, null, null, null, "sort_order ASC, rowid ASC").use { c ->
            while (c.moveToNext()) result.add(PhotoCategory(c.getString(0), c.getString(1), c.getInt(2) == 1))
        }
        return result
    }

    fun addPhotoCategory(category: PhotoCategory) {
        writableDatabase.insertWithOnConflict("photo_categories", null, ContentValues().apply {
            put("id", category.id); put("name", category.name); put("built_in", 0); put("sort_order", 1)
        }, SQLiteDatabase.CONFLICT_IGNORE)
    }

    fun renamePhotoCategory(id: String, name: String) {
        writableDatabase.update("photo_categories", ContentValues().apply { put("name", name) }, "id = ? AND built_in = 0", arrayOf(id))
    }

    fun deletePhotoCategory(id: String) {
        writableDatabase.delete("photo_categories", "id = ? AND built_in = 0", arrayOf(id))
    }

    fun savePhotoCategories(categories: List<PhotoCategory>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("photo_categories", "built_in = 0", null)
            categories.filterNot { it.builtIn }.forEach { category ->
                db.insertWithOnConflict("photo_categories", null, ContentValues().apply {
                    put("id", category.id); put("name", category.name); put("built_in", 0); put("sort_order", 1)
                }, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    fun moveUnassignedPhotosToCategory(categoryId: String) {
        writableDatabase.update("photo_dhikr", ContentValues().apply { put("category_id", categoryId) }, "category_id = ? OR category_id = ?", arrayOf("", "builtin_photos"))
    }

    fun removeLegacyDefaultCategories() {
        val legacyIds = listOf("web_morning", "web_evening", "web_sleep", "web_rizq")
        val db = writableDatabase
        db.beginTransaction()
        try {
            legacyIds.forEach { id ->
                db.update("photo_dhikr", ContentValues().apply { put("category_id", "") }, "category_id = ?", arrayOf(id))
                db.delete("photo_categories", "id = ? AND built_in = 0", arrayOf(id))
            }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    fun loadTextItems(prefs: android.content.SharedPreferences): List<Dhikr> {
        val rows = mutableListOf<Dhikr>()
        readableDatabase.query("text_dhikr", arrayOf("id", "text", "target", "count", "is_favorite"),
            null, null, null, null, "rowid ASC").use { c ->
            while (c.moveToNext()) rows.add(Dhikr(c.getString(0), c.getString(1), c.getInt(2), c.getInt(3), c.getInt(4) == 1))
        }
        if (rows.isEmpty() && !prefs.getBoolean("texts_migrated_to_sqlite", false)) {
            val oldItems = loadLegacyTextItems(prefs)
            saveTexts(oldItems)
            prefs.edit().putBoolean("texts_migrated_to_sqlite", true).apply()
            return oldItems
        }
        return rows
    }

    fun loadPhotoItems(prefs: android.content.SharedPreferences): List<PhotoDhikr> {
        val rows = mutableListOf<PhotoDhikr>()
        readableDatabase.query("photo_dhikr", arrayOf("id", "path", "target", "count", "category_id", "is_favorite"),
            null, null, null, null, "rowid ASC").use { c ->
            while (c.moveToNext()) rows.add(PhotoDhikr(c.getString(0), c.getString(1), c.getInt(2), c.getInt(3), c.getString(4), c.getInt(5) == 1))
        }
        if (rows.isEmpty() && !prefs.getBoolean("photos_migrated_to_sqlite", false)) {
            val oldItems = loadLegacyPhotoItems(prefs)
            savePhotos(oldItems)
            prefs.edit().putBoolean("photos_migrated_to_sqlite", true).apply()
            return oldItems
        }
        return rows
    }

    fun saveTexts(items: List<Dhikr>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val keep = items.mapTo(HashSet()) { it.id }
            val existing = mutableListOf<String>()
            db.query("text_dhikr", arrayOf("id"), null, null, null, null, null).use { c ->
                while (c.moveToNext()) existing.add(c.getString(0))
            }
            existing.filterNot { it in keep }.forEach { db.delete("text_dhikr", "id = ?", arrayOf(it)) }
            items.forEach { item ->
                val values = ContentValues().apply {
                    put("id", item.id); put("text", item.text)
                    put("target", item.target); put("count", item.count); put("is_favorite", if (item.isFavorite) 1 else 0)
                }
                db.insertWithOnConflict("text_dhikr", null, values, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    fun savePhotos(items: List<PhotoDhikr>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val keep = items.mapTo(HashSet()) { it.id }
            val existing = mutableListOf<String>()
            db.query("photo_dhikr", arrayOf("id"), null, null, null, null, null).use { c ->
                while (c.moveToNext()) existing.add(c.getString(0))
            }
            existing.filterNot { it in keep }.forEach { db.delete("photo_dhikr", "id = ?", arrayOf(it)) }
            items.forEach { item ->
                val values = ContentValues().apply {
                    put("id", item.id); put("path", item.path)
                    put("target", item.target); put("count", item.count); put("category_id", item.categoryId); put("is_favorite", if (item.isFavorite) 1 else 0)
                }
                db.insertWithOnConflict("photo_dhikr", null, values, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }
}