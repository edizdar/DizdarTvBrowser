package com.eroldizdar.dizdartvbrowser

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

data class DnsPreset(
    val id: String,
    val name: String,
    val hostname: String,
    val desc: String
)

data class PrivateDnsState(
    val isSupported: Boolean,
    val mode: String,
    val specifier: String,
    val networkActive: Boolean,
    val networkServer: String,
    val hasPermission: Boolean
)

object PrivateDnsManager {

    const val MODE_OFF = "off"
    const val MODE_AUTO = "opportunistic"
    const val MODE_HOSTNAME = "hostname"

    val presets = listOf(
        DnsPreset("cloudflare", "Cloudflare DNS", "one.one.one.one", "En hızlı, gizlilik odaklı DNS-over-TLS"),
        DnsPreset("adguard", "AdGuard DNS", "dns.adguard-dns.com", "Reklam, pop-up ve izleyici engelleme"),
        DnsPreset("google", "Google Public DNS", "dns.google", "Yüksek kararlılık ve küresel erişim"),
        DnsPreset("quad9", "Quad9 Security", "dns.quad9.net", "Zararlı yazılım ve kimlik avı koruması"),
        DnsPreset("cloudflare_sec", "Cloudflare Security", "security.cloudflare-dns.com", "Cloudflare hızı + zararlı site engeli"),
        DnsPreset("mullvad", "Mullvad AdBlock DNS", "adblock.dns.mullvad.net", "Kayıt tutmayan, reklam engelleyici DNS")
    )

    fun hasWriteSecureSettings(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_SECURE_SETTINGS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun readState(context: Context): PrivateDnsState {
        val supported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
        if (!supported) {
            return PrivateDnsState(false, MODE_OFF, "", false, "", false)
        }
        val cr = context.contentResolver
        val mode = runCatching {
            Settings.Global.getString(cr, "private_dns_mode")
        }.getOrNull()?.ifBlank { MODE_AUTO } ?: MODE_AUTO

        val specifier = runCatching {
            Settings.Global.getString(cr, "private_dns_specifier")
        }.getOrNull().orEmpty()

        var netActive = false
        var netServer = ""
        try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val lp = cm?.getLinkProperties(cm.activeNetwork)
            if (lp != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                netActive = lp.isPrivateDnsActive
                netServer = lp.privateDnsServerName.orEmpty()
            }
        } catch (_: Exception) {}

        return PrivateDnsState(
            isSupported = true,
            mode = mode,
            specifier = specifier,
            networkActive = netActive,
            networkServer = netServer,
            hasPermission = hasWriteSecureSettings(context)
        )
    }

    fun applyHostname(context: Context, rawHost: String): Result<Unit> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return Result.failure(UnsupportedOperationException("Android 9+ gereklidir."))
        }
        val host = rawHost.trim().lowercase()
        val valid = host.isNotBlank() &&
            host.contains(".") &&
            !host.contains(" ") &&
            !host.contains("/") &&
            !host.contains("://")
        if (!valid) {
            return Result.failure(IllegalArgumentException("Geçersiz sunucu adı (ör: one.one.one.one)"))
        }
        return try {
            val cr = context.contentResolver
            Settings.Global.putString(cr, "private_dns_specifier", host)
            Settings.Global.putString(cr, "private_dns_mode", MODE_HOSTNAME)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun applyMode(context: Context, mode: String): Result<Unit> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return Result.failure(UnsupportedOperationException("Android 9+ gereklidir."))
        }
        return try {
            Settings.Global.putString(context.contentResolver, "private_dns_mode", mode)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun testDotLatencyMs(hostname: String): Long? = withContext(Dispatchers.IO) {
        val start = System.nanoTime()
        try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(hostname, 853), 2500)
            }
            ((System.nanoTime() - start) / 1_000_000L).coerceAtLeast(1L)
        } catch (_: Exception) {
            null
        }
    }
}
