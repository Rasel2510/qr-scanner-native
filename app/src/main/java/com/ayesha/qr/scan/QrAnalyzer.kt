package com.ayesha.qr.scan

import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.ZoomSuggestionOptions
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage

/**
 * ML Kit's on-device reader, QR codes only (the fewer formats, the faster). With [zoom], it zooms
 * the camera in by itself when it sees a code too small to read (dotted codes, far away).
 */
fun qrScanner(zoom: ((Float) -> Boolean)? = null) = BarcodeScanning.getClient(
    BarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
        .apply {
            if (zoom != null) {
                setZoomSuggestionOptions(ZoomSuggestionOptions.Builder { ratio -> zoom(ratio) }.setMaxSupportedZoomRatio(MAX_AUTO_ZOOM).build())
            }
        }
        .build(),
)

/** How far the automatic zoom may go: closer, and the code no longer fits in the frame. */
private const val MAX_AUTO_ZOOM = 4f

/**
 * Reads QR codes from camera frames with ML Kit: tens of milliseconds a frame even on a budget
 * phone, and it copes with angles, blur and dim light (ZXing took far longer and missed many).
 * [onResult] is called once per code, until scanning resumes.
 */
class QrAnalyzer(zoom: (Float) -> Boolean, private val onResult: (String) -> Unit) : ImageAnalysis.Analyzer {
    private val scanner = qrScanner(zoom)

    @Volatile var paused = false
        set(value) {
            // Back from the result: the same code, still in view, shouldn't pop up again at once.
            if (field && !value) ignoreUntil = SystemClock.uptimeMillis() + SAME_CODE_PAUSE_MS
            field = value
        }

    @Volatile private var last: String? = null
    @Volatile private var ignoreUntil = 0L

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(image: ImageProxy) {
        val media = image.image
        if (paused || media == null) {
            image.close()
            return
        }
        scanner.process(InputImage.fromMediaImage(media, image.imageInfo.rotationDegrees))
            .addOnSuccessListener { codes ->
                val text = codes.firstNotNullOfOrNull { it.rawValue?.takeIf(String::isNotEmpty) } ?: return@addOnSuccessListener
                if (paused || (text == last && SystemClock.uptimeMillis() < ignoreUntil)) return@addOnSuccessListener
                last = text
                paused = true
                onResult(text)
            }
            // The frame goes back to the camera only once ML Kit is done with it.
            .addOnCompleteListener { image.close() }
    }

    fun close() = scanner.close()

    private companion object {
        const val SAME_CODE_PAUSE_MS = 2500L
    }
}
