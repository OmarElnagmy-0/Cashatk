package com.example.cashatk

import com.example.cashatk.ai.PipAgent
import com.example.cashatk.data.Category
import com.example.cashatk.data.repository.PipDataSource
import com.example.cashatk.sms.extractMerchantHint
import com.example.cashatk.sms.parseAlert
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

class PipAiTest {

    @Test
    fun pipAgentRecordsExpenseWithSmartCategoryUsingMockito(): Unit = runBlocking {
        val dataSource = mock<PipDataSource>()
        whenever(dataSource.getAllCategories()).thenReturn(
            listOf(
                Category(id = 1, name = "Food & Dining", icon = "ic_cat_food"),
                Category(id = 2, name = "Shopping", icon = "ic_cat_shopping"),
                Category(id = 9, name = "General / Other", icon = "ic_cat_general")
            )
        )
        whenever(dataSource.insertTransaction(any())).thenReturn(11L)

        val agent = PipAgent(dataSource)
        val result = agent.handleMessage("spent 450 at starbucks", apiKey = "", isArabic = false)

        assertNotNull(result.createdTransaction)
        assertEquals(1, result.createdTransaction?.categoryId)
        assertEquals(450.0, result.createdTransaction?.amount ?: 0.0, 0.01)
        verify(dataSource).insertTransaction(any())
        Unit
    }

    @Test
    fun pipAgentRecordsIncomeAndCelebrates(): Unit = runBlocking {
        val dataSource = mock<PipDataSource>()
        whenever(dataSource.getAllCategories()).thenReturn(
            listOf(Category(id = 8, name = "Salary & Income", icon = "ic_cat_salary"))
        )
        whenever(dataSource.insertTransaction(any())).thenReturn(22L)

        val agent = PipAgent(dataSource)
        val result = agent.handleMessage("Received 15000 salary", apiKey = "", isArabic = false)

        assertEquals("income", result.createdTransaction?.type)
        assertEquals(0, result.mood)
        verify(dataSource).insertTransaction(any())
        Unit
    }

    @Test
    fun pipAgentSwitchesAppLanguageOnCommand() = runBlocking {
        val dataSource = mock<PipDataSource>()
        val agent = PipAgent(dataSource)

        val toArabic = agent.handleMessage("switch to arabic", apiKey = "", isArabic = false)
        val toEnglish = agent.handleMessage("حول للانجليزي", apiKey = "", isArabic = true)

        assertEquals(true, toArabic.languageChangedTo)
        assertEquals(false, toEnglish.languageChangedTo)
        verify(dataSource).setArabic(true)
        verify(dataSource).setArabic(false)
    }

    @Test
    fun pipAgentCreatesSavingsGoalFromTripRequest() = runBlocking {
        val dataSource = mock<PipDataSource>()
        val agent = PipAgent(dataSource)

        val result = agent.handleMessage("Plan Dahab trip 8000 EGP", apiKey = "", isArabic = false)

        assertEquals(0, result.mood)
        assertTrue(result.reply.contains("8,000"))
        verify(dataSource).insertGoal(any())
    }

    @Test
    fun bankSmsParserDetectsEgyptianBdcArabicTransfer() {
        val bdcSms = "تم تنفيذ تحويل لحظي من حسابكم بمبلغ 10.00 جم في 02:18 يوم 12/23/26"
        val parsed = parseAlert(bdcSms)

        assertNotNull(parsed)
        assertEquals("expense", parsed?.type)
        assertEquals(1000L, parsed?.cents)
        assertTrue(extractMerchantHint(bdcSms, "BDC").contains("Bank SMS"))
    }

    @Test
    fun bankSmsParserRejectsOtpAndForeignCurrencyMessages() {
        assertNull(parseAlert("Your OTP code is 482910 for EGP 500 payment"))
        assertNull(parseAlert("Your card was debited USD 25.00 at Store"))
    }
}
