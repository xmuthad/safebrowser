package com.safechrome.browser.webview

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.webkit.*
import com.safechrome.browser.domain.model.ArticleContent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONObject

@SuppressLint("SetJavaScriptEnabled")
class SafeWebView(context: Context) : WebView(context) {

    private val _canGoBack = MutableStateFlow(false)
    val canGoBack: StateFlow<Boolean> = _canGoBack

    private val _canGoForward = MutableStateFlow(false)
    val canGoForward: StateFlow<Boolean> = _canGoForward

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _progress = MutableStateFlow(0)
    val progress: StateFlow<Int> = _progress

    private val _currentUrl = MutableStateFlow<String?>(null)
    val currentUrl: StateFlow<String?> = _currentUrl

    private val _currentTitle = MutableStateFlow<String?>(null)
    val currentTitle: StateFlow<String?> = _currentTitle

    private val _hasVideo = MutableStateFlow(false)
    val hasVideo: StateFlow<Boolean> = _hasVideo

    private val _videoUrl = MutableStateFlow<String?>(null)
    val videoUrl: StateFlow<String?> = _videoUrl

    init {
        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
            loadWithOverviewMode = true
            useWideViewPort = true
            allowFileAccess = false
            allowContentAccess = false
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            mediaPlaybackRequiresUserGesture = true
        }

        webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                _isLoading.value = true
                _currentUrl.value = url
                _videoUrl.value = null
                updateNavigationState()
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                _isLoading.value = false
                _currentUrl.value = url
                updateNavigationState()
                detectVideo()
            }

            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val req = request ?: return false
                val scheme = req.url.scheme?.lowercase()

                if (scheme == "http" || scheme == "https" || scheme == "about") {
                    return false
                }

                return true
            }
        }

        webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                _progress.value = newProgress
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                _currentTitle.value = title
            }
        }
    }

    private fun updateNavigationState() {
        _canGoBack.value = canGoBack()
        _canGoForward.value = canGoForward()
    }

    private fun detectVideo() {
        evaluateJavascript(
            """
            (function() {
                var video = document.querySelector('video');
                if (!video) return JSON.stringify({found: false, url: null});
                var src = video.src || video.querySelector('source')?.src || '';
                return JSON.stringify({found: true, url: src});
            })();
            """.trimIndent()
        ) { result ->
            try {
                val json = result?.trim()?.removeSurrounding("\"", "\"")?.replace("\\\"", "\"") ?: return@evaluateJavascript
                val obj = JSONObject(json)
                _hasVideo.value = obj.optBoolean("found", false)
                val url = obj.optString("url", "")
                _videoUrl.value = if (url.isNotEmpty() && url != "null") url else null
            } catch (e: Exception) {
                _hasVideo.value = false
                _videoUrl.value = null
            }
        }
    }

    fun extractArticleContent(callback: (ArticleContent?) -> Unit) {
        evaluateJavascript(
            """
            (function() {
                function cleanText(text) {
                    return text.replace(/\\s+/g, ' ').trim();
                }

                function getMetaContent(name) {
                    var meta = document.querySelector('meta[name="' + name + '"], meta[property="og:' + name + '"]');
                    return meta ? meta.getAttribute('content') : null;
                }

                var article = document.querySelector('article, [role="article"], .article, .post, .entry, main');
                var paragraphs = [];

                if (article) {
                    paragraphs = Array.from(article.querySelectorAll('p, h2, h3, h4, li'));
                }

                if (paragraphs.length < 3) {
                    paragraphs = Array.from(document.querySelectorAll('p, h2, h3, h4'));
                }

                var content = [];
                paragraphs.forEach(function(el) {
                    var text = cleanText(el.textContent);
                    var tagName = el.tagName.toLowerCase();
                    if (text.length > 30) {
                        if (tagName === 'li') {
                            content.push('• ' + text);
                        } else if (['h2', 'h3', 'h4'].includes(tagName)) {
                            content.push('\\n## ' + text + '\\n');
                        } else {
                            content.push(text);
                        }
                    }
                });

                var title = getMetaContent('title') || getMetaContent('og:title') || document.title || '';
                var author = getMetaContent('author') || null;
                var description = getMetaContent('description') || getMetaContent('og:description') || '';
                var imageURL = getMetaContent('image') || null;

                var bodyContent = content.join('\\n\\n');
                if (bodyContent.length < 200 && description.length > 50) {
                    bodyContent = description;
                }

                var wordCount = bodyContent.split(/\\s+/).length;
                var readTime = Math.max(1, Math.ceil(wordCount / 200));

                return JSON.stringify({
                    title: cleanText(title),
                    author: author ? cleanText(author) : null,
                    content: bodyContent,
                    imageURL: imageURL,
                    readTime: readTime,
                    url: window.location.href
                });
            })();
            """.trimIndent()
        ) { jsonString ->
            try {
                val cleanJson = jsonString?.trim()?.removeSurrounding("\"", "\"")?.replace("\\\"", "\"") ?: return@evaluateJavascript
                val article = parseArticleFromJson(cleanJson)
                callback(article)
            } catch (e: Exception) {
                callback(null)
            }
        }
    }

    private fun parseArticleFromJson(json: String): ArticleContent? {
        return try {
            val obj = JSONObject(json)
            val title = obj.optString("title", "")
            val content = obj.optString("content", "")
            if (title.isEmpty() || content.length < 100) return null

            ArticleContent(
                title = title,
                author = obj.takeIf { it.has("author") && !it.isNull("author") }?.optString("author"),
                content = content,
                url = obj.optString("url", ""),
                imageUrl = obj.takeIf { it.has("imageURL") && !it.isNull("imageURL") }?.optString("imageURL"),
                articleImages = emptyList(),
                estimatedReadTime = obj.optInt("readTime", 1),
                videoUrl = null
            )
        } catch (e: Exception) {
            null
        }
    }
}
