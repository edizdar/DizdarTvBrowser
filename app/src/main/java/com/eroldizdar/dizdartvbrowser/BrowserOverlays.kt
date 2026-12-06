package com.eroldizdar.dizdartvbrowser

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun DizdarLogo(
    size: Dp = 64.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0xFF07152E)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_fg),
            contentDescription = "Dizdar TV Browser Logo",
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun LanguageSwitcher(
    currentLang: AppLang,
    onSelectLang: (AppLang) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppLang.entries.forEach { lang ->
            val selected = lang == currentLang
            OverlaySmallButton(
                text = lang.label,
                highlight = selected,
                onClick = { onSelectLang(lang) }
            )
        }
    }
}

@Composable
fun DetectedStreamsOverlay(
    streams: List<DetectedStream>,
    strings: UiStrings,
    onPlayStream: (DetectedStream) -> Unit,
    onLoadAsM3u: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val firstFocus = remember { FocusRequester() }
    BackHandler(enabled = true) { onDismiss() }

    LaunchedEffect(Unit) {
        delay(100)
        try { firstFocus.requestFocus() } catch (_: Exception) {}
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB3000000)),
        contentAlignment = Alignment.Center
    ) {
        val isCompact = maxWidth < 720.dp
        Surface(
            modifier = Modifier
                .fillMaxWidth(if (isCompact) 0.94f else 0.78f)
                .fillMaxHeight(if (isCompact) 0.88f else 0.78f),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xF5080B11),
            border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(if (isCompact) 14.dp else 20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.detectedStreamsTitle(streams.size),
                        color = AccentCyan,
                        fontWeight = FontWeight.Black,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    OverlaySmallButton(
                        text = strings.close,
                        onClick = onDismiss,
                        modifier = if (streams.isEmpty()) Modifier.focusRequester(firstFocus) else Modifier
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (streams.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.noStreamsDesc,
                            color = TextSecondary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(streams.size, key = { streams[it].url }) { idx ->
                            val item = streams[idx]
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SearchBarBg,
                                border = BorderStroke(1.dp, Color(0x22FFFFFF)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                        Text(
                                            text = "${item.type} ${if (item.title.isNotBlank()) "• ${item.title}" else ""}",
                                            color = AccentCyan,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                        Text(
                                            text = item.url,
                                            color = TextPrimary,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OverlaySmallButton(
                                            text = strings.play,
                                            onClick = { onPlayStream(item) },
                                            highlight = true,
                                            modifier = if (idx == 0) Modifier.focusRequester(firstFocus) else Modifier
                                        )
                                        if (item.type.contains("M3U")) {
                                            OverlaySmallButton(
                                                text = strings.openList,
                                                onClick = { onLoadAsM3u(item.url) }
                                            )
                                        }
                                        OverlaySmallButton(
                                            text = strings.external,
                                            onClick = { openInExternalPlayer(context, item.url, strings) }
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
}

@Composable
fun IptvPanelOverlay(
    initialM3uUrl: String? = null,
    strings: UiStrings,
    onPlayChannel: (IptvChannel) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var playlists by remember { mutableStateOf(BrowserPrefs.getIptvPlaylists(context)) }
    var newName by remember { mutableStateOf("") }
    var newUrl by remember { mutableStateOf(initialM3uUrl ?: "") }
    var channels by remember { mutableStateOf<List<IptvChannel>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }
    val closeFocus = remember { FocusRequester() }

    BackHandler(enabled = true) {
        if (channels.isNotEmpty()) {
            channels = emptyList()
            statusText = null
        } else {
            onDismiss()
        }
    }

    fun loadPlaylist(url: String) {
        scope.launch {
            isLoading = true
            statusText = strings.loadingM3u
            val res = StreamSniffer.fetchAndParseM3u(url, strings.m3uNoChannels)
            isLoading = false
            res.fold(
                onSuccess = { list ->
                    channels = list
                    statusText = strings.channelsFound(list.size)
                },
                onFailure = { err ->
                    statusText = strings.errorPrefix(err.localizedMessage ?: "")
                }
            )
        }
    }

    LaunchedEffect(initialM3uUrl) {
        if (!initialM3uUrl.isNullOrBlank()) {
            loadPlaylist(initialM3uUrl)
        } else {
            delay(100)
            try { closeFocus.requestFocus() } catch (_: Exception) {}
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB3000000)),
        contentAlignment = Alignment.Center
    ) {
        val isCompact = maxWidth < 720.dp
        Surface(
            modifier = Modifier
                .fillMaxWidth(if (isCompact) 0.94f else 0.82f)
                .fillMaxHeight(if (isCompact) 0.90f else 0.82f),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xF5080B11),
            border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(if (isCompact) 14.dp else 20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (channels.isNotEmpty()) strings.iptvChannelsTitle(channels.size) else strings.iptvPlayerTitle,
                        color = AccentCyan,
                        fontWeight = FontWeight.Black,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (channels.isNotEmpty()) {
                            OverlaySmallButton(text = strings.backToLists, onClick = { channels = emptyList() })
                        }
                        OverlaySmallButton(
                            text = strings.close,
                            onClick = onDismiss,
                            modifier = Modifier.focusRequester(closeFocus)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (statusText != null) {
                    Text(
                        text = statusText ?: "",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                if (isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = AccentCyan)
                    }
                } else if (channels.isNotEmpty()) {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(channels.size) { idx ->
                            val ch = channels[idx]
                            var isFocused by remember { mutableStateOf(false) }
                            Surface(
                                onClick = { onPlayChannel(ch) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { isFocused = it.isFocused },
                                shape = RoundedCornerShape(8.dp),
                                color = if (isFocused) AccentCyan else SearchBarBg,
                                border = BorderStroke(1.dp, if (isFocused) AccentCyan else Color(0x1EFFFFFF))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "▶ ${ch.name}",
                                        color = if (isFocused) BgStart else TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = ch.group,
                                        color = if (isFocused) BgStart.copy(alpha = 0.7f) else TextSecondary,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Add new M3U playlist row
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = newName,
                            onValueChange = { newName = it },
                            placeholder = { Text(strings.listNamePlaceholder, color = TextSecondary) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedBorderColor = AccentCyan,
                                unfocusedBorderColor = Color(0x33FFFFFF)
                            ),
                            modifier = Modifier.weight(0.3f)
                        )
                        OutlinedTextField(
                            value = newUrl,
                            onValueChange = { newUrl = it },
                            placeholder = { Text("https://...playlist.m3u", color = TextSecondary) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedBorderColor = AccentCyan,
                                unfocusedBorderColor = Color(0x33FFFFFF)
                            ),
                            modifier = Modifier.weight(0.55f)
                        )
                        OverlaySmallButton(
                            text = strings.addAndOpen,
                            highlight = true,
                            onClick = {
                                val u = newUrl.trim()
                                if (u.isNotBlank()) {
                                    val n = newName.trim().ifBlank { "IPTV ${playlists.size + 1}" }
                                    val updated = playlists + IptvPlaylistItem(n, u)
                                    playlists = updated
                                    BrowserPrefs.saveIptvPlaylists(context, updated)
                                    newName = ""
                                    loadPlaylist(u)
                                }
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = strings.savedIptvLists,
                        color = TextSecondary,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelSmall
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    if (playlists.isEmpty()) {
                        Text(
                            text = strings.noIptvListsDesc,
                            color = TextSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(playlists.size) { idx ->
                                val pl = playlists[idx]
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = SearchBarBg,
                                    border = BorderStroke(1.dp, Color(0x1EFFFFFF)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(pl.name, color = TextPrimary, fontWeight = FontWeight.Bold)
                                            Text(pl.url, color = TextSecondary, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            OverlaySmallButton(text = strings.open, highlight = true, onClick = { loadPlaylist(pl.url) })
                                            OverlaySmallButton(text = strings.delete, onClick = {
                                                val updated = playlists.filterNot { it == pl }
                                                playlists = updated
                                                BrowserPrefs.saveIptvPlaylists(context, updated)
                                            })
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AboutOverlay(
    strings: UiStrings,
    currentLang: AppLang,
    onSelectLang: (AppLang) -> Unit,
    onOpenUrl: (String) -> Unit,
    onUpdateFound: (ReleaseUpdateInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var isChecking by remember { mutableStateOf(false) }
    var updateStatus by remember { mutableStateOf<String?>(null) }
    val closeFocus = remember { FocusRequester() }

    BackHandler(enabled = true) { onDismiss() }

    LaunchedEffect(Unit) {
        delay(80)
        runCatching { closeFocus.requestFocus() }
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
                .fillMaxWidth(if (isCompact) 0.92f else 0.56f)
                .wrapContentHeight(),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xF8080D1B),
            border = BorderStroke(1.5.dp, AccentCyan.copy(alpha = 0.65f))
        ) {
            Column(
                modifier = Modifier
                    .padding(if (isCompact) 16.dp else 24.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DizdarLogo(size = 44.dp)
                        Column {
                            Text(
                                text = "Dizdar TV Browser",
                                color = AccentCyan,
                                fontWeight = FontWeight.Black,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = strings.versionLabel(BuildConfig.VERSION_NAME),
                                color = TextSecondary,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                    OverlaySmallButton(
                        text = "✕ ${strings.close}",
                        onClick = onDismiss,
                        modifier = Modifier.focusRequester(closeFocus)
                    )
                }

                HorizontalDivider(color = Color(0x22FFFFFF))

                // Developer & License Info
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(strings.developerLabel, color = TextPrimary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                    Text(strings.websiteLabel, color = AccentCyan, style = MaterialTheme.typography.bodySmall)
                    Text(strings.licenseLabel, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                }

                // Language Switcher Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.languageLabel,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodySmall
                    )
                    LanguageSwitcher(currentLang = currentLang, onSelectLang = onSelectLang)
                }

                // Actions Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OverlaySmallButton(
                        text = if (isChecking) strings.checkingUpdates else strings.checkUpdates,
                        highlight = true,
                        onClick = {
                            if (!isChecking) {
                                scope.launch {
                                    isChecking = true
                                    updateStatus = null
                                    when (val res = UpdateChecker.checkForUpdate()) {
                                        is UpdateCheckResult.UpdateAvailable -> {
                                            isChecking = false
                                            onDismiss()
                                            onUpdateFound(res.info)
                                        }
                                        is UpdateCheckResult.UpToDate -> {
                                            isChecking = false
                                            updateStatus = strings.upToDate(res.currentVersion)
                                        }
                                        is UpdateCheckResult.Unavailable -> {
                                            isChecking = false
                                            updateStatus = strings.updateCheckFailed
                                        }
                                    }
                                }
                            }
                        }
                    )
                    OverlaySmallButton(
                        text = "eroldizdar.tr",
                        onClick = {
                            onDismiss()
                            onOpenUrl("https://www.eroldizdar.tr")
                        }
                    )
                }

                if (updateStatus != null) {
                    Text(
                        text = updateStatus ?: "",
                        color = AccentCyan,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
fun UpdateAvailableOverlay(
    info: ReleaseUpdateInfo,
    strings: UiStrings,
    onInstallApk: (String, String) -> Unit,
    onOpenReleasePage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val primaryFocus = remember { FocusRequester() }
    BackHandler(enabled = true) { onDismiss() }

    LaunchedEffect(Unit) {
        delay(80)
        runCatching { primaryFocus.requestFocus() }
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
                .fillMaxWidth(if (isCompact) 0.92f else 0.56f)
                .wrapContentHeight(),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xF8080D1B),
            border = BorderStroke(1.5.dp, AccentCyan)
        ) {
            Column(
                modifier = Modifier.padding(if (isCompact) 16.dp else 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.updateAvailableTitle(info.versionName),
                    color = AccentCyan,
                    fontWeight = FontWeight.Black,
                    style = MaterialTheme.typography.titleMedium
                )
                if (info.releaseNotes.isNotBlank()) {
                    Text(
                        text = strings.releaseNotesLabel,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelMedium
                    )
                    Surface(
                        color = SearchBarBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp)
                    ) {
                        Text(
                            text = info.releaseNotes,
                            color = TextSecondary,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier
                                .padding(12.dp)
                                .verticalScroll(rememberScrollState())
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!info.apkDownloadUrl.isNullOrBlank()) {
                        OverlaySmallButton(
                            text = strings.updateNowApk,
                            highlight = true,
                            modifier = Modifier.focusRequester(primaryFocus),
                            onClick = {
                                onDismiss()
                                onInstallApk(
                                    info.apkDownloadUrl,
                                    info.apkFileName ?: "DizdarTvBrowser-v${info.versionName}.apk"
                                )
                            }
                        )
                    }
                    OverlaySmallButton(
                        text = strings.openOnGithub,
                        highlight = info.apkDownloadUrl.isNullOrBlank(),
                        modifier = if (info.apkDownloadUrl.isNullOrBlank()) Modifier.focusRequester(primaryFocus) else Modifier,
                        onClick = {
                            onDismiss()
                            onOpenReleasePage(info.releaseUrl)
                        }
                    )
                    OverlaySmallButton(
                        text = strings.later,
                        onClick = onDismiss
                    )
                }
            }
        }
    }
}

@Composable
fun OverlaySmallButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    var isFocused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        modifier = modifier.onFocusChanged { isFocused = it.isFocused },
        shape = RoundedCornerShape(8.dp),
        color = when {
            isFocused -> AccentCyan
            highlight -> Color(0x3300E5FF)
            else -> SearchBarBg
        },
        border = BorderStroke(1.dp, if (isFocused || highlight) AccentCyan else Color(0x22FFFFFF))
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                color = if (isFocused) BgStart else TextPrimary,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1
            )
        }
    }
}
