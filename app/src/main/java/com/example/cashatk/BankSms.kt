package com.example.cashatk

import android.Manifest
import android.content.*
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.room.withTransaction
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.cashatk.data.*
import kotlinx.coroutines.*
import java.security.MessageDigest
import java.util.Locale

data class BankPayment(val type:String, val cents:Long)

fun parseAlert(body:String): BankPayment? {
    val text=body.lowercase(Locale.ROOT).replace('٫','.').replace('٬',',')
        .map { it.digitToIntOrNull()?.digitToChar() ?: it }.joinToString("")
    if(Regex("""\botp\b|password|verification|passcode|security code|one.time|declin|fail|reject|pending|cancel|revers|unsuccessful|not processed|not debited|not credited|لم يتم|ملغي|إلغاء|الغاء|رسالة تحقق|رمز|كود|رفض|فشل|سري|تأكيد""").containsMatchIn(text)) return null
    val payment=text.split(Regex("""available balance|balance|رصيد""")).first()
    if (Regex("""\b(usd|eur|gbp|sar|aed)\b""").containsMatchIn(payment)) return null
    val debit=Regex("""\b(debited|debit|paid|purchase[d]?|spent|withdrawal|withdrawn|sent|transferred to)\b|خصم|سحب|شراء|دفعت|دفع مبلغ""").containsMatchIn(payment)
    val credit=Regex("""\b(credited|received|deposited|refund(?:ed)?|salary|transferred from)\b|إيداع|ايداع|استلمت|أضيف|اضافة""").containsMatchIn(payment)
    if(debit==credit) return null
    val currency="""(?:egp|جنيه(?:ا)?|ج\.م)"""
    val amount="""(?<![\d.,-])(\d{1,3}(?:,\d{3})+|\d{1,8})(?:\.(\d{1,2}))?(?!\d|[.,]\d)"""
    val hit=Regex("""$currency\s*$amount|$amount\s*$currency""").findAll(payment).singleOrNull() ?: return null
    val i=if(hit.groupValues[1].isEmpty()) 3 else 1
    val value=hit.groupValues[i].replace(",","").toLongOrNull() ?: return null
    if(value>99999999) return null
    val cents=value*100+hit.groupValues[i+1].padEnd(2,'0').toLong()
    return if(cents>0) BankPayment(if(debit) "expense" else "income",cents) else null
}

private fun senderKey(raw:String)=raw.trim().uppercase(Locale.ROOT)
private fun Context.banks()=getSharedPreferences("bankSenders",Context.MODE_PRIVATE)

class BankSms : BroadcastReceiver() {
    override fun onReceive(context:Context,intent:Intent) {
        if(intent.action!=Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val parts=Telephony.Sms.Intents.getMessagesFromIntent(intent)
        val sms=parts.firstOrNull() ?: return
        val sender=senderKey(sms.originatingAddress ?: return)
        if(!context.banks().getBoolean(sender,false)) return
        val body=parts.joinToString("") { it.messageBody.orEmpty() }
        val payment=parseAlert(body) ?: return
        val token=MessageDigest.getInstance("SHA-256")
            .digest("$sender|${sms.timestampMillis}|$body".toByteArray()).joinToString("") { "%02x".format(it) }
        val pending=goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db=AppDatabase.getInstance(context)
                db.withTransaction {
                    val seen=context.getSharedPreferences("receivedAlerts",Context.MODE_PRIVATE)
                    if(seen.contains(token)) return@withTransaction
                    val dao=db.categoryDao()
                    if(dao.getAllCategories().none { it.name.equals("Other",true) })
                        dao.insertCategory(Category(name="Other",icon=""))
                    val other=dao.getAllCategories().first { it.name.equals("Other",true) }
                    db.transactionDao().insertTransaction(Transaction(categoryId=other.id,amount=payment.cents/100.0,
                        type=payment.type,date=sms.timestampMillis))
                    seen.edit().putBoolean(token,true).apply()
                }
            } catch (_: android.database.sqlite.SQLiteException) {
                android.util.Log.w("BankSms", "Unable to save incoming transaction")
            } finally { pending.finish() }
        }
    }
}

@Composable
fun BankSettings(ar:Boolean) {
    val context=LocalContext.current
    val prefs=context.banks()
    var enabled by remember { mutableStateOf(context.checkSelfPermission(Manifest.permission.RECEIVE_SMS)==PackageManager.PERMISSION_GRANTED) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                enabled = context.checkSelfPermission(Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val request=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { enabled=it }
    var sender by remember { mutableStateOf("") }
    var senders by remember { mutableStateOf(prefs.all.mapValues { it.value==true }) }
    Text(if(ar) "رسائل البنك" else "Bank SMS",style=MaterialTheme.typography.titleLarge)
    Text(if(ar) "يحتاج التطبيق لإذن استقبال الرسائل. تُسجل معاملات الجنيه المصري من المرسلين المحددين فقط ضمن فئة Other. لا نحفظ الرسائل." else
        "Android delivers new SMS to Cashatk. Only listed senders can add recognized EGP payments to Other. Message text stays on device and is discarded. Sender IDs can be spoofed. Review imported entries.",
        style=MaterialTheme.typography.bodySmall)
    Row(verticalAlignment=Alignment.CenterVertically) {
        OutlinedTextField(sender,{sender=it.take(40)},Modifier.weight(1f),singleLine=true,
            label={Text(if(ar) "اسم المرسل أو الرقم" else "Exact sender ID or number")})
        TextButton(onClick={
            val key=senderKey(sender)
            prefs.edit().putBoolean(key,true).apply()
            senders=senders+(key to true)
            sender=""
        },enabled=sender.isNotBlank()){Text(if(ar) "إضافة" else "Add")}
    }
    senders.forEach { (name,on) ->
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text(name,Modifier.weight(1f))
            Switch(on,{prefs.edit().putBoolean(name,it).apply();senders=senders+(name to it)},
                modifier = Modifier.semantics { contentDescription = if (ar) "استيراد رسائل $name" else "Import messages from $name" })
            TextButton({prefs.edit().remove(name).apply();senders=senders-name}) { Text(if(ar) "حذف" else "Remove") }
        }
    }
    if(!enabled && senders.isNotEmpty()) {
        Text(if(ar) "الاستيراد متوقف حتى منح الإذن." else "Import is off until Android grants SMS access.")
        TextButton(onClick = {
            context.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                android.net.Uri.parse("package:${context.packageName}")))
        }) { Text(if (ar) "فتح إعدادات الأذونات" else "Open permission settings") }
        Button({request.launch(Manifest.permission.RECEIVE_SMS)}) { Text(if(ar) "السماح بالرسائل" else "Allow incoming SMS") }
    }
}
