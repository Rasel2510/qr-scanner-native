package com.ayesha.qr

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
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
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val history = HistoryRepository(AppDatabase.get(this).history())
        setContent { QrTheme { QrApp(history) } }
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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = { FloatingTabs(tab) { tab = it } },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            when (tab) {
                // The camera runs only on this tab, and pauses while a result is open.
                Tab.Scan -> ScanScreen(history, scanning = shown == null, onResult = { shown = it })
                Tab.Create -> CreateScreen(history)
                Tab.History -> HistoryScreen(history, onOpen = { shown = it })
            }
        }
    }

    shown?.let { ResultSheet(it, onDismiss = { shown = null }) }
}

/**
 * The tab bar: a small pill floating above the bottom edge. Three tabs need little room, so only
 * the selected one shows its name.
 */
@Composable
private fun FloatingTabs(selected: Tab, onSelect: (Tab) -> Unit) {
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 12.dp), contentAlignment = Alignment.Center) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainer, shadowElevation = 6.dp) {
            Row(Modifier.selectableGroup().padding(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Tab.entries.forEach { t ->
                    val on = t == selected
                    Row(
                        Modifier
                            .clip(CircleShape)
                            .background(if (on) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                            .selectable(selected = on, role = Role.Tab, onClick = { onSelect(t) })
                            .animateContentSize()
                            .padding(horizontal = if (on) 16.dp else 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            t.icon,
                            if (on) null else t.label,
                            Modifier.size(22.dp),
                            tint = if (on) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (on) {
                            Spacer(Modifier.width(8.dp))
                            Text(t.label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }
            }
        }
    }
}
