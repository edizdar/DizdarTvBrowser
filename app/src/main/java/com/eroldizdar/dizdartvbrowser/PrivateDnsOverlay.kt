package com.eroldizdar.dizdartvbrowser

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun PrivateDnsOverlay(
    strings: UiStrings,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var dnsState by remember { mutableStateOf(PrivateDnsManager.readState(context)) }
    var latencies by remember { mutableStateOf<Map<String, Long?>>(emptyMap()) }
    var isTesting by remember { mutableStateOf(false) }
    var customHost by remember { mutableStateOf(dnsState.specifier.ifBlank { "one.one.one.one" }) }
    val firstFocus = remember { FocusRequester() }

    BackHandler(enabled = true) { onDismiss() }

    LaunchedEffect(Unit) {
        delay(80)
        runCatching { firstFocus.requestFocus() }
    }

    fun refresh() {
        dnsState = PrivateDnsManager.readState(context)
    }

    fun showDnsFailure(err: Throwable) {
        val msg = when (err) {
            is IllegalArgumentException -> strings.dnsInvalidHostError
            is UnsupportedOperationException -> strings.dnsAndroid9Error
            else -> strings.dnsPermissionError
        }
        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
    }

    fun applyHost(host: String) {
        PrivateDnsManager.applyHostname(context, host).fold(
            onSuccess = {
                refresh()
                Toast.makeText(context, strings.dnsAppliedToast(host.trim().lowercase()), Toast.LENGTH_SHORT).show()
                scope.launch {
                    delay(700)
                    refresh()
                }
            },
            onFailure = { err ->
                refresh()
                showDnsFailure(err)
            }
        )
    }

    fun applyMode(mode: String) {
        PrivateDnsManager.applyMode(context, mode).fold(
            onSuccess = {
                refresh()
                val msg = if (mode == PrivateDnsManager.MODE_OFF) strings.dnsOffToast else strings.dnsAutoToast
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                scope.launch {
                    delay(700)
                    refresh()
                }
            },
            onFailure = { err ->
                refresh()
                showDnsFailure(err)
            }
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC000000)),
        contentAlignment = Alignment.Center
    ) {
        val isCompact = maxWidth < 720.dp
        Surface(
            modifier = Modifier
                .fillMaxWidth(if (isCompact) 0.94f else 0.84f)
                .fillMaxHeight(if (isCompact) 0.90f else 0.84f),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xF8080D1B),
            border = BorderStroke(1.5.dp, AccentCyan.copy(alpha = 0.65f))
        ) {
            Column(modifier = Modifier.padding(if (isCompact) 14.dp else 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val activeText = when {
                    !dnsState.isSupported -> strings.dnsNotSupported
                    dnsState.mode == PrivateDnsManager.MODE_HOSTNAME -> strings.dnsActivePrefix(dnsState.specifier, dnsState.networkActive)
                    dnsState.mode == PrivateDnsManager.MODE_OFF -> strings.dnsStatusOff
                    else -> strings.dnsStatusAuto
                }

                if (isCompact) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = strings.dnsTitle,
                            color = AccentCyan,
                            fontWeight = FontWeight.Black,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = activeText,
                            color = if (dnsState.networkActive) Color(0xFF10B981) else TextSecondary,
                            style = MaterialTheme.typography.labelSmall
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OverlaySmallButton(
                                text = if (isTesting) strings.testing else strings.speedTest,
                                highlight = true,
                                onClick = {
                                    if (!isTesting) {
                                        scope.launch {
                                            isTesting = true
                                            val jobs = PrivateDnsManager.presets.map { p ->
                                                async { p.hostname to PrivateDnsManager.testDotLatencyMs(p.hostname) }
                                            }
                                            latencies = jobs.awaitAll().toMap()
                                            isTesting = false
                                        }
                                    }
                                }
                            )
                            OverlaySmallButton(text = strings.automatic, onClick = { applyMode(PrivateDnsManager.MODE_AUTO) })
                            OverlaySmallButton(text = strings.off, onClick = { applyMode(PrivateDnsManager.MODE_OFF) })
                            OverlaySmallButton(text = "✕ ${strings.close}", onClick = onDismiss)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = strings.dnsTitle,
                                color = AccentCyan,
                                fontWeight = FontWeight.Black,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = activeText,
                                color = if (dnsState.networkActive) Color(0xFF10B981) else TextSecondary,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OverlaySmallButton(
                                text = if (isTesting) strings.testing else strings.speedTest,
                                highlight = true,
                                onClick = {
                                    if (!isTesting) {
                                        scope.launch {
                                            isTesting = true
                                            val jobs = PrivateDnsManager.presets.map { p ->
                                                async { p.hostname to PrivateDnsManager.testDotLatencyMs(p.hostname) }
                                            }
                                            latencies = jobs.awaitAll().toMap()
                                            isTesting = false
                                        }
                                    }
                                }
                            )
                            OverlaySmallButton(text = strings.automatic, onClick = { applyMode(PrivateDnsManager.MODE_AUTO) })
                            OverlaySmallButton(text = strings.off, onClick = { applyMode(PrivateDnsManager.MODE_OFF) })
                            OverlaySmallButton(text = "✕ ${strings.close}", onClick = onDismiss)
                        }
                    }
                }

                if (dnsState.isSupported && !dnsState.hasPermission) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0x28FFAB40),
                        border = BorderStroke(1.dp, Color(0xFFFFAB40)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.adbHint,
                            color = Color(0xFFFFAB40),
                            fontSize = 11.sp,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // Custom Hostname Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = customHost,
                        onValueChange = { customHost = it },
                        placeholder = { Text("one.one.one.one", color = TextSecondary) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedBorderColor = AccentCyan,
                            unfocusedBorderColor = Color(0x33FFFFFF)
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    OverlaySmallButton(
                        text = strings.applyCustomServer,
                        highlight = true,
                        onClick = { applyHost(customHost) }
                    )
                }

                // Preset DNS-over-TLS Servers
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().weight(1f)
                ) {
                    items(PrivateDnsManager.presets.size, key = { PrivateDnsManager.presets[it].id }) { idx ->
                        val preset = PrivateDnsManager.presets[idx]
                        val isActive = dnsState.mode == PrivateDnsManager.MODE_HOSTNAME &&
                            dnsState.specifier.equals(preset.hostname, ignoreCase = true)
                        var isFocused by remember { mutableStateOf(false) }
                        val ms = latencies[preset.hostname]
                        val mod = if (idx == 0) Modifier.focusRequester(firstFocus) else Modifier

                        Surface(
                            onClick = { applyHost(preset.hostname) },
                            modifier = mod
                                .fillMaxWidth()
                                .onFocusChanged { isFocused = it.isFocused },
                            shape = RoundedCornerShape(10.dp),
                            color = when {
                                isActive -> Color(0x2800E5FF)
                                isFocused -> CardBgFocused
                                else -> SearchBarBg
                            },
                            border = BorderStroke(
                                width = if (isFocused || isActive) 1.5.dp else 1.dp,
                                color = if (isFocused) Color.White else if (isActive) AccentCyan else Color(0x22FFFFFF)
                            )
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = preset.name,
                                            color = if (isFocused || isActive) AccentCyan else TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        if (isActive) {
                                            Text(strings.activeBadge, color = Color(0xFF10B981), fontWeight = FontWeight.Black, fontSize = 10.sp)
                                        }
                                    }
                                    Text(
                                        text = "${preset.hostname}  •  ${strings.dnsPresetDesc(preset.id)}",
                                        color = TextSecondary,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (latencies.containsKey(preset.hostname)) {
                                    Text(
                                        text = if (ms != null) "$ms ms" else strings.unavailable,
                                        color = if (ms != null && ms < 120) Color(0xFF10B981) else Color(0xFFFFAB40),
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
