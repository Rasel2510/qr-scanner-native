package com.ayesha.qr.data

import android.net.Uri

/** What a QR code holds, as QRCraft names them. Stored by name in the history: keep the names. */
enum class QrType(val label: String) {
    Url("URL"),
    Text("Text"),
    Email("Email"),
    Phone("Phone"),
    Wifi("Wi-Fi"),
    ;

    companion object {
        fun detect(content: String): QrType {
            val t = content.trim()
            return when {
                t.startsWith("http://", true) || t.startsWith("https://", true) -> Url
                t.startsWith("mailto:", true) -> Email
                t.startsWith("tel:", true) -> Phone
                t.startsWith("WIFI:", true) -> Wifi
                else -> Text
            }
        }
    }
}

/** A Wi-Fi QR code: `WIFI:T:WPA;S:name;P:password;H:true;;`. */
data class WifiInfo(val ssid: String, val password: String, val security: String, val hidden: Boolean) {
    /** "WPA", "WEP", "SAE"; empty or "nopass" for an open network. */
    val isOpen: Boolean get() = security.isEmpty() || security.equals("nopass", true)

    val securityLabel: String get() = if (isOpen) "Open" else security
}

data class EmailInfo(val address: String, val subject: String, val body: String)

/** Building QR contents (Create) and reading them back (Scan, History). */
object QrFormats {

    // ── Reading ──────────────────────────────────────────────────────────────

    fun parseWifi(content: String): WifiInfo? {
        if (!content.startsWith("WIFI:", true)) return null
        val fields = HashMap<String, String>()
        val body = content.substring(5)
        var i = 0
        while (i < body.length) {
            val colon = body.indexOf(':', i)
            if (colon < 0) break
            val key = body.substring(i, colon).trim().uppercase()
            // The value runs to the next unescaped ';' (\; \: \, \" \\ are escapes).
            val value = StringBuilder()
            var j = colon + 1
            while (j < body.length) {
                val c = body[j]
                if (c == '\\' && j + 1 < body.length) {
                    value.append(body[j + 1])
                    j += 2
                    continue
                }
                if (c == ';') break
                value.append(c)
                j++
            }
            if (key.isNotEmpty()) fields[key] = value.toString()
            i = j + 1
        }
        val ssid = fields["S"]?.takeIf { it.isNotEmpty() } ?: return null
        return WifiInfo(ssid, fields["P"].orEmpty(), fields["T"].orEmpty().uppercase(), fields["H"].equals("true", true))
    }

    fun parseEmail(content: String): EmailInfo {
        val uri = Uri.parse(content.trim())
        val address = uri.schemeSpecificPart.substringBefore('?')
        return EmailInfo(address, uri.queryParam("subject"), uri.queryParam("body"))
    }

    fun phoneNumber(content: String) = content.trim().removePrefix("tel:").removePrefix("TEL:")

    /** A short name for the history list: the site, the network, the address or the first line. */
    fun title(content: String, type: QrType = QrType.detect(content)): String = when (type) {
        QrType.Url -> Uri.parse(content.trim()).host?.removePrefix("www.") ?: content
        QrType.Wifi -> parseWifi(content)?.ssid ?: "Wi-Fi network"
        QrType.Email -> parseEmail(content).address
        QrType.Phone -> phoneNumber(content)
        QrType.Text -> content.trim().lineSequence().firstOrNull().orEmpty()
    }.ifBlank { content.take(60) }.take(80)

    private fun Uri.queryParam(name: String): String =
        runCatching { if (isHierarchical) getQueryParameter(name) else Uri.parse("x://x?" + encodedQuery).getQueryParameter(name) }
            .getOrNull().orEmpty()

    // ── Building ─────────────────────────────────────────────────────────────

    fun url(input: String): String {
        val t = input.trim()
        return if (t.isEmpty() || t.contains("://")) t else "https://$t"
    }

    fun email(address: String, subject: String, body: String): String {
        val params = buildList {
            if (subject.isNotBlank()) add("subject=" + Uri.encode(subject))
            if (body.isNotBlank()) add("body=" + Uri.encode(body))
        }
        return "mailto:" + address.trim() + if (params.isEmpty()) "" else "?" + params.joinToString("&")
    }

    fun phone(number: String) = "tel:" + number.filter { it.isDigit() || it == '+' }

    /** [security]: "WPA", "WEP" or "nopass". */
    fun wifi(ssid: String, password: String, security: String, hidden: Boolean = false): String = buildString {
        append("WIFI:T:").append(security).append(";S:").append(escape(ssid)).append(';')
        if (security != "nopass") append("P:").append(escape(password)).append(';')
        if (hidden) append("H:true;")
        append(';')
    }

    private fun escape(s: String) = buildString { for (c in s) { if (c in "\\;,\":") append('\\'); append(c) } }
}
