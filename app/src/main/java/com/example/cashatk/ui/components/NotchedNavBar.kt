package com.example.cashatk.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cashatk.ui.theme.GlassBorder
import com.example.cashatk.ui.theme.GlassSurfaceStrong
import com.example.cashatk.ui.theme.LiquidBlue
import com.example.cashatk.ui.theme.LiquidPrimaryBrush
import com.example.cashatk.ui.theme.TextSecondary

data class NavTabItem(
    val index: Int,
    val labelEn: String,
    val labelAr: String,
    val icon: ImageVector
)

val CashatkNavTabs = listOf(
    NavTabItem(0, "Home", "الرئيسية", Icons.Rounded.Home),
    NavTabItem(1, "Txns", "المعاملات", Icons.AutoMirrored.Rounded.ReceiptLong),
    NavTabItem(2, "Analytics", "التحليل", Icons.Rounded.BarChart),
    NavTabItem(3, "Planning", "التخطيط", Icons.Rounded.Flag)
)

@Composable
fun NotchedLiquidNavBar(
    selectedTab: Int,
    isArabic: Boolean,
    addMenuOpen: Boolean,
    onSelectTab: (Int) -> Unit,
    onCenterAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fabRotation by animateFloatAsState(
        targetValue = if (addMenuOpen) 45f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "fabRotation"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .height(92.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val corner = h / 2f
                val centerX = w / 2f
                val notchRadius = 46.dp.toPx()
                val notchDepth = 38.dp.toPx()

                val path = Path().apply {
                    moveTo(corner, 0f)
                    lineTo(centerX - notchRadius - 12.dp.toPx(), 0f)
                    cubicTo(
                        centerX - notchRadius + 4.dp.toPx(), 0f,
                        centerX - notchRadius + 10.dp.toPx(), notchDepth,
                        centerX, notchDepth
                    )
                    cubicTo(
                        centerX + notchRadius - 10.dp.toPx(), notchDepth,
                        centerX + notchRadius - 4.dp.toPx(), 0f,
                        centerX + notchRadius + 12.dp.toPx(), 0f
                    )
                    lineTo(w - corner, 0f)
                    cubicTo(w, 0f, w, h, w - corner, h)
                    lineTo(corner, h)
                    cubicTo(0f, h, 0f, 0f, corner, 0f)
                    close()
                }
                drawPath(path = path, color = GlassSurfaceStrong)
                drawPath(path = path, color = GlassBorder, style = Stroke(width = 1.5.dp.toPx()))
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NavTabButton(
                    item = CashatkNavTabs[0],
                    selected = selectedTab == 0,
                    isArabic = isArabic,
                    onClick = { onSelectTab(0) },
                    modifier = Modifier.weight(1f)
                )
                NavTabButton(
                    item = CashatkNavTabs[1],
                    selected = selectedTab == 1,
                    isArabic = isArabic,
                    onClick = { onSelectTab(1) },
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(86.dp))
                NavTabButton(
                    item = CashatkNavTabs[2],
                    selected = selectedTab == 2,
                    isArabic = isArabic,
                    onClick = { onSelectTab(2) },
                    modifier = Modifier.weight(1f)
                )
                NavTabButton(
                    item = CashatkNavTabs[3],
                    selected = selectedTab == 3,
                    isArabic = isArabic,
                    onClick = { onSelectTab(3) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-4).dp)
                .size(56.dp)
                .shadow(
                    elevation = 14.dp,
                    shape = CircleShape,
                    ambientColor = Color(0x552563EB),
                    spotColor = Color(0x552563EB)
                )
                .clip(CircleShape)
                .background(LiquidPrimaryBrush)
                .clickable(onClick = onCenterAddClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier
                    .size(28.dp)
                    .rotate(fabRotation)
            )
        }
    }
}

@Composable
private fun NavTabButton(
    item: NavTabItem,
    selected: Boolean,
    isArabic: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint by animateColorAsState(
        targetValue = if (selected) LiquidBlue else TextSecondary,
        label = "navTint"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "navScale"
    )
    Column(
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = item.icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .size(26.dp)
                .scale(scale)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = if (isArabic) item.labelAr else item.labelEn,
            color = tint,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}
