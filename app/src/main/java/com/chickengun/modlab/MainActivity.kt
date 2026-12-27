package com.chickengun.modlab

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipFile

private const val CHICKEN_GUN_PACKAGE = "com.chaloapps.roosterrudy"
private const val MAX_ARCHIVE_BYTES = 25L * 1024L * 1024L
private const val MAX_UNPACKED_BYTES = 80L * 1024L * 1024L
private const val MAX_FILES = 300
private const val MAX_MANIFEST_BYTES = 64 * 1024

private val Background = Color(0xFF080B12)
private val Panel = Color(0xFF111827)
private val PanelSoft = Color(0xFF172235)
private val Neon = Color(0xFFB8F45B)
private val Muted = Color(0xFF98A4B8)
private val TextMain = Color(0xFFF4F6FA)
private val Good = Color(0xFF78E0A1)
private val Warning = Color(0xFFFFC46B)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = Background,
                    surface = Panel,
                    primary = Neon,
                    onPrimary = Background,
                    onBackground = TextMain,
                    onSurface = TextMain
                )
            ) {
                ChickenModScreen()
            }
        }
    }
}

private data class ModPack(
    val name: String,
    val itemName: String,
    val version: String,
    val description: String,
    val fileName: String,
    val fileSize: Long,
    val fileCount: Int,
    val storedPath: String,
    val items: List<String>
)

@Composable
private fun ChickenModScreen() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var packs by remember { mutableStateOf(loadSavedPacks(context)) }
    var selectedPack by remember { mutableStateOf<ModPack?>(null) }
    var importing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val gameIntent = remember {
        context.packageManager.getLaunchIntentForPackage(CHICKEN_GUN_PACKAGE)
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                importing = true
                errorMessage = null
                try {
                    val pack = withContext(Dispatchers.IO) { importModPack(context, uri) }
                    packs = listOf(pack) + packs.filterNot { it.storedPath == pack.storedPath }
                } catch (exception: Exception) {
                    errorMessage = exception.message ?: "Не удалось открыть этот мод."
                } finally {
                    importing = false
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF10182A), Background, Color(0xFF090D16))))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.linearGradient(listOf(Neon, Color(0xFF67D6B0)))),
                    contentAlignment = Alignment.Center
                ) {
                    Text("CG", color = Background, fontWeight = FontWeight.Black, fontSize = 19.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("CHICKEN GUN", color = TextMain, fontWeight = FontWeight.Black, fontSize = 15.sp, letterSpacing = 1.5.sp)
                    Text("MOD LAB  /  PERSONAL", color = Muted, fontSize = 10.sp, letterSpacing = 2.sp)
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0x223FE39A))
                        .border(1.dp, Color(0x554FE29A), CircleShape)
                        .padding(horizontal = 11.dp, vertical = 7.dp)
                ) {
                    Text("OFFLINE", color = Good, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ТВОЯ ЛИЧНАЯ МАСТЕРСКАЯ", color = Neon, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.1.sp)
                Text(
                    "МОДЫ.\nТОЛЬКО ТВОИ.",
                    color = TextMain,
                    fontSize = 37.sp,
                    lineHeight = 40.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-1.1).sp
                )
                Text(
                    "Загружай свои паки и храни их в отдельной офлайн-библиотеке.",
                    color = Muted,
                    fontSize = 14.sp,
                    lineHeight = 21.sp
                )
            }

            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = Panel) {
                Box(
                    modifier = Modifier
                        .background(Brush.linearGradient(listOf(Color(0xFF1C2A3B), Color(0xFF151B2B), Color(0xFF242044))))
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("ТВОЯ БИБЛИОТЕКА", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.7.sp)
                            Spacer(Modifier.weight(1f))
                            Text("LOCAL STORAGE", color = Neon, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        }
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                packs.size.toString().padStart(2, '0'),
                                color = TextMain,
                                fontSize = 43.sp,
                                lineHeight = 46.sp,
                                fontWeight = FontWeight.Black
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                if (packs.size == 1) "мод загружен" else "модов загружено",
                                color = Muted,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(bottom = 7.dp)
                            )
                        }
                        Text(
                            "Файлы остаются внутри этого приложения и не отправляются на сервер.",
                            color = Color(0xFFB7C2D3),
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                }
            }

            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = Panel) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF252F3E)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🐔", fontSize = 21.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Chicken Gun", color = TextMain, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(
                            if (gameIntent != null) "Игра установлена на устройстве" else "Игра не обнаружена",
                            color = if (gameIntent != null) Good else Muted,
                            fontSize = 11.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (gameIntent != null) Good else Color(0xFF64748B))
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        filePicker.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream", "*/*"))
                    },
                    enabled = !importing,
                    modifier = Modifier.fillMaxWidth().height(58.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Neon,
                        contentColor = Background,
                        disabledContainerColor = Color(0xFF71834C)
                    )
                ) {
                    if (importing) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Background, strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("ПРОВЕРЯЮ МОД…", fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                    } else {
                        Text("＋  ЗАГРУЗИТЬ МОД", fontWeight = FontWeight.Black, fontSize = 14.sp, letterSpacing = 1.sp)
                    }
                }

                OutlinedButton(
                    onClick = { gameIntent?.let { context.startActivity(it) } },
                    enabled = gameIntent != null,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Text(
                        "ОТКРЫТЬ CHICKEN GUN",
                        color = if (gameIntent != null) TextMain else Muted,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        letterSpacing = 1.sp
                    )
                }
            }

            if (errorMessage != null) {
                Surface(color = Color(0xFF3B2028), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(errorMessage.orEmpty(), color = Color(0xFFFFB4AB), fontSize = 12.sp, modifier = Modifier.padding(14.dp))
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("МОИ МОДЫ", color = TextMain, fontSize = 18.sp, fontWeight = FontWeight.Black, letterSpacing = 0.3.sp)
                    Text("Импортированные файлы", color = Muted, fontSize = 11.sp)
                }
                Text("${packs.size} / 300", color = Neon, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }

            if (packs.isEmpty()) {
                Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), color = Panel.copy(alpha = 0.78f)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 27.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Text("📦", fontSize = 31.sp)
                        Text("Здесь пока пусто", color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "Нажми «Загрузить мод» и выбери файл .cgmod или .zip.",
                            color = Muted,
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
            } else {
                packs.forEach { pack -> ModPackCard(pack = pack, onClick = { selectedPack = pack }) }
            }

            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = Color(0xFF282316)) {
                Column(modifier = Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("ВАЖНО", color = Warning, fontWeight = FontWeight.Black, fontSize = 10.sp, letterSpacing = 1.5.sp)
                    Text(
                        "Сейчас приложение импортирует и хранит мод-паки отдельно. Оно не меняет APK или файлы Chicken Gun: для появления нового предмета непосредственно в игре нужен совместимый офлайн-загрузчик и формат модов.",
                        color = Color(0xFFD8CCB4),
                        fontSize = 11.sp,
                        lineHeight = 17.sp
                    )
                }
            }

            Text(
                "CHICKEN MOD LAB  •  VERSION 1.0",
                color = Color(0xFF596579),
                fontSize = 9.sp,
                letterSpacing = 1.4.sp,
                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }

    selectedPack?.let { pack ->
        AlertDialog(
            onDismissRequest = { selectedPack = null },
            containerColor = PanelSoft,
            title = { Text(pack.name, color = TextMain, fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("Предметы пака · ${pack.items.size}", color = Neon, fontWeight = FontWeight.Bold)
                    if (pack.items.isNotEmpty()) {
                        pack.items.forEachIndexed { index, item ->
                            Text("${index + 1}. $item", color = TextMain, fontSize = 13.sp)
                        }
                    } else {
                        Text("Предмет: ${pack.itemName}", color = Neon, fontWeight = FontWeight.Bold)
                    }
                    Text(pack.description.ifBlank { "Описание не указано в manifest.json." }, color = TextMain)
                    Text("Версия: ${pack.version}", color = Muted, fontSize = 12.sp)
                    Text("Файлов в архиве: ${pack.fileCount}", color = Muted, fontSize = 12.sp)
                    Text("Размер: ${formatSize(pack.fileSize)}", color = Muted, fontSize = 12.sp)
                    Text("Хранилище: только это приложение", color = Good, fontSize = 11.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedPack = null }) {
                    Text("ЗАКРЫТЬ", color = Neon, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun ModPackCard(pack: ModPack, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        color = Panel,
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(modifier = Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(49.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF30334F), Color(0xFF1C3541)))),
                contentAlignment = Alignment.Center
            ) {
                Text("🧩", fontSize = 23.sp)
            }
            Spacer(Modifier.width(13.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(pack.name, color = TextMain, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(pack.itemName, color = Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${pack.version}  •  ${formatSize(pack.fileSize)}", color = Color(0xFF728097), fontSize = 10.sp)
            }
            Spacer(Modifier.width(7.dp))
            Text("›", color = Neon, fontSize = 28.sp, fontWeight = FontWeight.Light)
        }
    }
}

private fun loadSavedPacks(context: Context): List<ModPack> {
    val directory = File(context.filesDir, "mods")
    if (!directory.exists()) directory.mkdirs()
    return directory.listFiles()
        ?.filter { it.isFile && it.extension.equals("cgmod", ignoreCase = true) }
        ?.mapNotNull { file -> runCatching { inspectArchive(file, file.nameWithoutExtension) }.getOrNull() }
        ?.sortedByDescending { File(it.storedPath).lastModified() }
        .orEmpty()
}

private fun importModPack(context: Context, uri: Uri): ModPack {
    val displayName = queryDisplayName(context, uri)
    if (!displayName.endsWith(".zip", true) && !displayName.endsWith(".cgmod", true)) {
        throw IllegalArgumentException("Выбери ZIP-архив или файл .cgmod.")
    }

    val directory = File(context.filesDir, "mods").apply { mkdirs() }
    val temporary = File(directory, "${UUID.randomUUID()}.tmp")
    try {
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IllegalArgumentException("Не получилось прочитать выбранный файл.")
        input.use { source ->
            FileOutputStream(temporary).use { target ->
                val buffer = ByteArray(8192)
                var total = 0L
                while (true) {
                    val count = source.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > MAX_ARCHIVE_BYTES) {
                        throw IllegalArgumentException("Архив слишком большой. Лимит — 25 МБ.")
                    }
                    target.write(buffer, 0, count)
                }
            }
        }

        val inspected = inspectArchive(temporary, displayName.substringBeforeLast('.'))
        val destination = File(directory, "${UUID.randomUUID()}.cgmod")
        if (!temporary.renameTo(destination)) {
            temporary.copyTo(destination, overwrite = true)
            temporary.delete()
        }
        return inspected.copy(
            fileName = displayName,
            fileSize = destination.length(),
            storedPath = destination.absolutePath
        )
    } catch (exception: Exception) {
        temporary.delete()
        throw exception
    }
}

private fun inspectArchive(file: File, fallbackName: String): ModPack {
    if (!file.isFile || file.length() <= 0L) {
        throw IllegalArgumentException("Файл пустой или недоступен.")
    }
    if (file.length() > MAX_ARCHIVE_BYTES) {
        throw IllegalArgumentException("Архив слишком большой. Лимит — 25 МБ.")
    }

    ZipFile(file).use { zip ->
        val iterator = zip.entries()
        var count = 0
        var unpackedBytes = 0L
        var manifestText: String? = null

        while (iterator.hasMoreElements()) {
            val entry = iterator.nextElement()
            count++
            if (count > MAX_FILES) {
                throw IllegalArgumentException("В архиве слишком много файлов. Лимит — 300.")
            }

            val normalizedPath = entry.name.replace(92.toChar(), '/')
            if (normalizedPath.startsWith("/") || normalizedPath.split('/').any { it == ".." }) {
                throw IllegalArgumentException("В архиве обнаружен небезопасный путь к файлу.")
            }

            if (!entry.isDirectory) {
                if (entry.size > 0) unpackedBytes += entry.size
                if (unpackedBytes > MAX_UNPACKED_BYTES) {
                    throw IllegalArgumentException("Распакованный размер превышает лимит 80 МБ.")
                }

                val extension = normalizedPath.substringAfterLast('.', "").lowercase()
                val allowed = setOf("json", "md", "txt", "png", "jpg", "jpeg", "webp", "ogg", "wav", "mp3", "obj", "mtl", "glb", "gltf", "fbx")
                if (extension !in allowed) {
                    throw IllegalArgumentException("Неподдерживаемый тип файла: .$extension")
                }
            }

            if (normalizedPath == "manifest.json" && !entry.isDirectory) {
                zip.getInputStream(entry).use { stream ->
                    val output = ByteArrayOutputStream()
                    val buffer = ByteArray(2048)
                    while (true) {
                        val read = stream.read(buffer)
                        if (read < 0) break
                        if (output.size() + read > MAX_MANIFEST_BYTES) {
                            throw IllegalArgumentException("manifest.json больше 64 КБ.")
                        }
                        output.write(buffer, 0, read)
                    }
                    manifestText = output.toString(Charsets.UTF_8.name())
                }
            }
        }

        if (count == 0) throw IllegalArgumentException("Архив пустой.")
        val manifest = manifestText?.let {
            try { JSONObject(it) } catch (_: Exception) {
                throw IllegalArgumentException("Не удалось прочитать manifest.json.")
            }
        } ?: JSONObject()

        val safeFallback = fallbackName.ifBlank { "Новый мод" }
        val name = cleanLabel(manifest.optString("name", safeFallback), safeFallback)
        val itemName = cleanLabel(manifest.optString("itemName", name), name)
        val version = cleanLabel(manifest.optString("version", "1.0"), "1.0")
        val description = cleanLabel(manifest.optString("description", ""), "")
        val items = manifest.optJSONArray("items")?.let { array ->
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                val label = item.optString("name").trim()
                label.takeIf { it.isNotBlank() }?.let { cleanLabel(it, "") }
            }
        }.orEmpty()

        return ModPack(
            name = name,
            itemName = itemName,
            version = version,
            description = description,
            fileName = file.name,
            fileSize = file.length(),
            fileCount = count,
            storedPath = file.absolutePath,
            items = items
        )
    }
}

private fun queryDisplayName(context: Context, uri: Uri): String {
    var result: String? = null
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (index >= 0) result = cursor.getString(index)
        }
    }
    return result?.takeIf { it.isNotBlank() } ?: "my-mod.cgmod"
}

private fun cleanLabel(value: String, fallback: String): String {
    val cleaned = value
        .replace(Regex("[\\\\u0000-\\\\u001F]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
        .take(64)
    return cleaned.ifBlank { fallback }
}

private fun formatSize(bytes: Long): String {
    return when {
        bytes >= 1024L * 1024L -> String.format("%.1f МБ", bytes / (1024.0 * 1024.0))
        bytes >= 1024L -> String.format("%.0f КБ", bytes / 1024.0)
        else -> "$bytes Б"
    }
}
