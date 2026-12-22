package com.ayesha.qr.data

import android.content.Context

/** How the scan screen looks around the scan square. */
enum class ScanView(val label: String, val description: String) {
    Cutout("Cutout only", "Solid around the scan square; the camera shows only inside it."),
    Full("Full camera", "The camera fills the screen, dimmed around the scan square."),
    ;

    companion object {
        private const val PREFS = "settings"
        private const val KEY = "scan_view"

        fun load(context: Context): ScanView =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
                ?.let { name -> entries.firstOrNull { it.name == name } } ?: Cutout

        fun save(context: Context, view: ScanView) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, view.name).apply()
        }
    }
}
