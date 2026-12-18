package com.safechrome.browser.presentation.browser

import android.annotation.SuppressLint
import android.content.Intent
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.safechrome.browser.domain.model.ArticleContent
import com.safechrome.browser.domain.model.Bookmark
import com.safechrome.browser.domain.model.HistoryEntry
import com.safechrome.browser.presentation.MainActivity
import com.safechrome.browser.presentation.bookmark.BookmarkScreen
import com.safechrome.browser.presentation.download.DownloadsScreen
import com.safechrome.browser.presentation.history.HistoryScreen
import com.safechrome.browser.presentation.settings.SettingsScreen
import com.safechrome.browser.webview.SafeWebView
import com.safechrome.browser.webview.VideoPlayer

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled", "NonConstantMutableState")
@Composable
fun BrowserScreen(
    viewModel: BrowserViewModel = hiltViewModel(),
    onWebViewCreated: (WebView, MainActivity.WebAppInterface) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    var showBookmarks by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var showDownloads by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showFindInPage by remember { mutableStateOf(false) }
    var showDesktopMode by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showVideoPlayer by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }

    val customWebView = remember {
        SafeWebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadWithOverviewMode = true
            settings.useWideViewPort = true
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            settings.setSupportZoom(true)
            settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            settings.mediaPlaybackRequiresUserGesture = true
        }
    }

    DisposableEffect(Unit) {
        onWebViewCreated(customWebView, MainActivity.WebAppInterface())
        onDispose {
            customWebView.stopLoading()
            customWebView.removeAllViews()
            customWebView.destroy()
        }
    }

    LaunchedEffect(customWebView.currentUrl.value) {
        viewModel.onPageStarted(customWebView.currentUrl.value, customWebView.currentTitle.value)
    }

    LaunchedEffect(customWebView.progress.value) {
        viewModel.onProgressChanged(customWebView.progress.value)
    }

    LaunchedEffect(uiState.showReadingMode) {
        if (uiState.showReadingMode && uiState.readingArticle != null) {
            customWebView.visibility = WebView.GONE
        } else {
            customWebView.visibility = WebView.VISIBLE
        }
    }

    LaunchedEffect(showDesktopMode) {
        val userAgent = if (showDesktopMode) {
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
        } else {
            "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
        }
        customWebView.settings.userAgentString = userAgent
        if (customWebView.currentUrl.value != null) {
            customWebView.reload()
        }
    }

    if (showSettings) {
        SettingsScreen(onNavigateBack = { showSettings = false })
        return
    }

    if (showDownloads) {
        DownloadsScreen(onNavigateBack = { showDownloads = false })
        return
    }

    if (showBookmarks) {
        BookmarkScreen(
            onNavigateBack = { showBookmarks = false },
            onOpenUrl = { url -> customWebView.loadUrl(url) }
        )
        return
    }

    if (showHistory) {
        HistoryScreen(
            onNavigateBack = { showHistory = false },
            onOpenUrl = { url -> customWebView.loadUrl(url) }
        )
        return
    }

    if (showVideoPlayer && customWebView.videoUrl.value != null) {
        VideoPlayer(
            videoUrl = customWebView.videoUrl.value!!,
            title = uiState.currentTitle.ifEmpty { "Video" },
            onClose = { showVideoPlayer = false }
        )
        return
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        OutlinedTextField(
                            value = uiState.currentUrl,
                            onValueChange = { },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Search or enter URL") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri,
                                imeAction = ImeAction.Go
                            ),
                            keyboardActions = KeyboardActions(
                                onGo = {
                                    focusManager.clearFocus()
                                    val url = viewModel.processUrl(uiState.currentUrl)
                                    if (viewModel.isValidUrl(url)) {
                                        if (viewModel.shouldBlockUrl(url)) {
                                            viewModel.setError("This site is blocked by security settings")
                                        } else {
                                            val httpsUrl = viewModel.getHttpsUrl(url) ?: url
                                            customWebView.loadUrl(httpsUrl)
                                        }
                                    } else {
                                        viewModel.setError("Invalid URL format")
                                    }
                                }
                            ),
                            leadingIcon = {
                                Icon(
                                    imageVector = if (uiState.currentUrl.startsWith("https")) Icons.Default.Lock else Icons.Default.LockOpen,
                                    contentDescription = "Security Status",
                                    tint = if (uiState.currentUrl.startsWith("https")) Color.Green else Color.Yellow
                                )
                            },
                            trailingIcon = {
                                if (uiState.isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    IconButton(onClick = { showFindInPage = true }) {
                                        Icon(Icons.Default.Search, "Find in Page")
                                    }
                                }
                            }
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = { showDesktopMode = !showDesktopMode }
                        ) {
                            Icon(
                                imageVector = if (showDesktopMode) Icons.Default.DesktopWindows else Icons.Default.Smartphone,
                                contentDescription = "Toggle Desktop Mode"
                            )
                        }
                        IconButton(onClick = { showSettings = true }) {
                            Icon(Icons.Default.Settings, "Settings")
                        }
                    }
                )

                if (uiState.progress in 1..99) {
                    LinearProgressIndicator(
                        progress = uiState.progress / 100f,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    icon = { Icon(Icons.Default.ArrowBack, "Back") },
                    label = { Text("Back") },
                    selected = false,
                    onClick = { if (uiState.canGoBack) customWebView.goBack() },
                    enabled = uiState.canGoBack
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.ArrowForward, "Forward") },
                    label = { Text("Forward") },
                    selected = false,
                    onClick = { if (uiState.canGoForward) customWebView.goForward() },
                    enabled = uiState.canGoForward
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Home, "Home") },
                    label = { Text("Home") },
                    selected = false,
                    onClick = { customWebView.loadUrl(viewModel.homeUrl) }
                )
                NavigationBarItem(
                    icon = {
                        if (uiState.hasVideo) {
                            BadgedBox(badge = { Badge { } }) {
                                Icon(Icons.Default.PlayCircle, "Video")
                            }
                        } else {
                            Icon(Icons.Default.PlayCircle, "Video")
                        }
                    },
                    label = { Text("Video") },
                    selected = false,
                    onClick = {
                        val videoUrl = customWebView.videoUrl.value
                        if (videoUrl != null) {
                            showVideoPlayer = true
                        } else if (uiState.hasVideo) {
                            viewModel.setError("No video URL detected. Try reloading the page.")
                        } else {
                            viewModel.setError("No video found on this page.")
                        }
                    }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.MoreVert, "More") },
                    label = { Text("More") },
                    selected = false,
                    onClick = { showMoreMenu = true }
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (uiState.showReadingMode && uiState.readingArticle != null) {
                ReadingModeView(
                    article = uiState.readingArticle!!,
                    onExit = { viewModel.exitReadingMode() }
                )
            } else {
                AndroidView(
                    factory = { customWebView },
                    modifier = Modifier.fillMaxSize(),
                    update = { webView ->
                        viewModel.onNavigationStateChanged(
                            webView.canGoBack(),
                            webView.canGoForward()
                        )
                        viewModel.onVideoDetected(webView.hasVideo.value)
                    }
                )
            }
        }
    }

    if (showMoreMenu) {
        ModalBottomSheet(
            onDismissRequest = { showMoreMenu = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 32.dp)
            ) {
                ListItem(
                    headlineContent = { Text("Bookmarks") },
                    leadingContent = { Icon(Icons.Default.Bookmark, null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            showMoreMenu = false
                            showBookmarks = true
                        }
                )
                ListItem(
                    headlineContent = { Text("History") },
                    leadingContent = { Icon(Icons.Default.History, null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            showMoreMenu = false
                            showHistory = true
                        }
                )
                ListItem(
                    headlineContent = { Text("Downloads") },
                    leadingContent = { Icon(Icons.Default.Download, null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            showMoreMenu = false
                            showDownloads = true
                        }
                )
                ListItem(
                    headlineContent = { Text("Find in Page") },
                    leadingContent = { Icon(Icons.Default.Search, null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            showMoreMenu = false
                            showFindInPage = true
                        }
                )
                ListItem(
                    headlineContent = { Text("Reading Mode") },
                    leadingContent = { Icon(Icons.Default.MenuBook, null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            showMoreMenu = false
                            customWebView.extractArticleContent { article ->
                                if (article != null) {
                                    viewModel.enterReadingMode(article)
                                } else {
                                    viewModel.setError("No readable article found on this page")
                                }
                            }
                        }
                )
                Divider()
                ListItem(
                    headlineContent = { Text(if (uiState.isBookmarked) "Remove Bookmark" else "Add Bookmark") },
                    leadingContent = {
                        Icon(
                            if (uiState.isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            null
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            viewModel.toggleBookmark()
                            showMoreMenu = false
                        }
                )
                ListItem(
                    headlineContent = { Text("Share") },
                    leadingContent = { Icon(Icons.Default.Share, null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            showMoreMenu = false
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, uiState.currentUrl)
                                putExtra(Intent.EXTRA_SUBJECT, uiState.currentTitle)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share via"))
                        }
                )
                ListItem(
                    headlineContent = { Text("Desktop Site: ${if (showDesktopMode) "On" else "Off"}") },
                    leadingContent = { Icon(Icons.Default.DesktopWindows, null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            showDesktopMode = !showDesktopMode
                            showMoreMenu = false
                        }
                )
            }
        }
    }

    if (showFindInPage) {
        AlertDialog(
            onDismissRequest = { showFindInPage = false },
            title = { Text("Find in Page") },
            text = {
                OutlinedTextField(
                    value = findQuery,
                    onValueChange = { findQuery = it },
                    placeholder = { Text("Enter search term") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            performFindInPage(customWebView, findQuery)
                            showFindInPage = false
                        }
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        performFindInPage(customWebView, findQuery)
                        showFindInPage = false
                    }
                ) {
                    Text("Find")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFindInPage = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (uiState.error != null) {
        AlertDialog(
            onDismissRequest = { viewModel.clearError() },
            title = { Text("Error") },
            text = { Text(uiState.error!!) },
            confirmButton = {
                TextButton(onClick = { viewModel.clearError() }) {
                    Text("OK")
                }
            }
        )
    }
}

private fun performFindInPage(webView: WebView, query: String) {
    if (query.isEmpty()) return
    val escapedQuery = query
        .replace("\\", "\\\\")
        .replace("'", "\\'")
        .replace("\n", "\\n")
        .replace("\r", "\\r")
    webView.evaluateJavascript(
        "window.find('$escapedQuery', false, false, true, false, true, false)",
        null
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadingModeView(
    article: ArticleContent,
    onExit: () -> Unit
) {
    var fontSize by remember { mutableIntStateOf(18) }
    var selectedTheme by remember { mutableStateOf(ReadingTheme.LIGHT) }

    val backgroundColor = when (selectedTheme) {
        ReadingTheme.LIGHT -> Color.White
        ReadingTheme.SEPIA -> Color(0xFFF4ECD8)
        ReadingTheme.DARK -> Color(0xFF1A1A1A)
    }

    val textColor = when (selectedTheme) {
        ReadingTheme.LIGHT -> Color(0xFF333333)
        ReadingTheme.SEPIA -> Color(0xFF5B4636)
        ReadingTheme.DARK -> Color(0xFFE0E0E0)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        TopAppBar(
            title = { Text("Reading Mode", color = textColor) },
            navigationIcon = {
                IconButton(onClick = onExit) {
                    Icon(Icons.Default.Close, "Exit", tint = textColor)
                }
            },
            actions = {
                IconButton(onClick = { fontSize = maxOf(12, fontSize - 2) }) {
                    Text("A-", color = textColor, style = MaterialTheme.typography.bodySmall)
                }
                IconButton(onClick = { fontSize = minOf(28, fontSize + 2) }) {
                    Text("A+", color = textColor, style = MaterialTheme.typography.bodyLarge)
                }
                IconButton(
                    onClick = {
                        selectedTheme = when (selectedTheme) {
                            ReadingTheme.LIGHT -> ReadingTheme.SEPIA
                            ReadingTheme.SEPIA -> ReadingTheme.DARK
                            ReadingTheme.DARK -> ReadingTheme.LIGHT
                        }
                    }
                ) {
                    Icon(
                        when (selectedTheme) {
                            ReadingTheme.LIGHT -> Icons.Default.WbSunny
                            ReadingTheme.SEPIA -> Icons.Default.LightMode
                            ReadingTheme.DARK -> Icons.Default.DarkMode
                        },
                        "Theme",
                        tint = textColor
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = backgroundColor
            )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Text(
                text = article.title,
                style = MaterialTheme.typography.headlineMedium,
                color = textColor
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                article.author?.let { author ->
                    Text(
                        text = "By $author",
                        style = MaterialTheme.typography.bodyMedium,
                        color = textColor.copy(alpha = 0.7f)
                    )
                    Text(" • ", color = textColor.copy(alpha = 0.7f))
                }
                Text(
                    text = "${article.estimatedReadTime} min read",
                    style = MaterialTheme.typography.bodyMedium,
                    color = textColor.copy(alpha = 0.7f)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            LazyColumn {
                item {
                    Text(
                        text = article.content,
                        style = MaterialTheme.typography.bodyLarge,
                        color = textColor,
                        fontSize = fontSize.sp
                    )
                }
            }
        }
    }
}

private val Int.sp: androidx.compose.ui.unit.TextUnit
    get() = androidx.compose.ui.unit.TextUnit(this.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp)

enum class ReadingTheme {
    LIGHT, SEPIA, DARK
}

@Composable
fun BookmarksDialog(
    bookmarks: List<Bookmark>,
    onDismiss: () -> Unit,
    onBookmarkClick: (Bookmark) -> Unit,
    onDeleteBookmark: (Bookmark) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Bookmarks") },
        text = {
            if (bookmarks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No bookmarks yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn {
                    items(bookmarks) { bookmark ->
                        ListItem(
                            headlineContent = { Text(bookmark.title) },
                            supportingContent = { Text(bookmark.url, maxLines = 1) },
                            trailingContent = {
                                IconButton(onClick = { onDeleteBookmark(bookmark) }) {
                                    Icon(Icons.Default.Delete, "Delete")
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onBookmarkClick(bookmark) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
fun HistoryDialog(
    history: List<HistoryEntry>,
    onDismiss: () -> Unit,
    onHistoryClick: (HistoryEntry) -> Unit,
    onDeleteHistory: (HistoryEntry) -> Unit,
    onClearHistory: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("History") },
        text = {
            if (history.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No history yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn {
                    items(history) { entry ->
                        ListItem(
                            headlineContent = { Text(entry.title) },
                            supportingContent = { Text(entry.url, maxLines = 1) },
                            trailingContent = {
                                IconButton(onClick = { onDeleteHistory(entry) }) {
                                    Icon(Icons.Default.Delete, "Delete")
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onHistoryClick(entry) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
        dismissButton = {
            TextButton(onClick = onClearHistory) {
                Text("Clear All")
            }
        }
    )
}
