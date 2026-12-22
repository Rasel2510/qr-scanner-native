package com.ayesha.qr

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { tab = t },
                        icon = { Icon(t.icon, null) },
                        label = { Text(t.label) },
                    )
                }
            }
        },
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
