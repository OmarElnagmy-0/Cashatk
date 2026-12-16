package com.example.cashatk

import com.example.cashatk.data.Category
import com.example.cashatk.data.parser.ImportKind
import com.example.cashatk.data.parser.detectImportKind
import com.example.cashatk.data.parser.parseCsv
import com.example.cashatk.data.parser.parseReceipt
import com.example.cashatk.data.parser.suggestCategory
import com.example.cashatk.data.repository.PipDataSource
import com.example.cashatk.utils.CategoryIconHelper
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

class CategoriesTest {

    @Test
    fun parseCsvExtractsExpenseAndIncomeRows() {
        val csv = """
            Date,Description,Amount,Type
            2026-12-20,Carrefour,450.50,expense
            2026-12-21,Monthly Salary,18000,income
        """.trimIndent()
        val rows = parseCsv(csv)
        assertEquals(2, rows.size)
        assertEquals(45_050L, rows[0].amount)
        assertEquals("expense", rows[0].type)
        assertEquals(1_800_000L, rows[1].amount)
        assertEquals("income", rows[1].type)
    }

    @Test
    fun parseReceiptExtractsTotalFromEnglishAndArabicReceipts() {
        val english = """
            Starbucks
            Latte 120.00
            Total 120.00
        """.trimIndent()
        val arabic = """
            MomknPay
            جامعة عين شمس
            4368.86
        """.trimIndent()

        val enRows = parseReceipt(english, "2026-12-23")
        val arRows = parseReceipt(arabic, "2026-12-23")

        assertEquals(1, enRows.size)
        assertEquals(12_000L, enRows[0].amount)
        assertEquals(1, arRows.size)
        assertEquals(436_886L, arRows[0].amount)
    }

    @Test
    fun detectImportKindRecognizesSupportedFormats() {
        assertEquals(ImportKind.PDF, detectImportKind("statement.pdf", "application/pdf", "%PDF-1.7".toByteArray()))
        assertEquals(ImportKind.XLSX, detectImportKind("sheet.xlsx", "", byteArrayOf(0x50, 0x4B, 0x03, 0x04)))
        assertEquals(ImportKind.TEXT, detectImportKind("bank.csv", "text/csv", "Date,Amount".toByteArray()))
    }

    @Test
    fun suggestCategoryMapsCommonMerchantsToNineCoreCategories() {
        val names = CategoryIconHelper.PREDEFINED_CATEGORIES.map { it.defaultTitle }
        assertEquals("Food & Dining", suggestCategory("spent 450 at starbucks", names))
        assertEquals("Food & Dining", suggestCategory("دفعت 500 في فواكه", names))
        assertEquals("Shopping", suggestCategory("200 in mall", names))
        assertEquals("Education", suggestCategory("جامعة عين شمس", names))
    }

    @Test
    fun predefinedCategoriesContainsNineCoreItemsWithArabicTranslation() {
        assertEquals(9, CategoryIconHelper.PREDEFINED_CATEGORIES.size)
        assertTrue(CategoryIconHelper.ALL_ICON_OPTIONS.size >= 60)
        assertEquals("طعام ومشروبات", CategoryIconHelper.localizedCategoryName("Food & Dining", isArabic = true))
        assertEquals("Gym", CategoryIconHelper.localizedCategoryName("Gym", isArabic = true))
    }

    @Test
    fun mockedDataSourceProvidesCategoriesForImportMapping(): Unit = runBlocking {
        val dataSource = mock<PipDataSource>()
        whenever(dataSource.getAllCategories()).thenReturn(
            listOf(
                Category(id = 1, name = "Food & Dining", icon = "ic_cat_food"),
                Category(id = 2, name = "Shopping", icon = "ic_cat_shopping")
            )
        )

        val categories = dataSource.getAllCategories()
        val matched = suggestCategory("Carrefour Mall", categories.map { it.name })

        assertEquals("Shopping", matched)
        verify(dataSource).getAllCategories()
        Unit
    }
}
