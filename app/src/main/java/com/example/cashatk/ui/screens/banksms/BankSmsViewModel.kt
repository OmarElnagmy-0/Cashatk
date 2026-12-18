package com.example.cashatk.ui.screens.banksms

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.cashatk.sms.BankSenderRule
import com.example.cashatk.sms.BankSmsStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class BankSmsUiState(
    val senders: List<BankSenderRule> = emptyList()
)

class BankSmsViewModel(application: Application) : AndroidViewModel(application) {

    private val store = BankSmsStore(application)
    private val _uiState = MutableStateFlow(BankSmsUiState(senders = store.getSenders()))
    val uiState: StateFlow<BankSmsUiState> = _uiState.asStateFlow()

    fun addSender(name: String) {
        if (name.isBlank()) return
        store.upsertSender(name, autoAdd = false)
        refresh()
    }

    fun toggleAutoAdd(rule: BankSenderRule, autoAdd: Boolean) {
        store.upsertSender(rule.senderName, autoAdd = autoAdd)
        refresh()
    }

    fun renameSender(rule: BankSenderRule, newName: String) {
        if (newName.isBlank()) return
        store.renameSender(rule.senderName, newName, rule.autoAdd)
        refresh()
    }

    fun deleteSender(rule: BankSenderRule) {
        store.deleteSender(rule.senderName)
        refresh()
    }

    private fun refresh() {
        _uiState.update { it.copy(senders = store.getSenders()) }
    }
}
