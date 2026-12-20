package com.example.cashatk.ui.screens.main

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cashatk.data.Budget
import com.example.cashatk.data.Category
import com.example.cashatk.data.Goal
import com.example.cashatk.data.Transaction
import com.example.cashatk.ui.components.AddMenuBottomSheet
import com.example.cashatk.ui.components.CategoryIconBadge
import com.example.cashatk.ui.components.FloatingPipButton
import com.example.cashatk.ui.components.LiquidBackground
import com.example.cashatk.ui.components.LiquidGlassCard
import com.example.cashatk.ui.components.LiquidTopBar
import com.example.cashatk.ui.components.NotchedLiquidNavBar
import com.example.cashatk.ui.screens.analytics.AnalyticsTabContent
import com.example.cashatk.ui.screens.planning.PlanningTabContent
import com.example.cashatk.ui.screens.transactions.TransactionsTabContent
import com.example.cashatk.ui.theme.ExpenseBorder
import com.example.cashatk.ui.theme.ExpenseRed
import com.example.cashatk.ui.theme.ExpenseTint
import com.example.cashatk.ui.theme.IncomeBorder
import com.example.cashatk.ui.theme.IncomeGreen
import com.example.cashatk.ui.theme.IncomeTint
import com.example.cashatk.ui.theme.LiquidBlue
import com.example.cashatk.ui.theme.SurfaceSubtle
import com.example.cashatk.ui.theme.TextPrimary
import com.example.cashatk.ui.theme.TextSecondary
import com.example.cashatk.utils.CategoryIconHelper
import com.example.cashatk.utils.extractGoalName
import com.example.cashatk.utils.formatCurrency
import com.example.cashatk.utils.formatDateAndTime
import com.example.cashatk.utils.isGoalTransaction
import com.example.cashatk.utils.piastres
import kotlin.math.abs

@Composable
fun MainShellScreen(
    viewModel: MainShellViewModel,
    onOpenProfile: () -> Unit,
    onOpenPipChat: () -> Unit,
    onAddExpense: () -> Unit,
    onAddIncome: () -> Unit,
    onEditTransaction: (Transaction) -> Unit,
    onScanReceipt: () -> Unit,
    onAddBudget: () -> Unit,
    onAddGoal: () -> Unit,
    onEditBudget: (Budget) -> Unit,
    onEditGoal: (Goal) -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.refreshUserMeta()
    }

    val topTitle = when (state.selectedTab) {
        0 -> if (state.isArabic) "كاشاتك." else "Cashatk."
        1 -> if (state.isArabic) "المعاملات" else "Transactions"
        2 -> if (state.isArabic) "التحليل" else "Analytics"
        else -> if (state.isArabic) "التخطيط" else "Planning"
    }

    LiquidBackground {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                LiquidTopBar(
                    title = topTitle,
                    userInitials = state.userInitials,
                    avatarBitmap = state.avatarBitmap,
                    onProfileClick = onOpenProfile,
                    showLanguageToggle = true,
                    isArabic = state.isArabic,
                    onLanguageToggle = viewModel::toggleLanguage
                )

                AnimatedContent(
                    targetState = state.selectedTab,
                    transitionSpec = {
                        val sign = if ((targetState > initialState) != state.isArabic) 1 else -1
                        (fadeIn(tween(200)) + slideInHorizontally(tween(240)) { sign * it / 8 })
                            .togetherWith(fadeOut(tween(120)) + slideOutHorizontally(tween(180)) { -sign * it / 10 })
                    },
                    modifier = Modifier.weight(1f),
                    label = "mainTabs"
                ) { tab ->
                    when (tab) {
                        0 -> HomeTabContent(
                            state = state,
                            onSeeAllClick = { viewModel.selectTab(1) },
                            onTransactionClick = onEditTransaction
                        )
                        1 -> TransactionsTabContent(
                            isArabic = state.isArabic,
                            onEditTransaction = onEditTransaction
                        )
                        2 -> AnalyticsTabContent(isArabic = state.isArabic)
                        else -> PlanningTabContent(
                            isArabic = state.isArabic,
                            onEditGoal = onEditGoal,
                            onEditBudget = onEditBudget,
                            onEditTransaction = onEditTransaction
                        )
                    }
                }
            }

            FloatingPipButton(
                tabIndex = state.selectedTab,
                isArabic = state.isArabic,
                mood = if (state.netCashPiastres < 0) 3 else 1,
                hasPendingAlert = state.hasPendingSmsAlert,
                onClick = onOpenPipChat,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = 104.dp)
            )

            NotchedLiquidNavBar(
                selectedTab = state.selectedTab,
                isArabic = state.isArabic,
                addMenuOpen = state.addMenuOpen,
                onSelectTab = viewModel::selectTab,
                onCenterAddClick = { viewModel.setAddMenuOpen(true) },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    if (state.addMenuOpen) {
        AddMenuBottomSheet(
            isArabic = state.isArabic,
            onDismiss = { viewModel.setAddMenuOpen(false) },
            onAddExpense = {
                viewModel.setAddMenuOpen(false)
                onAddExpense()
            },
            onAddIncome = {
                viewModel.setAddMenuOpen(false)
                onAddIncome()
            },
            onScanReceipt = {
                viewModel.setAddMenuOpen(false)
                onScanReceipt()
            },
            onAddBudget = {
                viewModel.setAddMenuOpen(false)
                onAddBudget()
            },
            onAddGoal = {
                viewModel.setAddMenuOpen(false)
                onAddGoal()
            }
        )
    }
}

@Composable
private fun HomeTabContent(
    state: MainShellUiState,
    onSeeAllClick: () -> Unit,
    onTransactionClick: (Transaction) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 6.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 28.dp,
            contentPadding = PaddingValues(20.dp)
        ) {
            Text(
                text = if (state.isArabic) "صافي التدفق النقدي" else "NET CASH FLOW",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            val netSign = if (state.netCashPiastres > 0) "+" else if (state.netCashPiastres < 0) "-" else ""
            Text(
                text = formatCurrency(abs(state.netCashPiastres), state.isArabic, netSign),
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    color = IncomeTint,
                    border = BorderStroke(1.dp, IncomeBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = if (state.isArabic) "الدخل" else "INCOME",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = IncomeGreen
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatCurrency(state.totalIncomePiastres, state.isArabic, "+"),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    color = ExpenseTint,
                    border = BorderStroke(1.dp, ExpenseBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = if (state.isArabic) "المصروفات" else "EXPENSES",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = ExpenseRed
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatCurrency(state.totalExpensePiastres, state.isArabic, "-"),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 28.dp,
            contentPadding = PaddingValues(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (state.isArabic) "أحدث المعاملات" else "Recent Transactions",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (state.isArabic) "عرض الكل ‹" else "See all ›",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = LiquidBlue,
                    modifier = Modifier.clickable(onClick = onSeeAllClick)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            if (state.recentTransactions.isEmpty()) {
                Text(
                    text = if (state.isArabic) "لا توجد معاملات بعد. اضغط على + لإضافة أول معاملة." else "No transactions yet. Tap + to add your first entry.",
                    fontSize = 13.sp,
                    color = TextSecondary,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    state.recentTransactions.forEach { tx ->
                        RecentTransactionRow(
                            transaction = tx,
                            category = state.categoriesById[tx.categoryId],
                            isArabic = state.isArabic,
                            onClick = { onTransactionClick(tx) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentTransactionRow(
    transaction: Transaction,
    category: Category?,
    isArabic: Boolean,
    onClick: () -> Unit
) {
    val isIncome = transaction.type == "income"
    val isGoal = isGoalTransaction(transaction.description)
    val catTitle = if (isGoal) {
        val gName = extractGoalName(transaction.description)
        if (isArabic) "هدف · $gName" else "Goal · $gName"
    } else {
        CategoryIconHelper.localizedCategoryName(category?.name, isArabic)
    }
    val dateAndTime = formatDateAndTime(transaction.date, isArabic)
    val desc = if (isGoal) "" else transaction.description?.trim().orEmpty()
    val subtitle = if (desc.isNotEmpty()) "$desc · $dateAndTime" else dateAndTime

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceSubtle
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryIconBadge(
                icon = if (isGoal) Icons.Rounded.Flag else CategoryIconHelper.getVector(category?.icon),
                size = 36.dp,
                iconSize = 18.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = catTitle,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = formatCurrency(transaction.piastres, isArabic, if (isIncome) "+" else "-"),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = if (isIncome) IncomeGreen else ExpenseRed
            )
        }
    }
}
