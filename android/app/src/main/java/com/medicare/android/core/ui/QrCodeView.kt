package com.medicare.android.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.medicare.android.core.designsystem.MedicareColors

@Composable
fun QrCodeView(payload: String, size: Dp = 210.dp, modifier: Modifier = Modifier) {
    val matrix = remember(payload) {
        runCatching {
            val hints = mapOf(EncodeHintType.MARGIN to 1)
            QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, 0, 0, hints)
        }.getOrNull()
    }

    Box(
        modifier = modifier
            .size(size)
            .background(Color.White, RoundedCornerShape(16.dp))
            .border(1.dp, MedicareColors.Line, RoundedCornerShape(16.dp))
            .padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (matrix == null) {
            Text("Không thể hiển thị mã QR", color = MedicareColors.Muted)
        } else {
            Canvas(Modifier.size(size - 24.dp)) {
                val width = matrix.width
                val height = matrix.height
                val cellW = this.size.width / width
                val cellH = this.size.height / height
                for (y in 0 until height) {
                    for (x in 0 until width) {
                        if (matrix.get(x, y)) {
                            drawRect(
                                color = Color(0xFF14362E),
                                topLeft = Offset(x * cellW, y * cellH),
                                size = Size(cellW + 0.5f, cellH + 0.5f),
                            )
                        }
                    }
                }
            }
        }
    }
}
