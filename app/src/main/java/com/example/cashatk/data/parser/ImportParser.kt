package com.example.cashatk.data.parser

import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

/** Values stay in integer piastres until the final Room write. */
data class ImportRow(val date: String, val description: String, val amount: Long, val type: String = "expense")

enum class ImportKind { PDF, IMAGE, XLSX, TEXT, UNKNOWN }

fun detectImportKind(displayName: String, mime: String, prefix: ByteArray): ImportKind {
    val name = displayName.lowercase(Locale.ROOT)
    val type = mime.lowercase(Locale.ROOT)
    val header = prefix.toString(Charsets.ISO_8859_1)
    return when {
        header.startsWith("%PDF-") -> ImportKind.PDF
        header.startsWith("PK\u0003\u0004") -> ImportKind.XLSX
        prefix.size >= 4 && prefix[0] == 0x89.toByte() && header.substring(1, 4) == "PNG" -> ImportKind.IMAGE
        prefix.size >= 3 && prefix[0] == 0xFF.toByte() && prefix[1] == 0xD8.toByte() && prefix[2] == 0xFF.toByte() -> ImportKind.IMAGE
        header.startsWith("RIFF") && header.contains("WEBP") -> ImportKind.IMAGE
        name.endsWith(".pdf") || type == "application/pdf" -> ImportKind.PDF
        name.endsWith(".xlsx") || type.contains("spreadsheetml") -> ImportKind.XLSX
        name.endsWith(".jpg") || name.endsWith(".jpeg") || name.endsWith(".png") || name.endsWith(".webp") || type.startsWith("image/") -> ImportKind.IMAGE
        name.endsWith(".csv") || name.endsWith(".tsv") || type.startsWith("text/") || type.contains("csv") -> ImportKind.TEXT
        else -> ImportKind.UNKNOWN
    }
}

fun readImportText(stream: InputStream): String {
    val output = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (true) {
        val count = stream.read(buffer)
        if (count < 0) break
        require(output.size() + count <= 8_000_000) { "Import file is too large" }
        output.write(buffer, 0, count)
    }
    return output.toString(Charsets.UTF_8.name())
}

private fun cells(line: String, separator: Char): List<String> {
    val out = mutableListOf<String>(); val cell = StringBuilder(); var quoted = false; var i = 0
    while (i < line.length) {
        val c = line[i]
        if (c == '"') {
            if (quoted && i + 1 < line.length && line[i + 1] == '"') { cell.append('"'); i++ }
            else quoted = !quoted
        } else if (c == separator && !quoted) { out += cell.toString().trim(); cell.clear() }
        else cell.append(c)
        i++
    }
    out += cell.toString().trim()
    return out
}

private fun records(text: String, separator: Char): List<List<String>> {
    val lines = mutableListOf<String>(); val current = StringBuilder(); var quoted = false; var i = 0
    while (i < text.length) {
        val c = text[i]
        if (c == '"') {
            if (quoted && i + 1 < text.length && text[i + 1] == '"') { current.append("\"\""); i += 2; continue }
            quoted = !quoted
        }
        if ((c == '\n' || c == '\r') && !quoted) {
            if (current.isNotBlank()) lines += current.toString()
            current.clear()
            if (c == '\r' && i + 1 < text.length && text[i + 1] == '\n') i++
        } else current.append(c)
        i++
    }
    if (current.isNotBlank()) lines += current.toString()
    return lines.map { cells(it, separator) }
}

fun parseAmount(raw: String): Long? {
    val normalized = raw.trim().replace(Regex("[٠-٩۰-۹]")) { (it.value[0].code and 15).toString() }
        .replace('٫', '.').replace('٬', ',').replace("EGP", "", true).replace("ج.م", "").replace("£", "").trim()
    val negative = normalized.startsWith('-') || normalized.startsWith('−') || normalized.startsWith('(')
    val unsigned = if (normalized.startsWith('(')) normalized.removeSurrounding("(", ")")
        else normalized.replaceFirst(Regex("^[+−-]"), "")
    if (',' in unsigned && !Regex("""\d{1,3}(,\d{3})+(\.\d{1,2})?""").matches(unsigned)) return null
    val s = unsigned.replace(",", "")
    if (!Regex("\\d{1,8}(?:\\.\\d{1,2})?").matches(s)) return null
    val parts = s.split('.')
    val result = parts[0].toLong() * 100 + (parts.getOrNull(1) ?: "").padEnd(2, '0').toLongOrNull().let { it ?: 0L }
    return if (negative) -result else result
}

fun normalizeDate(raw: String): String? {
    val s = raw.trim()
    if (s.length > 32) return null
    val serial = s.toDoubleOrNull()
    if (serial != null && serial in 20_000.0..100_000.0) {
        val epoch = java.util.Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(1899, java.util.Calendar.DECEMBER, 30, 0, 0, 0); set(java.util.Calendar.MILLISECOND, 0)
            add(java.util.Calendar.DAY_OF_MONTH, serial.toInt())
        }
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(epoch.time)
    }
    if (Regex("\\d{4}-\\d{2}-\\d{2}").matches(s)) {
        val iso = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false; timeZone = TimeZone.getTimeZone("UTC") }
        return if (s.take(4).toInt() in 1000..9999 && runCatching { iso.parse(s) }.getOrNull() != null) s else null
    }
    val formats = listOf("yyyy/MM/dd", "dd/MM/yyyy", "MM/dd/yyyy", "dd-MM-yyyy", "dd.MM.yyyy", "d MMM yyyy", "MMM d, yyyy")
    for (pattern in formats) {
        val f = SimpleDateFormat(pattern, Locale.ENGLISH).apply { isLenient = false; timeZone = TimeZone.getTimeZone("UTC") }
        val position = java.text.ParsePosition(0)
        val date = f.parse(s, position) ?: continue
        if (position.index != s.length) continue
        val year = java.util.Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { time = date }.get(java.util.Calendar.YEAR)
        if (year !in 1000..9999) continue
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(date)
    }
    return null
}

fun parseCsv(text: String): List<ImportRow> {
    val first = text.lineSequence().firstOrNull().orEmpty()
    val separator = if (first.count { it == '\t' } > first.count { it == ',' }) '\t' else if (first.count { it == ';' } > first.count { it == ',' }) ';' else ','
    val rows = records(text.removePrefix("\uFEFF"), separator)
    require(rows.size <= 5001) { "Import has too many rows" }
    if (rows.isEmpty()) return emptyList()
    val headings = rows.first().map { it.lowercase().replace(Regex("[^a-z]"), "") }
    fun index(vararg aliases: String) = headings.indexOfFirst { it in aliases }
    val date = index("date", "transactiondate", "posteddate", "day")
    val description = index("description", "details", "merchant", "name", "memo", "narrative")
    val amount = index("amount", "value", "total")
    val kind = index("type","kind","direction")
    val debit = index("debit", "withdrawal", "expense")
    val credit = index("credit", "deposit", "income")
    if (date < 0 || description < 0 || (amount < 0 && debit < 0 && credit < 0)) return emptyList()
    return rows.drop(1).mapNotNull { row ->
        val day = normalizeDate(row.getOrNull(date).orEmpty()) ?: return@mapNotNull null
        val name = row.getOrNull(description).orEmpty().trim().take(100)
        if (name.isBlank()) return@mapNotNull null
        val deb = if (debit >= 0) parseAmount(row.getOrNull(debit).orEmpty()) else null
        val cred = if (credit >= 0) parseAmount(row.getOrNull(credit).orEmpty()) else null
        val signed = if (amount >= 0) parseAmount(row.getOrNull(amount).orEmpty()) else if (deb != null && deb != 0L) -kotlin.math.abs(deb) else cred
        if (signed == null || signed == 0L) return@mapNotNull null
        val type = when(row.getOrNull(kind)?.lowercase()) {
            "expense","debit" -> "expense"
            "income","credit" -> "income"
            else -> if (signed > 0) "income" else "expense"
        }
        ImportRow(day, name, kotlin.math.abs(signed), type)
    }
}

/** Parses the first XLSX sheet, including shared strings and dates formatted as Excel serials. */
fun parseXlsx(stream: InputStream): List<ImportRow> {
    val parts = mutableMapOf<String, ByteArray>()
    ZipInputStream(stream).use { zip ->
        var scanned = 0
        while (true) {
            val entry = zip.nextEntry ?: break
            require(++scanned <= 500) { "Spreadsheet has too many ZIP entries" }
            if (entry.name == "xl/sharedStrings.xml" || entry.name == "xl/worksheets/sheet1.xml") {
                val output = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                while (true) {
                    val count = zip.read(buffer)
                    if (count < 0) break
                    require(output.size() + count <= 8_000_000) { "Spreadsheet is too large" }
                    output.write(buffer, 0, count)
                }
                parts[entry.name] = output.toByteArray()
            }
        }
    }
    val factory = DocumentBuilderFactory.newInstance().apply {
        isExpandEntityReferences = false
        // Android's bundled JAXP parser has varied feature support across API levels.
        runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
        runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
    }
    fun document(name: String) = parts[name]?.also {
        require(!String(it, Charsets.UTF_8).contains("<!DOCTYPE", true)) { "Invalid spreadsheet XML" }
    }?.inputStream()?.use { factory.newDocumentBuilder().parse(it) }
    val strings = document("xl/sharedStrings.xml")?.getElementsByTagName("si")?.let { nodes ->
        (0 until nodes.length).map { nodes.item(it).textContent }
    }.orEmpty()
    val sheet = document("xl/worksheets/sheet1.xml") ?: return emptyList()
    val nodes = sheet.getElementsByTagName("row")
    require(nodes.length <= 5000) { "Spreadsheet has too many rows" }
    val lines = (0 until nodes.length).map { i ->
        val row = nodes.item(i) as Element
        val result = mutableMapOf<Int, String>()
        val cells = row.getElementsByTagName("c")
        for (j in 0 until cells.length) {
            val cell = cells.item(j) as Element
            val letters = cell.getAttribute("r").takeWhile { it.isLetter() }
            val column = letters.fold(0) { n, c -> n * 26 + (c.uppercaseChar() - 'A' + 1) } - 1
            require(column in 0..255) { "Too many columns" }
            val raw = cell.getElementsByTagName("v").item(0)?.textContent ?: cell.textContent.orEmpty()
            val value = if (cell.getAttribute("t") == "s") strings.getOrNull(raw.toIntOrNull() ?: -1).orEmpty() else raw
            result[column] = value
        }
        (0..(result.keys.maxOrNull() ?: -1)).map { result[it].orEmpty() }
    }
    if (lines.isEmpty()) return emptyList()
    val csv = lines.joinToString("\n") { line -> line.joinToString(",") { "\"${it.replace("\"", "\"\"")}\"" } }
    return parseCsv(csv)
}

fun parseReceipt(text: String, day: String, itemized: Boolean = false): List<ImportRow> {
    val lines = text.lines().map { it.trim() }.filter { it.isNotBlank() }
    val datePattern = Regex("""\b(?:\d{4}[-/]\d{1,2}[-/]\d{1,2}|\d{1,2}[-/.]\d{1,2}[-/.]\d{4})\b""")
    val detectedDay = lines.take(12).firstNotNullOfOrNull { line ->
        datePattern.find(line)?.value?.let(::normalizeDate)
    } ?: day
    val amount = Regex("(?:EGP|ج\\.م|جم|£)?\\s*([0-9٠-٩۰-۹][0-9٠-٩۰-۹,.٫٬]*)\\s*(?:EGP|ج\\.م|جم)?$", RegexOption.IGNORE_CASE)
    val extracted = lines.mapNotNull { line ->
        if (datePattern.containsMatchIn(line)) return@mapNotNull null
        val match = amount.find(line) ?: return@mapNotNull null
        val value = parseAmount(match.groupValues[1]) ?: return@mapNotNull null
        val name = line.substring(0, match.range.first).trim().trim(':', '-', '·').trim()
        if (name.none { it.isLetter() } || value <= 0) null else name to value
    }
    val total = extracted.lastOrNull { (name, _) -> Regex("""(?:^|\s)(?:total|amount due|الإجمالي|الاجمالي|المبلغ الكلي|المبلغ)\b""", RegexOption.IGNORE_CASE).containsMatchIn(name) && !name.contains("sub total", true) }
    val items = extracted.filterNot { (name, _) -> Regex("total|amount due|tax|vat|subtotal|change|cash paid|tendered|الإجمالي|الاجمالي|المبلغ الكلي|ضريبة", RegexOption.IGNORE_CASE).containsMatchIn(name) }
        .take(30).map { (name, value) -> ImportRow(detectedDay, name.take(100), value) }
    if (itemized && items.isNotEmpty()) return items
    if (total != null) {
        val details = items.take(4).joinToString(", ") { it.description }
        val description = listOf(lines.first().take(35), details).filter { it.isNotBlank() }.joinToString(" · ")
        return listOf(ImportRow(detectedDay, description.take(100), total.second))
    }
    if (items.isNotEmpty()) return items
    val standaloneDecimal = lines.mapNotNull { line ->
        val m = Regex("""^([0-9٠-٩۰-۹]{1,3}(?:,[0-9٠-٩۰-۹]{3})+|[0-9٠-٩۰-۹]{1,7})\.[0-9٠-٩۰-۹]{2}$""").find(line)
        m?.value?.let { parseAmount(it) }?.takeIf { it > 0L }
    }.maxOrNull()
    if (standaloneDecimal != null) {
        val title = lines.firstOrNull { it.any { ch -> ch.isLetter() } }?.take(50) ?: "Receipt"
        return listOf(ImportRow(detectedDay, title, standaloneDecimal))
    }
    return emptyList()
}

fun suggestCategory(description: String, categories: List<String>): String {
    val s = description.lowercase()
    val hints = when {
        Regex("coffee|cafe|starbucks|costa|drink|drinks|tea|juice|قهوة|كافيه|ستاربكس|مشروب|عصير").containsMatchIn(s) -> listOf("coffee", "food")
        Regex("market|grocery|groceries|food|restaurant|bread|milk|fruit|fruits|lunch|dinner|breakfast|burger|pizza|kfc|mcdonald|سوبر|بقال|مطعم|طعام|أكل|اكل|فواكه|فاكهة|خضار|غدا|عشا|فطار").containsMatchIn(s) -> listOf("food")
        Regex("mall|shop|shopping|clothes|shirt|shoes|amazon|noon|carrefour|zara|store|مول|تسوق|ملابس|هدوم|كارفور|أمازون|نون|شراء").containsMatchIn(s) -> listOf("shopping")
        Regex("uber|careem|taxi|fuel|gas|metro|bus|train|ride|transport|مواصلات|بنزين|أوبر|اوبر|كريم|تاكسي|مترو|أتوبيس").containsMatchIn(s) -> listOf("transport")
        Regex("rent|electric|electricity|water|internet|wifi|bill|bills|vodafone|orange|etisalat|we|فاتورة|فواتير|إيجار|ايجار|كهرباء|مياه|نت|إنترنت|انترنت").containsMatchIn(s) -> listOf("bills")
        Regex("cinema|movie|netflix|spotify|game|gaming|trip|travel|hotel|flight|سينما|فيلم|ترفيه|سفر|رحلة|ألعاب|العاب|خروجة").containsMatchIn(s) -> listOf("entertainment", "travel")
        Regex("pharmacy|doctor|hospital|clinic|medicine|dentist|health|gym|صيدلية|طبيب|دكتور|مستشفى|دواء|علاج|صحة").containsMatchIn(s) -> listOf("health")
        Regex("university|college|school|tuition|course|book|books|education|جامعة|كلية|مدرسة|مصاريف|مصروفات|كورس|كتاب|كتب|تعليم").containsMatchIn(s) -> listOf("education")
        Regex("salary|payroll|bonus|freelance|income|مرتب|راتب|مكافأة|دخل|قبض").containsMatchIn(s) -> listOf("salary")
        else -> listOf("general")
    }
    for (hint in hints) {
        val hit = categories.firstOrNull { it.lowercase().contains(hint) }
        if (hit != null) return hit
    }
    return categories.firstOrNull { it.lowercase().contains("general") || it.lowercase().contains("other") }
        ?: categories.firstOrNull() ?: "General / Other"
}

internal data class ReceiptPart(val text: String, val x: Int, val centerY: Int, val height: Int)

// OCR often places the product column and the prices in separate blocks.
internal fun receiptLines(parts: List<ReceiptPart>): String {
    val rows = mutableListOf<MutableList<ReceiptPart>>()
    for (part in parts.sortedBy { it.centerY }) {
        val row = rows.lastOrNull()
        val first = row?.first()
        if (first != null && part.centerY - first.centerY <= minOf(first.height, part.height) / 2) {
            row.add(part)
        } else {
            rows.add(mutableListOf(part))
        }
    }
    return rows.joinToString("\n") { row -> row.sortedBy { it.x }.joinToString(" ") { it.text } }
}
