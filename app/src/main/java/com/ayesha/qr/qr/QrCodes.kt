package com.ayesha.qr.qr

import android.graphics.Bitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.LuminanceSource
import com.google.zxing.MultiFormatReader
import com.google.zxing.NotFoundException
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlin.math.max

/** QRCraft's error correction choices: how much of the code can be damaged and still read. */
enum class Correction(val label: String, val level: ErrorCorrectionLevel) {
    Low("Low 7%", ErrorCorrectionLevel.L),
    Medium("Med 15%", ErrorCorrectionLevel.M),
    High("Hi 25%", ErrorCorrectionLevel.Q),
    Max("Max 30%", ErrorCorrectionLevel.H),
}

/** QRCraft's sizes: the pixel size of the saved or shared image, and its size in the preview. */
/** [previewDp]: how big the code shows on the Create screen, so the choice is visible as you pick it. */
enum class QrSize(val label: String, val px: Int, val previewDp: Int) {
    Small("Small", 512, 130),
    Medium("Med", 768, 180),
    Large("Large", 1024, 230),
    XL("XL", 1536, 280),
}

object QrCodes {

    /** [content] as a [px]-square image, [fg] modules on [bg], with a two-module quiet zone. */
    fun encode(content: String, px: Int, fg: Int, bg: Int, correction: Correction): Bitmap? {
        if (content.isEmpty()) return null
        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.ERROR_CORRECTION to correction.level,
            EncodeHintType.MARGIN to 2,
        )
        val matrix = runCatching { QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, px, px, hints) }.getOrNull() ?: return null
        val w = matrix.width
        val h = matrix.height
        val pixels = IntArray(w * h)
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) pixels[row + x] = if (matrix[x, y]) fg else bg
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    /** A reader for one thread (ZXing's readers keep state): one per camera analyzer. */
    fun newReader(tryHarder: Boolean = false) = MultiFormatReader().apply {
        setHints(
            buildMap {
                put(DecodeHintType.POSSIBLE_FORMATS, listOf(BarcodeFormat.QR_CODE))
                if (tryHarder) put(DecodeHintType.TRY_HARDER, true)
            },
        )
    }

    /** The text of a QR code in [source], also light-on-dark ones; null if none is found. */
    fun decode(reader: MultiFormatReader, source: LuminanceSource): String? =
        tryDecode(reader, source) ?: tryDecode(reader, source.invert())

    private fun tryDecode(reader: MultiFormatReader, source: LuminanceSource): String? = try {
        reader.decodeWithState(BinaryBitmap(HybridBinarizer(source))).text
    } catch (_: NotFoundException) {
        null
    } catch (_: Exception) {
        null
    } finally {
        reader.reset()
    }

    /** A QR code in a picture (scan from gallery). Large pictures are scaled down first. */
    fun decode(bitmap: Bitmap): String? {
        val scale = 1600f / max(bitmap.width, bitmap.height)
        val bmp = if (scale < 1f) Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt(), (bitmap.height * scale).toInt(), true) else bitmap
        val pixels = IntArray(bmp.width * bmp.height)
        bmp.getPixels(pixels, 0, bmp.width, 0, 0, bmp.width, bmp.height)
        return decode(newReader(tryHarder = true), RGBLuminanceSource(bmp.width, bmp.height, pixels))
    }
}
