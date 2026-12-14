package com.example.cashatk.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cashatk.data.Category
import com.example.cashatk.ui.theme.ExpenseBorder
import com.example.cashatk.ui.theme.ExpenseRed
import com.example.cashatk.ui.theme.GlassBorder
import com.example.cashatk.ui.theme.GlassSurface
import com.example.cashatk.ui.theme.LiquidBlue
import com.example.cashatk.ui.theme.LiquidCanvasBrush
import com.example.cashatk.ui.theme.LiquidPrimaryBrush
import com.example.cashatk.ui.theme.PrimaryAccentTint
import com.example.cashatk.ui.theme.SurfaceSubtle
import com.example.cashatk.ui.theme.TextPrimary
import com.example.cashatk.ui.theme.TextSecondary
import com.example.cashatk.utils.CategoryIconHelper
import kotlinx.coroutines.delay

@Composable
fun LiquidBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(LiquidCanvasBrush)
    ) {
        content()
    }
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    containerColor: Color = GlassSurface,
    borderColor: Color = GlassBorder,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val baseModifier = modifier
        .shadow(
            elevation = 10.dp,
            shape = shape,
            ambientColor = Color(0x140F172A),
            spotColor = Color(0x140F172A)
        )
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = baseModifier,
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.5.dp, borderColor)
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content
            )
        }
    } else {
        Surface(
            modifier = baseModifier,
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.5.dp, borderColor)
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content
            )
        }
    }
}

@Composable
fun LiquidPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    brush: Brush = LiquidPrimaryBrush,
    solidColor: Color? = null
) {
    val shape = RoundedCornerShape(26.dp)
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .height(52.dp)
            .clip(shape)
            .then(
                if (solidColor != null) Modifier.background(if (enabled) solidColor else solidColor.copy(alpha = 0.45f))
                else Modifier.background(brush, alpha = if (enabled) 1f else 0.45f)
            ),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
            contentColor = Color.White,
            disabledContentColor = Color.White.copy(alpha = 0.8f)
        ),
        contentPadding = PaddingValues(horizontal = 20.dp)
    ) {
        Text(
            text = text,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun LiquidTopBar(
    title: String,
    userInitials: String,
    avatarBitmap: ImageBitmap?,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
    showLanguageToggle: Boolean = false,
    isArabic: Boolean = false,
    onLanguageToggle: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        if (showLanguageToggle && onLanguageToggle != null) {
            Surface(
                onClick = onLanguageToggle,
                shape = RoundedCornerShape(18.dp),
                color = GlassSurface,
                border = BorderStroke(1.2.dp, GlassBorder),
                modifier = Modifier.height(36.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 14.dp)
                ) {
                    Text(
                        text = if (isArabic) "EN" else "العربية",
                        color = LiquidBlue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
        }
        Surface(
            onClick = onProfileClick,
            shape = CircleShape,
            border = BorderStroke(2.dp, GlassBorder),
            modifier = Modifier
                .size(40.dp)
                .shadow(6.dp, CircleShape, ambientColor = Color(0x222563EB), spotColor = Color(0x222563EB))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LiquidPrimaryBrush),
                contentAlignment = Alignment.Center
            ) {
                if (avatarBitmap != null) {
                    Image(
                        bitmap = avatarBitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = userInitials.ifBlank { "CA" },
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun LiquidSubScreenTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable (RowScope.() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBackIos,
                contentDescription = null,
                tint = TextPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = title,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun CategoryIconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    iconSize: Dp = 20.dp,
    selected: Boolean = false
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) LiquidBlue else PrimaryAccentTint),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) Color.White else LiquidBlue,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun LiquidConfirmDeleteDialog(
    title: String,
    message: String,
    isArabic: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFAFFFFFF),
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                fontSize = 18.sp
            )
        },
        text = {
            Text(
                text = message,
                color = TextSecondary,
                fontSize = 14.sp
            )
        },
        confirmButton = {
            LiquidPrimaryButton(
                text = if (isArabic) "حذف" else "Delete",
                solidColor = ExpenseRed,
                onClick = onConfirm,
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
}

@Composable
fun LiquidTopBanner(
    message: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = true,
    durationMs: Long = 3000L
) {
    LaunchedEffect(message) {
        if (message != null) {
            delay(durationMs)
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = message != null,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        val accent = if (isError) ExpenseRed else LiquidBlue
        val border = if (isError) ExpenseBorder else GlassBorder
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(12.dp, RoundedCornerShape(20.dp), ambientColor = Color(0x240F172A), spotColor = Color(0x240F172A)),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFAFFFFFF),
            border = BorderStroke(1.5.dp, border)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = message.orEmpty(),
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

fun filterAmountInput(raw: String): String {
    val cleaned = raw.replace(",", "")
    val out = StringBuilder()
    var hasDot = false
    var decimals = 0
    for (ch in cleaned) {
        when {
            ch.isDigit() -> {
                if (hasDot) {
                    if (decimals < 2) {
                        out.append(ch)
                        decimals++
                    }
                } else if (out.length < 12) {
                    out.append(ch)
                }
            }
            ch == '.' && !hasDot -> {
                if (out.isEmpty()) out.append('0')
                out.append('.')
                hasDot = true
            }
        }
    }
    return out.toString()
}

class ThousandSeparatorVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (raw.isEmpty()) {
            return TransformedText(text, OffsetMapping.Identity)
        }
        val dotIndex = raw.indexOf('.')
        val intPart = if (dotIndex >= 0) raw.substring(0, dotIndex) else raw
        val fracPart = if (dotIndex >= 0) raw.substring(dotIndex) else ""

        val formattedInt = StringBuilder()
        val origToTrans = IntArray(raw.length + 1)
        val transToOrigList = mutableListOf<Int>()

        for (i in intPart.indices) {
            if (i > 0 && (intPart.length - i) % 3 == 0) {
                formattedInt.append(',')
                transToOrigList.add(i)
            }
            origToTrans[i] = formattedInt.length
            formattedInt.append(intPart[i])
            transToOrigList.add(i)
        }
        if (dotIndex >= 0) {
            for (j in fracPart.indices) {
                val origIdx = dotIndex + j
                origToTrans[origIdx] = formattedInt.length + j
                transToOrigList.add(origIdx)
            }
        }
        val formatted = formattedInt.toString() + fracPart
        origToTrans[raw.length] = formatted.length
        transToOrigList.add(raw.length)

        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                origToTrans[offset.coerceIn(0, raw.length)]

            override fun transformedToOriginal(offset: Int): Int =
                transToOrigList[offset.coerceIn(0, transToOrigList.lastIndex)]
        }
        return TransformedText(AnnotatedString(formatted), mapping)
    }
}

@Composable
fun LiquidCategoryPickerDialog(
    categories: List<Category>,
    selectedCategoryId: Int?,
    isArabic: Boolean,
    showAllOption: Boolean = false,
    onSelect: (Int?) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFAFFFFFF),
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = if (isArabic) "اختر الفئة" else "Select Category",
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                fontSize = 18.sp
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (showAllOption) {
                    item(key = "all_categories") {
                        val isSelected = selectedCategoryId == null
                        Surface(
                            onClick = {
                                onSelect(null)
                                onDismiss()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) PrimaryAccentTint else SurfaceSubtle,
                            border = BorderStroke(1.dp, if (isSelected) LiquidBlue else GlassBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryIconBadge(
                                    icon = Icons.Rounded.Apps,
                                    size = 36.dp,
                                    iconSize = 18.dp,
                                    selected = isSelected
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = if (isArabic) "كل الفئات" else "All Categories",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) LiquidBlue else TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = LiquidBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                items(categories, key = { it.id }) { cat ->
                    val isSelected = selectedCategoryId == cat.id
                    Surface(
                        onClick = {
                            onSelect(cat.id)
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) PrimaryAccentTint else SurfaceSubtle,
                        border = BorderStroke(1.dp, if (isSelected) LiquidBlue else GlassBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CategoryIconBadge(
                                icon = CategoryIconHelper.getVector(cat.icon),
                                size = 36.dp,
                                iconSize = 18.dp,
                                selected = isSelected
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = CategoryIconHelper.localizedCategoryName(cat.name, isArabic),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) LiquidBlue else TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = LiquidBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = if (isArabic) "إغلاق" else "Close",
                    color = LiquidBlue,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

@Composable
fun LiquidMonthYearPickerDialog(
    initialMonthKey: String,
    isArabic: Boolean,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val parts = initialMonthKey.split("-")
    val initYear = parts.getOrNull(0)?.toIntOrNull() ?: java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
    val initMonth = (parts.getOrNull(1)?.toIntOrNull() ?: (java.util.Calendar.getInstance().get(java.util.Calendar.MONTH) + 1)).coerceIn(1, 12)
    var selectedYear by remember { mutableIntStateOf(initYear) }
    val monthNames = if (isArabic) {
        listOf("يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر")
    } else {
        listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFAFFFFFF),
        shape = RoundedCornerShape(28.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = { selectedYear -= 1 }) {
                    Text("‹", fontSize = 24.sp, color = LiquidBlue, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = "\u2066$selectedYear\u2069",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                TextButton(onClick = { selectedYear += 1 }) {
                    Text("›", fontSize = 24.sp, color = LiquidBlue, fontWeight = FontWeight.Bold)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (row in 0 until 4) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (col in 0 until 3) {
                            val monthNum = row * 3 + col + 1
                            val isSelected = selectedYear == initYear && monthNum == initMonth
                            Surface(
                                onClick = {
                                    onSelect(String.format(java.util.Locale.US, "%04d-%02d", selectedYear, monthNum))
                                    onDismiss()
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) LiquidBlue else SurfaceSubtle,
                                border = if (!isSelected) BorderStroke(1.dp, GlassBorder) else null
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                ) {
                                    Text(
                                        text = monthNames[monthNum - 1],
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = if (isArabic) "إلغاء" else "Cancel",
                    color = TextSecondary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}
