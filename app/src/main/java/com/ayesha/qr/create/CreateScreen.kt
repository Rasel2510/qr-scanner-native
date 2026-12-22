package com.ayesha.qr.create

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import com.ayesha.qr.data.Actions
import com.ayesha.qr.data.HistoryRepository
import com.ayesha.qr.data.QrFormats
import com.ayesha.qr.data.QrType
import com.ayesha.qr.qr.Correction
import com.ayesha.qr.qr.QrCodes
import com.ayesha.qr.qr.QrSize
import com.ayesha.qr.ui.ScreenHeader
import com.ayesha.qr.ui.ThemeButton
import com.ayesha.qr.ui.colors
import com.ayesha.qr.ui.icon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Foregrounds = listOf(0xFF26231F, 0xFF5B5BD6, 0xFF3F5FAF, 0xFF6550AE, 0xFFA8566F, 0xFF3F7E6A, 0xFF9A6A2E, 0xFF2F4858).map { Color(it) }
private val Backgrounds = listOf(0xFFFFFFFF, 0xFFFAF6EC, 0xFFFBF3EA, 0xFFEEF4F1, 0xFFF6ECF0, 0xFF26231F).map { Color(it) }
private val Securities = listOf("WPA" to "WPA/WPA2", "WEP" to "WEP", "nopass" to "None")

/** Make a QR code: pick a type, fill it in, choose colours, size and error correction, save or share. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateScreen(history: HistoryRepository) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var type by rememberSaveable { mutableStateOf(QrType.Url) }
    var url by rememberSaveable { mutableStateOf("") }
    var text by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var subject by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var ssid by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var security by rememberSaveable { mutableStateOf("WPA") }
    var hidden by rememberSaveable { mutableStateOf(false) }
    var showPassword by rememberSaveable { mutableStateOf(false) }

    var fg by rememberSaveable { mutableIntStateOf(Foregrounds[0].toArgb()) }
    var bg by rememberSaveable { mutableIntStateOf(Backgrounds[0].toArgb()) }
    var size by rememberSaveable { mutableStateOf(QrSize.Medium) }
    var correction by rememberSaveable { mutableStateOf(Correction.Medium) }

    val content = when (type) {
        QrType.Url -> QrFormats.url(url)
        QrType.Text -> text
        QrType.Email -> if (email.isBlank()) "" else QrFormats.email(email, subject, body)
        QrType.Phone -> if (phone.isBlank()) "" else QrFormats.phone(phone)
        QrType.Wifi -> if (ssid.isBlank()) "" else QrFormats.wifi(ssid, password, security, hidden)
    }
    // Redrawn a moment after typing stops, off the main thread.
    val preview by produceState<Bitmap?>(null, content, fg, bg, correction) {
        delay(120)
        value = withContext(Dispatchers.Default) { QrCodes.encode(content, 720, fg, bg, correction) }
    }

    suspend fun export(): Bitmap? = withContext(Dispatchers.Default) { QrCodes.encode(content, size.px, fg, bg, correction) }
    fun save() = scope.launch {
        val bmp = export() ?: return@launch
        val ok = Actions.saveToGallery(context, bmp)
        Actions.toast(context, if (ok) "Saved to Pictures/QR" else "Couldn't save the image")
        if (ok) history.record(content, scanned = false, fg = fg, bg = bg)
    }
    val storage = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { if (it) save() }

    var customizing by rememberSaveable { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
    ScreenHeader("Create") { ThemeButton() }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
    ) {

        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QrType.entries.forEach { t ->
                FilterChip(
                    selected = type == t,
                    onClick = { type = t },
                    label = { Text(t.label) },
                    shape = CircleShape,
                    leadingIcon = { Icon(t.icon(), null, Modifier.size(18.dp)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = t.colors().container,
                        selectedLabelColor = t.colors().content,
                        selectedLeadingIconColor = t.colors().content,
                        iconColor = t.colors().content,
                    ),
                )
            }
        }
        Spacer(Modifier.height(16.dp))

        when (type) {
            QrType.Url -> Field(url, { url = it }, "Website", "example.com", KeyboardType.Uri)
            QrType.Text -> Field(text, { text = it }, "Text", "Anything you like", singleLine = false)
            QrType.Email -> {
                Field(email, { email = it }, "Email address", "name@example.com", KeyboardType.Email)
                Field(subject, { subject = it }, "Subject (optional)", "")
                Field(body, { body = it }, "Message (optional)", "", singleLine = false)
            }
            QrType.Phone -> Field(phone, { phone = it }, "Phone number", "+880 1XXX XXXXXX", KeyboardType.Phone)
            QrType.Wifi -> {
                Field(ssid, { ssid = it }, "Network name (SSID)", "MyNetwork")
                if (security != "nopass") {
                    OutlinedTextField(
                        password,
                        { password = it },
                        Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        shape = RoundedCornerShape(14.dp),
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, if (showPassword) "Hide password" else "Show password")
                            }
                        },
                    )
                }
                Label("Security")
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    Securities.forEachIndexed { i, (value, label) ->
                        SegmentedButton(security == value, { security = value }, SegmentedButtonDefaults.itemShape(i, Securities.size)) { Text(label) }
                    }
                }
                Row(Modifier.fillMaxWidth().clickable { hidden = !hidden }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(hidden, { hidden = it })
                    Text("Hidden network", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                // Grows and shrinks with the Size choice; square, and never wider than the screen allows
                // (capping only the width made Large and XL the same width on a narrow phone).
                val maxSide = (LocalConfiguration.current.screenWidthDp - 80).coerceAtLeast(120)
                val side by animateDpAsState(minOf(size.previewDp, maxSide).dp, label = "qr size")
                Box(Modifier.padding(16.dp).size(side), contentAlignment = Alignment.Center) {
                    val img = preview
                    if (content.isNotEmpty() && img != null) {
                        Image(img.asImageBitmap(), "QR code preview", Modifier.fillMaxSize())
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.QrCode2, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.outline)
                            Spacer(Modifier.height(8.dp))
                            Text("Fill in the details\nto see your QR code", textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        // Kept out of the way: the options slide down only when asked for.
        val turn by animateFloatAsState(if (customizing) 180f else 0f, label = "chevron")
        Surface(
            onClick = { customizing = !customizing },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(Modifier.padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Palette, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Text("Customize", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Icon(Icons.Rounded.KeyboardArrowDown, if (customizing) "Hide options" else "Show options", Modifier.rotate(turn))
            }
        }
        // Outside the collapsible part, so it's seen even with Customize closed.
        if (ColorUtils.calculateContrast(fg, bg) < 3.0) {
            Text(
                "Low contrast: some scanners may not read it.",
                Modifier.padding(top = 8.dp, start = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        AnimatedVisibility(customizing, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column(Modifier.padding(top = 16.dp, start = 4.dp, end = 4.dp)) {
        Label("Color")
        Swatches(Foregrounds, fg) { fg = it }
        Spacer(Modifier.height(14.dp))
        Label("Background")
        Swatches(Backgrounds, bg) { bg = it }

        Spacer(Modifier.height(16.dp))
        Label("Size")
        PillRow(QrSize.entries, size, { it.label }) { size = it }
        Text(
            "Saved and shared at ${size.px} × ${size.px} px",
            Modifier.padding(top = 6.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
        Label("Error correction")
        PillRow(Correction.entries, correction, { it.label.substringBefore(' ') }) { correction = it }
        Text(
            "Higher keeps the code readable even if part of it is damaged or covered.",
            Modifier.padding(top = 6.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

            }
        }
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = {
                    val needsPermission = Build.VERSION.SDK_INT < 29 &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
                    if (needsPermission) storage.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE) else save()
                },
                enabled = content.isNotEmpty(),
                modifier = Modifier.weight(1f).height(52.dp),
            ) {
                Icon(Icons.Rounded.Download, null, Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Save")
            }
            OutlinedButton(
                onClick = {
                    scope.launch {
                        val bmp = export() ?: return@launch
                        Actions.shareImage(context, bmp)
                        history.record(content, scanned = false, fg = fg, bg = bg)
                    }
                },
                enabled = content.isNotEmpty(),
                modifier = Modifier.weight(1f).height(52.dp),
            ) {
                Icon(Icons.Rounded.Share, null, Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Share")
            }
        }
        Spacer(Modifier.height(8.dp))
    }
    }
}

@Composable
private fun Field(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    placeholder: String,
    keyboard: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
) {
    OutlinedTextField(
        value,
        onChange,
        Modifier.fillMaxWidth().padding(bottom = 10.dp),
        shape = RoundedCornerShape(14.dp),
        label = { Text(label) },
        placeholder = if (placeholder.isEmpty()) null else ({ Text(placeholder) }),
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 3,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
    )
}

@Composable
private fun Label(text: String) {
    Text(text, Modifier.padding(bottom = 8.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Swatches(colors: List<Color>, selected: Int, onPick: (Int) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        colors.forEach { c ->
            val argb = c.toArgb()
            val on = argb == selected
            Box(
                Modifier
                    .size(36.dp)
                    .background(c, CircleShape)
                    .border(if (on) 2.dp else 1.dp, if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    .clickable { onPick(argb) },
                contentAlignment = Alignment.Center,
            ) {
                if (on) Icon(Icons.Rounded.Check, "Selected", Modifier.size(18.dp), tint = if (c.luminance() > 0.5f) Color.Black else Color.White)
            }
        }
    }
}

/** A row of small pills, one selected: the same look as the type chips and History's filters. */
@Composable
private fun <T> PillRow(options: List<T>, selected: T, label: (T) -> String, onPick: (T) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { o ->
            FilterChip(
                selected = o == selected,
                onClick = { onPick(o) },
                label = { Text(label(o)) },
                shape = CircleShape,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
        }
    }
}
