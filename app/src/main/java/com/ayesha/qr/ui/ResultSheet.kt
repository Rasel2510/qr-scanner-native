package com.ayesha.qr.ui

import android.app.Activity
import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ayesha.qr.data.Actions
import com.ayesha.qr.data.QrFormats
import com.ayesha.qr.data.QrType
import com.ayesha.qr.data.WifiConnect
import com.ayesha.qr.data.WifiInfo
import com.ayesha.qr.qr.Correction
import com.ayesha.qr.qr.QrCodes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A code to show: its text, and for a created one the colours it was made with. */
data class Shown(val content: String, val fg: Int? = null, val bg: Int? = null, val created: Boolean = false)

fun QrType.icon(): ImageVector = when (this) {
    QrType.Url -> Icons.Rounded.Link
    QrType.Text -> Icons.Rounded.Notes
    QrType.Email -> Icons.Rounded.Mail
    QrType.Phone -> Icons.Rounded.Call
    QrType.Wifi -> Icons.Rounded.Wifi
}

@Composable
fun TypeBadge(type: QrType, size: Int = 40) {
    Box(
        Modifier.size(size.dp).background(type.colors().container, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(type.icon(), null, Modifier.size((size * 0.5f).dp), tint = type.colors().content)
    }
}

/** What was scanned (or opened from the history), with the action that fits it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultSheet(shown: Shown, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val content = shown.content
    val type = remember(content) { QrType.detect(content) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TypeBadge(type)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(type.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(QrFormats.title(content, type), style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }

            // A created code shows itself again, in its own colours.
            var image: Bitmap? = null
            if (shown.created) {
                val qr by produceState<Bitmap?>(null, content) {
                    value = withContext(Dispatchers.Default) {
                        QrCodes.encode(content, 720, shown.fg ?: 0xFF111113.toInt(), shown.bg ?: 0xFFFFFFFF.toInt(), Correction.Medium)
                    }
                }
                image = qr
                Spacer(Modifier.height(20.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Surface(shape = RoundedCornerShape(20.dp), tonalElevation = 0.dp, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Box(Modifier.padding(16.dp).size(200.dp)) {
                            qr?.let { Image(it.asImageBitmap(), "QR code", Modifier.fillMaxWidth()) }
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            val wifi = remember(content) { QrFormats.parseWifi(content) }
            if (type == QrType.Wifi && wifi != null) {
                WifiDetails(wifi)
                Spacer(Modifier.height(20.dp))
                val addNetwork = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
                    // Saved: Android connects by itself. Some phones (vivo, Oppo…) close this screen
                    // without showing it, or refuse the network: then join another way.
                    val saved = r.resultCode == Activity.RESULT_OK && WifiConnect.savedIn(r.data)
                    if (saved) {
                        Actions.toast(context, "Connecting to \"${wifi.ssid}\"…")
                    } else {
                        Actions.toast(context, WifiConnect.afterDialog(context, wifi).text)
                    }
                }
                val join = {
                    val intent = if (Build.VERSION.SDK_INT >= 30) WifiConnect.addNetworkIntent(wifi) else null
                    val result = when {
                        intent != null -> runCatching { addNetwork.launch(intent) }
                            .fold({ WifiConnect.Result.Handed }, { WifiConnect.fallback(context, wifi) })
                        Build.VERSION.SDK_INT >= 30 -> WifiConnect.fallback(context, wifi)
                        else -> WifiConnect.connect(context, wifi)
                    }
                    if (result is WifiConnect.Result.Message) Actions.toast(context, result.text)
                }
                // Android 10+ won't let apps turn Wi-Fi on: with it off, open the Wi-Fi panel and
                // carry on joining once the user is back with Wi-Fi on.
                var waitingForWifi by remember { mutableStateOf(false) }
                LifecycleResumeEffect(waitingForWifi) {
                    if (waitingForWifi && WifiConnect.isOn(context)) {
                        waitingForWifi = false
                        join()
                    }
                    onPauseOrDispose { }
                }
                Button(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= 29 && !WifiConnect.isOn(context)) {
                            waitingForWifi = true
                            WifiConnect.openWifiPanel(context)
                            Actions.toast(context, "Turn on Wi-Fi to join \"${wifi.ssid}\"")
                        } else {
                            join()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Icon(Icons.Rounded.Wifi, null, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Connect to Wi-Fi")
                }
                if (!wifi.isOpen) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = { Actions.copy(context, wifi.password, "Wi-Fi password") }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Icon(Icons.Rounded.ContentCopy, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Copy password")
                    }
                }
            } else {
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                    SelectionContainer {
                        Text(content, Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium, maxLines = 12, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(Modifier.height(20.dp))
                val (label, icon) = when (type) {
                    QrType.Url -> "Open link" to Icons.Rounded.OpenInNew
                    QrType.Email -> "Send email" to Icons.Rounded.Mail
                    QrType.Phone -> "Call" to Icons.Rounded.Call
                    else -> "Search the web" to Icons.Rounded.Search
                }
                Button(onClick = { Actions.openContent(context, content) }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Icon(icon, null, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(label)
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { Actions.copy(context, content) }, modifier = Modifier.weight(1f).height(48.dp)) {
                    Icon(Icons.Rounded.ContentCopy, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Copy")
                }
                OutlinedButton(
                    onClick = {
                        val img = image
                        if (img != null) scope.launch { Actions.shareImage(context, img) } else Actions.shareText(context, content)
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Rounded.Share, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Share")
                }
            }
        }
    }
}

@Composable
private fun WifiDetails(wifi: WifiInfo) {
    var showPassword by remember { mutableStateOf(false) }
    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
            DetailRow("Network", wifi.ssid)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            DetailRow("Security", wifi.securityLabel)
            if (!wifi.isOpen) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DetailRow("Password", if (showPassword) wifi.password else "•".repeat(wifi.password.length.coerceIn(6, 12)), Modifier.weight(1f), mono = showPassword)
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, if (showPassword) "Hide password" else "Show password")
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, modifier: Modifier = Modifier, mono: Boolean = false) {
    Row(modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.width(92.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SelectionContainer {
            Text(value, style = MaterialTheme.typography.bodyLarge, fontFamily = if (mono) FontFamily.Monospace else null)
        }
    }
}
