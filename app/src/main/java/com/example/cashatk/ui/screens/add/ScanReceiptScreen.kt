package com.example.cashatk.ui.screens.add

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cashatk.BuildConfig
import com.example.cashatk.ai.PipAgent
import com.example.cashatk.data.parser.ImportKind
import com.example.cashatk.data.parser.ImportRow
import com.example.cashatk.data.parser.detectImportKind
import com.example.cashatk.data.parser.parseCsv
import com.example.cashatk.data.parser.parseReceipt
import com.example.cashatk.data.parser.parseXlsx
import com.example.cashatk.data.repository.CashatkRepository
import com.example.cashatk.ui.components.CategoryIconBadge
import com.example.cashatk.ui.components.LiquidBackground
import com.example.cashatk.ui.components.LiquidGlassCard
import com.example.cashatk.ui.components.LiquidPrimaryButton
import com.example.cashatk.ui.components.LiquidSubScreenTopBar
import com.example.cashatk.ui.components.LiquidTopBanner
import com.example.cashatk.ui.theme.ExpenseRed
import com.example.cashatk.ui.theme.IncomeGreen
import com.example.cashatk.ui.theme.LiquidBlue
import com.example.cashatk.ui.theme.TextPrimary
import com.example.cashatk.ui.theme.TextSecondary
import com.example.cashatk.utils.decodePhoto
import com.example.cashatk.utils.formatCurrency
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Composable
fun ScanReceiptScreen(
    isArabic: Boolean,
    onBack: () -> Unit,
    viewModel: AddFormsViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val parsedRows = remember { mutableStateListOf<ImportRow>() }
    var busy by remember { mutableStateOf(false) }
    var statusError by remember { mutableStateOf<String?>(null) }
    var cameraUri by remember { mutableStateOf<Uri?>(null) }

    suspend fun extractRowsFromBitmap(bitmap: Bitmap, today: String): List<ImportRow> {
        val jpegBytes = withContext(Dispatchers.IO) {
            ByteArrayOutputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
                out.toByteArray()
            }
        }
        val aiRows = runCatching {
            PipAgent(CashatkRepository(context)).parseReceiptImage(
                jpegBytes = jpegBytes,
                apiKey = BuildConfig.GEMINI_API_KEY,
                todayIso = today
            )
        }.getOrDefault(emptyList())
        if (aiRows.isNotEmpty()) return aiRows
        val text = runCatching { recognizeText(bitmap) }.getOrDefault("")
        return parseReceipt(text, today)
    }

    suspend fun extractRowsFromPdf(bytes: ByteArray, today: String): List<ImportRow> {
        val tempFile = withContext(Dispatchers.IO) {
            File(context.cacheDir, "import-${System.currentTimeMillis()}.pdf").apply {
                writeBytes(bytes)
            }
        }
        val collected = mutableListOf<ImportRow>()
        try {
            val pages = withContext(Dispatchers.IO) {
                val bitmaps = mutableListOf<Bitmap>()
                ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        val maxPages = minOf(renderer.pageCount, 5)
                        for (index in 0 until maxPages) {
                            renderer.openPage(index).use { page ->
                                val scale = minOf(1400f / maxOf(page.width, page.height, 1), 2.5f).coerceAtLeast(1f)
                                val w = (page.width * scale).toInt().coerceAtLeast(1)
                                val h = (page.height * scale).toInt().coerceAtLeast(1)
                                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                Canvas(bmp).drawColor(Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                bitmaps.add(bmp)
                            }
                        }
                    }
                }
                bitmaps
            }
            for (bmp in pages) {
                try {
                    collected.addAll(extractRowsFromBitmap(bmp, today))
                } finally {
                    bmp.recycle()
                }
            }
        } finally {
            tempFile.delete()
        }
        return collected
    }

    fun processImageUri(uri: Uri) {
        busy = true
        statusError = null
        scope.launch {
            try {
                val bitmap = withContext(Dispatchers.IO) { decodePhoto(context, uri, 1280) }
                val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                val finalRows = extractRowsFromBitmap(bitmap, today)

                parsedRows.clear()
                if (finalRows.isNotEmpty()) {
                    parsedRows.addAll(finalRows)
                } else {
                    statusError = if (isArabic) "لم يتم التعرف على مبلغ في الإيصال" else "No readable amount found on receipt"
                }
            } catch (_: Exception) {
                statusError = if (isArabic) "تعذر قراءة الصورة" else "Could not scan image"
            } finally {
                busy = false
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = cameraUri
        if (ok && uri != null) processImageUri(uri)
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) processImageUri(uri)
    }

    val fileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        statusError = null
        scope.launch {
            try {
                val mime = context.contentResolver.getType(uri).orEmpty()
                val uriStr = uri.toString()
                val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                val bytes = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                } ?: ByteArray(0)
                val kind = detectImportKind(uriStr, mime, bytes.copyOfRange(0, minOf(bytes.size, 16)))
                val rows = when (kind) {
                    ImportKind.PDF -> extractRowsFromPdf(bytes, today)
                    ImportKind.XLSX -> withContext(Dispatchers.IO) { parseXlsx(bytes.inputStream()) }
                    ImportKind.IMAGE -> {
                        val bmp = withContext(Dispatchers.IO) { decodePhoto(context, uri, 1280) }
                        extractRowsFromBitmap(bmp, today)
                    }
                    else -> withContext(Dispatchers.IO) { parseCsv(String(bytes, Charsets.UTF_8)) }
                }
                parsedRows.clear()
                parsedRows.addAll(rows)
                if (rows.isEmpty()) {
                    statusError = if (isArabic) "لم يتم العثور على معاملات في الملف (يدعم PDF / CSV / XLSX)" else "No transactions found in file (supports PDF / CSV / XLSX)"
                }
            } catch (_: Exception) {
                statusError = if (isArabic) "تعذر قراءة الملف" else "Could not read file"
            } finally {
                busy = false
            }
        }
    }

    LiquidBackground {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                LiquidSubScreenTopBar(
                    title = if (isArabic) "مسح إيصال / استيراد" else "Scan Receipt & Import",
                    onBack = onBack
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            runCatching {
                                val receiptsDir = File(context.cacheDir, "receipts").apply { mkdirs() }
                                val file = File(receiptsDir, "receipt-${System.currentTimeMillis()}.jpg")
                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.importfiles", file)
                                cameraUri = uri
                                cameraLauncher.launch(uri)
                            }.onFailure {
                                statusError = if (isArabic) "تعذر فتح الكاميرا" else "Could not open camera"
                            }
                        }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CategoryIconBadge(icon = Icons.Rounded.CameraAlt)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = if (isArabic) "تصوير إيصال بالكاميرا" else "Take Receipt Photo",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }
                    }

                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { galleryLauncher.launch(arrayOf("image/*")) }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CategoryIconBadge(icon = Icons.Rounded.PhotoLibrary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = if (isArabic) "اختيار صورة من المعرض" else "Pick Receipt from Gallery",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }
                    }

                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { fileLauncher.launch(arrayOf("*/*")) }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CategoryIconBadge(icon = Icons.Rounded.Description)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = if (isArabic) "استيراد ملف PDF / CSV / XLSX" else "Import PDF / CSV / XLSX File",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }
                    }

                    if (busy) {
                        CircularProgressIndicator(
                            color = LiquidBlue,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }

                    if (parsedRows.isNotEmpty()) {
                        Text(
                            text = if (isArabic) "المعاملات المستخرجة (${parsedRows.size})" else "Extracted Entries (${parsedRows.size})",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 12.dp)
                        ) {
                            itemsIndexed(parsedRows) { idx, row ->
                                LiquidGlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    cornerRadius = 18.dp,
                                    contentPadding = PaddingValues(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = row.description,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TextPrimary
                                            )
                                            Text(
                                                text = row.date,
                                                fontSize = 11.sp,
                                                color = TextSecondary
                                            )
                                        }
                                        Text(
                                            text = formatCurrency(
                                                row.amount,
                                                isArabic,
                                                if (row.type == "income") "+" else "-"
                                            ),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (row.type == "income") IncomeGreen else ExpenseRed
                                        )
                                        TextButton(onClick = { parsedRows.removeAt(idx) }) {
                                            Text("✕", color = ExpenseRed)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (parsedRows.isNotEmpty()) {
                    LiquidPrimaryButton(
                        text = if (isArabic) "حفظ الكل (${parsedRows.size})" else "Save All (${parsedRows.size})",
                        enabled = !state.saving,
                        onClick = { viewModel.saveImportedRows(parsedRows.toList(), onBack) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    )
                }
            }

            LiquidTopBanner(
                message = statusError,
                onDismiss = { statusError = null },
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }
}

private suspend fun recognizeText(bitmap: Bitmap): String =
    suspendCancellableCoroutine { cont ->
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val image = InputImage.fromBitmap(bitmap, 0)
        recognizer.process(image)
            .addOnSuccessListener { result ->
                recognizer.close()
                if (cont.isActive) cont.resume(result.text)
            }
            .addOnFailureListener { err ->
                recognizer.close()
                if (cont.isActive) cont.resumeWithException(err)
            }
    }
