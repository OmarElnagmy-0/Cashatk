package com.example.cashatk.ui.screens.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cashatk.ui.components.CategoryIconBadge
import com.example.cashatk.ui.components.LiquidBackground
import com.example.cashatk.ui.components.LiquidGlassCard
import com.example.cashatk.ui.components.LiquidPrimaryButton
import com.example.cashatk.ui.components.LiquidSubScreenTopBar
import com.example.cashatk.ui.theme.ExpenseRed
import com.example.cashatk.ui.theme.GlassBorder
import com.example.cashatk.ui.theme.LiquidBlue
import com.example.cashatk.ui.theme.LiquidPrimaryBrush
import com.example.cashatk.ui.theme.OutlineSubtle
import com.example.cashatk.ui.theme.SurfaceSubtle
import com.example.cashatk.ui.theme.TextPrimary
import com.example.cashatk.ui.theme.TextSecondary

@Composable
fun ProfileScreen(
    isArabic: Boolean,
    onBack: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenBankSms: () -> Unit,
    onOpenSecurity: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onProfileUpdated: () -> Unit,
    viewModel: ProfileViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var showEditName by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            viewModel.savePhoto(uri, onProfileUpdated)
        }
    }

    LiquidBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            LiquidSubScreenTopBar(
                title = if (isArabic) "الحساب والإعدادات" else "Profile & Settings",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 26.dp,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            onClick = { imagePicker.launch(arrayOf("image/*")) },
                            shape = CircleShape,
                            border = BorderStroke(2.5.dp, GlassBorder),
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(LiquidPrimaryBrush),
                                contentAlignment = Alignment.Center
                            ) {
                                val bmp = state.avatarBitmap
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text(
                                        text = state.initials,
                                        color = Color.White,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.userName,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = if (isArabic) "تغيير الصورة" else "Change photo",
                                    color = LiquidBlue,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable { imagePicker.launch(arrayOf("image/*")) }
                                )
                                Text(
                                    text = "·",
                                    color = TextSecondary,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = if (isArabic) "تعديل الاسم" else "Edit name",
                                    color = LiquidBlue,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable { showEditName = true }
                                )
                            }
                        }
                    }
                    state.statusMessage?.let { err ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(err, color = ExpenseRed, fontSize = 12.sp)
                    }
                }

                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 26.dp,
                    contentPadding = PaddingValues(vertical = 6.dp)
                ) {
                    SettingsMenuRow(
                        icon = Icons.Rounded.Category,
                        title = if (isArabic) "إدارة الفئات" else "Manage Categories",
                        onClick = onOpenCategories
                    )
                    HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.6f), modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsMenuRow(
                        icon = Icons.Rounded.Sms,
                        title = if (isArabic) "رسائل البنك" else "Bank SMS",
                        onClick = onOpenBankSms
                    )
                    HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.6f), modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsMenuRow(
                        icon = Icons.Rounded.Lock,
                        title = if (isArabic) "أمان التطبيق" else "App Security",
                        onClick = onOpenSecurity
                    )
                    HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.6f), modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsMenuRow(
                        icon = Icons.Rounded.Shield,
                        title = if (isArabic) "البيانات والخصوصية" else "Data & Privacy",
                        onClick = onOpenPrivacy
                    )
                }
            }
        }
    }

    if (showEditName) {
        val parts = state.userName.split(" ", limit = 2)
        var first by remember { mutableStateOf(parts.firstOrNull().orEmpty()) }
        var last by remember { mutableStateOf(parts.getOrNull(1).orEmpty()) }
        AlertDialog(
            onDismissRequest = { showEditName = false },
            containerColor = Color(0xFAFFFFFF),
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    text = if (isArabic) "تعديل الاسم" else "Edit Name",
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = first,
                        onValueChange = { first = it },
                        label = { Text(if (isArabic) "الاسم الأول" else "First Name") },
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
                    OutlinedTextField(
                        value = last,
                        onValueChange = { last = it },
                        label = { Text(if (isArabic) "اسم العائلة" else "Last Name") },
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
                }
            },
            confirmButton = {
                LiquidPrimaryButton(
                    text = if (isArabic) "حفظ" else "Save",
                    enabled = first.isNotBlank(),
                    onClick = {
                        viewModel.saveName(first, last) {
                            onProfileUpdated()
                            showEditName = false
                        }
                    },
                    modifier = Modifier.height(44.dp)
                )
            },
            dismissButton = {
                TextButton(onClick = { showEditName = false }) {
                    Text(if (isArabic) "إلغاء" else "Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun SettingsMenuRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryIconBadge(icon = icon, size = 36.dp, iconSize = 18.dp)
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Text("›", fontSize = 20.sp, color = TextSecondary)
    }
}

@Composable
fun AppSecurityScreen(
    isArabic: Boolean,
    onBack: () -> Unit,
    onRequestBiometric: (onSuccess: () -> Unit) -> Unit,
    viewModel: ProfileViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()

    LiquidBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            LiquidSubScreenTopBar(
                title = if (isArabic) "أمان التطبيق" else "App Security",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 26.dp,
                    contentPadding = PaddingValues(22.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CategoryIconBadge(icon = Icons.Rounded.Lock, size = 60.dp, iconSize = 28.dp)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (isArabic) "الحماية بالبصمة" else "Biometric Protection",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isArabic) "استخدم بصمة الإصبع أو الوجه أو رمز الجهاز لفتح كاشاتك." else "Use fingerprint, face, or device PIN to unlock.",
                            fontSize = 13.sp,
                            color = TextSecondary
                        )
                    }
                }

                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 26.dp,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isArabic) "قفل التطبيق بالبصمة" else "Biometric App Lock",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = if (isArabic) "طلب المصادقة عند فتح التطبيق" else "Require unlock when opening Cashatk",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                        Switch(
                            checked = state.appLockEnabled,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    onRequestBiometric {
                                        viewModel.setAppLockEnabled(true)
                                    }
                                } else {
                                    viewModel.setAppLockEnabled(false)
                                }
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = LiquidBlue)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DataPrivacyScreen(
    isArabic: Boolean,
    onBack: () -> Unit
) {
    LiquidBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            LiquidSubScreenTopBar(
                title = if (isArabic) "البيانات والخصوصية" else "Data & Privacy",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 26.dp,
                    contentPadding = PaddingValues(22.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CategoryIconBadge(icon = Icons.Rounded.Shield, size = 60.dp, iconSize = 28.dp)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (isArabic) "بياناتك ملكك وحدك" else "Your Data Stays Yours",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isArabic) "كاشاتك يعمل محلياً بالكامل على جهازك." else "Cashatk works 100% locally on your phone.",
                            fontSize = 13.sp,
                            color = TextSecondary
                        )
                    }
                }

                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 26.dp,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    PrivacyItem(
                        title = if (isArabic) "تخزين محلي فقط" else "Local Storage Only",
                        body = if (isArabic) "المعاملات والميزانيات والأهداف تبقى على جهازك." else "Transactions, budgets, and goals stay on your device."
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    PrivacyItem(
                        title = if (isArabic) "خصوصية رسائل البنك" else "Bank SMS Privacy",
                        body = if (isArabic) "يتم تحليل الرسائل محلياً ولا يتم حفظ نص الرسالة." else "SMS text is processed locally and never stored."
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    PrivacyItem(
                        title = if (isArabic) "بدون حساب سحابي" else "No Account Required",
                        body = if (isArabic) "لا يوجد تتبع أو إعلانات أو مشاركة مع أي طرف ثالث." else "No cloud tracking, ads, or third-party sharing."
                    )
                }
            }
        }
    }
}

@Composable
private fun PrivacyItem(title: String, body: String) {
    Column {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = body,
            fontSize = 12.sp,
            color = TextSecondary
        )
    }
}
