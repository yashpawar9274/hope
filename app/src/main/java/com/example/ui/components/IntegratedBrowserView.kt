package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.view.ViewGroup
import android.webkit.*
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.HopeViewModel
import com.example.ui.WebTab
import com.example.ui.theme.*
import kotlinx.coroutines.flow.collectLatest

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun IntegratedBrowserView(
    viewModel: HopeViewModel,
    modifier: Modifier = Modifier,
    onCloseBrowser: () -> Unit = {}
) {
    val tabs by viewModel.browserTabs.collectAsState()
    val activeIndex by viewModel.activeTabIndex.collectAsState()
    val urlInput by viewModel.currentUrlInput.collectAsState()
    val pageTitle by viewModel.browserPageTitle.collectAsState()
    val loadingProgress by viewModel.browserLoadingProgress.collectAsState()

    var webViewInstance by remember { mutableStateOf<WebView?>(null) }
    val focusManager = LocalFocusManager.current
    var isEditingUrl by remember { mutableStateOf(false) }
    var textInputUrl by remember { mutableStateOf(urlInput) }

    LaunchedEffect(urlInput) {
        if (!isEditingUrl) {
            textInputUrl = urlInput
        }
    }

    // Listen to ViewModel WebActions
    LaunchedEffect(viewModel) {
        viewModel.webAction.collectLatest { action ->
            when (action) {
                is HopeViewModel.WebAction.LoadUrl -> {
                    webViewInstance?.loadUrl(action.url)
                }
                is HopeViewModel.WebAction.GoBack -> {
                    if (webViewInstance?.canGoBack() == true) {
                        webViewInstance?.goBack()
                    }
                }
                is HopeViewModel.WebAction.GoForward -> {
                    if (webViewInstance?.canGoForward() == true) {
                        webViewInstance?.goForward()
                    }
                }
                is HopeViewModel.WebAction.Reload -> {
                    webViewInstance?.reload()
                }
                is HopeViewModel.WebAction.EvaluateJs -> {
                    webViewInstance?.evaluateJavascript(action.script) { result ->
                        action.callback(result ?: "")
                    }
                }
            }
        }
    }

    Card(
        modifier = modifier
            .fillMaxSize()
            .testTag("integrated_browser_container"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SleekSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, SleekBorder)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Browser Navigation Controls & Address Bar
            Surface(
                color = SleekSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = { viewModel.browserGoBack() },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = SleekTextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        IconButton(
                            onClick = { viewModel.browserGoForward() },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Forward",
                                tint = SleekTextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        IconButton(
                            onClick = { viewModel.browserReload() },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = if (loadingProgress < 100 && loadingProgress > 0) Icons.Default.Close else Icons.Default.Refresh,
                                contentDescription = "Reload",
                                tint = SleekTextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        IconButton(
                            onClick = { viewModel.browserGoHome() },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Home,
                                contentDescription = "Home",
                                tint = SleekEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // Address Field
                        OutlinedTextField(
                            value = textInputUrl,
                            onValueChange = {
                                isEditingUrl = true
                                textInputUrl = it
                            },
                            singleLine = true,
                            leadingIcon = {
                                Icon(
                                    imageVector = if (textInputUrl.startsWith("https")) Icons.Default.Lock else Icons.Default.Search,
                                    contentDescription = null,
                                    tint = if (textInputUrl.startsWith("https")) SleekEmerald else SleekSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            trailingIcon = {
                                if (textInputUrl.isNotBlank()) {
                                    IconButton(
                                        onClick = {
                                            isEditingUrl = false
                                            focusManager.clearFocus()
                                            viewModel.openUrlInBrowser(textInputUrl, "Browsing...")
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ArrowForward,
                                            contentDescription = "Go",
                                            tint = SleekPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri,
                                imeAction = ImeAction.Go
                            ),
                            keyboardActions = KeyboardActions(
                                onGo = {
                                    isEditingUrl = false
                                    focusManager.clearFocus()
                                    viewModel.openUrlInBrowser(textInputUrl, "Browsing...")
                                }
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("browser_address_bar"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SleekPrimary,
                                unfocusedBorderColor = SleekBorder,
                                focusedContainerColor = SleekBackground,
                                unfocusedContainerColor = SleekBackground,
                                focusedTextColor = SleekTextPrimary,
                                unfocusedTextColor = SleekTextPrimary
                            )
                        )

                        // Bookmark Button
                        IconButton(
                            onClick = { viewModel.addCurrentPageToBookmarks() },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.BookmarkBorder,
                                contentDescription = "Bookmark",
                                tint = SleekSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // Close / Minimize Browser
                        IconButton(
                            onClick = onCloseBrowser,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close Browser",
                                tint = SleekTextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Progress Bar
                    if (loadingProgress in 1..99) {
                        LinearProgressIndicator(
                            progress = { loadingProgress / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp),
                            color = SleekPrimary,
                            trackColor = Color.Transparent
                        )
                    }
                }
            }

            // 2. Tab Bar Strip
            Surface(
                color = SleekBackground,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tabs.forEachIndexed { index, tab ->
                        val isSelected = index == activeIndex
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) SleekPrimary.copy(alpha = 0.2f) else SleekSurfaceVariant,
                            border = if (isSelected) androidx.compose.foundation.BorderStroke(1.dp, SleekPrimary.copy(alpha = 0.6f)) else androidx.compose.foundation.BorderStroke(1.dp, SleekBorder),
                            modifier = Modifier
                                .clickable { viewModel.selectTab(index) }
                                .testTag("browser_tab_$index")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = tab.title.ifBlank { "New Tab" },
                                    color = if (isSelected) SleekPrimary else SleekTextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 120.dp)
                                )
                                if (tabs.size > 1) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Close tab",
                                        tint = SleekTextSecondary,
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clickable { viewModel.closeTab(index) }
                                    )
                                }
                            }
                        }
                    }

                    // Add Tab Button
                    IconButton(
                        onClick = { viewModel.createNewTab() },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "New Tab",
                            tint = SleekPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // 3. Quick Launcher Bookmarks Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                QuickLaunchChip("YouTube", "https://www.youtube.com", Color(0xFFEF4444)) {
                    viewModel.openUrlInBrowser(it, "YouTube")
                }
                QuickLaunchChip("Google", "https://www.google.com", Color(0xFF60A5FA)) {
                    viewModel.openUrlInBrowser(it, "Google")
                }
                QuickLaunchChip("ChatGPT", "https://chatgpt.com", SleekEmerald) {
                    viewModel.openUrlInBrowser(it, "ChatGPT")
                }
                QuickLaunchChip("GitHub", "https://github.com", SleekSecondary) {
                    viewModel.openUrlInBrowser(it, "GitHub")
                }
                QuickLaunchChip("Wikipedia", "https://wikipedia.org", SleekPrimary) {
                    viewModel.openUrlInBrowser(it, "Wikipedia")
                }
                QuickLaunchChip("Reddit", "https://reddit.com", Color(0xFFF97316)) {
                    viewModel.openUrlInBrowser(it, "Reddit")
                }
            }

            // 4. Real Android WebView Engine
            Box(modifier = Modifier.weight(1f)) {
                AndroidView(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("native_webview"),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.mediaPlaybackRequiresUserGesture = false
                            settings.useWideViewPort = true
                            settings.loadWithOverviewMode = true
                            settings.builtInZoomControls = true
                            settings.displayZoomControls = false
                            settings.userAgentString = settings.userAgentString + " HopeAI/1.0"

                            webViewClient = object : WebViewClient() {
                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    super.onPageStarted(view, url, favicon)
                                    url?.let { viewModel.onBrowserUrlChanged(it, view?.title) }
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    url?.let { viewModel.onBrowserUrlChanged(it, view?.title) }
                                }
                            }

                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    super.onProgressChanged(view, newProgress)
                                    viewModel.setBrowserLoadingProgress(newProgress)
                                }

                                override fun onReceivedTitle(view: WebView?, title: String?) {
                                    super.onReceivedTitle(view, title)
                                    title?.let { viewModel.onBrowserUrlChanged(view?.url ?: "", it) }
                                }
                            }

                            webViewInstance = this
                            val currentActiveTab = tabs.getOrNull(activeIndex)
                            loadUrl(currentActiveTab?.url ?: "https://www.google.com")
                        }
                    },
                    update = { view ->
                        webViewInstance = view
                    }
                )

                // 5. Floating "Ask Myraa about this page" Button
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = SleekSurface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, SleekPrimary),
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier
                            .clickable {
                                // Extract visible document text and summarize with Gemini
                                webViewInstance?.evaluateJavascript(
                                    "(function() { return document.body ? document.body.innerText.substring(0, 3500) : ''; })()"
                                ) { rawText ->
                                    val cleanText = rawText?.removeSurrounding("\"")?.replace("\\n", "\n") ?: pageTitle
                                    viewModel.analyzeCurrentWebPage(cleanText)
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Summarize page",
                            tint = SleekPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Explain this page",
                            color = SleekTextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun QuickLaunchChip(
    name: String,
    url: String,
    accentColor: Color,
    onLaunch: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = SleekSurfaceVariant,
        border = androidx.compose.foundation.BorderStroke(1.dp, SleekBorder),
        modifier = Modifier.clickable { onLaunch(url) }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
            Text(
                text = name,
                color = SleekTextPrimary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

