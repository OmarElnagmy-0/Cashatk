package com.example.cashatk.ui.screens.pip

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cashatk.data.Transaction
import com.example.cashatk.sms.PendingBankSms
import com.example.cashatk.ui.components.LiquidBackground
import com.example.cashatk.ui.components.PipActivity
import com.example.cashatk.ui.components.PipMascot
import com.example.cashatk.ui.theme.ExpenseRed
import com.example.cashatk.ui.theme.ExpenseTint
import com.example.cashatk.ui.theme.GlassBorder
import com.example.cashatk.ui.theme.GlassSurface
import com.example.cashatk.ui.theme.GlassSurfaceStrong
import com.example.cashatk.ui.theme.LiquidBlue
import com.example.cashatk.ui.theme.LiquidPrimaryBrush
import com.example.cashatk.ui.theme.SurfaceSubtle
import com.example.cashatk.ui.theme.TextPrimary
import com.example.cashatk.ui.theme.TextSecondary
import com.example.cashatk.utils.formatCurrency

@Composable
fun PipChatScreen(
    isArabic: Boolean,
    onBack: () -> Unit,
    onOpenScanReceipt: () -> Unit,
    onEditTransaction: (Transaction) -> Unit,
    onStateChanged: () -> Unit,
    viewModel: PipChatViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(Unit) {
        viewModel.refreshPendingSms()
    }

    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.size + state.pendingSms.size)
        }
    }

    LiquidBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                shape = RoundedCornerShape(24.dp),
                color = GlassSurfaceStrong,
                border = BorderStroke(1.5.dp, GlassBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBackIos,
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    PipMascot(
                        mood = state.mood,
                        size = 64,
                        isArabic = isArabic,
                        activity = when {
                            state.busy -> PipActivity.Thinking
                            input.isNotBlank() -> PipActivity.Listening
                            state.messages.lastOrNull()?.createdTransaction != null -> PipActivity.Celebrate
                            else -> PipActivity.Idle
                        },
                        reactionKey = state.messages.lastOrNull()?.id
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (isArabic) "بيب" else "Pip",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp),
                        color = GlassSurfaceStrong,
                        border = BorderStroke(1.2.dp, GlassBorder)
                    ) {
                        Text(
                            text = if (isArabic) "أهلاً! محتاج إيه النهارده؟" else "Hi! What can I help you with today?",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                        )
                    }
                }

                items(state.pendingSms, key = { it.id }) { sms ->
                    PendingSmsBubble(
                        sms = sms,
                        isArabic = isArabic,
                        onApprove = { viewModel.approvePendingSms(sms, isArabic, onStateChanged) },
                        onEdit = {
                            viewModel.approveAndEditPendingSms(sms) { tx ->
                                onStateChanged()
                                onEditTransaction(tx)
                            }
                        },
                        onIgnore = { viewModel.ignorePendingSms(sms, onStateChanged) }
                    )
                }

                items(state.messages, key = { it.id }) { msg ->
                    ChatMessageBubble(
                        entry = msg,
                        isArabic = isArabic,
                        onEdit = { tx -> onEditTransaction(tx) },
                        onUndo = { tx -> viewModel.undoTransaction(msg.id, tx, isArabic) }
                    )
                }

                if (state.busy) {
                    item {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PipMascot(mood = 1, size = 56, activity = PipActivity.Thinking, interactive = false, isArabic = isArabic)
                            Text(
                                text = if (isArabic) "بيب بيفكر..." else "Pip is thinking…",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickPromptChip(
                    label = if (isArabic) "مسح إيصال" else "Scan receipt",
                    onClick = onOpenScanReceipt
                )
                QuickPromptChip(
                    label = if (isArabic) "خطة سفرية" else "Plan a trip",
                    onClick = {
                        viewModel.sendMessage(
                            if (isArabic) "عايز أعمل خطة سفرية" else "Plan a trip",
                            isArabic,
                            onStateChanged
                        )
                    }
                )
                QuickPromptChip(
                    label = if (isArabic) "ملخص الشهر" else "Month summary",
                    onClick = {
                        viewModel.sendMessage(
                            if (isArabic) "ملخص الشهر" else "Month summary",
                            isArabic,
                            onStateChanged
                        )
                    }
                )
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                shape = RoundedCornerShape(28.dp),
                color = GlassSurfaceStrong,
                border = BorderStroke(1.5.dp, GlassBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it.take(500) },
                        placeholder = {
                            Text(
                                text = if (isArabic) "ابعت رسالة لـ بيب..." else "Message Pip...",
                                color = TextSecondary,
                                fontSize = 14.sp
                            )
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(LiquidPrimaryBrush)
                            .clickable(enabled = input.isNotBlank() && !state.busy) {
                                val text = input
                                input = ""
                                viewModel.sendMessage(text, isArabic, onStateChanged)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PendingSmsBubble(
    sms: PendingBankSms,
    isArabic: Boolean,
    onApprove: () -> Unit,
    onEdit: () -> Unit,
    onIgnore: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp),
        color = GlassSurfaceStrong,
        border = BorderStroke(1.2.dp, LiquidBlue.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(0.92f)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = if (isArabic) "رسالة بنك جديدة · ${sms.sender}" else "New Bank SMS · ${sms.sender}",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            val typeLabel = if (sms.type == "income") {
                if (isArabic) "دخل" else "Income"
            } else {
                if (isArabic) "مصروف" else "Expense"
            }
            Text(
                text = "${sms.description} · ${formatCurrency(sms.amountPiastres, isArabic)} ($typeLabel)",
                fontSize = 13.sp,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    onClick = onApprove,
                    shape = RoundedCornerShape(14.dp),
                    color = LiquidBlue
                ) {
                    Text(
                        text = if (isArabic) "موافق" else "Approve",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
                Surface(
                    onClick = onEdit,
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceSubtle
                ) {
                    Text(
                        text = if (isArabic) "تعديل" else "Edit",
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
                Surface(
                    onClick = onIgnore,
                    shape = RoundedCornerShape(14.dp),
                    color = ExpenseTint
                ) {
                    Text(
                        text = if (isArabic) "تجاهل" else "Ignore",
                        color = ExpenseRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(
    entry: ChatEntry,
    isArabic: Boolean,
    onEdit: (Transaction) -> Unit,
    onUndo: (Transaction) -> Unit
) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (entry.isUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        if (entry.isUser) {
            Box(
                modifier = Modifier
                    .widthIn(max = 280.dp)
                    .clip(RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp))
                    .background(LiquidPrimaryBrush)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = entry.text,
                    color = Color.White,
                    fontSize = 14.sp
                )
            }
        } else {
            Surface(
                modifier = Modifier.widthIn(max = 300.dp),
                shape = RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp),
                color = GlassSurfaceStrong,
                border = BorderStroke(1.2.dp, GlassBorder)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text(
                        text = entry.text,
                        color = TextPrimary,
                        fontSize = 14.sp
                    )
                    entry.createdTransaction?.let { tx ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                onClick = { onEdit(tx) },
                                shape = RoundedCornerShape(14.dp),
                                color = SurfaceSubtle
                            ) {
                                Text(
                                    text = if (isArabic) "تعديل" else "Edit",
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                onClick = { onUndo(tx) },
                                shape = RoundedCornerShape(14.dp),
                                color = ExpenseTint
                            ) {
                                Text(
                                    text = if (isArabic) "تراجع" else "Undo",
                                    color = ExpenseRed,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickPromptChip(
    label: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = GlassSurface,
        border = BorderStroke(1.dp, GlassBorder)
    ) {
        Text(
            text = label,
            color = LiquidBlue,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}
