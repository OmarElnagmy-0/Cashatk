package com.example.cashatk

import org.junit.Assert.*
import org.junit.Test

class BankSmsTest {
    @Test fun debitExcludesBalanceAndCardDigits() {
        assertEquals(BankPayment("expense",123450),
            parseAlert("Your card 4488 was debited EGP 1,234.50. Available balance EGP 9,000"))
    }
    @Test fun creditsAndArabicAmounts() {
        assertEquals(BankPayment("income",5050),parseAlert("50.50 EGP credited to your account"))
        assertEquals(BankPayment("expense",25025),parseAlert("تم خصم ٢٥٠٫٢٥ جنيه من حسابك"))
    }
    @Test fun rejectUncertainOrIncompletePayments() {
        listOf("OTP for purchase EGP 500", "transaction declined purchase EGP 500",
            "Paid 20 USD", "Purchase USD 30 fee EGP 10", "Debit reversed EGP 60",
            "Purchase unsuccessful EGP 90", "لم يتم خصم ٣٠ جنيه", "Balance 100 EGP", "Paid EGP 50 plus fee EGP 4",
            "كود تأكيد خصم 500 جنيه", "Purchase EGP 12.345").forEach { assertNull(it,parseAlert(it)) }
    }
}
