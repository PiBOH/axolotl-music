package com.metrolist.desktop.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter

/** Renders [text] as a QR code using ZXing; the module path is built once per size. */
@Composable
fun QrCode(text: String, size: Dp = 180.dp) {
    val matrix: BitMatrix = remember(text) {
        runCatching {
            QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 512, 512)
        }.getOrNull()
    } ?: return

    Box(
        Modifier
            .size(size)
            .clip(MaterialTheme.shapes.medium)
            .background(Color.White)
            .drawWithCache {
                val dimension = matrix.width
                val margin = this.size.minDimension * 0.04f
                val cell = (this.size.minDimension - 2 * margin) / dimension
                val path = Path()
                for (y in 0 until dimension) {
                    for (x in 0 until dimension) {
                        if (matrix.get(x, y)) {
                            path.addRect(
                                Rect(
                                    left = margin + x * cell,
                                    top = margin + y * cell,
                                    right = margin + (x + 1) * cell + 0.5f,
                                    bottom = margin + (y + 1) * cell + 0.5f,
                                ),
                            )
                        }
                    }
                }
                onDrawBehind { drawPath(path, Color.Black) }
            },
    )
}
