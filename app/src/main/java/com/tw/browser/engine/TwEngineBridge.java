package com.tw.browser.engine;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Build;
import android.os.Bundle;
import android.webkit.CookieManager;
import android.webkit.WebSettings;
import android.webkit.WebView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.webkit.WebSettingsCompat;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;

import com.tw.browser.BuildConfig;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Java bridge to the TW Web Engine runtime (Blink + V8 + Skia).
 * Mirrors TW Engine for Android's Java-to-engine integration layer.
 */
public final class TwEngineBridge {

    public static final String CREATOR_DEFAULT = "TW MRMK (arisu)";
    public static final String APP_NAME = "TW BROWSER";

    private static final String DESKTOP_USER_AGENT_TEMPLATE =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/%s Safari/537.36";
    private static final String DESKTOP_WINDOWS_UA_TEMPLATE =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/%s Safari/537.36";
    private static final String SAFARI_IOS_UA =
            "Mozilla/5.0 (iPhone; CPU iPhone OS 18_1 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.1 Mobile/15E148 Safari/604.1";
    private static final String FIREFOX_ANDROID_UA =
            "Mozilla/5.0 (Android 15; Mobile; rv:132.0) Gecko/132.0 Firefox/132.0";

    private TwEngineBridge() {
    }

    public static final class EngineRuntimeInfo {
        public final String appName;
        public final String versionName;
        public final int versionCode;
        public final String applicationId;
        public final String creator;
        public final String manifestCreator;
        public final String webViewPackageName;
        public final String webViewVersionName;
        public final String engineVersion;
        public final String userAgent;
        public final String osVersion;
        public final String executablePath;
        public final String profilePath;
        public final String abi;
        public final boolean safeBrowsingSupported;
        public final boolean algorithmicDarkeningSupported;

        public EngineRuntimeInfo(
                String appName,
                String versionName,
                int versionCode,
                String applicationId,
                String creator,
                String manifestCreator,
                String webViewPackageName,
                String webViewVersionName,
                String engineVersion,
                String userAgent,
                String osVersion,
                String executablePath,
                String profilePath,
                String abi,
                boolean safeBrowsingSupported,
                boolean algorithmicDarkeningSupported
        ) {
            this.appName = appName;
            this.versionName = versionName;
            this.versionCode = versionCode;
            this.applicationId = applicationId;
            this.creator = creator;
            this.manifestCreator = manifestCreator;
            this.webViewPackageName = webViewPackageName;
            this.webViewVersionName = webViewVersionName;
            this.engineVersion = engineVersion;
            this.userAgent = userAgent;
            this.osVersion = osVersion;
            this.executablePath = executablePath;
            this.profilePath = profilePath;
            this.abi = abi;
            this.safeBrowsingSupported = safeBrowsingSupported;
            this.algorithmicDarkeningSupported = algorithmicDarkeningSupported;
        }
    }

    @NonNull
    public static String readCreatorFromManifest(@NonNull Context context) {
        try {
            ApplicationInfo appInfo = context.getPackageManager()
                    .getApplicationInfo(context.getPackageName(), PackageManager.GET_META_DATA);
            Bundle meta = appInfo.metaData;
            if (meta != null) {
                String value = meta.getString("com.tw.browser.CREATOR");
                if (value != null && !value.isEmpty()) {
                    return value;
                }
                value = meta.getString("creator");
                if (value != null && !value.isEmpty()) {
                    return value;
                }
            }
        } catch (Exception ignored) {
        }
        return CREATOR_DEFAULT;
    }

    @NonNull
    public static EngineRuntimeInfo inspectRuntime(@NonNull Context context) {
        String webViewPkg = "Android System WebView";
        String webViewVer = "Unknown";
        try {
            PackageInfo pkg = WebViewCompat.getCurrentWebViewPackage(context);
            if (pkg != null) {
                if (pkg.packageName != null) {
                    webViewPkg = pkg.packageName;
                }
                if (pkg.versionName != null) {
                    webViewVer = pkg.versionName;
                }
            }
        } catch (Throwable ignored) {
        }

        String ua;
        try {
            ua = WebSettings.getDefaultUserAgent(context);
        } catch (Throwable t) {
            ua = "Mozilla/5.0 (Linux; Android " + Build.VERSION.RELEASE + ") AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36";
        }

        String engineVer = extractEngineVersion(ua, webViewVer);
        String manifestCreator = readCreatorFromManifest(context);
        String osInfo = "Android " + Build.VERSION.RELEASE
                + " (API " + Build.VERSION.SDK_INT + "); "
                + Build.MODEL + " Build/" + Build.ID;
        String abi = (Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0)
                ? Build.SUPPORTED_ABIS[0]
                : "unknown";

        String execPath = context.getApplicationInfo() != null
                ? context.getApplicationInfo().sourceDir
                : "/data/app/com.tw.browser";
        String profilePath = context.getFilesDir().getAbsolutePath();

        boolean safeBrowsing = WebViewFeature.isFeatureSupported(WebViewFeature.SAFE_BROWSING_ENABLE);
        boolean algDark = WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING);

        return new EngineRuntimeInfo(
                APP_NAME,
                BuildConfig.VERSION_NAME,
                BuildConfig.VERSION_CODE,
                BuildConfig.APPLICATION_ID,
                CREATOR_DEFAULT,
                manifestCreator,
                webViewPkg,
                webViewVer,
                engineVer,
                ua,
                osInfo,
                execPath,
                profilePath,
                abi,
                safeBrowsing,
                algDark
        );
    }

    @NonNull
    public static String extractEngineVersion(@Nullable String userAgent, @Nullable String fallback) {
        if (userAgent != null) {
            Matcher m = Pattern.compile("Chrome/([0-9.]+)").matcher(userAgent);
            if (m.find() && m.group(1) != null) {
                return m.group(1);
            }
        }
        return (fallback != null && !fallback.isEmpty()) ? fallback : "131.0.0.0";
    }

    public static void configureWebView(
            @NonNull WebView webView,
            boolean isIncognito,
            boolean isDesktopSite,
            boolean javaScriptEnabled,
            boolean blockPopups,
            boolean blockThirdPartyCookies,
            boolean safeBrowsingEnabled,
            boolean forceDarkWebPages,
            int textZoomPercent,
            boolean loadImagesAutomatically,
            boolean geolocationEnabled,
            boolean mediaAutoplayAllowed,
            boolean strictMixedContent,
            boolean forceEnableZoom,
            boolean autofillEnabled,
            @NonNull String userAgentPreset
    ) {
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(javaScriptEnabled);
        settings.setDomStorageEnabled(!isIncognito);
        settings.setDatabaseEnabled(!isIncognito);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        settings.setSupportZoom(true);
        // Full multi-window popup support (window.open / target="_blank" routed via WebChromeClient.onCreateWindow)
        settings.setSupportMultipleWindows(true);
        settings.setJavaScriptCanOpenWindowsAutomatically(!blockPopups);
        settings.setMediaPlaybackRequiresUserGesture(!mediaAutoplayAllowed);
        settings.setLoadsImagesAutomatically(loadImagesAutomatically);
        settings.setBlockNetworkImage(!loadImagesAutomatically);
        // Allow loading locally archived offline pages inside app's own storage while blocking cross-file JS access
        settings.setAllowFileAccess(true);
        settings.setAllowFileAccessFromFileURLs(false);
        settings.setAllowUniversalAccessFromFileURLs(false);
        settings.setAllowContentAccess(true);
        settings.setMixedContentMode(
                strictMixedContent
                        ? WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        : WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        );
        settings.setTextZoom(Math.max(50, Math.min(200, textZoomPercent)));

        // Desktop Site scale & layout fix
        if (isDesktopSite) {
            webView.setInitialScale(55);
        } else {
            webView.setInitialScale(0);
        }

        // Real Android Autofill enforcement
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            webView.setImportantForAutofill(
                    autofillEnabled && !isIncognito
                            ? android.view.View.IMPORTANT_FOR_AUTOFILL_YES
                            : android.view.View.IMPORTANT_FOR_AUTOFILL_NO
            );
        }

        if (isIncognito) {
            settings.setCacheMode(WebSettings.LOAD_NO_CACHE);
            settings.setGeolocationEnabled(false);
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
                //noinspection deprecation
                settings.setSaveFormData(false);
            }
        } else {
            settings.setCacheMode(WebSettings.LOAD_DEFAULT);
            settings.setGeolocationEnabled(geolocationEnabled);
        }

        // User-Agent switching (Windows 11 Desktop UA for true Desktop Site rendering)
        String defaultUa;
        try {
            defaultUa = WebSettings.getDefaultUserAgent(webView.getContext());
        } catch (Throwable t) {
            defaultUa = settings.getUserAgentString();
        }
        String engineVer = extractEngineVersion(defaultUa, "131.0.0.0");
        String mobileTwUa = defaultUa.replace("; wv)", ")");
        String targetUa;
        if (isDesktopSite) {
            targetUa = "DESKTOP_LINUX".equals(userAgentPreset)
                    ? String.format(DESKTOP_USER_AGENT_TEMPLATE, engineVer)
                    : String.format(DESKTOP_WINDOWS_UA_TEMPLATE, engineVer);
        } else if ("DESKTOP_WINDOWS".equals(userAgentPreset)) {
            targetUa = String.format(DESKTOP_WINDOWS_UA_TEMPLATE, engineVer);
        } else if ("DESKTOP_LINUX".equals(userAgentPreset)) {
            targetUa = String.format(DESKTOP_USER_AGENT_TEMPLATE, engineVer);
        } else if ("SAFARI_IOS".equals(userAgentPreset)) {
            targetUa = SAFARI_IOS_UA;
        } else if ("FIREFOX_ANDROID".equals(userAgentPreset)) {
            targetUa = FIREFOX_ANDROID_UA;
        } else {
            targetUa = mobileTwUa;
        }
        if (!targetUa.equals(settings.getUserAgentString())) {
            settings.setUserAgentString(targetUa);
        }

        // Cookie policy
        try {
            CookieManager cookieManager = CookieManager.getInstance();
            cookieManager.setAcceptCookie(true);
            cookieManager.setAcceptThirdPartyCookies(webView, !blockThirdPartyCookies && !isIncognito);
        } catch (Throwable ignored) {
        }

        // TW Safe Browsing
        try {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.SAFE_BROWSING_ENABLE)) {
                WebSettingsCompat.setSafeBrowsingEnabled(settings, safeBrowsingEnabled);
            }
        } catch (Throwable ignored) {
        }

        // TW Engine Algorithmic Darkening for Dark Theme
        try {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
                WebSettingsCompat.setAlgorithmicDarkeningAllowed(settings, forceDarkWebPages);
            }
        } catch (Throwable ignored) {
        }
    }

    @NonNull
    public static String rewriteUrlForDesktopMode(@NonNull String url, boolean toDesktop) {
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            return url;
        }
        try {
            android.net.Uri uri = android.net.Uri.parse(url);
            String host = uri.getHost();
            if (host == null) return url;
            String lower = host.toLowerCase(java.util.Locale.US);
            String newHost = host;
            if (toDesktop) {
                if (lower.startsWith("m.")) {
                    newHost = "www." + host.substring(2);
                } else if (lower.startsWith("mobile.")) {
                    newHost = "www." + host.substring(7);
                } else if (lower.contains(".m.wikipedia.org")) {
                    newHost = host.replace(".m.wikipedia.org", ".wikipedia.org");
                }
            }
            if (!newHost.equals(host)) {
                return uri.buildUpon().authority(newHost).build().toString();
            }
        } catch (Throwable ignored) {
        }
        return url;
    }

    public static long getCacheSizeBytes(@NonNull Context context) {
        long total = 0L;
        try {
            total += dirSize(context.getCacheDir());
        } catch (Throwable ignored) {
        }
        return total;
    }

    private static long dirSize(@Nullable java.io.File dir) {
        if (dir == null || !dir.exists()) return 0L;
        if (dir.isFile()) return dir.length();
        long sum = 0L;
        java.io.File[] children = dir.listFiles();
        if (children != null) {
            for (java.io.File f : children) {
                sum += dirSize(f);
            }
        }
        return sum;
    }

    @Nullable
    public static Bitmap captureTabThumbnail(@NonNull WebView webView, int maxWidth) {
        try {
            int width = webView.getWidth();
            int height = webView.getHeight();
            if (width <= 0 || height <= 0) {
                return null;
            }
            float scale = Math.min(1f, (float) maxWidth / (float) width);
            int targetW = Math.max(1, Math.round(width * scale));
            int targetH = Math.max(1, Math.round(height * scale));
            Bitmap bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.RGB_565);
            Canvas canvas = new Canvas(bitmap);
            canvas.scale(scale, scale);
            canvas.translate(-webView.getScrollX(), -webView.getScrollY());
            webView.draw(canvas);
            return bitmap;
        } catch (Throwable t) {
            return null;
        }
    }
}
