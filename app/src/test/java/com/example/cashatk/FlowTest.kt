package com.example.cashatk

import com.example.cashatk.data.Category
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class FlowTest {
    @Test fun pipOnlyDraftsExplicitTransactions() {
        val categories=listOf(Category(1,"Food & Dining",""),Category(2,"Salary & Income",""))
        val book=Book(monthStart(System.currentTimeMillis()).timeInMillis,"2026-12",categories,emptyList(),0,emptyList(),emptyList(),emptyList())
        val row=pipDraft("I spent 250 EGP on groceries yesterday",book)!!
        assertEquals(25000L,row.piastres)
        assertEquals(1,row.categoryId)
        assertEquals("income",pipDraft("I received 900 EGP",book)!!.type)
        assertNull(pipDraft("Can I spend 500 EGP?",book))
        assertNull(pipDraft("I paid 20 and 30",book))
        assertNull(pipDraft("I paid 12,50",book))
        assertNull(pipDraft("I spent -5",book))
        assertEquals(123450L, pipDraft("دفعت ١٬٢٣٤٫٥٠ جنيه",book)!!.piastres)
    }

    @Test fun spreadsheetAndDuplicateKeys() {
        val data=ByteArrayOutputStream()
        ZipOutputStream(data).use { zip ->
            zip.putNextEntry(ZipEntry("xl/worksheets/sheet1.xml"))
            zip.write("""<worksheet><sheetData>
                <row><c r="A1"><v>Date</v></c><c r="B1"><v>Description</v></c><c r="C1"><v>Amount</v></c><c r="D1"><v>Type</v></c></row>
                <row><c r="A2"><v>2026-12-01</v></c><c r="B2"><v>Lunch</v></c><c r="C2"><v>12.50</v></c><c r="D2"><v>Expense</v></c></row>
                </sheetData></worksheet>""".toByteArray())
        }
        val row=parseXlsx(data.toByteArray().inputStream()).single()
        assertEquals(importKey("2026-12-01","expense",1250," lunch "),
            importKey(row.date,row.type,row.amount,row.description))
    }
}
