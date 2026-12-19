package com.example.cashatk.ui.screens.pip

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cashatk.BuildConfig
import com.example.cashatk.ai.PipAgent
import com.example.cashatk.data.Transaction
import com.example.cashatk.data.parser.suggestCategory
import com.example.cashatk.data.repository.CashatkRepository
import com.example.cashatk.sms.BankSmsStore
import com.example.cashatk.sms.PendingBankSms
import com.example.cashatk.utils.formatCurrency
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

data class ChatEntry(
    val id: Long = System.nanoTime(),
    val isUser: Boolean,
    val text: String,
    val createdTransaction: Transaction? = null
)

data class PipChatUiState(
    val messages: List<ChatEntry> = emptyList(),
    val pendingSms: List<PendingBankSms> = emptyList(),
    val busy: Boolean = false,
    val mood: Int = 1
)

class PipChatViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CashatkRepository(application)
    private val agent = PipAgent(repository)
    private val smsStore = BankSmsStore(application)
    private val memoryPrefs = application.getSharedPreferences("pip_memory", Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(PipChatUiState())
    val uiState: StateFlow<PipChatUiState> = _uiState.asStateFlow()

    init {
        refreshPendingSms()
    }

    fun refreshPendingSms() {
        _uiState.update { it.copy(pendingSms = smsStore.getPending()) }
    }

    private fun loadMemoryHistory(): List<Pair<String, String>> {
        val raw = memoryPrefs.getString("history", "[]") ?: "[]"
        val arr = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        return (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val role = obj.optString("role")
            val content = obj.optString("content")
            if (role.isNotBlank() && content.isNotBlank()) role to content else null
        }
    }

    private fun appendMemory(userText: String, assistantText: String) {
        val current = loadMemoryHistory().toMutableList()
        current.add("user" to userText)
        current.add("assistant" to assistantText)
        val trimmed = current.takeLast(30)
        val arr = JSONArray()
        trimmed.forEach { (role, content) ->
            arr.put(JSONObject().put("role", role).put("content", content))
        }
        memoryPrefs.edit().putString("history", arr.toString()).apply()
    }

    fun sendMessage(
        rawText: String,
        isArabic: Boolean,
        onLanguageChanged: () -> Unit
    ) {
        val text = rawText.trim()
        if (text.isEmpty() || _uiState.value.busy) return
        _uiState.update {
            it.copy(
                messages = it.messages + ChatEntry(isUser = true, text = text),
                busy = true
            )
        }
        viewModelScope.launch {
            val history = loadMemoryHistory()
            val result = agent.handleMessage(
                userMessage = text,
                apiKey = BuildConfig.GEMINI_API_KEY,
                isArabic = isArabic,
                history = history
            )
            appendMemory(text, result.reply)
            if (result.languageChangedTo != null) {
                onLanguageChanged()
            }
            _uiState.update {
                it.copy(
                    messages = it.messages + ChatEntry(
                        isUser = false,
                        text = result.reply,
                        createdTransaction = result.createdTransaction
                    ),
                    busy = false,
                    mood = result.mood
                )
            }
        }
    }

    fun undoTransaction(entryId: Long, transaction: Transaction, isArabic: Boolean) {
        viewModelScope.launch {
            repository.deleteTransaction(transaction)
            val suffix = if (isArabic) " (تم التراجع)" else " (Undone)"
            _uiState.update { state ->
                state.copy(
                    messages = state.messages.map { msg ->
                        if (msg.id == entryId) msg.copy(
                            text = "${msg.text}$suffix",
                            createdTransaction = null
                        ) else msg
                    }
                )
            }
        }
    }

    fun approvePendingSms(item: PendingBankSms, isArabic: Boolean, onDone: () -> Unit) {
        viewModelScope.launch {
            val cats = repository.getAllCategories()
            val suggested = suggestCategory(item.description, cats.map { it.name })
            val cat = cats.firstOrNull { it.name.equals(suggested, true) } ?: cats.firstOrNull()
            val tx = Transaction(
                categoryId = cat?.id ?: 1,
                amount = item.amountPiastres / 100.0,
                date = item.timestamp,
                description = item.description,
                type = item.type
            )
            val id = repository.insertTransaction(tx).toInt()
            smsStore.removePending(item.id)
            refreshPendingSms()
            val amt = formatCurrency(item.amountPiastres, isArabic)
            _uiState.update {
                it.copy(
                    messages = it.messages + ChatEntry(
                        isUser = false,
                        text = if (isArabic) "تم الاعتماد: ${item.description} ($amt)" else "Approved: ${item.description} ($amt)",
                        createdTransaction = tx.copy(id = id)
                    )
                )
            }
            onDone()
        }
    }

    fun approveAndEditPendingSms(item: PendingBankSms, onOpenEdit: (Transaction) -> Unit) {
        viewModelScope.launch {
            val cats = repository.getAllCategories()
            val suggested = suggestCategory(item.description, cats.map { it.name })
            val cat = cats.firstOrNull { it.name.equals(suggested, true) } ?: cats.firstOrNull()
            val tx = Transaction(
                categoryId = cat?.id ?: 1,
                amount = item.amountPiastres / 100.0,
                date = item.timestamp,
                description = item.description,
                type = item.type
            )
            val id = repository.insertTransaction(tx).toInt()
            smsStore.removePending(item.id)
            refreshPendingSms()
            onOpenEdit(tx.copy(id = id))
        }
    }

    fun ignorePendingSms(item: PendingBankSms, onDone: () -> Unit) {
        smsStore.removePending(item.id)
        refreshPendingSms()
        onDone()
    }
}
