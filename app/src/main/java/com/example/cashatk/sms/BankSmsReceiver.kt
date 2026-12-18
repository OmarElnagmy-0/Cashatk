package com.example.cashatk.sms

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Telephony
import androidx.core.app.NotificationCompat
import androidx.room.withTransaction
import com.example.cashatk.BuildConfig
import com.example.cashatk.MainActivity
import com.example.cashatk.R
import com.example.cashatk.ai.PipAgent
import com.example.cashatk.data.AppDatabase
import com.example.cashatk.data.Category
import com.example.cashatk.data.Transaction
import com.example.cashatk.data.parser.suggestCategory
import com.example.cashatk.data.repository.CashatkRepository
import com.example.cashatk.utils.money
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.security.MessageDigest
import java.util.Locale

data class BankPayment(val type: String, val cents: Long)

fun parseAlert(body: String): BankPayment? {
    val text = body.lowercase(Locale.ROOT).replace('٫', '.').replace('٬', ',')
        .map { it.digitToIntOrNull()?.digitToChar() ?: it }.joinToString("")
    if (Regex("""\botp\b|password|verification|passcode|security code|one.time|declin|fail|reject|pending|cancel|revers|unsuccessful|not processed|not debited|not credited|لم يتم|ملغي|إلغاء|الغاء|رسالة تحقق|رمز|كود|رفض|فشل|سري|تأكيد""").containsMatchIn(text)) {
        return null
    }
    val payment = text.split(Regex("""available balance|balance|رصيد""")).first()
    if (Regex("""\b(usd|eur|gbp|sar|aed)\b""").containsMatchIn(payment)) return null
    val debit = Regex("""\b(debited|debit|paid|purchase[d]?|spent|withdrawal|withdrawn|sent|transferred to)\b|خصم|سحب|شراء|دفعت|دفع مبلغ|تحويل لحظي من|تحويل من|تم تنفيذ تحويل""").containsMatchIn(payment)
    val credit = Regex("""\b(credited|received|deposited|refund(?:ed)?|salary|transferred from)\b|إيداع|ايداع|استلمت|أضيف|اضافة|تحويل لحظي إلى حساب|تحويل لحظي الى حساب|تحويل وارد""").containsMatchIn(payment)
    if (debit == credit) return null
    val currency = """(?:egp|جنيه(?:ا)?|ج\.م|جم)"""
    val amount = """(?<![\d.,-])(\d{1,3}(?:,\d{3})+|\d{1,8})(?:\.(\d{1,2}))?(?!\d|[.,]\d)"""
    val hit = Regex("""$currency\s*$amount|$amount\s*$currency""").findAll(payment).singleOrNull() ?: return null
    val i = if (hit.groupValues[1].isEmpty()) 3 else 1
    val value = hit.groupValues[i].replace(",", "").toLongOrNull() ?: return null
    if (value > 99999999) return null
    val cents = value * 100 + hit.groupValues[i + 1].padEnd(2, '0').toLong()
    return if (cents > 0) BankPayment(if (debit) "expense" else "income", cents) else null
}

fun extractMerchantHint(body: String, sender: String): String {
    val match = Regex("""(?:at|from|to|لدى|إلى)\s+([A-Za-z0-9\u0600-\u06FF\s.&-]{2,28})""", RegexOption.IGNORE_CASE)
        .find(body)
    val merchant = match?.groupValues?.getOrNull(1)?.trim()
    return if (!merchant.isNullOrBlank()) "$merchant · Bank SMS" else "$sender · Bank SMS"
}

class BankSmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        val sms = parts.firstOrNull() ?: return
        val senderRaw = sms.originatingAddress?.trim() ?: return
        val store = BankSmsStore(context)
        val rule = store.findMatchingRule(senderRaw) ?: return
        val body = parts.joinToString("") { it.messageBody.orEmpty() }
        val token = MessageDigest.getInstance("SHA-256")
            .digest("${store.normalizeSender(senderRaw)}|${sms.timestampMillis}|$body".toByteArray())
            .joinToString("") { "%02x".format(it) }
        val seen = context.getSharedPreferences("receivedAlerts", Context.MODE_PRIVATE)
        if (seen.contains(token)) return

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = CashatkRepository(context)
                val localPayment = parseAlert(body)
                val aiParsed = runCatching {
                    PipAgent(repo).parseBankSmsWithAi(rule.senderName, body, BuildConfig.GEMINI_API_KEY)
                }.getOrNull()

                val type: String
                val cents: Long
                val description: String
                val categoryHint: String

                if (aiParsed != null && aiParsed.amountPiastres > 0L) {
                    type = aiParsed.type
                    cents = aiParsed.amountPiastres
                    description = aiParsed.description
                    categoryHint = aiParsed.categoryName
                } else if (localPayment != null) {
                    type = localPayment.type
                    cents = localPayment.cents
                    description = extractMerchantHint(body, rule.senderName)
                    categoryHint = description
                } else {
                    return@launch
                }

                if (!rule.autoAdd) {
                    store.addPending(
                        PendingBankSms(
                            id = token,
                            sender = rule.senderName,
                            type = type,
                            amountPiastres = cents,
                            description = description,
                            timestamp = sms.timestampMillis
                        )
                    )
                    seen.edit().putBoolean(token, true).apply()
                    val sign = if (type == "income") "+" else "-"
                    postSmsNotification(
                        context = context,
                        title = "Cashatk · ${rule.senderName}",
                        text = "$sign${money(cents)} EGP — Open Pip to Approve or Ignore"
                    )
                    return@launch
                }

                val db = AppDatabase.getInstance(context)
                db.withTransaction {
                    val dao = db.categoryDao()
                    val allCats = dao.getAllCategories()
                    if (allCats.isEmpty()) {
                        dao.insertCategory(Category(name = "General / Other", icon = "ic_cat_general"))
                    }
                    val updatedCats = dao.getAllCategories()
                    val matchedName = suggestCategory(categoryHint, updatedCats.map { it.name })
                    val targetCat = updatedCats.firstOrNull { it.name.equals(categoryHint, true) }
                        ?: updatedCats.firstOrNull { it.name.equals(matchedName, true) }
                        ?: updatedCats.first()
                    db.transactionDao().insertTransaction(
                        Transaction(
                            categoryId = targetCat.id,
                            amount = cents / 100.0,
                            type = type,
                            date = sms.timestampMillis,
                            description = description
                        )
                    )
                    seen.edit().putBoolean(token, true).apply()
                    val sign = if (type == "income") "+" else "-"
                    postSmsNotification(
                        context = context,
                        title = "Cashatk · ${rule.senderName}",
                        text = "Added $sign${money(cents)} EGP (${targetCat.name})"
                    )
                }
            } catch (_: Exception) {
            } finally {
                pending.finish()
            }
        }
    }

    private fun postSmsNotification(context: Context, title: String, text: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channelId = "cashatk_bank_sms"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Bank SMS Alerts", NotificationManager.IMPORTANCE_HIGH)
            manager.createNotificationChannel(channel)
        }
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.cashatk)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        manager.notify(System.currentTimeMillis().toInt(), notification)
    }
}
