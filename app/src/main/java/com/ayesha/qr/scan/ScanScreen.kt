package com.ayesha.qr.scan

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.NoPhotography
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ayesha.qr.data.Actions
import com.ayesha.qr.data.HistoryRepository
import com.ayesha.qr.data.ScanView
import com.ayesha.qr.qr.QrCodes
import com.ayesha.qr.ui.Shown
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors
import kotlin.math.max

/** Camera scanning, plus "scan from a picture" for codes saved in the gallery. */
@Composable
fun ScanScreen(history: HistoryRepository, scanning: Boolean, onResult: (Shown) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var granted by remember { mutableStateOf(hasCamera(context)) }
    var asked by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it
        asked = true
    }
    LaunchedEffect(Unit) { if (!granted) permission.launch(Manifest.permission.CAMERA) }
    // Granted in the system settings meanwhile: the app isn't restarted for that, so look again.
    LifecycleResumeEffect(Unit) {
        granted = hasCamera(context)
        onPauseOrDispose { }
    }

    fun found(text: String) {
        tick(context)
        scope.launch { history.record(text, scanned = true) }
        onResult(Shown(text))
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val text = withContext(Dispatchers.Default) { loadPicture(context, uri)?.let(QrCodes::decode) }
            if (text == null) Actions.toast(context, "No QR code found in this picture") else found(text)
        }
    }
    var torch by remember { mutableStateOf(false) }
    var view by remember { mutableStateOf(ScanView.load(context)) }

    // Cutout only: a solid screen in the app's own colours, the camera visible only in the square.
    // Full camera (or no camera yet): dark, with white controls.
    // Without the camera too: the same cutout screen, the message inside the square.
    val solid = !granted || view == ScanView.Cutout
    val ground = if (solid) MaterialTheme.colorScheme.background else Color.Black
    val ink = if (solid) MaterialTheme.colorScheme.onBackground else Color.White

    Box(Modifier.fillMaxSize().background(ground)) {
        if (granted) {
            CameraPreview(paused = !scanning, torch = torch, onCode = ::found)
            ScanFrame(cover = if (solid) ground else Color.Black.copy(alpha = 0.5f), corners = if (solid) MaterialTheme.colorScheme.primary else Color.White)
            // One quiet icon: switches between the cutout and the full camera (it shows the other
            // one), remembered. Nothing else on the screen but the frame and the two buttons below.
            val next = if (view == ScanView.Cutout) ScanView.Full else ScanView.Cutout
            IconButton(
                onClick = {
                    view = next
                    ScanView.save(context, next)
                },
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 12.dp, end = 12.dp),
            ) {
                Icon(
                    if (next == ScanView.Full) Icons.Rounded.Fullscreen else Icons.Rounded.CropFree,
                    if (next == ScanView.Full) "Show the full camera" else "Show only the scan square",
                    tint = ink.copy(alpha = 0.7f),
                )
            }
        } else {
            ScanFrame(cover = ground, corners = MaterialTheme.colorScheme.primary)
            NoCamera(
                askedBefore = asked && !((context as? Activity)?.let { ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.CAMERA) } ?: false),
                onAllow = {
                    val activity = context as? Activity
                    val canAskAgain = activity != null && ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
                    if (asked && !canAskAgain) {
                        // Denied for good: only the system settings can grant it now.
                        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)))
                    } else {
                        permission.launch(Manifest.permission.CAMERA)
                    }
                },
            )
        }
        Row(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            RoundButton(Icons.Rounded.Image, "Scan from a picture", ink = ink) {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
            if (granted) {
                RoundButton(if (torch) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff, if (torch) "Turn torch off" else "Turn torch on", on = torch, ink = ink) {
                    torch = !torch
                }
            }
        }
    }
}

@Composable
private fun CameraPreview(paused: Boolean, torch: Boolean, onCode: (String) -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val latestOnCode by rememberUpdatedState(onCode)
    val previewView = remember { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }
    val analyzer = remember {
        QrAnalyzer { text -> ContextCompat.getMainExecutor(context).execute { latestOnCode(text) } }
    }
    var camera by remember { mutableStateOf<Camera?>(null) }

    LaunchedEffect(paused) { analyzer.paused = paused }

    DisposableEffect(owner) {
        val executor = Executors.newSingleThreadExecutor()
        val future = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null
        // CameraX starts asynchronously: if the tab is left before it's ready, don't bind it afterwards
        // (the camera would stay on in the other tabs, its analyzer on a stopped thread).
        var disposed = false
        future.addListener({
            if (disposed) return@addListener
            val p = runCatching { future.get() }.getOrNull() ?: return@addListener
            provider = p
            val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also { it.setAnalyzer(executor, analyzer) }
            runCatching {
                p.unbindAll()
                camera = p.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
            }
        }, ContextCompat.getMainExecutor(context))
        onDispose {
            disposed = true
            provider?.unbindAll()
            camera = null
            executor.shutdown()
        }
    }
    LaunchedEffect(torch, camera) {
        camera?.let { if (it.cameraInfo.hasFlashUnit()) it.cameraControl.enableTorch(torch) }
    }

    AndroidView({ previewView }, Modifier.fillMaxSize())
}

/** [cover] around a clear square where the code goes (solid, or a dim over the camera), with soft corner marks. */
@Composable
private fun ScanFrame(cover: Color, corners: Color) {
    Canvas(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
        val side = minOf(size.width, size.height) * 0.68f
        val topLeft = Offset((size.width - side) / 2, (size.height - side) / 2 - size.height * 0.04f)
        val r = 24.dp.toPx()
        drawRect(cover)
        drawRoundRect(Color.Transparent, topLeft, Size(side, side), CornerRadius(r), blendMode = BlendMode.Clear)

        val len = side * 0.16f
        val stroke = Stroke(4.dp.toPx(), cap = StrokeCap.Round)
        val l = topLeft.x
        val t = topLeft.y
        val rgt = l + side
        val btm = t + side
        val cornerMarks = Path().apply {
            moveTo(l, t + len); lineTo(l, t + r); quadraticTo(l, t, l + r, t); lineTo(l + len, t)
            moveTo(rgt - len, t); lineTo(rgt - r, t); quadraticTo(rgt, t, rgt, t + r); lineTo(rgt, t + len)
            moveTo(rgt, btm - len); lineTo(rgt, btm - r); quadraticTo(rgt, btm, rgt - r, btm); lineTo(rgt - len, btm)
            moveTo(l + len, btm); lineTo(l + r, btm); quadraticTo(l, btm, l, btm - r); lineTo(l, btm - len)
        }
        drawPath(cornerMarks, corners, style = stroke)
    }
}

@Composable
private fun RoundButton(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, on: Boolean = false, ink: Color = Color.White, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(56.dp),
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = if (on) ink else ink.copy(alpha = 0.12f),
            contentColor = if (on) (if (ink.luminance() > 0.5f) Color.Black else Color.White) else ink,
        ),
    ) {
        Icon(icon, description, Modifier.size(24.dp))
    }
}

@Composable
private fun NoCamera(askedBefore: Boolean, onAllow: () -> Unit) {
    // Exactly where ScanFrame leaves its clear square, so the screen looks the same as when scanning.
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val side = minOf(maxWidth, maxHeight) * 0.68f
        Column(
            Modifier
                .align(Alignment.Center)
                .offset(y = -maxHeight * 0.04f)
                .size(side)
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Rounded.NoPhotography, null, Modifier.size(32.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            Text("Camera access needed", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            Text(
                if (askedBefore) "Allow it in settings, or scan a picture." else "Or scan a picture below.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(14.dp))
            Button(onClick = onAllow, contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)) {
                Text(if (askedBefore) "Open settings" else "Allow camera")
            }
        }
    }
}

private fun hasCamera(context: Context) =
    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

/** A short buzz when a code is read. */
private fun tick(context: Context) {
    @Suppress("DEPRECATION")
    val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
    if (v.hasVibrator()) runCatching { v.vibrate(VibrationEffect.createOneShot(30, VibrationEffect.DEFAULT_AMPLITUDE)) }
}

/** A gallery picture, decoded in software (ZXing reads its pixels) and at most 1600 px on a side. */
private fun loadPicture(context: Context, uri: Uri): Bitmap? = runCatching {
    if (Build.VERSION.SDK_INT >= 28) {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val scale = 1600f / max(info.size.width, info.size.height)
            if (scale < 1f) decoder.setTargetSize((info.size.width * scale).toInt(), (info.size.height * scale).toInt())
        }
    } else {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 1600) sample *= 2
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
    }
}.getOrNull()
