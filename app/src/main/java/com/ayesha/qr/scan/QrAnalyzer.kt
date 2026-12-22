package com.ayesha.qr.scan

import android.os.SystemClock
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.ayesha.qr.qr.QrCodes
import com.google.zxing.PlanarYUVLuminanceSource

/**
 * Reads QR codes from camera frames (the luminance plane is all ZXing needs). Runs on its own
 * thread; [onResult] is called there, once per code, until scanning resumes.
 */
class QrAnalyzer(private val onResult: (String) -> Unit) : ImageAnalysis.Analyzer {
    private val reader = QrCodes.newReader()
    private var buffer = ByteArray(0)

    @Volatile var paused = false
        set(value) {
            // Back from the result: the same code, still in view, shouldn't pop up again at once.
            if (field && !value) ignoreUntil = SystemClock.uptimeMillis() + SAME_CODE_PAUSE_MS
            field = value
        }

    @Volatile private var last: String? = null
    @Volatile private var ignoreUntil = 0L

    override fun analyze(image: ImageProxy) {
        try {
            if (paused) return
            val plane = image.planes[0]
            val data = plane.buffer
            val size = data.remaining()
            if (buffer.size != size) buffer = ByteArray(size)
            data.get(buffer)
            val source = PlanarYUVLuminanceSource(buffer, plane.rowStride, image.height, 0, 0, image.width, image.height, false)
            val text = QrCodes.decode(reader, source) ?: return
            if (text == last && SystemClock.uptimeMillis() < ignoreUntil) return
            last = text
            paused = true
            onResult(text)
        } catch (_: Exception) {
            // A malformed frame: skip it.
        } finally {
            image.close()
        }
    }

    private companion object {
        const val SAME_CODE_PAUSE_MS = 2500L
    }
}
