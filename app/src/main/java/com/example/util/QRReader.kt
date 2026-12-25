package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.Image
import android.net.Uri
import androidx.camera.core.ImageProxy
import androidx.exifinterface.media.ExifInterface
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.LuminanceSource
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.Result
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.multi.GenericMultipleBarcodeReader
import kotlin.math.max
import kotlin.math.min

data class ScanPoint(val x: Float, val y: Float)

data class ScanResultData(
    val content: String,
    val format: String,
    val boundingPoints: List<ScanPoint> = emptyList(),
    val frameWidth: Int = 0,
    val frameHeight: Int = 0
)

sealed class ImageDecodeOutcome {
    data class Success(val results: List<ScanResultData>) : ImageDecodeOutcome()
    data object NoCodeFound : ImageDecodeOutcome()
    data object UnreadableFile : ImageDecodeOutcome()
}

object QRReader {

    val SUPPORTED_FORMATS: List<BarcodeFormat> = listOf(
        BarcodeFormat.QR_CODE,
        BarcodeFormat.EAN_13,
        BarcodeFormat.EAN_8,
        BarcodeFormat.UPC_A,
        BarcodeFormat.UPC_E,
        BarcodeFormat.CODE_39,
        BarcodeFormat.CODE_93,
        BarcodeFormat.CODE_128,
        BarcodeFormat.ITF,
        BarcodeFormat.CODABAR,
        BarcodeFormat.DATA_MATRIX,
        BarcodeFormat.PDF_417,
        BarcodeFormat.AZTEC
    )

    private fun getNewReader(): MultiFormatReader {
        return MultiFormatReader().apply {
            val hints = HashMap<DecodeHintType, Any>()
            hints[DecodeHintType.POSSIBLE_FORMATS] = SUPPORTED_FORMATS
            hints[DecodeHintType.TRY_HARDER] = true
            hints[DecodeHintType.ALSO_INVERTED] = true
            setHints(hints)
        }
    }

    private fun Result.toScanResultData(width: Int, height: Int): ScanResultData {
        val pts = resultPoints?.mapNotNull { pt ->
            if (pt != null) ScanPoint(pt.x, pt.y) else null
        }.orEmpty()
        return ScanResultData(
            content = text,
            format = barcodeFormat.name,
            boundingPoints = pts,
            frameWidth = width,
            frameHeight = height
        )
    }

    /**
     * Reads an image URI, resolves EXIF orientation, and attempts single & multi-code detection.
     */
    fun decodeMultipleFromUri(context: Context, uri: Uri): ImageDecodeOutcome {
        return try {
            var orientation = ExifInterface.ORIENTATION_NORMAL
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: return ImageDecodeOutcome.UnreadableFile

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: return ImageDecodeOutcome.UnreadableFile

            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return ImageDecodeOutcome.UnreadableFile
            }

            val maxDim = 1600
            var inSampleSize = 1
            val largestDim = max(bounds.outWidth, bounds.outHeight)
            while (largestDim / inSampleSize > maxDim) {
                inSampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return ImageDecodeOutcome.UnreadableFile

            val rotatedBitmap = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> rotateBitmap(bitmap, 90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> rotateBitmap(bitmap, 180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> rotateBitmap(bitmap, 270f)
                else -> null
            }

            val working = rotatedBitmap ?: bitmap
            val results = decodeMultipleFromBitmap(working)

            if (rotatedBitmap != null && rotatedBitmap != bitmap) {
                rotatedBitmap.recycle()
            }
            bitmap.recycle()

            if (results.isEmpty()) ImageDecodeOutcome.NoCodeFound else ImageDecodeOutcome.Success(results)
        } catch (e: SecurityException) {
            ImageDecodeOutcome.UnreadableFile
        } catch (e: Exception) {
            e.printStackTrace()
            ImageDecodeOutcome.UnreadableFile
        }
    }

    /**
     * Backward-compatible single-result URI decoder.
     */
    fun decodeBitmapWithRotation(context: Context, uri: Uri): ScanResultData? {
        return when (val outcome = decodeMultipleFromUri(context, uri)) {
            is ImageDecodeOutcome.Success -> outcome.results.firstOrNull()
            else -> null
        }
    }

    /**
     * Detects one or multiple QR/barcodes from a Bitmap (screenshots, multi-label photos, etc.).
     */
    fun decodeMultipleFromBitmap(bitmap: Bitmap): List<ScanResultData> {
        val found = LinkedHashMap<String, ScanResultData>()

        fun addResults(list: List<ScanResultData>) {
            for (item in list) {
                val key = "${item.format}::${item.content}"
                if (!found.containsKey(key)) {
                    found[key] = item
                }
            }
        }

        // 1. Direct multi-barcode pass at full working resolution
        addResults(decodeMultiWithBinarizers(bitmap))

        // 2. Inverted color pass for light-on-dark codes
        if (found.isEmpty()) {
            invertBitmapColors(bitmap)?.let { inverted ->
                addResults(decodeMultiWithBinarizers(inverted))
                inverted.recycle()
            }
        }

        // 3. Also scan quadrants for screenshots containing multiple distant codes
        if (bitmap.width >= 500 && bitmap.height >= 500) {
            val regions = listOf(
                Triple(0, 0, bitmap.width / 2),
                Triple(bitmap.width / 2, 0, bitmap.width - bitmap.width / 2),
                Triple(0, bitmap.height / 2, bitmap.width / 2),
                Triple(bitmap.width / 2, bitmap.height / 2, bitmap.width - bitmap.width / 2)
            )
            regions.forEachIndexed { idx, (x, _, w) ->
                val y = if (idx < 2) 0 else bitmap.height / 2
                val h = if (idx < 2) bitmap.height / 2 else bitmap.height - bitmap.height / 2
                if (w > 80 && h > 80) {
                    try {
                        val crop = Bitmap.createBitmap(bitmap, x, y, w, h)
                        addResults(decodeMultiWithBinarizers(crop))
                        crop.recycle()
                    } catch (_: Exception) {
                    }
                }
            }
        }

        if (found.isNotEmpty()) {
            return found.values.toList()
        }

        // 4. Fallback scaled/rotated single-code passes for small, blurry, or tilted codes
        decodeBitmap(bitmap)?.let { addResults(listOf(it)) }
        return found.values.toList()
    }

    /**
     * Decodes a single code from a Bitmap with scale, rotation, and inversion fallbacks.
     */
    fun decodeBitmap(bitmap: Bitmap): ScanResultData? {
        decodeSingleWithBinarizers(bitmap)?.let { return it }

        invertBitmapColors(bitmap)?.let { invertedOriginal ->
            val res = decodeSingleWithBinarizers(invertedOriginal)
            invertedOriginal.recycle()
            if (res != null) return res
        }

        val scaled1024 = resizeBitmap(bitmap, 1024)
        if (scaled1024 != null) {
            decodeSingleWithBinarizers(scaled1024)?.let {
                scaled1024.recycle()
                return it
            }

            invertBitmapColors(scaled1024)?.let { inv1024 ->
                val res = decodeSingleWithBinarizers(inv1024)
                inv1024.recycle()
                if (res != null) {
                    scaled1024.recycle()
                    return res
                }
            }

            for (angle in listOf(90f, 180f, 270f)) {
                val rotated = rotateBitmap(scaled1024, angle)
                if (rotated != null) {
                    decodeSingleWithBinarizers(rotated)?.let {
                        rotated.recycle()
                        scaled1024.recycle()
                        return it
                    }
                    rotated.recycle()
                }
            }
            scaled1024.recycle()
        }

        val scaled600 = resizeBitmap(bitmap, 600)
        if (scaled600 != null) {
            val res = decodeSingleWithBinarizers(scaled600)
            scaled600.recycle()
            if (res != null) return res
        }

        return null
    }

    private fun decodeMultiWithBinarizers(bitmap: Bitmap): List<ScanResultData> {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val source = RGBLuminanceSource(width, height, pixels)
        val results = mutableListOf<ScanResultData>()
        val hints = HashMap<DecodeHintType, Any>().apply {
            put(DecodeHintType.POSSIBLE_FORMATS, SUPPORTED_FORMATS)
            put(DecodeHintType.TRY_HARDER, true)
            put(DecodeHintType.ALSO_INVERTED, true)
        }

        val reader = getNewReader()
        val multiReader = GenericMultipleBarcodeReader(reader)
        try {
            val decoded = multiReader.decodeMultiple(BinaryBitmap(HybridBinarizer(source)), hints)
            decoded?.forEach { results.add(it.toScanResultData(width, height)) }
        } catch (_: Exception) {
        } finally {
            reader.reset()
        }

        if (results.isEmpty()) {
            try {
                val decoded = multiReader.decodeMultiple(BinaryBitmap(GlobalHistogramBinarizer(source)), hints)
                decoded?.forEach { results.add(it.toScanResultData(width, height)) }
            } catch (_: Exception) {
            } finally {
                reader.reset()
            }
        }
        return results
    }

    private fun decodeSingleWithBinarizers(bitmap: Bitmap): ScanResultData? {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val source = RGBLuminanceSource(width, height, pixels)
        return decodeLuminanceSource(source, width, height)
    }

    private fun decodeLuminanceSource(
        source: LuminanceSource,
        width: Int,
        height: Int
    ): ScanResultData? {
        val localReader = getNewReader()
        try {
            val result = localReader.decodeWithState(BinaryBitmap(HybridBinarizer(source)))
            return result.toScanResultData(width, height)
        } catch (_: Exception) {
        } finally {
            localReader.reset()
        }

        try {
            val result = localReader.decodeWithState(BinaryBitmap(GlobalHistogramBinarizer(source)))
            return result.toScanResultData(width, height)
        } catch (_: Exception) {
        } finally {
            localReader.reset()
        }

        return null
    }

    /**
     * Decodes a code in real-time from a CameraX ImageProxy with low-light & inverted fallbacks.
     */
    fun decodeImageProxy(imageProxy: ImageProxy, frameCounter: Long = 0L): ScanResultData? {
        val image = imageProxy.image ?: return null
        return try {
            val width = imageProxy.width
            val height = imageProxy.height
            val rotation = imageProxy.imageInfo.rotationDegrees

            val coherentY = getCoherentYData(image, width, height)

            var finalWidth = width
            var finalHeight = height
            var finalBytes = coherentY

            when (rotation) {
                90 -> {
                    finalBytes = rotateYUV90(coherentY, width, height)
                    finalWidth = height
                    finalHeight = width
                }
                180 -> {
                    finalBytes = rotateYUV180(coherentY)
                }
                270 -> {
                    finalBytes = rotateYUV270(coherentY, width, height)
                    finalWidth = height
                    finalHeight = width
                }
            }

            val rotatedSource = PlanarYUVLuminanceSource(
                finalBytes, finalWidth, finalHeight,
                0, 0, finalWidth, finalHeight,
                false
            )
            decodeLuminanceSource(rotatedSource, finalWidth, finalHeight)?.let { return it }

            // Every 3rd frame try inverted luminance for light-on-dark codes (menus/screens)
            if (frameCounter % 3L == 0L) {
                decodeLuminanceSource(rotatedSource.invert(), finalWidth, finalHeight)?.let { return it }
            }

            // Try centered cropped zone for small/distant codes
            if (frameCounter % 2L == 1L && finalWidth > 200 && finalHeight > 200) {
                val cropW = (finalWidth * 0.6f).toInt()
                val cropH = (finalHeight * 0.6f).toInt()
                val cropX = (finalWidth - cropW) / 2
                val cropY = (finalHeight - cropH) / 2
                val centerSource = PlanarYUVLuminanceSource(
                    finalBytes, finalWidth, finalHeight,
                    cropX, cropY, cropW, cropH,
                    false
                )
                decodeLuminanceSource(centerSource, finalWidth, finalHeight)?.let { res ->
                    val shiftedPts = res.boundingPoints.map { ScanPoint(it.x + cropX, it.y + cropY) }
                    return res.copy(boundingPoints = shiftedPts)
                }
            }

            // Unrotated fallback if sensor rotation didn't align with barcode orientation
            if (rotation != 0) {
                val rawSource = PlanarYUVLuminanceSource(
                    coherentY, width, height,
                    0, 0, width, height,
                    false
                )
                decodeLuminanceSource(rawSource, width, height)?.let { return it }
            }

            null
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun resizeBitmap(src: Bitmap, maxDimension: Int): Bitmap? {
        if (src.width <= maxDimension && src.height <= maxDimension) {
            return src.copy(src.config ?: Bitmap.Config.ARGB_8888, true)
        }
        val scale = maxDimension.toFloat() / max(src.width, src.height)
        val newWidth = (src.width * scale).toInt().coerceAtLeast(1)
        val newHeight = (src.height * scale).toInt().coerceAtLeast(1)
        return try {
            Bitmap.createScaledBitmap(src, newWidth, newHeight, true)
        } catch (_: Exception) {
            null
        }
    }

    private fun rotateBitmap(source: Bitmap, angle: Float): Bitmap? {
        return try {
            val matrix = Matrix().apply { postRotate(angle) }
            Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        } catch (_: Exception) {
            null
        }
    }

    private fun invertBitmapColors(src: Bitmap): Bitmap? {
        return try {
            val width = src.width
            val height = src.height
            val pixels = IntArray(width * height)
            src.getPixels(pixels, 0, width, 0, 0, width, height)
            for (i in pixels.indices) {
                val p = pixels[i]
                val a = p and 0xFF000000.toInt()
                val r = 255 - ((p shr 16) and 0xFF)
                val g = 255 - ((p shr 8) and 0xFF)
                val b = 255 - (p and 0xFF)
                pixels[i] = a or (r shl 16) or (g shl 8) or b
            }
            val inverted = Bitmap.createBitmap(width, height, src.config ?: Bitmap.Config.ARGB_8888)
            inverted.setPixels(pixels, 0, width, 0, 0, width, height)
            inverted
        } catch (_: Exception) {
            null
        }
    }

    private fun getCoherentYData(image: Image, width: Int, height: Int): ByteArray {
        val plane = image.planes[0]
        val buffer = plane.buffer
        val rowStride = plane.rowStride
        val bytes = ByteArray(width * height)

        val oldPosition = buffer.position()
        buffer.rewind()

        if (rowStride == width) {
            buffer.get(bytes)
        } else {
            val rowBytes = ByteArray(rowStride)
            for (row in 0 until height) {
                val length = min(rowStride, buffer.remaining())
                if (length > 0) {
                    buffer.get(rowBytes, 0, length)
                    val copyLen = min(width, length)
                    System.arraycopy(rowBytes, 0, bytes, row * width, copyLen)
                }
            }
        }

        buffer.position(oldPosition)
        return bytes
    }

    private fun rotateYUV90(data: ByteArray, imageWidth: Int, imageHeight: Int): ByteArray {
        val yuv = ByteArray(data.size)
        var i = 0
        for (x in 0 until imageWidth) {
            for (y in imageHeight - 1 downTo 0) {
                yuv[i++] = data[y * imageWidth + x]
            }
        }
        return yuv
    }

    private fun rotateYUV180(data: ByteArray): ByteArray {
        val yuv = ByteArray(data.size)
        val total = data.size
        for (i in 0 until total) {
            yuv[total - 1 - i] = data[i]
        }
        return yuv
    }

    private fun rotateYUV270(data: ByteArray, imageWidth: Int, imageHeight: Int): ByteArray {
        val yuv = ByteArray(data.size)
        var i = 0
        for (x in imageWidth - 1 downTo 0) {
            for (y in 0 until imageHeight) {
                yuv[i++] = data[y * imageWidth + x]
            }
        }
        return yuv
    }
}
