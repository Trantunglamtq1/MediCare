package com.medicare.android.core.ui

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.graphics.createBitmap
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@Composable
fun QrCodeView(payload: String, modifier: Modifier = Modifier, size: Dp = 210.dp) {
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

fun renderQrBitmap(payload: String, sizePx: Int = 720): Bitmap? = runCatching {
    val hints = mapOf(EncodeHintType.MARGIN to 2)
    val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
    val width = matrix.width
    val height = matrix.height
    val pixels = IntArray(width * height)
    val dark = 0xFF14362E.toInt()
    val light = 0xFFFFFFFF.toInt()
    for (y in 0 until height) {
        val rowOffset = y * width
        for (x in 0 until width) {
            pixels[rowOffset + x] = if (matrix.get(x, y)) dark else light
        }
    }
    createBitmap(width, height).apply {
        setPixels(pixels, 0, width, 0, 0, width, height)
    }
}.getOrNull()

suspend fun saveQrBitmapToGallery(context: Context, payload: String, fileCode: String): Result<String> =
    withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = renderQrBitmap(payload) ?: error("Không thể tạo ảnh mã VietQR.")
            val safeName = fileCode.replace(Regex("[^A-Za-z0-9_-]"), "_")
            val fileName = "VietQR_${safeName}.png"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/MediCare")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Không thể lưu ảnh vào thư viện.")
                resolver.openOutputStream(uri)?.use { stream ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                        error("Không thể ghi dữ liệu ảnh PNG.")
                    }
                } ?: error("Không thể mở luồng lưu ảnh.")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Đã lưu $fileName vào Thư viện ảnh (Pictures/MediCare)."
            } else {
                val dir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.cacheDir
                val target = File(dir, fileName)
                FileOutputStream(target).use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                }
                "Đã lưu ảnh mã QR tại ${target.name}."
            }
        }
    }
