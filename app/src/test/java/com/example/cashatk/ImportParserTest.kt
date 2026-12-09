package com.example.cashatk

import org.junit.Assert.*
import org.junit.Test

class ImportParserTest {
    @Test fun csvSupportsQuotedDescriptionsAndDebitCredit() {
        val csv = "Date,Description,Debit,Credit\n2026-12-01,\"Coffee, shop\",12.50,\n2026-12-02,Salary,,1000.00"
        val rows = parseCsv(csv)
        assertEquals(2, rows.size)
        assertEquals(ImportRow("2026-12-01", "Coffee, shop", 1250, "expense"), rows[0])
        assertEquals(ImportRow("2026-12-02", "Salary", 100000, "income"), rows[1])
    }

    @Test fun receiptCombinedAndItemized() {
        val text = "Cairo Market\n21/12/2026\nBread 20.00\nMilk 30.00\nTOTAL 50.00"
        val combined = parseReceipt(text, "2026-12-20").single()
        assertEquals(5000, combined.amount)
        assertEquals("2026-12-21", combined.date)
        assertTrue(combined.description.contains("Bread"))
        assertEquals(2, parseReceipt(text, "2026-12-20", true).size)
    }

    @Test fun receiptSkipsLabeledDatesAndSubtotals() {
        val text = "Market\nDate 21/12/2026\nMilk 30.00\nSubtotal 30.00\nVAT 4.20\nTotal 34.20"
        assertEquals(3420L, parseReceipt(text, "2026-12-20").single().amount)
        assertEquals("Milk", parseReceipt(text, "2026-12-20", true).single().description)
    }

    @Test fun invalidAmountsAndDatesAreRejected() {
        assertNull(parseAmount("12.345"))
        assertNull(parseAmount("12,50"))
        assertEquals(-123450L, parseAmount("−1,234.50"))
        assertNull(normalizeDate("31/02/2026"))
        assertEquals(12345L, parseAmount("١٢٣٫٤٥"))
    }

    @Test fun categorySuggestionUsesExistingCategoryNames() {
        val categories = listOf("Food & Dining", "Transportation", "General / Other")
        assertEquals("Food & Dining", suggestCategory("Weekly groceries", categories))
        assertEquals("Transportation", suggestCategory("Uber trip", categories))
        assertEquals("General / Other", suggestCategory("Unknown shop", categories))
    }

    @Test fun boundedTextReaderRejectsOversizeFile() {
        val bytes = ByteArray(8_000_001) { 'a'.code.toByte() }
        try {
            readImportText(bytes.inputStream())
            fail("Expected size limit")
        } catch (_: IllegalArgumentException) { }
    }

    @Test fun fileKindUsesSignatureWhenProviderGivesGenericName() {
        assertEquals(ImportKind.PDF, detectImportKind("download", "application/octet-stream", "%PDF-1.7".toByteArray()))
        assertEquals(ImportKind.XLSX, detectImportKind("download", "application/octet-stream", byteArrayOf(0x50, 0x4b, 3, 4)))
    }

    @Test fun datesRequireCompleteValidInput() {
        assertNull(normalizeDate("21/12/2026 extra"))
        assertEquals("2026-12-21", normalizeDate("2026/12/21"))
        assertNull(normalizeDate("2026/12/21 junk"))
    }

    @Test fun splitOcrColumnsAreMatchedByRow() {
        val text = receiptLines(listOf(
            ReceiptPart("Milk", 5, 10, 12), ReceiptPart("Total", 5, 30, 12),
            ReceiptPart("12.50", 200, 12, 12), ReceiptPart("12.50", 200, 29, 12)
        ))
        assertEquals("Milk 12.50\nTotal 12.50", text)
        assertEquals(1250L, parseReceipt(text, "2026-01-01").single().amount)
    }
}
