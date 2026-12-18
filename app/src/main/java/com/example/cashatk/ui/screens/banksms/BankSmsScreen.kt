package com.example.cashatk.ui.screens.banksms

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cashatk.sms.BankSenderRule
import com.example.cashatk.ui.components.LiquidBackground
import com.example.cashatk.ui.components.LiquidConfirmDeleteDialog
import com.example.cashatk.ui.components.LiquidGlassCard
import com.example.cashatk.ui.components.LiquidPrimaryButton
import com.example.cashatk.ui.components.LiquidSubScreenTopBar
import com.example.cashatk.ui.theme.ExpenseRed
import com.example.cashatk.ui.theme.GlassBorder
import com.example.cashatk.ui.theme.GlassSurface
import com.example.cashatk.ui.theme.IncomeGreen
import com.example.cashatk.ui.theme.LiquidBlue
import com.example.cashatk.ui.theme.OutlineSubtle
import com.example.cashatk.ui.theme.SurfaceSubtle
import com.example.cashatk.ui.theme.TextPrimary
import com.example.cashatk.ui.theme.TextSecondary

@Composable
fun BankSmsScreen(
    isArabic: Boolean,
    onBack: () -> Unit,
    viewModel: BankSmsViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    var senderInput by remember { mutableStateOf("") }
    var editingRule by remember { mutableStateOf<BankSenderRule?>(null) }
    var deletingRule by remember { mutableStateOf<BankSenderRule?>(null) }
    var hasSmsPermission by remember {
        mutableStateOf(context.checkSelfPermission(Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED)
    }

    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasSmsPermission = context.checkSelfPermission(Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasSmsPermission = grants[Manifest.permission.RECEIVE_SMS] == true ||
            context.checkSelfPermission(Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
    }

    LiquidBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            LiquidSubScreenTopBar(
                title = if (isArabic) "رسائل البنك" else "Bank SMS",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isArabic) "أضف أسماء مرسلي رسائل البنك لمتابعتها." else "Add SMS sender names to track.",
                    fontSize = 13.sp,
                    color = TextSecondary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = senderInput,
                        onValueChange = { senderInput = it.take(40) },
                        placeholder = { Text(if (isArabic) "اسم المرسل..." else "Sender name...") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LiquidBlue,
                            unfocusedBorderColor = GlassBorder,
                            focusedContainerColor = GlassSurface,
                            unfocusedContainerColor = GlassSurface
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    LiquidPrimaryButton(
                        text = if (isArabic) "إضافة" else "Add",
                        enabled = senderInput.isNotBlank(),
                        onClick = {
                            viewModel.addSender(senderInput)
                            senderInput = ""
                        },
                        modifier = Modifier.height(52.dp)
                    )
                }

                if (!hasSmsPermission) {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 20.dp,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Text(
                            text = if (isArabic) "مطلوب إذن استقبال الرسائل" else "SMS permission required",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LiquidPrimaryButton(
                                text = if (isArabic) "سماح" else "Allow SMS",
                                onClick = {
                                    val perms = buildList {
                                        add(Manifest.permission.RECEIVE_SMS)
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            add(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    }.toTypedArray()
                                    permissionLauncher.launch(perms)
                                },
                                modifier = Modifier.height(40.dp)
                            )
                            TextButton(onClick = {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.parse("package:${context.packageName}")
                                    )
                                )
                            }) {
                                Text(if (isArabic) "الإعدادات" else "Settings", color = LiquidBlue)
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.senders, key = { it.senderName }) { rule ->
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 22.dp,
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = rule.senderName,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { editingRule = rule }) {
                                    Text(
                                        text = if (isArabic) "تعديل" else "Edit",
                                        color = LiquidBlue,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                                TextButton(onClick = { deletingRule = rule }) {
                                    Text(
                                        text = if (isArabic) "حذف" else "Delete",
                                        color = ExpenseRed,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (rule.autoAdd) {
                                        if (isArabic) "إضافة تلقائية مفعّلة" else "Auto-add ON"
                                    } else {
                                        if (isArabic) "اسأل في Pip أولاً" else "Ask in Pip first"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = if (rule.autoAdd) FontWeight.Bold else FontWeight.Normal,
                                    color = if (rule.autoAdd) IncomeGreen else TextSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = rule.autoAdd,
                                    onCheckedChange = { viewModel.toggleAutoAdd(rule, it) },
                                    colors = SwitchDefaults.colors(checkedTrackColor = LiquidBlue)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    editingRule?.let { rule ->
        var newName by remember { mutableStateOf(rule.senderName) }
        AlertDialog(
            onDismissRequest = { editingRule = null },
            containerColor = Color(0xFAFFFFFF),
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    text = if (isArabic) "تعديل اسم المرسل" else "Edit Sender Name",
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it.take(40) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LiquidBlue,
                        unfocusedBorderColor = OutlineSubtle,
                        focusedContainerColor = SurfaceSubtle,
                        unfocusedContainerColor = SurfaceSubtle
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                LiquidPrimaryButton(
                    text = if (isArabic) "حفظ" else "Save",
                    enabled = newName.isNotBlank(),
                    onClick = {
                        viewModel.renameSender(rule, newName)
                        editingRule = null
                    },
                    modifier = Modifier.height(44.dp)
                )
            },
            dismissButton = {
                TextButton(onClick = { editingRule = null }) {
                    Text(if (isArabic) "إلغاء" else "Cancel", color = TextSecondary)
                }
            }
        )
    }

    deletingRule?.let { rule ->
        LiquidConfirmDeleteDialog(
            title = if (isArabic) "حذف المرسل" else "Delete Sender",
            message = if (isArabic) "هل أنت متأكد من حذف \"${rule.senderName}\" من القائمة؟" else "Are you sure you want to remove \"${rule.senderName}\" from watchlist?",
            isArabic = isArabic,
            onConfirm = {
                viewModel.deleteSender(rule)
                deletingRule = null
            },
            onDismiss = { deletingRule = null }
        )
    }
}
