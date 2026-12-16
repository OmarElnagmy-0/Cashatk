package com.example.cashatk.ui.screens.categories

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cashatk.data.Category
import com.example.cashatk.ui.components.CategoryIconBadge
import com.example.cashatk.ui.components.LiquidBackground
import com.example.cashatk.ui.components.LiquidConfirmDeleteDialog
import com.example.cashatk.ui.components.LiquidGlassCard
import com.example.cashatk.ui.components.LiquidPrimaryButton
import com.example.cashatk.ui.components.LiquidSubScreenTopBar
import com.example.cashatk.ui.components.LiquidTopBanner
import com.example.cashatk.ui.theme.ExpenseRed
import com.example.cashatk.ui.theme.LiquidBlue
import com.example.cashatk.ui.theme.OutlineSubtle
import com.example.cashatk.ui.theme.SurfaceSubtle
import com.example.cashatk.ui.theme.TextPrimary
import com.example.cashatk.ui.theme.TextSecondary
import com.example.cashatk.utils.CategoryIconHelper

@Composable
fun CategoriesScreen(
    isArabic: Boolean,
    onBack: () -> Unit,
    viewModel: CategoriesViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var showEditor by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var deletingCategory by remember { mutableStateOf<Category?>(null) }

    LiquidBackground {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                LiquidSubScreenTopBar(
                    title = if (isArabic) "إدارة الفئات" else "Manage Categories",
                    onBack = onBack
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp)
                ) {
                    LiquidPrimaryButton(
                        text = if (isArabic) "+ فئة جديدة" else "+ New Category",
                        onClick = {
                            editingCategory = null
                            showEditor = true
                        },
                        modifier = Modifier.height(44.dp)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.categories, key = { it.id }) { category ->
                            LiquidGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 20.dp,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CategoryIconBadge(
                                        icon = CategoryIconHelper.getVector(category.icon),
                                        size = 40.dp,
                                        iconSize = 20.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = CategoryIconHelper.localizedCategoryName(category.name, isArabic),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = {
                                        viewModel.clearBanner()
                                        editingCategory = category
                                        showEditor = true
                                    }) {
                                        Text(
                                            text = if (isArabic) "تعديل" else "Edit",
                                            color = LiquidBlue,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    }
                                    TextButton(onClick = {
                                        viewModel.clearBanner()
                                        deletingCategory = category
                                    }) {
                                        Text(
                                            text = if (isArabic) "حذف" else "Delete",
                                            color = ExpenseRed,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            LiquidTopBanner(
                message = state.bannerMessage,
                onDismiss = viewModel::clearBanner,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }

    if (showEditor) {
        CategoryEditorDialog(
            editing = editingCategory,
            isArabic = isArabic,
            onDismiss = { showEditor = false },
            onSave = { name, icon, onError ->
                viewModel.saveCategory(
                    editing = editingCategory,
                    rawName = name,
                    iconName = icon,
                    isArabic = isArabic,
                    onError = onError,
                    onSaved = { showEditor = false }
                )
            }
        )
    }

    deletingCategory?.let { cat ->
        val displayName = CategoryIconHelper.localizedCategoryName(cat.name, isArabic)
        LiquidConfirmDeleteDialog(
            title = if (isArabic) "حذف الفئة" else "Delete Category",
            message = if (isArabic) "هل أنت متأكد من حذف فئة \"$displayName\"؟" else "Are you sure you want to delete \"$displayName\"?",
            isArabic = isArabic,
            onConfirm = {
                viewModel.deleteCategory(cat, isArabic)
                deletingCategory = null
            },
            onDismiss = { deletingCategory = null }
        )
    }
}

@Composable
private fun CategoryEditorDialog(
    editing: Category?,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, (String) -> Unit) -> Unit
) {
    var name by remember { mutableStateOf(editing?.name.orEmpty()) }
    var selectedIcon by remember { mutableStateOf(editing?.icon?.ifBlank { "ic_cat_general" } ?: "ic_cat_general") }
    var showIconPicker by remember { mutableStateOf(false) }
    var inlineError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFAFFFFFF),
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = if (editing == null) {
                    if (isArabic) "فئة جديدة" else "New Category"
                } else {
                    if (isArabic) "تعديل الفئة" else "Edit Category"
                },
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isArabic) "الاسم" else "NAME",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            inlineError = null
                        },
                        placeholder = { Text(if (isArabic) "مثال: جيم، اشتراكات..." else "e.g. Gym, Subscriptions...") },
                        singleLine = true,
                        isError = inlineError != null,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LiquidBlue,
                            unfocusedBorderColor = OutlineSubtle,
                            focusedContainerColor = SurfaceSubtle,
                            unfocusedContainerColor = SurfaceSubtle
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    inlineError?.let { err ->
                        Text(
                            text = err,
                            color = ExpenseRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isArabic) "الأيقونة" else "ICON",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextSecondary
                    )
                    Surface(
                        onClick = { showIconPicker = true },
                        shape = RoundedCornerShape(16.dp),
                        color = SurfaceSubtle,
                        border = BorderStroke(1.dp, OutlineSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CategoryIconBadge(
                                icon = CategoryIconHelper.getVector(selectedIcon),
                                size = 40.dp,
                                iconSize = 20.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = if (isArabic) "اختر أيقونة ‹" else "Choose icon ›",
                                color = LiquidBlue,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            LiquidPrimaryButton(
                text = if (isArabic) "حفظ" else "Save",
                enabled = name.isNotBlank(),
                onClick = { onSave(name, selectedIcon) { inlineError = it } },
                modifier = Modifier.height(44.dp)
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = if (isArabic) "إلغاء" else "Cancel",
                    color = TextSecondary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )

    if (showIconPicker) {
        AlertDialog(
            onDismissRequest = { showIconPicker = false },
            containerColor = Color(0xFAFFFFFF),
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    text = if (isArabic) "اختر أيقونة" else "Choose Icon",
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            },
            text = {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.height(340.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(CategoryIconHelper.ALL_ICON_OPTIONS, key = { it.iconName }) { option ->
                        CategoryIconBadge(
                            icon = option.vector,
                            size = 48.dp,
                            iconSize = 24.dp,
                            selected = option.iconName == selectedIcon,
                            modifier = Modifier.clickable {
                                selectedIcon = option.iconName
                                showIconPicker = false
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showIconPicker = false }) {
                    Text(if (isArabic) "إغلاق" else "Close", color = LiquidBlue, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}
