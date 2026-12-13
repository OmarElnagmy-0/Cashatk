package com.example.cashatk

import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cashatk.data.RecurringEngine
import com.example.cashatk.data.repository.CashatkRepository
import com.example.cashatk.ui.navigation.CashatkNavGraph
import com.example.cashatk.ui.screens.main.MainShellViewModel
import com.example.cashatk.ui.theme.CashatkTheme

class MainActivity : AppCompatActivity() {

    private val authenticators =
        BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        RecurringEngine.start(this)
        val repository = CashatkRepository(this)

        setContent {
            val mainViewModel: MainShellViewModel = viewModel()
            val shellState by mainViewModel.uiState.collectAsState()
            CashatkTheme(isArabic = shellState.isArabic) {
                CashatkNavGraph(
                    repository = repository,
                    mainViewModel = mainViewModel,
                    onRequestBiometric = { onSuccess ->
                        authenticateWithBiometrics(onSuccess)
                    }
                )
            }
        }
    }

    private fun authenticateWithBiometrics(onSuccess: () -> Unit) {
        if (BiometricManager.from(this).canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
            onSuccess()
            return
        }
        val prompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    Toast.makeText(this@MainActivity, errString, Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
        )
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Cashatk")
            .setSubtitle("Authenticate to access your finances")
            .setAllowedAuthenticators(authenticators)
            .build()
        prompt.authenticate(promptInfo)
    }
}
