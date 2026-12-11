package com.example.cashatk

import android.graphics.Bitmap

import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import android.os.ParcelFileDescriptor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.room.withTransaction
import androidx.compose.foundation.layout.*
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.cashatk.data.AppDatabase
import com.example.cashatk.data.Category
import com.example.cashatk.data.Transaction
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.roundToLong

private data class ImportedFile(val receipt: String? = null, val entries: List<ImportRow> = emptyList())

data class ReviewRow(val date: String, val description: String, val amount: String, val type: String, val category: String, val include: Boolean = true, val duplicate: Boolean = false)

@Composable
fun ImportDialog(book: Book, ar: Boolean, close: () -> Unit, saved: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var rows by remember { mutableStateOf<List<ReviewRow>>(emptyList()) }
    var receiptText by remember { mutableStateOf("") }
    var itemized by remember { mutableStateOf(false) }
    var combinedReview by remember { mutableStateOf<List<ReviewRow>?>(null) }
    var itemizedReview by remember { mutableStateOf<List<ReviewRow>?>(null) }
    var showOriginal by remember { mutableStateOf(false) }
    var selectedOnly by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var cameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var cameraFile by rememberSaveable { mutableStateOf<File?>(null) }
    var pickingReceipt by rememberSaveable { mutableStateOf(false) }
    val categoryNames = book.categories.map { it.name }
    fun tr(en: String, arabic: String) = if (ar) arabic else en
    suspend fun prepare(parsed: List<ImportRow>) {
        val existing = withContext(Dispatchers.IO) { importKeys(AppDatabase.getInstance(context)) }
        rows = parsed.map { row ->
            ReviewRow(row.date, row.description, money(row.amount), row.type,
                suggestCategory(row.description, categoryNames))
        }.map { row ->
            val duplicate = !existing.add(importKey(row.date, row.type, parseAmount(row.amount) ?: 0L, row.description))
            row.copy(duplicate = duplicate, include = !duplicate)
        }
        status = if (rows.isEmpty()) tr("No recognizable entries. Check the file format or try a clearer image.", "لم تُستخرج معاملات. تحقق من الملف أو جرّب صورة أوضح.")
                 else tr("Review every entry before saving.", "راجع كل معاملة قبل الحفظ.")
    }
    suspend fun processReceipt(text: String, detailed: Boolean) {
        receiptText = text
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        prepare(parseReceipt(text, today, detailed))
        if (rows.isEmpty()) status = tr("Image opened, but no prices were found. Try a clear, upright photo with Latin text.", "تم فتح الصورة دون العثور على أسعار. جرّب صورة واضحة بنص لاتيني.")
    }
    val files = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            busy = true
            try {
                val result = withContext(Dispatchers.IO) {
                    val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
                    val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) cursor.getString(0).orEmpty() else ""
                    }.orEmpty()
                    val prefix = context.contentResolver.openInputStream(uri)!!.use { input -> ByteArray(16).let { bytes -> bytes.copyOf(input.read(bytes).coerceAtLeast(0)) } }
                    when (detectImportKind(name, mime, prefix)) {
                        ImportKind.PDF -> ImportedFile(receipt = ocrPdf(context, uri))
                        ImportKind.IMAGE -> ImportedFile(receipt = ocrImage(context, uri))
                        ImportKind.XLSX -> ImportedFile(entries = context.contentResolver.openInputStream(uri)!!.use(::parseXlsx))
                        ImportKind.TEXT -> ImportedFile(entries = context.contentResolver.openInputStream(uri)!!.use { parseCsv(readImportText(it)) })
                        ImportKind.UNKNOWN -> error("Unsupported file format")
                    }
                }
                if (result.receipt != null) {
                    combinedReview = null; itemizedReview = null; showOriginal = false
                    processReceipt(result.receipt, itemized)
                }
                else {
                    receiptText = ""
                    combinedReview = null; itemizedReview = null; showOriginal = false
                    prepare(result.entries)
                }
            } catch (e: Exception) {
                status = if (pickingReceipt) tr("Couldn’t open this receipt. Download it first or try a JPEG or PNG under 64 MB.", "تعذر فتح الإيصال. نزّل الملف أولاً أو اختر صورة JPEG أو PNG أصغر من ٦٤ ميجابايت.")
                else tr("Could not read file: ${e.message.orEmpty()}", "تعذرت قراءة الملف: ${e.message.orEmpty()}")
            }
            busy = false
        }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success: Boolean ->
        val uri = cameraUri
        if (!success || uri == null) { cameraFile?.delete(); cameraFile = null; return@rememberLauncherForActivityResult }
        scope.launch {
            busy = true
            try {
                combinedReview = null; itemizedReview = null; showOriginal = false
                processReceipt(withContext(Dispatchers.IO) { ocrImage(context, uri) }, itemized)
            }
            catch (e: Exception) { status = tr("Could not read photo", "تعذرت قراءة الصورة") }
            finally { cameraFile?.delete(); cameraFile = null; cameraUri = null }
            busy = false
        }
    }
    fun saveRows() {
        if (busy) return
        scope.launch {
            busy = true
            saving = true
            try {
                val db = AppDatabase.getInstance(context)
                val selected = rows.filter { it.include }.mapNotNull { row ->
                    val amount = parseAmount(row.amount)
                    val date = importDate(row.date)
                    if (amount == null || amount <= 0 || date == null || row.description.isBlank() || row.category.isBlank()) null
                    else Triple(row, amount, date)
                }
                if (selected.size != rows.count { it.include }) {
                    status = tr("Fix selected dates, amounts, descriptions and categories before saving.", "صحح التواريخ والمبالغ والأوصاف والفئات المحددة قبل الحفظ.")
                    busy = false
                    saving = false
                    return@launch
                }
                val count = withContext(Dispatchers.IO) { db.withTransaction {
                    var savedCount = 0
                    val existing = importKeys(db)
                    val categories = db.categoryDao().getAllCategories().toMutableList()
                    for ((row, amount, date) in selected) {
                        if (!existing.add(importKey(row.date,row.type,amount,row.description))) continue
                        val categoryName = row.category.trim().take(32)
                        var category = categories.firstOrNull { it.name.equals(categoryName, true) }
                        if (category == null) {
                            db.categoryDao().insertCategory(Category(name = categoryName, icon = "ic_cat_general"))
                            category = db.categoryDao().getAllCategories().first { it.name.equals(categoryName, true) }
                            categories.add(category)
                        }
                        val transaction = Transaction(categoryId = category.id, amount = amount / 100.0, description = row.description.trim().take(2000), date = date, type = row.type)
                        db.transactionDao().insertTransaction(transaction)
                        savedCount++
                    }
                    savedCount
                } }
                status = tr("Saved $count entries. Duplicates were skipped.", "حُفظت $count معاملات. تم تجاوز المكررات.")
                if (count > 0) saved()
                rows = emptyList()
            } catch (e: Exception) { status = tr("Could not save: ${e.message.orEmpty()}", "تعذر الحفظ: ${e.message.orEmpty()}") }
            busy = false
            saving = false
        }
    }
    Dialog(onDismissRequest = { if (!saving) close() }) {
        Surface(shape = MaterialTheme.shapes.large) {
            Column(Modifier.fillMaxWidth().fillMaxHeight(.9f).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row { Text(tr("Import entries", "استيراد المعاملات"), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge); TextButton(onClick = close, enabled = !saving) { Text(tr("Close", "إغلاق")) } }
                Text(tr("Files stay on your device. Review all amounts, dates and categories before saving.", "تبقى الملفات على جهازك. راجع المبالغ والتواريخ والفئات قبل الحفظ."), style = MaterialTheme.typography.bodySmall)
                Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = {
                        val file = File.createTempFile("receipt-", ".jpg", File(context.cacheDir,"receipts").apply { mkdirs() })
                        cameraFile = file
                        cameraUri = FileProvider.getUriForFile(context, "${context.packageName}.importfiles", file)
                        try { camera.launch(cameraUri!!) }
                        catch (_:android.content.ActivityNotFoundException) {
                            file.delete()
                            status=tr("No camera available. Choose a photo.","اختر صورة من جهازك.")
                        }
                    }, enabled = !busy) { Text(tr("Camera", "كاميرا")) }
                    TextButton(onClick = { pickingReceipt = true; files.launch(arrayOf("image/*", "application/pdf", "application/octet-stream")) }, enabled = !busy) { Text(tr("Photo/PDF", "صورة/PDF")) }
                    TextButton(onClick = { pickingReceipt = false; files.launch(arrayOf("text/*", "application/csv", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")) }, enabled = !busy) { Text("CSV/XLSX") }
                }
                AnimatedVisibility(receiptText.isNotEmpty()) {
                    Column {
                        Row { Switch(checked = itemized, onCheckedChange = { detailed ->
                            if (itemized) itemizedReview = rows else combinedReview = rows
                            itemized = detailed
                            val cached = if (detailed) itemizedReview else combinedReview
                            if (cached != null) rows = cached else scope.launch {
                                busy = true
                                try { processReceipt(receiptText, detailed) }
                                finally { busy = false }
                            }
                        }, enabled = !busy); Spacer(Modifier.width(6.dp)); Text(tr("Itemize receipt", "تفصيل الإيصال")) }
                        TextButton(onClick = { showOriginal = !showOriginal }) { Text(tr(if (showOriginal) "Hide original text" else "Show original text", if (showOriginal) "إخفاء النص الأصلي" else "عرض النص الأصلي")) }
                        AnimatedVisibility(showOriginal) {
                            SelectionContainer {
                                Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.medium) {
                                    Text(receiptText, Modifier.fillMaxWidth().heightIn(max = 170.dp).verticalScroll(rememberScrollState()).padding(12.dp), style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodySmall)
                if (rows.isEmpty() && !busy) Card(Modifier.fillMaxWidth()) {
                    Text(if (status.isBlank()) tr("Choose a receipt photo, PDF, CSV, or XLSX file to start.", "اختر صورة إيصال أو ملف PDF أو CSV أو XLSX للبدء.")
                         else tr("Nothing is selected. Try another file or check the original text.", "لا توجد معاملات محددة. جرّب ملفًا آخر أو راجع النص الأصلي."), Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
                }
                if (rows.isNotEmpty()) {
                    val chosen = rows.count { it.include }
                    val duplicates = rows.count { it.duplicate }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(tr("$chosen of ${rows.size} selected", "$chosen من ${rows.size} محددة"), style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                        if (duplicates > 0) Text(tr("$duplicates duplicates", "$duplicates مكررة"), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
                    }
                    FilterChip(selected = selectedOnly, onClick = { selectedOnly = !selectedOnly }, label = { Text(tr("Selected only", "المحدد فقط")) })
                }
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val visible = rows.withIndex().filter { !selectedOnly || it.value.include }
                    itemsIndexed(visible, key = { _, indexed -> indexed.index }) { _, indexed ->
                        val index = indexed.index
                        val row = indexed.value
                        ImportPreviewRow(row, categoryNames, ar) { updated -> rows = rows.toMutableList().also { it[index] = updated } }
                    }
                }
                Button(onClick = ::saveRows, enabled = !busy && rows.any { it.include }, modifier = Modifier.fillMaxWidth()) { Text(tr("Save selected", "حفظ المحدد")) }
            }
        }
    }
}

@Composable
private fun ImportPreviewRow(row: ReviewRow, categories: List<String>, ar: Boolean, update: (ReviewRow) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val tint by animateColorAsState(if (row.duplicate) MaterialTheme.colorScheme.errorContainer else if (row.include) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceVariant, label = "review row")
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = tint)) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row { Checkbox(row.include, { update(row.copy(include = it)) }); TextButton(onClick = { update(row.copy(type = if (row.type == "income") "expense" else "income")) }) { Text(if (row.type == "income") if (ar) "دخل" else "Income" else if (ar) "مصروف" else "Expense") }; if (row.duplicate) Text(if (ar) "مكرر محتمل" else "Possible duplicate") }
            OutlinedTextField(row.description, { update(row.copy(description = it)) }, label = { Text(if (ar) "الوصف" else "Description") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                OutlinedTextField(row.date, { update(row.copy(date = it)) }, label = { Text("YYYY-MM-DD") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(row.amount, { update(row.copy(amount = it)) }, label = { Text("EGP") }, modifier = Modifier.weight(1f), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            }
            OutlinedTextField(row.category, { update(row.copy(category = it)) }, label = { Text(if (ar) "الفئة" else "Category") }, modifier = Modifier.fillMaxWidth(), trailingIcon = { TextButton(onClick = { expanded = true }) { Text("⌄") } })
            DropdownMenu(expanded, onDismissRequest = { expanded = false }) { categories.forEach { name -> DropdownMenuItem(text = { Text(name) }, onClick = { update(row.copy(category = name)); expanded = false }) } }
        }
    }
}

private fun importDate(day: String): Long? = try {
    if (normalizeDate(day) != day) null else SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(day)?.time
} catch (_: Exception) { null }

private suspend fun recognize(image: InputImage): String = suspendCancellableCoroutine { continuation ->
    val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    recognizer.process(image)
        .addOnSuccessListener { result -> recognizer.close()
            val parts = result.textBlocks.flatMap { it.lines }.mapNotNull { line ->
                line.boundingBox?.let { ReceiptPart(line.text, it.left, it.centerY(), it.height()) }
            }
            continuation.resume(if (parts.isEmpty()) result.text else receiptLines(parts)) }
        .addOnFailureListener { error -> recognizer.close(); continuation.resumeWithException(error) }
}
private suspend fun ocrImage(context: android.content.Context, uri: Uri): String {
    val bitmap = decodePhoto(context, uri, 2560)
    return recognize(InputImage.fromBitmap(bitmap, 0))
}
private suspend fun ocrPdf(context: android.content.Context, uri: Uri): String {
    // PdfRenderer requires a seekable descriptor; SAF cloud providers may expose only streams.
    val copy = File.createTempFile("import-", ".pdf", context.cacheDir)
    try {
        context.contentResolver.openInputStream(uri)?.use { input ->
            copy.outputStream().use { output ->
                val buffer = ByteArray(8192)
                var total = 0L
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    require(total <= 64_000_000) { "PDF is too large" }
                    output.write(buffer, 0, count)
                }
            }
        } ?: error("PDF unavailable")
        val descriptor = ParcelFileDescriptor.open(copy, ParcelFileDescriptor.MODE_READ_ONLY)
    val text = StringBuilder()
    PdfRenderer(descriptor).use { renderer ->
        for (i in 0 until minOf(renderer.pageCount, 5)) {
            renderer.openPage(i).use { page ->
                val scale = minOf(2.0, 2048.0 / maxOf(page.width, page.height))
                val bitmap = Bitmap.createBitmap((page.width * scale).toInt().coerceAtLeast(1), (page.height * scale).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(android.graphics.Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                text.append(recognize(InputImage.fromBitmap(bitmap,0))).append('\n')
                bitmap.recycle()
            }
        }
    }
    return text.toString()
    } finally { copy.delete() }
}


internal fun importKey(day:String, type:String, cents:Long, name:String) =
    "$day|$type|$cents|${name.trim().take(2000).lowercase()}"

private suspend fun importKeys(db:AppDatabase): MutableSet<String> {
    val day = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return db.transactionDao().getAllTransactions().mapTo(mutableSetOf()) {
        importKey(day.format(Date(it.date)), it.type, it.piastres, it.description.orEmpty())
    }
}
