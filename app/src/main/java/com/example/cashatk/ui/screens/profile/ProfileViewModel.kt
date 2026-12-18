package com.example.cashatk.ui.screens.profile

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cashatk.data.repository.CashatkRepository
import com.example.cashatk.utils.decodePhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class ProfileUiState(
    val userName: String = "",
    val initials: String = "CA",
    val avatarBitmap: ImageBitmap? = null,
    val appLockEnabled: Boolean = false,
    val statusMessage: String? = null
)

class ProfileViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CashatkRepository(application)
    private val photoFile get() = File(getApplication<Application>().filesDir, "profile-photo.jpg")
    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        val name = repository.getUserName().ifBlank { "Cashatk" }
        val initials = name.split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.take(1) }
            .uppercase()
            .ifBlank { "CA" }
        _uiState.update {
            it.copy(
                userName = name,
                initials = initials,
                appLockEnabled = repository.isAppLockEnabled()
            )
        }
        viewModelScope.launch {
            val bmp = withContext(Dispatchers.IO) {
                if (photoFile.exists()) BitmapFactory.decodeFile(photoFile.path)?.asImageBitmap() else null
            }
            _uiState.update { it.copy(avatarBitmap = bmp) }
        }
    }

    fun saveName(firstName: String, lastName: String, onDone: () -> Unit) {
        val first = firstName.trim()
        if (first.isEmpty()) return
        repository.saveUserName(first, lastName.trim())
        refresh()
        onDone()
    }

    fun savePhoto(uri: Uri, onDone: () -> Unit) {
        viewModelScope.launch {
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    val decoded = decodePhoto(getApplication(), uri, 512)
                    val temp = File(getApplication<Application>().filesDir, "profile-photo.tmp")
                    try {
                        FileOutputStream(temp).use { out ->
                            check(decoded.compress(Bitmap.CompressFormat.JPEG, 86, out))
                            out.fd.sync()
                        }
                        check(temp.renameTo(photoFile))
                    } finally {
                        if (temp.exists()) temp.delete()
                    }
                    decoded
                }
                _uiState.update { it.copy(avatarBitmap = bitmap.asImageBitmap(), statusMessage = null) }
                onDone()
            } catch (_: Exception) {
                _uiState.update { it.copy(statusMessage = "Could not save photo") }
            }
        }
    }

    fun setAppLockEnabled(enabled: Boolean) {
        repository.setAppLockEnabled(enabled)
        _uiState.update { it.copy(appLockEnabled = enabled) }
    }
}
