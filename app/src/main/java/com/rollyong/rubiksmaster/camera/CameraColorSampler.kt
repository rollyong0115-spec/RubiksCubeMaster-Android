package com.rollyong.rubiksmaster.camera

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import com.rollyong.rubiksmaster.core.StickerColor
import java.io.File
import kotlin.math.max
import kotlin.math.min

object CameraColorSampler {
    fun readFace(file: File): List<StickerColor> {
        val source = BitmapFactory.decodeFile(file.absolutePath)
            ?: error("The camera image could not be opened. Please capture the face again.")
        val rotation = ExifInterface(file).rotationDegrees
        val bitmap = if (rotation == 0) source else {
            val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
            Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true).also {
                if (it !== source) source.recycle()
            }
        }

        try {
            val side = (min(bitmap.width, bitmap.height) * 0.84f).toInt().coerceAtLeast(9)
            val left = (bitmap.width - side) / 2
            val top = (bitmap.height - side) / 2
            val result = ArrayList<StickerColor>(9)
            for (row in 0..2) {
                for (column in 0..2) {
                    val cellLeft = left + column * side / 3
                    val cellTop = top + row * side / 3
                    val cellSize = side / 3
                    val patch = max(2, cellSize / 8)
                    val centerX = cellLeft + cellSize / 2
                    val centerY = cellTop + cellSize / 2
                    var red = 0L
                    var green = 0L
                    var blue = 0L
                    var samples = 0
                    for (y in (centerY - patch).coerceAtLeast(0)..(centerY + patch).coerceAtMost(bitmap.height - 1)) {
                        for (x in (centerX - patch).coerceAtLeast(0)..(centerX + patch).coerceAtMost(bitmap.width - 1)) {
                            val pixel = bitmap.getPixel(x, y)
                            red += android.graphics.Color.red(pixel)
                            green += android.graphics.Color.green(pixel)
                            blue += android.graphics.Color.blue(pixel)
                            samples++
                        }
                    }
                    result += StickerColor.fromRgb(
                        (red / samples).toInt(),
                        (green / samples).toInt(),
                        (blue / samples).toInt()
                    )
                }
            }
            return result
        } finally {
            bitmap.recycle()
        }
    }
}
