package com.ayesha.qr

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import com.ayesha.qr.data.ThemeMode
import com.ayesha.qr.ui.LocalThemeControl
import com.ayesha.qr.ui.ThemeControl
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import com.ayesha.qr.create.CreateScreen
import com.ayesha.qr.data.AppDatabase
import com.ayesha.qr.data.HistoryRepository
import com.ayesha.qr.history.HistoryScreen
import com.ayesha.qr.scan.ScanScreen
import com.ayesha.qr.ui.QrTheme
import com.ayesha.qr.ui.ResultSheet
import com.ayesha.qr.ui.Shown

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setOnExitAnimationListener { splash ->
            // A short fade and lift instead of a cut to the first screen.
            splash.view.animate().alpha(0f).scaleX(1.06f).scaleY(1.06f).setDuration(220L)
                .withEndAction { splash.remove() }.start()
        }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val history = HistoryRepository(AppDatabase.get(this).history())
        setContent {
            var mode by remember { mutableStateOf(ThemeMode.load(this)) }
            val dark = when (mode) {
                ThemeMode.System -> isSystemInDarkTheme()
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
            }
            // Status and navigation bar icons follow the app's theme, not the phone's (white on
            // white otherwise, when the app is light on a dark-mode phone).
            DisposableEffect(dark) {
                val style = if (dark) SystemBarStyle.dark(AndroidColor.TRANSPARENT) else SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose { }
            }
            val control = ThemeControl(mode) {
                mode = mode.next
                ThemeMode.save(this, mode)
            }
            QrTheme(dark) {
                CompositionLocalProvider(LocalThemeControl provides control) { QrApp(history) }
            }
        }
    }
}

private enum class Tab(val label: String, val icon: ImageVector) {
    Scan("Scan", Icons.Rounded.QrCodeScanner),
    Create("Create", Icons.Rounded.QrCode2),
    History("History", Icons.Rounded.History),
}

@Composable
private fun QrApp(history: HistoryRepository) {
    var tab by rememberSaveable { mutableStateOf(Tab.Scan) }
    // The code shown in the result sheet: just scanned, or opened from the history.
    var shown by remember { mutableStateOf<Shown?>(null) }

    // The tab bar floats over the screens. Scan runs edge to edge (the camera behind the bar and the
    // status bar: no strips around them); the other tabs keep clear of both.
    // Surface: also gives text without a colour of its own the theme's (black on black otherwise).
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
    Box(Modifier.fillMaxSize()) {
        when (tab) {
            // The camera runs only on this tab, and pauses while a result is open.
            Tab.Scan -> ScanScreen(history, scanning = shown == null, onResult = { shown = it })
            Tab.Create -> Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(bottom = TabBarSpace)) { CreateScreen(history) }
            Tab.History -> Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(bottom = TabBarSpace)) {
                HistoryScreen(history, onOpen = { shown = it })
            }
        }
        Box(Modifier.align(Alignment.BottomCenter)) { FloatingTabs(tab) { tab = it } }
    }
    }

    shown?.let { ResultSheet(it, onDismiss = { shown = null }) }
}

/**
 * The tab bar: Material 3's floating toolbar above the bottom edge. Three tabs need little room, so
 * only the selected one shows its name.
 */
@Composable
private fun FloatingTabs(selected: Tab, onSelect: (Tab) -> Unit) {
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 12.dp), contentAlignment = Alignment.Center) {
        HorizontalFloatingToolbar(
            expanded = true,
            modifier = Modifier.selectableGroup(),
            colors = FloatingToolbarDefaults.standardFloatingToolbarColors(),
            // It floats over the camera and lists: a soft shadow keeps it apart from them.
            expandedShadowElevation = 6.dp,
        ) {
            Tab.entries.forEach { t ->
                val on = t == selected
                val tab = Modifier.semantics { role = Role.Tab; this.selected = on }
                if (on) {
                    FilledTonalButton(onClick = { onSelect(t) }, modifier = tab.animateContentSize()) {
                        Icon(t.icon, null, Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(t.label)
                    }
                } else {
                    IconButton(onClick = { onSelect(t) }, modifier = tab) { Icon(t.icon, t.label) }
                }
            }
        }
    }
}

/** Room the floating tab bar takes above the navigation bar: 64dp toolbar + 12dp margin. */
val TabBarSpace = 76.dp
