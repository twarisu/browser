package com.tw.browser.viewmodel

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.PermissionRequest
import android.webkit.SslErrorHandler
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import com.tw.browser.data.BrowserSettings
import com.tw.browser.data.ContextMenuTarget
import com.tw.browser.engine.TwEngineBridge
import com.tw.browser.engine.TwExternalNavigationHandler
import com.tw.browser.engine.TwInternalPages
import com.tw.browser.engine.TwNativeCore
import com.tw.browser.engine.TwNavigationStateMachine
import com.tw.browser.engine.TwUrlParser
import java.io.ByteArrayInputStream
import java.io.File

enum class JsDialogKind { ALERT, CONFIRM, PROMPT }

data class JsDialogRequest(
    val kind: JsDialogKind,
    val origin: String,
    val message: String,
    val defaultPromptValue: String = "",
    val jsResult: JsResult? = null,
    val jsPromptResult: JsPromptResult? = null,
)

interface WebViewCallbacks {
    fun onPageStarted(tabId: String, url: String)
    fun onPageFinished(tabId: String, url: String, title: String, canGoBack: Boolean, canGoForward: Boolean, sslSummary: String)
    fun onProgressChanged(tabId: String, progress: Int)
    fun onTitleReceived(tabId: String, title: String)
    fun onFaviconReceived(tabId: String, icon: Bitmap?)
    fun onInternalRouteRequested(tabId: String, normalizedUrl: String)
    fun onDownloadStarted(url: String, fileName: String, mimeType: String, contentLength: Long)
    fun onLongPressTarget(target: ContextMenuTarget)
    fun onFindMatchesUpdated(activeIndex: Int, totalCount: Int)
    fun onShowCustomFullscreenView(view: View, callback: WebChromeClient.CustomViewCallback)
    fun onHideCustomFullscreenView()
    fun onScrollChanged(tabId: String, scrollY: Int, oldScrollY: Int)
    fun onJsDialogRequested(request: JsDialogRequest)
    fun onPopupRedirectBlocked(blockedUrl: String)
    fun onAudioStateProbed(tabId: String, isPlayingAudio: Boolean)
    fun onExternalAppPromptRequested(tabId: String, result: TwExternalNavigationHandler.NavigationResult)
    fun onExternalAppMissing(url: String)
    fun onCreateChildWindow(parentTabId: String, isDialog: Boolean, isIncognito: Boolean): WebView?
    fun onCloseChildWindow(tabId: String)
    fun onPopupWindowBlocked(parentTabId: String)
    fun onDebugNote(message: String)
}

class WebViewManager(
    private val appContext: Context,
    private val callbacks: WebViewCallbacks,
) {
    private val webViews = mutableMapOf<String, WebView>()
    private val lastLoadedUrl = mutableMapOf<String, String>()
    private val lastAppliedSignature = mutableMapOf<String, String>()
    private val tabDesktopFlags = mutableMapOf<String, Boolean>()
    private val tabMutedFlags = mutableMapOf<String, Boolean>()
    private val tabIsChildWindow = mutableSetOf<String>()

    // Per-tab Chromium-inspired Navigation, Redirect Chain & Popup Rate-Limit State Machine
    private val navStates = mutableMapOf<String, TwNavigationStateMachine>()
    // Tracks URLs explicitly loaded from Omnibox / Bookmarks / Shortcuts / User Cancel so they stay in browser
    private val directBrowserLoadHost = mutableMapOf<String, String>()
    private val directBrowserLoadMs = mutableMapOf<String, Long>()

    private fun navStateOf(tabId: String): TwNavigationStateMachine =
        navStates.getOrPut(tabId) { TwNavigationStateMachine() }

    /**
     * A popup / target=_blank child window inherits the parent's user gesture.
     * WebView does not propagate hasGesture() to the popup's first navigation, so without
     * this the child tab looks gesture-less and verified app links never hand off from it.
     */
    fun markChildWindowUserGesture(tabId: String) {
        navStateOf(tabId).onUserGesture(System.currentTimeMillis())
    }

    fun markChildWindow(tabId: String) {
        tabIsChildWindow.add(tabId)
    }

    @Volatile
    private var latestSettings: BrowserSettings = BrowserSettings()

    fun getOrCreateWebView(
        tabId: String,
        isIncognito: Boolean,
        isDesktopSite: Boolean,
        settings: BrowserSettings,
        darkMode: Boolean,
    ): WebView {
        tabDesktopFlags[tabId] = isDesktopSite
        val existing = webViews[tabId]
        if (existing != null) {
            applySettingsIfChanged(tabId, existing, isIncognito, isDesktopSite, settings, darkMode)
            return existing
        }

        val webView = object : WebView(appContext) {
            override fun onScrollChanged(l: Int, t: Int, oldl: Int, oldt: Int) {
                super.onScrollChanged(l, t, oldl, oldt)
                callbacks.onScrollChanged(tabId, t, oldt)
            }

            override fun onTouchEvent(event: MotionEvent?): Boolean {
                if (event?.action == MotionEvent.ACTION_UP || event?.action == MotionEvent.ACTION_DOWN) {
                    navStateOf(tabId).onUserGesture(System.currentTimeMillis())
                }
                return super.onTouchEvent(event)
            }
        }.apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            isFocusable = true
            isFocusableInTouchMode = true
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS

            setFindListener { activeMatchOrdinal, numberOfMatches, _ ->
                callbacks.onFindMatchesUpdated(
                    activeIndex = if (numberOfMatches > 0) activeMatchOrdinal + 1 else 0,
                    totalCount = numberOfMatches,
                )
            }

            setOnLongClickListener { view ->
                val wv = view as? WebView ?: return@setOnLongClickListener false
                val hit = wv.hitTestResult
                val extra = hit.extra ?: return@setOnLongClickListener false
                when (hit.type) {
                    WebView.HitTestResult.SRC_ANCHOR_TYPE -> {
                        val ext = TwUrlParser.extractFileExtension(extra, null, null)
                        val isImg = TwUrlParser.isImageFile(extra, null, null)
                        callbacks.onLongPressTarget(
                            ContextMenuTarget(
                                url = extra,
                                title = TwUrlParser.extractHost(extra),
                                isImage = isImg,
                                imageUrl = if (isImg) extra else null,
                                extension = if (ext == "FILE") "LINK" else ext,
                                isLink = true,
                            ),
                        )
                        true
                    }
                    WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE -> {
                        val msg = Message.obtain(
                            Handler(Looper.getMainLooper()) { m ->
                                val href = m.data?.getString("url")?.takeIf { it.isNotBlank() } ?: extra
                                val imgSrc = m.data?.getString("src")?.takeIf { it.isNotBlank() } ?: extra
                                val linkTitle = m.data?.getString("title")?.takeIf { it.isNotBlank() }
                                    ?: TwUrlParser.extractHost(href)
                                val ext = TwUrlParser.extractFileExtension(imgSrc, null, "image/*")
                                callbacks.onLongPressTarget(
                                    ContextMenuTarget(
                                        url = href,
                                        title = linkTitle,
                                        isImage = true,
                                        imageUrl = imgSrc,
                                        extension = if (ext == "FILE") "IMG" else ext,
                                        isLink = true,
                                    ),
                                )
                                true
                            },
                        )
                        wv.requestFocusNodeHref(msg)
                        true
                    }
                    WebView.HitTestResult.IMAGE_TYPE -> {
                        val ext = TwUrlParser.extractFileExtension(extra, null, "image/*")
                        callbacks.onLongPressTarget(
                            ContextMenuTarget(
                                url = extra,
                                title = extra.substringAfterLast('/').substringBefore('?').ifBlank { "Image" },
                                isImage = true,
                                imageUrl = extra,
                                extension = if (ext == "FILE") "IMG" else ext,
                                isLink = false,
                            ),
                        )
                        true
                    }
                    else -> false
                }
            }

            setDownloadListener { url, userAgent, contentDisposition, mimeType, contentLength ->
                val guessedName = URLUtil.guessFileName(url, contentDisposition, mimeType)
                callbacks.onDownloadStarted(
                    url = url,
                    fileName = guessedName,
                    mimeType = mimeType ?: "application/octet-stream",
                    contentLength = contentLength.coerceAtLeast(0L),
                )
            }

            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                    return runCatching {
                        val cfg = latestSettings
                        if (cfg.adBlockEnabled && !request.isForMainFrame) {
                            val reqUrl = request.url?.toString() ?: return null
                            if (reqUrl.startsWith("http://") || reqUrl.startsWith("https://")) {
                                val pageHost = TwUrlParser.extractHost(lastLoadedUrl[tabId])
                                if (TwNativeCore.shouldBlockRequest(reqUrl, pageHost)) {
                                    return WebResourceResponse(
                                        "text/plain",
                                        "utf-8",
                                        204,
                                        "Blocked by TW Native C++ Shield",
                                        emptyMap(),
                                        ByteArrayInputStream(ByteArray(0)),
                                    )
                                }
                            }
                        }
                        super.shouldInterceptRequest(view, request)
                    }.getOrNull()
                }

                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    val reqUrl = request.url?.toString() ?: return false
                    if (reqUrl.startsWith("tw://", ignoreCase = true)) {
                        callbacks.onInternalRouteRequested(tabId, TwUrlParser.normalizeInternalUrl(reqUrl))
                        return true
                    }

                    val now = System.currentTimeMillis()
                    val navState = navStateOf(tabId)
                    val currentUrl = lastLoadedUrl[tabId] ?: ""
                    val currentHost = TwUrlParser.extractHost(currentUrl)
                    val targetHost = TwUrlParser.extractHost(reqUrl)
                    val cfg = latestSettings
                    val hasUserGesture = navState.hasRecentUserGesture(now, request.hasGesture())

                    // Check if this navigation is from an explicit Omnibox / Bookmark / "Stay in browser" load
                    val directHost = directBrowserLoadHost[tabId]
                    val directRecent = (now - (directBrowserLoadMs[tabId] ?: 0L)) < 3000L
                    val isOmniboxDirectLoad = directRecent && directHost != null &&
                        (targetHost.isEmpty() || TwUrlParser.sameRegistrableDomain(directHost, targetHost))

                    // Evaluate redirect chain & track whether this chain was genuinely user-initiated
                    val redirectDecision = if (request.isForMainFrame) {
                        navState.evaluateMainFrameNavigation(
                            reqUrl,
                            request.isRedirect,
                            hasUserGesture,
                            now,
                        )
                    } else {
                        TwNavigationStateMachine.RedirectDecision.ALLOW_NORMAL
                    }
                    val wasChainUserInitiated = navState.wasChainUserInitiated()

                    // 1. Redirect Chain & Ad-Popup Control for HTTP(S)
                    if (reqUrl.startsWith("http://") || reqUrl.startsWith("https://")) {
                        if (request.isForMainFrame) {
                            // If a freshly opened popup/child window immediately lands on a known ad/tracker domain, close it!
                            if (tabIsChildWindow.contains(tabId) && currentUrl.isBlank() &&
                                cfg.adBlockEnabled && TwNativeCore.shouldBlockRequest(reqUrl, currentHost)
                            ) {
                                callbacks.onPopupRedirectBlocked(reqUrl)
                                callbacks.onCloseChildWindow(tabId)
                                return true
                            }

                            if (redirectDecision == TwNavigationStateMachine.RedirectDecision.BLOCK_EXCESSIVE_REDIRECT_CHAIN) {
                                callbacks.onPopupRedirectBlocked(reqUrl)
                                return true
                            }

                            if (currentHost.isNotBlank() && targetHost.isNotBlank() &&
                                !TwUrlParser.sameRegistrableDomain(currentHost, targetHost)
                            ) {
                                val isKnownAdOrTracker = cfg.adBlockEnabled && TwNativeCore.shouldBlockRequest(reqUrl, currentHost)
                                if (isKnownAdOrTracker || (cfg.blockPopups && !hasUserGesture && !request.isRedirect)) {
                                    callbacks.onPopupRedirectBlocked(reqUrl)
                                    return true
                                }
                                // Preserve the originating page cleanly when user triggers cross-domain navigation
                                if (redirectDecision == TwNavigationStateMachine.RedirectDecision.ALLOW_NORMAL) {
                                    navState.ensureCommittedAnchor(currentUrl)
                                }
                            }
                        }
                    }

                    // 2. General-Purpose External App Link / Deep Link / intent:// / Custom Scheme Handler
                    val isPost = "POST".equals(request.method, ignoreCase = true)
                    val overridesMap = if (cfg.appLinkOverrides.isEmpty()) {
                        null
                    } else {
                        cfg.appLinkOverrides.mapValues { it.value.name }
                    }
                    val navResult = TwExternalNavigationHandler.handleNavigation(
                        appContext,
                        tabId,
                        reqUrl,
                        currentUrl,
                        request.isForMainFrame,
                        wasChainUserInitiated || hasUserGesture,
                        isOmniboxDirectLoad,
                        navState.isNavigatingBackOrForward,
                        isPost,
                        false,
                        isIncognito,
                        cfg.askBeforeExternalApp,
                        cfg.stayInBrowserForSameSite,
                        overridesMap,
                    )

                    return when (navResult.decision) {
                        TwExternalNavigationHandler.Decision.STAY_IN_BROWSER -> {
                            if (reqUrl.startsWith("https://") && hasUserGesture && !isOmniboxDirectLoad &&
                                TwExternalNavigationHandler.LAST_RAW > 1
                            ) {
                                callbacks.onDebugNote(
                                    "TW stay: chain=$wasChainUserInitiated gesture=$hasUserGesture " +
                                        "redirect=${request.isRedirect} " +
                                        "why=${TwExternalNavigationHandler.LAST_REASON} raw=${TwExternalNavigationHandler.LAST_RAW}",
                                )
                            }
                            false
                        }
                        TwExternalNavigationHandler.Decision.LAUNCHED_EXTERNAL -> true
                        TwExternalNavigationHandler.Decision.PROMPT_USER,
                        TwExternalNavigationHandler.Decision.SHOW_CHOOSER -> {
                            callbacks.onExternalAppPromptRequested(tabId, navResult)
                            true
                        }
                        TwExternalNavigationHandler.Decision.LOAD_FALLBACK_URL -> {
                            val fb = navResult.fallbackUrl
                            if (!fb.isNullOrBlank()) {
                                markStayInBrowser(tabId, fb)
                                TwExternalNavigationHandler.markNoHandoffForSession(tabId, fb)
                                view.loadUrl(fb)
                            }
                            true
                        }
                        TwExternalNavigationHandler.Decision.NO_APP_FOUND -> {
                            callbacks.onExternalAppMissing(reqUrl)
                            true
                        }
                    }
                }

                override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                    val safeUrl = url ?: return
                    if (!safeUrl.startsWith("data:") && safeUrl != "about:blank") {
                        lastLoadedUrl[tabId] = safeUrl
                        navStateOf(tabId).onPageStarted(safeUrl, System.currentTimeMillis())
                        callbacks.onPageStarted(tabId, safeUrl)
                    }
                    if (favicon != null) {
                        callbacks.onFaviconReceived(tabId, favicon)
                    }
                }

                override fun onPageFinished(view: WebView, url: String?) {
                    val navState = navStateOf(tabId)
                    val safeUrl = url?.takeIf { it != "about:blank" && !it.startsWith("data:") }
                        ?: lastLoadedUrl[tabId]
                        ?: run {
                            navState.clearBackForwardFlag()
                            return
                        }
                    navState.onPageCommitted(safeUrl, System.currentTimeMillis())
                    TwExternalNavigationHandler.onPageCommitted(tabId, safeUrl)

                    val cert = view.certificate
                    val sslInfo = when {
                        safeUrl.startsWith("tw://") -> "Internal TW BROWSER WebUI page"
                        safeUrl.startsWith("file://") -> "Saved Offline Page (No Internet Required)"
                        cert != null -> "Issued to: ${cert.issuedTo?.cName ?: TwUrlParser.extractHost(safeUrl)} • Issued by: ${cert.issuedBy?.oName ?: cert.issuedBy?.cName ?: "Trusted CA"}"
                        safeUrl.startsWith("https://") -> "TLS encrypted HTTPS connection"
                        else -> "Unencrypted HTTP connection"
                    }
                    callbacks.onPageFinished(
                        tabId = tabId,
                        url = safeUrl,
                        title = view.title?.takeIf { it.isNotBlank() && it != "about:blank" } ?: TwUrlParser.extractHost(safeUrl),
                        canGoBack = view.canGoBack() || navState.canStepBack(),
                        canGoForward = view.canGoForward() || navState.canStepForward(),
                        sslSummary = sslInfo,
                    )

                    if (safeUrl.startsWith("http://") || safeUrl.startsWith("https://")) {
                        injectPageEnhancements(tabId, view)
                    }
                }

                override fun onReceivedError(
                    view: WebView,
                    request: WebResourceRequest,
                    error: WebResourceError,
                ) {
                    if (request.isForMainFrame) {
                        val failingUrl = request.url?.toString() ?: ""
                        val desc = error.description?.toString() ?: "ERR_INTERNET_DISCONNECTED"
                        if (desc.contains("ERR_ABORTED", ignoreCase = true) ||
                            desc.contains("ERR_CACHE_MISS", ignoreCase = true) ||
                            error.errorCode == WebViewClient.ERROR_UNSUPPORTED_SCHEME
                        ) {
                            return
                        }
                        if (!failingUrl.startsWith("tw://") && !failingUrl.startsWith("file://") && failingUrl.isNotBlank()) {
                            val html = TwInternalPages.renderOfflineErrorPage(failingUrl, desc, darkMode)
                            view.loadDataWithBaseURL(failingUrl, html, "text/html", "UTF-8", failingUrl)
                        }
                    }
                }

                override fun onReceivedHttpError(
                    view: WebView,
                    request: WebResourceRequest,
                    errorResponse: WebResourceResponse,
                ) {
                    if (!request.isForMainFrame) return
                    val code = errorResponse.statusCode
                    if (code < 400 || code == 401 || code == 407) return
                    val url = request.url?.toString() ?: return
                    if (url.startsWith("tw://") || url.startsWith("data:")) return
                    val reason = errorResponse.reasonPhrase ?: ""
                    val html = TwInternalPages.renderHttpErrorPage(url, code, reason, darkMode)
                    view.loadDataWithBaseURL(url, html, "text/html", "UTF-8", url)
                }

                override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
                    handler.cancel()
                    val failingUrl = error.url ?: ""
                    val html = TwInternalPages.renderOfflineErrorPage(
                        failingUrl,
                        "ERR_CERT_AUTHORITY_INVALID — Your connection is not private",
                        darkMode,
                    )
                    view.loadDataWithBaseURL(failingUrl, html, "text/html", "UTF-8", failingUrl)
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onCreateWindow(
                    view: WebView?,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: Message?,
                ): Boolean {
                    if (resultMsg == null) return false
                    val now = System.currentTimeMillis()
                    val allowed = navStateOf(tabId).evaluatePopupAllowance(
                        isUserGesture,
                        latestSettings.blockPopups,
                        now,
                    )
                    if (!allowed) {
                        callbacks.onPopupWindowBlocked(tabId)
                        return false
                    }

                    // Create a real independent child WebView & Tab (preserves window.opener for OAuth/payment popups & keeps parent intact!)
                    val childWebView = callbacks.onCreateChildWindow(tabId, isDialog, isIncognito) ?: return false
                    val transport = resultMsg.obj as? WebView.WebViewTransport ?: return false
                    transport.webView = childWebView
                    resultMsg.sendToTarget()
                    return true
                }

                override fun onCloseWindow(window: WebView?) {
                    callbacks.onCloseChildWindow(tabId)
                }

                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    callbacks.onProgressChanged(tabId, newProgress)
                }

                override fun onReceivedTitle(view: WebView?, title: String?) {
                    if (!title.isNullOrBlank()) {
                        callbacks.onTitleReceived(tabId, title)
                    }
                }

                override fun onReceivedIcon(view: WebView?, icon: Bitmap?) {
                    callbacks.onFaviconReceived(tabId, icon)
                }

                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                    if (view != null && callback != null) {
                        callbacks.onShowCustomFullscreenView(view, callback)
                    }
                }

                override fun onHideCustomView() {
                    callbacks.onHideCustomFullscreenView()
                }

                override fun onGeolocationPermissionsShowPrompt(
                    origin: String?,
                    callback: GeolocationPermissions.Callback?,
                ) {
                    callback?.invoke(origin, latestSettings.geolocationEnabled, false)
                }

                override fun onPermissionRequest(request: PermissionRequest?) {
                    if (request == null) return
                    val granted = request.resources.filter { res ->
                        when (res) {
                            PermissionRequest.RESOURCE_VIDEO_CAPTURE -> latestSettings.cameraPermissionAllowed
                            PermissionRequest.RESOURCE_AUDIO_CAPTURE -> latestSettings.micPermissionAllowed
                            PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID -> true
                            else -> false
                        }
                    }
                    if (granted.isNotEmpty()) {
                        request.grant(granted.toTypedArray())
                    } else {
                        request.deny()
                    }
                }

                override fun onJsAlert(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
                    if (result == null) return false
                    callbacks.onJsDialogRequested(
                        JsDialogRequest(
                            kind = JsDialogKind.ALERT,
                            origin = TwUrlParser.extractHost(url).ifBlank { "TW BROWSER" },
                            message = message ?: "",
                            jsResult = result,
                        ),
                    )
                    return true
                }

                override fun onJsConfirm(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
                    if (result == null) return false
                    callbacks.onJsDialogRequested(
                        JsDialogRequest(
                            kind = JsDialogKind.CONFIRM,
                            origin = TwUrlParser.extractHost(url).ifBlank { "TW BROWSER" },
                            message = message ?: "",
                            jsResult = result,
                        ),
                    )
                    return true
                }

                override fun onJsPrompt(
                    view: WebView?,
                    url: String?,
                    message: String?,
                    defaultValue: String?,
                    result: JsPromptResult?,
                ): Boolean {
                    if (result == null) return false
                    callbacks.onJsDialogRequested(
                        JsDialogRequest(
                            kind = JsDialogKind.PROMPT,
                            origin = TwUrlParser.extractHost(url).ifBlank { "TW BROWSER" },
                            message = message ?: "",
                            defaultPromptValue = defaultValue ?: "",
                            jsPromptResult = result,
                        ),
                    )
                    return true
                }
            }
        }

        applySettingsIfChanged(tabId, webView, isIncognito, isDesktopSite, settings, darkMode)
        webViews[tabId] = webView
        return webView
    }

    private fun injectPageEnhancements(tabId: String, view: WebView) {
        val cfg = latestSettings
        val isDesktop = tabDesktopFlags[tabId] == true
        val isMuted = (tabMutedFlags[tabId] == true) || !cfg.siteSoundAllowed

        val nativeJs = TwNativeCore.getPrivacyInjectionJs(
            cfg.fingerprintGuardEnabled,
            cfg.simplifiedViewEnabled,
            cfg.turboPerformanceMode,
        )
        if (nativeJs.isNotBlank()) {
            view.evaluateJavascript(nativeJs, null)
        }

        val enforceJs = buildString {
            append("(function(){try{")
            if (isDesktop) {
                append(
                    "var vp=document.querySelector('meta[name=viewport]');" +
                        "if(!vp){vp=document.createElement('meta');vp.name='viewport';document.head&&document.head.appendChild(vp);}" +
                        "if(vp){vp.setAttribute('content','width=1280, initial-scale=0.5, user-scalable=yes');}",
                )
            } else if (cfg.forceEnableZoom) {
                append(
                    "var vp=document.querySelector('meta[name=viewport]');" +
                        "if(vp){vp.setAttribute('content','width=device-width, initial-scale=1.0, maximum-scale=5.0, user-scalable=yes');}",
                )
            }
            if (isMuted) {
                append(
                    "window.__twMuted=true;" +
                        "var _m=function(){document.querySelectorAll('audio,video').forEach(function(e){e.muted=true;});};" +
                        "_m();if(!window.__twMuteObs){window.__twMuteObs=new MutationObserver(_m);" +
                        "window.__twMuteObs.observe(document.documentElement,{childList:true,subtree:true});}",
                )
            }
            if (!cfg.clipboardAccessAllowed) {
                append(
                    "if(navigator.clipboard){navigator.clipboard.readText=function(){return Promise.reject('Blocked by TW Site Settings');};}",
                )
            }
            if (!cfg.siteNotificationsAllowed) {
                append(
                    "if(window.Notification){Object.defineProperty(Notification,'permission',{get:function(){return 'denied';},configurable:true});" +
                        "Notification.requestPermission=function(){return Promise.resolve('denied');};}",
                )
            }
            append("}catch(e){}})();")
        }
        view.evaluateJavascript(enforceJs, null)
    }

    fun applyTabMute(tabId: String, muted: Boolean) {
        tabMutedFlags[tabId] = muted
        val wv = webViews[tabId] ?: return
        val js = if (muted) {
            "(function(){window.__twMuted=true;document.querySelectorAll('audio,video').forEach(function(e){e.muted=true;});})();"
        } else {
            "(function(){window.__twMuted=false;document.querySelectorAll('audio,video').forEach(function(e){e.muted=false;});})();"
        }
        wv.evaluateJavascript(js, null)
    }

    fun probeAllTabsAudio() {
        val js = "(function(){try{var m=document.querySelectorAll('audio,video');for(var i=0;i<m.length;i++){if(!m[i].paused&&!m[i].ended&&m[i].readyState>2)return '1';}}catch(e){}return '0';})()"
        webViews.forEach { (tabId, wv) ->
            runCatching {
                wv.evaluateJavascript(js) { res ->
                    val playing = res?.contains("1") == true
                    callbacks.onAudioStateProbed(tabId, playing)
                }
            }
        }
    }

    fun saveWebArchiveOffline(tabId: String, destFile: File, onComplete: (Boolean) -> Unit) {
        val wv = webViews[tabId]
        if (wv == null) {
            onComplete(false)
            return
        }
        runCatching {
            destFile.parentFile?.mkdirs()
            wv.saveWebArchive(destFile.absolutePath, false) { savedPath ->
                onComplete(!savedPath.isNullOrBlank() && File(savedPath).exists())
            }
        }.onFailure {
            onComplete(false)
        }
    }

    private fun sameRegistrableDomain(hostA: String, hostB: String): Boolean {
        val a = hostA.lowercase().removePrefix("www.").removePrefix("m.").removePrefix("mobile.")
        val b = hostB.lowercase().removePrefix("www.").removePrefix("m.").removePrefix("mobile.")
        if (a == b) return true
        val partsA = a.split('.')
        val partsB = b.split('.')
        if (partsA.size >= 2 && partsB.size >= 2) {
            val rootA = "${partsA[partsA.size - 2]}.${partsA.last()}"
            val rootB = "${partsB[partsB.size - 2]}.${partsB.last()}"
            return rootA == rootB
        }
        return false
    }

    private fun settingsSignature(
        isIncognito: Boolean,
        isDesktopSite: Boolean,
        settings: BrowserSettings,
        darkMode: Boolean,
    ): String = "$isIncognito|$isDesktopSite|$darkMode|${settings.javaScriptEnabled}|${settings.blockPopups}|" +
        "${settings.blockThirdPartyCookies}|${settings.incognitoBlockThirdPartyCookies}|${settings.safeBrowsingEnabled}|" +
        "${settings.forceDarkWebPages}|${settings.textZoomPercent}|${settings.loadImagesAutomatically}|" +
        "${settings.geolocationEnabled}|${settings.mediaAutoplayAllowed}|${settings.strictMixedContent}|" +
        "${settings.forceEnableZoom}|${settings.userAgentPresetId}|${settings.turboPerformanceMode}|" +
        "${settings.adBlockEnabled}|${settings.fingerprintGuardEnabled}|${settings.stripTrackingParams}|" +
        "${settings.autofillFormsEnabled}|${settings.siteSoundAllowed}|${settings.clipboardAccessAllowed}|${settings.siteNotificationsAllowed}"

    fun applySettingsIfChanged(
        tabId: String,
        webView: WebView,
        isIncognito: Boolean,
        isDesktopSite: Boolean,
        settings: BrowserSettings,
        darkMode: Boolean,
    ) {
        latestSettings = settings
        tabDesktopFlags[tabId] = isDesktopSite
        val sig = settingsSignature(isIncognito, isDesktopSite, settings, darkMode)
        if (lastAppliedSignature[tabId] == sig) return
        lastAppliedSignature[tabId] = sig
        applySettings(webView, isIncognito, isDesktopSite, settings, darkMode)
    }

    fun applySettings(
        webView: WebView,
        isIncognito: Boolean,
        isDesktopSite: Boolean,
        settings: BrowserSettings,
        darkMode: Boolean,
    ) {
        latestSettings = settings
        webView.setLayerType(
            if (settings.turboPerformanceMode) View.LAYER_TYPE_HARDWARE else View.LAYER_TYPE_NONE,
            null,
        )
        TwNativeCore.setProperty("tw.shield.adblock", settings.adBlockEnabled.toString())
        TwNativeCore.setProperty("tw.shield.fingerprint_guard", settings.fingerprintGuardEnabled.toString())
        TwNativeCore.setProperty("tw.net.strip_tracking_params", settings.stripTrackingParams.toString())
        TwNativeCore.setProperty("tw.perf.turbo_mode", settings.turboPerformanceMode.toString())
        TwNativeCore.setProperty("tw.security.https_first", settings.httpsFirstEnabled.toString())
        TwNativeCore.setProperty("tw.site.javascript", settings.javaScriptEnabled.toString())
        TwNativeCore.setProperty("tw.ui.accent_theme", settings.accentThemeName)

        TwEngineBridge.configureWebView(
            webView,
            isIncognito,
            isDesktopSite,
            settings.javaScriptEnabled,
            settings.blockPopups,
            if (isIncognito) settings.incognitoBlockThirdPartyCookies else settings.blockThirdPartyCookies,
            settings.safeBrowsingEnabled,
            settings.forceDarkWebPages || (darkMode && isIncognito),
            settings.textZoomPercent,
            settings.loadImagesAutomatically,
            settings.geolocationEnabled,
            settings.mediaAutoplayAllowed,
            settings.strictMixedContent,
            settings.forceEnableZoom,
            settings.autofillFormsEnabled,
            settings.userAgentPresetId,
        )
    }

    fun markStayInBrowser(tabId: String, url: String) {
        directBrowserLoadHost[tabId] = TwUrlParser.extractHost(url)
        directBrowserLoadMs[tabId] = System.currentTimeMillis()
    }

    fun loadUrlInBrowserForced(tabId: String, url: String) {
        markStayInBrowser(tabId, url)
        TwExternalNavigationHandler.markNoHandoffForSession(tabId, url)
        webViews[tabId]?.loadUrl(url)
    }

    fun loadUrl(
        tabId: String,
        url: String,
        isIncognito: Boolean,
        isDesktopSite: Boolean,
        settings: BrowserSettings,
        darkMode: Boolean,
    ) {
        tabDesktopFlags[tabId] = isDesktopSite
        val webView = getOrCreateWebView(tabId, isIncognito, isDesktopSite, settings, darkMode)
        var normalized = TwUrlParser.normalizeInternalUrl(url)
        if (settings.stripTrackingParams && (normalized.startsWith("http://") || normalized.startsWith("https://"))) {
            normalized = TwNativeCore.stripTrackingParams(normalized)
        }
        if (isDesktopSite && (normalized.startsWith("http://") || normalized.startsWith("https://"))) {
            normalized = TwEngineBridge.rewriteUrlForDesktopMode(normalized, true)
        }
        // Mark explicit Omnibox/Bookmark/Shortcut loads to stay in TW BROWSER (just like Chrome!)
        markStayInBrowser(tabId, normalized)
        lastLoadedUrl[tabId] = normalized
        navStateOf(tabId).ensureCommittedAnchor(normalized)

        when {
            normalized == TwUrlParser.URL_VERSION -> {
                val runtime = TwEngineBridge.inspectRuntime(appContext)
                val html = TwInternalPages.renderVersionPage(runtime, darkMode || isIncognito)
                webView.loadDataWithBaseURL(normalized, html, "text/html", "UTF-8", normalized)
                callbacks.onTitleReceived(tabId, "About Version - TW BROWSER")
                callbacks.onProgressChanged(tabId, 100)
            }
            normalized == TwUrlParser.URL_ABOUT || normalized == TwUrlParser.URL_URLS -> {
                val html = TwInternalPages.renderUrlsPage(darkMode || isIncognito)
                webView.loadDataWithBaseURL(normalized, html, "text/html", "UTF-8", normalized)
                callbacks.onTitleReceived(tabId, "TW BROWSER URLs")
                callbacks.onProgressChanged(tabId, 100)
            }
            normalized == TwUrlParser.URL_DINO -> {
                val html = TwInternalPages.renderDinoPage(
                    darkMode || isIncognito,
                    "TW BROWSER Dino",
                    "tw://dino — Classic TW offline runner",
                )
                webView.loadDataWithBaseURL(normalized, html, "text/html", "UTF-8", normalized)
                callbacks.onTitleReceived(tabId, "tw://dino")
                callbacks.onProgressChanged(tabId, 100)
            }
            normalized == TwUrlParser.URL_COMPATIBILITY -> {
                val html = TwInternalPages.renderCompatibilityPage(darkMode || isIncognito)
                webView.loadDataWithBaseURL(normalized, html, "text/html", "UTF-8", normalized)
                callbacks.onTitleReceived(tabId, "Feature Compatibility - TW BROWSER")
                callbacks.onProgressChanged(tabId, 100)
            }
            else -> {
                val headers = mutableMapOf<String, String>()
                if (settings.doNotTrack) headers["DNT"] = "1"
                if (settings.preferredLanguageCode.isNotBlank()) {
                    headers["Accept-Language"] = settings.preferredLanguageCode
                }
                if (headers.isNotEmpty()) {
                    webView.loadUrl(normalized, headers)
                } else {
                    webView.loadUrl(normalized)
                }
            }
        }
    }

    fun getExisting(tabId: String): WebView? = webViews[tabId]

    fun reload(tabId: String) {
        webViews[tabId]?.reload()
    }

    fun stopLoading(tabId: String) {
        webViews[tabId]?.stopLoading()
    }

    /**
     * Chromium-style Back navigation:
     * - Stops any active redirect immediately.
     * - Steps back to the exact previous COMMITTED page (skipping transient HTTP/JS redirect hops,
     *   never skipping the originating page, and never trapping the user in a redirect loop!).
     */
    fun goBack(tabId: String): Boolean {
        val wv = webViews[tabId] ?: return false
        wv.stopLoading()

        val navState = navStateOf(tabId)
        val expectedPrev = navState.stepBack()
        if (expectedPrev != null) {
            val bfList = wv.copyBackForwardList()
            val wvPrevUrl = if (bfList.currentIndex > 0) {
                bfList.getItemAtIndex(bfList.currentIndex - 1)?.url
            } else {
                null
            }
            val expectedHost = TwUrlParser.extractHost(expectedPrev)
            val wvPrevHost = TwUrlParser.extractHost(wvPrevUrl)

            // If WebView's immediate previous entry matches the committed entry, use native goBack() for instant BFCache!
            if (wvPrevUrl != null && expectedHost.isNotBlank() && sameRegistrableDomain(expectedHost, wvPrevHost) && wv.canGoBack()) {
                wv.goBack()
                return true
            }
            // Otherwise (WebView history had transient redirect hops or skipped source page), navigate directly to the committed page!
            lastLoadedUrl[tabId] = expectedPrev
            markStayInBrowser(tabId, expectedPrev)
            wv.loadUrl(expectedPrev)
            return true
        }

        return if (wv.canGoBack()) {
            wv.goBack()
            true
        } else {
            false
        }
    }

    fun goForward(tabId: String): Boolean {
        val wv = webViews[tabId] ?: return false
        wv.stopLoading()
        val navState = navStateOf(tabId)
        val expectedNext = navState.stepForward()
        if (expectedNext != null) {
            if (wv.canGoForward()) {
                val bfList = wv.copyBackForwardList()
                val wvNextUrl = if (bfList.currentIndex + 1 < bfList.size) {
                    bfList.getItemAtIndex(bfList.currentIndex + 1)?.url
                } else {
                    null
                }
                if (wvNextUrl != null && sameRegistrableDomain(TwUrlParser.extractHost(expectedNext), TwUrlParser.extractHost(wvNextUrl))) {
                    wv.goForward()
                    return true
                }
            }
            lastLoadedUrl[tabId] = expectedNext
            markStayInBrowser(tabId, expectedNext)
            wv.loadUrl(expectedNext)
            return true
        }
        return if (wv.canGoForward()) {
            wv.goForward()
            true
        } else {
            false
        }
    }

    fun findInPage(tabId: String, query: String) {
        val wv = webViews[tabId] ?: return
        if (query.isEmpty()) {
            wv.clearMatches()
            callbacks.onFindMatchesUpdated(0, 0)
        } else {
            wv.findAllAsync(query)
        }
    }

    fun findNext(tabId: String, forward: Boolean) {
        webViews[tabId]?.findNext(forward)
    }

    fun clearFind(tabId: String) {
        webViews[tabId]?.clearMatches()
        callbacks.onFindMatchesUpdated(0, 0)
    }

    fun captureThumbnail(tabId: String): Bitmap? {
        val wv = webViews[tabId] ?: return null
        return TwEngineBridge.captureTabThumbnail(wv, 480)
    }

    fun clearAllCaches() {
        webViews.values.forEach { runCatching { it.clearCache(true) } }
    }

    fun clearAllCookies() {
        runCatching {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
        }
    }

    fun destroyTab(tabId: String, isIncognito: Boolean) {
        val wv = webViews.remove(tabId) ?: return
        lastLoadedUrl.remove(tabId)
        lastAppliedSignature.remove(tabId)
        tabDesktopFlags.remove(tabId)
        tabMutedFlags.remove(tabId)
        tabIsChildWindow.remove(tabId)
        navStates.remove(tabId)
        TwExternalNavigationHandler.clearTabState(tabId)
        directBrowserLoadHost.remove(tabId)
        directBrowserLoadMs.remove(tabId)
        runCatching {
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.stopLoading()
            if (isIncognito) {
                wv.clearHistory()
                wv.clearCache(true)
                wv.clearFormData()
            }
            wv.destroy()
        }
    }

    fun destroyAll() {
        webViews.keys.toList().forEach { destroyTab(it, isIncognito = false) }
    }

    fun enqueueSystemDownload(url: String, userAgent: String?, mimeType: String?, fileName: String) {
        runCatching {
            if (!url.startsWith("http://") && !url.startsWith("https://")) return
            val dm = appContext.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager ?: return
            val req = DownloadManager.Request(Uri.parse(url)).apply {
                setTitle(fileName)
                setDescription("Downloaded with TW BROWSER")
                if (!mimeType.isNullOrBlank()) setMimeType(mimeType)
                if (!userAgent.isNullOrBlank()) addRequestHeader("User-Agent", userAgent)
                setNotificationVisibility(
                    if (latestSettings.downloadNotificationsEnabled) {
                        DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                    } else {
                        DownloadManager.Request.VISIBILITY_HIDDEN
                    },
                )
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            }
            dm.enqueue(req)
        }
    }
}
