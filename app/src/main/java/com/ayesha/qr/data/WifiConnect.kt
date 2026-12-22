package com.ayesha.qr.data

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.wifi.WifiConfiguration
import android.net.wifi.WifiManager
import android.net.wifi.WifiNetworkSuggestion
import android.os.Build
import android.provider.Settings
import androidx.annotation.RequiresApi

/**
 * Joins a scanned Wi-Fi network. Android 10 and later don't let apps join networks on their own:
 * Android 11+ shows its own "Save this network?" dialog and then connects; Android 10 adds the
 * network as a suggestion and opens the Wi-Fi panel. Android 8-9 connect directly.
 */
object WifiConnect {

    sealed interface Result {
        /** The system took over (dialog or panel); nothing to say. */
        data object Handed : Result
        data class Message(val text: String) : Result
    }

    /** Android 8-10. On Android 11 and later use [addNetworkIntent] instead. */
    fun connect(context: Context, wifi: WifiInfo): Result = try {
        if (Build.VERSION.SDK_INT >= 29) suggest(context, wifi) else connectDirectly(context, wifi)
    } catch (_: Exception) {
        fallback(context, wifi)
    }

    /**
     * Android 11+: the system "Save this network?" screen, to be launched FOR A RESULT. Started
     * plainly it has no calling package and closes at once, so nothing happened on Connect.
     * Null when Android can't take the network (WEP, or a password of the wrong length).
     */
    @RequiresApi(30)
    fun addNetworkIntent(wifi: WifiInfo): Intent? {
        val suggestion = suggestion(wifi) ?: return null
        return Intent(Settings.ACTION_WIFI_ADD_NETWORKS)
            .putParcelableArrayListExtra(Settings.EXTRA_WIFI_NETWORK_LIST, arrayListOf(suggestion))
    }

    /** Whether the "Save this network?" screen really saved it (it answers per network). */
    fun savedIn(data: Intent?): Boolean {
        if (Build.VERSION.SDK_INT < 30) return false
        val codes = data?.getIntegerArrayListExtra(Settings.EXTRA_WIFI_NETWORK_RESULT_LIST) ?: return true
        return codes.isNotEmpty() && codes.all {
            it == Settings.ADD_WIFI_RESULT_SUCCESS || it == Settings.ADD_WIFI_RESULT_ALREADY_EXISTS
        }
    }

    /**
     * Android 11+, when the system screen didn't save the network: suggest it to Android (it then
     * joins by itself once approved), copy the password and open Wi-Fi settings to pick it there.
     */
    fun afterDialog(context: Context, wifi: WifiInfo): Result.Message {
        if (Build.VERSION.SDK_INT >= 29) {
            runCatching {
                suggestion(wifi)?.let { s ->
                    context.applicationContext.getSystemService(WifiManager::class.java).addNetworkSuggestions(listOf(s))
                }
            }
        }
        if (!wifi.isOpen) Actions.copy(context, wifi.password, label = "Wi-Fi password")
        openWifiSettings(context)
        return Result.Message(if (wifi.isOpen) "Tap \"${wifi.ssid}\" to join." else "Password copied. Tap \"${wifi.ssid}\" and paste it.")
    }

    @RequiresApi(29)
    private fun suggest(context: Context, wifi: WifiInfo): Result {
        val suggestion = suggestion(wifi) ?: return fallback(context, wifi)
        val wm = context.applicationContext.getSystemService(WifiManager::class.java)
        val status = wm.addNetworkSuggestions(listOf(suggestion))
        if (status != WifiManager.STATUS_NETWORK_SUGGESTIONS_SUCCESS &&
            status != WifiManager.STATUS_NETWORK_SUGGESTIONS_ERROR_ADD_DUPLICATE
        ) return fallback(context, wifi)
        openWifiPanel(context)
        return Result.Message("\"${wifi.ssid}\" saved. Android joins it when it's in range.")
    }

    /** Null when Android can't take it as a suggestion (WEP, or a password of the wrong length). */
    @RequiresApi(29)
    private fun suggestion(wifi: WifiInfo): WifiNetworkSuggestion? = runCatching {
        WifiNetworkSuggestion.Builder().setSsid(wifi.ssid).apply {
            when {
                wifi.isOpen -> Unit
                wifi.security.contains("SAE") -> setWpa3Passphrase(wifi.password)
                wifi.security == "WEP" -> return null
                else -> setWpa2Passphrase(wifi.password)
            }
            if (wifi.hidden) setIsHiddenSsid(true)
        }.build()
    }.getOrNull()

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    private fun connectDirectly(context: Context, wifi: WifiInfo): Result {
        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        if (!wm.isWifiEnabled) wm.isWifiEnabled = true
        val config = WifiConfiguration().apply {
            SSID = "\"${wifi.ssid}\""
            hiddenSSID = wifi.hidden
            when {
                wifi.isOpen -> allowedKeyManagement.set(WifiConfiguration.KeyMgmt.NONE)
                wifi.security == "WEP" -> {
                    wepKeys[0] = "\"${wifi.password}\""
                    wepTxKeyIndex = 0
                    allowedKeyManagement.set(WifiConfiguration.KeyMgmt.NONE)
                }
                else -> preSharedKey = "\"${wifi.password}\""
            }
        }
        val id = wm.addNetwork(config)
        if (id == -1) return fallback(context, wifi)
        wm.disconnect()
        wm.enableNetwork(id, true)
        wm.reconnect()
        return Result.Message("Connecting to \"${wifi.ssid}\"…")
    }

    /** What Android won't do for us: the password goes on the clipboard and Wi-Fi settings open. */
    fun fallback(context: Context, wifi: WifiInfo): Result {
        if (!wifi.isOpen) Actions.copy(context, wifi.password, label = "Wi-Fi password")
        openWifiSettings(context)
        return Result.Message(if (wifi.isOpen) "Pick \"${wifi.ssid}\" in Wi-Fi settings." else "Password copied. Pick \"${wifi.ssid}\" and paste it.")
    }

    /** Whether Wi-Fi is switched on. */
    fun isOn(context: Context): Boolean =
        context.applicationContext.getSystemService(WifiManager::class.java)?.isWifiEnabled == true

    fun openWifiPanel(context: Context) {
        val panel = if (Build.VERSION.SDK_INT >= 29) Intent(Settings.Panel.ACTION_WIFI) else Intent(Settings.ACTION_WIFI_SETTINGS)
        runCatching { context.startActivity(panel.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    private fun openWifiSettings(context: Context) {
        runCatching { context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}
