package com.example.cashatk.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.cashatk.R

@Composable
fun PipMascot(mood: Int, size: Int, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val sprite = remember {
        BitmapFactory.decodeResource(context.resources, R.drawable.pip).asImageBitmap()
    }
    val w = sprite.width / 2
    val h = sprite.height / 2
    Canvas(modifier.size(size.dp)) {
        drawImage(
            image = sprite,
            srcOffset = IntOffset(mood % 2 * w, mood / 2 * h),
            srcSize = IntSize(w, h),
            dstSize = IntSize(this.size.width.toInt(), this.size.height.toInt())
        )
    }
}
