package com.example.cashatk.sms

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

data class BankSenderRule(
    val senderName: String,
    val autoAdd: Boolean
)

data class PendingBankSms(
    val id: String,
    val sender: String,
    val type: String,
    val amountPiastres: Long,
    val description: String,
    val timestamp: Long
)

class BankSmsStore(context: Context) {

    private val appContext = context.applicationContext
    private val rulesPrefs = appContext.getSharedPreferences("bank_sms_rules", Context.MODE_PRIVATE)
    private val pendingPrefs = appContext.getSharedPreferences("bank_sms_pending", Context.MODE_PRIVATE)

    fun normalizeSender(raw: String): String = raw.trim().uppercase(Locale.ROOT)

    fun getSenders(): List<BankSenderRule> {
        val raw = rulesPrefs.getString("senders_json", "[]") ?: "[]"
        val arr = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        return (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val name = obj.optString("name").trim()
            if (name.isEmpty()) null else BankSenderRule(name, obj.optBoolean("autoAdd", false))
        }
    }

    fun findMatchingRule(originatingAddress: String): BankSenderRule? {
        val key = normalizeSender(originatingAddress)
        return getSenders().firstOrNull { normalizeSender(it.senderName) == key }
    }

    fun upsertSender(name: String, autoAdd: Boolean) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val key = normalizeSender(clean)
        val updated = getSenders().filterNot { normalizeSender(it.senderName) == key } +
            BankSenderRule(clean, autoAdd)
        saveSenders(updated)
    }

    fun renameSender(oldName: String, newName: String, autoAdd: Boolean) {
        val cleanNew = newName.trim()
        if (cleanNew.isEmpty()) return
        val oldKey = normalizeSender(oldName)
        val newKey = normalizeSender(cleanNew)
        val updated = getSenders().filterNot {
            val k = normalizeSender(it.senderName)
            k == oldKey || k == newKey
        } + BankSenderRule(cleanNew, autoAdd)
        saveSenders(updated)
    }

    fun deleteSender(name: String) {
        val key = normalizeSender(name)
        saveSenders(getSenders().filterNot { normalizeSender(it.senderName) == key })
    }

    private fun saveSenders(list: List<BankSenderRule>) {
        val arr = JSONArray()
        list.forEach { rule ->
            arr.put(JSONObject().put("name", rule.senderName).put("autoAdd", rule.autoAdd))
        }
        rulesPrefs.edit().putString("senders_json", arr.toString()).apply()
    }

    fun getPending(): List<PendingBankSms> {
        val raw = pendingPrefs.getString("pending_json", "[]") ?: "[]"
        val arr = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        return (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = obj.optString("id")
            if (id.isBlank()) null else PendingBankSms(
                id = id,
                sender = obj.optString("sender"),
                type = obj.optString("type", "expense"),
                amountPiastres = obj.optLong("amountPiastres", 0L),
                description = obj.optString("description"),
                timestamp = obj.optLong("timestamp", System.currentTimeMillis())
            )
        }
    }

    fun hasPending(): Boolean = getPending().isNotEmpty()

    fun addPending(item: PendingBankSms) {
        val current = getPending()
        if (current.any { it.id == item.id }) return
        savePending(current + item)
    }

    fun removePending(id: String) {
        savePending(getPending().filterNot { it.id == id })
    }

    private fun savePending(list: List<PendingBankSms>) {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject()
                    .put("id", item.id)
                    .put("sender", item.sender)
                    .put("type", item.type)
                    .put("amountPiastres", item.amountPiastres)
                    .put("description", item.description)
                    .put("timestamp", item.timestamp)
            )
        }
        pendingPrefs.edit().putString("pending_json", arr.toString()).apply()
    }
}
