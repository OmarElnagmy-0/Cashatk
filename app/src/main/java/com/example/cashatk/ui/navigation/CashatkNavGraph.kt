package com.example.cashatk.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.cashatk.data.repository.CashatkRepository
import com.example.cashatk.ui.components.CategoryIconBadge
import com.example.cashatk.ui.components.LiquidBackground
import com.example.cashatk.ui.components.LiquidGlassCard
import com.example.cashatk.ui.components.LiquidSubScreenTopBar
import com.example.cashatk.ui.screens.add.AddBudgetScreen
import com.example.cashatk.ui.screens.add.AddGoalScreen
import com.example.cashatk.ui.screens.add.AddTransactionScreen
import com.example.cashatk.ui.screens.add.ScanReceiptScreen
import com.example.cashatk.ui.screens.banksms.BankSmsScreen
import com.example.cashatk.ui.screens.categories.CategoriesScreen
import com.example.cashatk.ui.screens.main.MainShellScreen
import com.example.cashatk.ui.screens.main.MainShellViewModel
import com.example.cashatk.ui.screens.onboarding.OnboardingNameScreen
import com.example.cashatk.ui.screens.pip.PipChatScreen
import com.example.cashatk.ui.screens.profile.AppSecurityScreen
import com.example.cashatk.ui.screens.profile.DataPrivacyScreen
import com.example.cashatk.ui.screens.profile.ProfileScreen
import com.example.cashatk.ui.screens.splash.SplashScreen
import com.example.cashatk.ui.theme.TextPrimary
import com.example.cashatk.ui.theme.TextSecondary

@Composable
fun CashatkNavGraph(
    repository: CashatkRepository,
    mainViewModel: MainShellViewModel = viewModel(),
    onRequestBiometric: (onSuccess: () -> Unit) -> Unit
) {
    val navController = rememberNavController()
    val shellState by mainViewModel.uiState.collectAsState()
    val isArabic = shellState.isArabic

    NavHost(
        navController = navController,
        startDestination = Routes.SPLASH
    ) {
        composable(Routes.SPLASH) {
            SplashScreen(
                isOnboardingCompleted = repository.isOnboardingCompleted(),
                isAppLockEnabled = repository.isAppLockEnabled(),
                onRequestBiometric = onRequestBiometric,
                onNavigateToOnboarding = {
                    navController.navigate(Routes.ONBOARDING_NAME) {
                        popUpTo(Routes.SPLASH) { inclusive = true }
                    }
                },
                onNavigateToMain = {
                    navController.navigate(Routes.MAIN) {
                        popUpTo(Routes.SPLASH) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.ONBOARDING_NAME) {
            OnboardingNameScreen(
                onComplete = { first, last ->
                    repository.saveUserName(first, last)
                    repository.setOnboardingCompleted(true)
                    mainViewModel.refreshUserMeta()
                    navController.navigate(Routes.MAIN) {
                        popUpTo(Routes.ONBOARDING_NAME) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.MAIN) {
            MainShellScreen(
                viewModel = mainViewModel,
                onOpenProfile = { navController.navigate(Routes.PROFILE) },
                onOpenPipChat = { navController.navigate(Routes.PIP_CHAT) },
                onAddExpense = { navController.navigate(Routes.ADD_EXPENSE) },
                onAddIncome = { navController.navigate(Routes.ADD_INCOME) },
                onEditTransaction = { tx ->
                    navController.navigate(Routes.editTransaction(tx.type, tx.id))
                },
                onScanReceipt = { navController.navigate(Routes.SCAN_RECEIPT) },
                onAddBudget = { navController.navigate(Routes.ADD_BUDGET) },
                onAddGoal = { navController.navigate(Routes.ADD_GOAL) },
                onEditBudget = { budget -> navController.navigate(Routes.editBudget(budget.id)) },
                onEditGoal = { goal -> navController.navigate(Routes.editGoal(goal.id)) }
            )
        }

        composable(Routes.ADD_EXPENSE) {
            AddTransactionScreen(
                type = "expense",
                isArabic = isArabic,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.ADD_INCOME) {
            AddTransactionScreen(
                type = "income",
                isArabic = isArabic,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.EDIT_TRANSACTION,
            arguments = listOf(
                navArgument("type") { type = NavType.StringType },
                navArgument("id") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val type = backStackEntry.arguments?.getString("type") ?: "expense"
            val id = backStackEntry.arguments?.getInt("id")
            AddTransactionScreen(
                type = type,
                transactionId = id,
                isArabic = isArabic,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.SCAN_RECEIPT) {
            ScanReceiptScreen(
                isArabic = isArabic,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.ADD_BUDGET) {
            AddBudgetScreen(
                isArabic = isArabic,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.EDIT_BUDGET,
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getInt("id")
            AddBudgetScreen(
                budgetId = id,
                isArabic = isArabic,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.ADD_GOAL) {
            AddGoalScreen(
                isArabic = isArabic,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.EDIT_GOAL,
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getInt("id")
            AddGoalScreen(
                goalId = id,
                isArabic = isArabic,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.CATEGORIES) {
            CategoriesScreen(
                isArabic = isArabic,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.PROFILE) {
            ProfileScreen(
                isArabic = isArabic,
                onBack = { navController.popBackStack() },
                onOpenCategories = { navController.navigate(Routes.CATEGORIES) },
                onOpenBankSms = { navController.navigate(Routes.BANK_SMS) },
                onOpenSecurity = { navController.navigate(Routes.SECURITY) },
                onOpenPrivacy = { navController.navigate(Routes.PRIVACY) },
                onProfileUpdated = { mainViewModel.refreshUserMeta() }
            )
        }

        composable(Routes.PIP_CHAT) {
            PipChatScreen(
                isArabic = isArabic,
                onBack = {
                    mainViewModel.refreshUserMeta()
                    navController.popBackStack()
                },
                onOpenScanReceipt = { navController.navigate(Routes.SCAN_RECEIPT) },
                onEditTransaction = { tx ->
                    navController.navigate(Routes.editTransaction(tx.type, tx.id))
                },
                onStateChanged = { mainViewModel.refreshUserMeta() }
            )
        }
        composable(Routes.BANK_SMS) {
            BankSmsScreen(
                isArabic = isArabic,
                onBack = {
                    mainViewModel.refreshUserMeta()
                    navController.popBackStack()
                }
            )
        }
        composable(Routes.SECURITY) {
            AppSecurityScreen(
                isArabic = isArabic,
                onBack = { navController.popBackStack() },
                onRequestBiometric = onRequestBiometric
            )
        }
        composable(Routes.PRIVACY) {
            DataPrivacyScreen(
                isArabic = isArabic,
                onBack = { navController.popBackStack() }
            )
        }
    }
}

@Composable
private fun SubScreenPlaceholder(
    title: String,
    phaseLabel: String,
    onBack: () -> Unit
) {
    LiquidBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            LiquidSubScreenTopBar(title = title, onBack = onBack)
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Coming in $phaseLabel",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
            }
        }
    }
}
