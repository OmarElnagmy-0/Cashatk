package com.example.cashatk.ui.navigation

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING_NAME = "onboarding_name"
    const val MAIN = "main"
    const val PIP_CHAT = "pip_chat"
    const val PROFILE = "profile"
    const val CATEGORIES = "categories"
    const val BANK_SMS = "bank_sms"
    const val SECURITY = "security"
    const val PRIVACY = "privacy"
    const val ADD_EXPENSE = "add_expense"
    const val ADD_INCOME = "add_income"
    const val EDIT_TRANSACTION = "edit_transaction/{type}/{id}"
    const val ADD_BUDGET = "add_budget"
    const val EDIT_BUDGET = "edit_budget/{id}"
    const val ADD_GOAL = "add_goal"
    const val EDIT_GOAL = "edit_goal/{id}"
    const val SCAN_RECEIPT = "scan_receipt"

    fun editTransaction(type: String, id: Int) = "edit_transaction/$type/$id"
    fun editBudget(id: Int) = "edit_budget/$id"
    fun editGoal(id: Int) = "edit_goal/$id"
}
