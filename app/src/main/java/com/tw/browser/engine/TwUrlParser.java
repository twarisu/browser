package com.tw.browser.engine;

import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * TW Browser Omnibox URL parser, sanitizer, and display formatter.
 */
public final class TwUrlParser {

    public static final String SCHEME_TW = "tw://";
    public static final String URL_NEWTAB = "tw://newtab";
    public static final String URL_VERSION = "tw://version";
    public static final String URL_ABOUT = "tw://about";
    public static final String URL_URLS = "tw://urls";
    public static final String URL_DINO = "tw://dino";
    public static final String URL_FLAGS = "tw://flags";
    public static final String URL_COMPATIBILITY = "tw://compatibility";
    public static final String URL_HISTORY = "tw://history";
    public static final String URL_BOOKMARKS = "tw://bookmarks";
    public static final String URL_DOWNLOADS = "tw://downloads";
    public static final String URL_SETTINGS = "tw://settings";

    // Supports subdomains (including underscores), TLDs, ports, paths, query strings (?...) and fragments (#...)
    private static final Pattern DOMAIN_PATTERN = Pattern.compile(
            "^(?:[a-zA-Z0-9_-]+\\.)+[a-zA-Z]{2,24}(?::\\d{1,5})?(?:[/?#].*)?$"
    );

    private static final Pattern IPV4_PATTERN = Pattern.compile(
            "^(?:(?:25[0-5]|2[0-4]\\d|[01]?\\d\\d?)\\.){3}(?:25[0-5]|2[0-4]\\d|[01]?\\d\\d?)(?::\\d{1,5})?(?:[/?#].*)?$"
    );

    private static final Pattern LOCALHOST_PATTERN = Pattern.compile(
            "(?i)^localhost(?::\\d{1,5})?(?:[/?#].*)?$"
    );

    private TwUrlParser() {
    }

    public enum SearchEngine {
        GOOGLE("Google", "https://www.google.com/search?q=%s", "https://suggestqueries.google.com/complete/search?client=firefox&q=%s", "google.com"),
        DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q=%s", "https://duckduckgo.com/ac/?q=%s&type=list", "duckduckgo.com"),
        BING("Bing", "https://www.bing.com/search?q=%s", "https://api.bing.com/osjson.aspx?query=%s", "bing.com"),
        BRAVE("Brave Search", "https://search.brave.com/search?q=%s", "https://suggestqueries.google.com/complete/search?client=firefox&q=%s", "search.brave.com"),
        YAHOO("Yahoo!", "https://search.yahoo.com/search?p=%s", "https://suggestqueries.google.com/complete/search?client=firefox&q=%s", "search.yahoo.com"),
        ECOSIA("Ecosia", "https://www.ecosia.org/search?q=%s", "https://suggestqueries.google.com/complete/search?client=firefox&q=%s", "ecosia.org"),
        STARTPAGE("Startpage", "https://www.startpage.com/sp/search?query=%s", "https://duckduckgo.com/ac/?q=%s&type=list", "startpage.com"),
        YANDEX("Yandex", "https://yandex.com/search/?text=%s", "https://suggestqueries.google.com/complete/search?client=firefox&q=%s", "yandex.com");

        public final String displayName;
        public final String searchUrlTemplate;
        public final String suggestUrlTemplate;
        public final String domain;

        SearchEngine(String displayName, String searchUrlTemplate, String suggestUrlTemplate, String domain) {
            this.displayName = displayName;
            this.searchUrlTemplate = searchUrlTemplate;
            this.suggestUrlTemplate = suggestUrlTemplate;
            this.domain = domain;
        }

        @NonNull
        public static SearchEngine fromName(@Nullable String name) {
            if (name == null) return GOOGLE;
            for (SearchEngine engine : values()) {
                if (engine.name().equalsIgnoreCase(name) || engine.displayName.equalsIgnoreCase(name)) {
                    return engine;
                }
            }
            return GOOGLE;
        }
    }

    public static boolean isInternalUrl(@Nullable String url) {
        if (url == null) return false;
        String lower = url.trim().toLowerCase(Locale.US);
        return lower.startsWith("tw://") || lower.equals("about:blank");
    }

    public static boolean isNewTabUrl(@Nullable String url) {
        if (url == null || url.trim().isEmpty()) return true;
        String lower = url.trim().toLowerCase(Locale.US);
        return lower.equals(URL_NEWTAB);
    }

    @NonNull
    public static String normalizeInternalUrl(@NonNull String url) {
        String trimmed = url.trim();
        String lower = trimmed.toLowerCase(Locale.US);
        if (lower.startsWith("tw://")) {
            return lower;
        }
        return trimmed;
    }

    /**
     * Returns true if input is clearly a URL/domain/scheme rather than a web search phrase.
     */
    public static boolean isLikelyUrl(@Nullable String rawInput) {
        if (rawInput == null) return false;
        String input = rawInput.replace("\n", "").replace("\r", "").trim();
        if (input.isEmpty() || input.contains(" ")) return false;
        String lower = input.toLowerCase(Locale.US);
        if (lower.startsWith("http://") || lower.startsWith("https://")
                || lower.startsWith("tw://")
                || lower.startsWith("about:") || lower.startsWith("view-source:")
                || lower.startsWith("file://") || lower.startsWith("ftp://")) {
            return true;
        }
        return LOCALHOST_PATTERN.matcher(input).matches()
                || IPV4_PATTERN.matcher(input).matches()
                || DOMAIN_PATTERN.matcher(input).matches();
    }

    /**
     * Resolves raw Omnibox text into either a navigable URL or a search engine query URL.
     */
    @NonNull
    public static String resolveOmniboxInput(
            @NonNull String rawInput,
            @NonNull SearchEngine searchEngine,
            boolean httpsFirst
    ) {
        return resolveOmniboxInput(rawInput, searchEngine, httpsFirst, null);
    }

    @NonNull
    public static String resolveOmniboxInput(
            @NonNull String rawInput,
            @NonNull SearchEngine searchEngine,
            boolean httpsFirst,
            @Nullable String customSearchTemplate
    ) {
        String input = rawInput.replace("\n", "").replace("\r", "").trim();
        if (input.isEmpty()) {
            return URL_NEWTAB;
        }

        String template = (customSearchTemplate != null && customSearchTemplate.contains("%s"))
                ? customSearchTemplate
                : searchEngine.searchUrlTemplate;

        // Primary native C++20 high-speed Omnibox URL resolver (with Java fallback below)
        if (TwNativeCore.isNativeLoaded()) {
            String nativeResolved = TwNativeCore.resolveInput(input, template, httpsFirst);
            if (!nativeResolved.isEmpty()) {
                return nativeResolved;
            }
        }

        String lower = input.toLowerCase(Locale.US);

        // Handle internal tw:// scheme
        if (lower.startsWith("tw://")) {
            return normalizeInternalUrl(input);
        }

        if (lower.equals("about:blank") || lower.startsWith("data:") || lower.startsWith("javascript:") || lower.startsWith("view-source:")) {
            return input;
        }

        // Explicit http/https scheme
        if (lower.startsWith("https://")) {
            return "https://" + input.substring("https://".length());
        }
        if (lower.startsWith("http://")) {
            String rest = input.substring("http://".length());
            if (httpsFirst && !lower.startsWith("http://localhost") && !lower.startsWith("http://127.") && !lower.startsWith("http://192.168.") && !lower.startsWith("http://10.")) {
                return "https://" + rest;
            }
            return "http://" + rest;
        }

        // No whitespace -> check if domain, IP, or localhost (including ?query and #hash)
        if (!input.contains(" ")) {
            if (LOCALHOST_PATTERN.matcher(input).matches() || IPV4_PATTERN.matcher(input).matches()) {
                return "http://" + input;
            }
            if (DOMAIN_PATTERN.matcher(input).matches()) {
                return (httpsFirst ? "https://" : "http://") + input;
            }
        }

        // Otherwise perform web search using active or custom engine
        try {
            String encoded = URLEncoder.encode(input, StandardCharsets.UTF_8.name());
            return template.replace("%s", encoded);
        } catch (Exception e) {
            return template.replace("%s", Uri.encode(input));
        }
    }

    @NonNull
    public static String extractFileExtension(@Nullable String url, @Nullable String fileName, @Nullable String mimeType) {
        String candidate = (fileName != null && !fileName.isEmpty()) ? fileName : "";
        if (candidate.isEmpty() && url != null) {
            try {
                String path = Uri.parse(url).getLastPathSegment();
                if (path != null) candidate = path;
            } catch (Exception ignored) {
            }
        }
        int dot = candidate.lastIndexOf('.');
        if (dot > 0 && dot < candidate.length() - 1) {
            String ext = candidate.substring(dot + 1).replaceAll("[^a-zA-Z0-9]", "").toUpperCase(Locale.US);
            if (!ext.isEmpty() && ext.length() <= 6) {
                return ext;
            }
        }
        if (mimeType != null) {
            String m = mimeType.toLowerCase(Locale.US);
            if (m.contains("png")) return "PNG";
            if (m.contains("jpeg") || m.contains("jpg")) return "JPG";
            if (m.contains("webp")) return "WEBP";
            if (m.contains("gif")) return "GIF";
            if (m.contains("svg")) return "SVG";
            if (m.contains("pdf")) return "PDF";
            if (m.contains("android.package-archive")) return "APK";
            if (m.contains("zip")) return "ZIP";
            if (m.contains("mp4") || m.contains("video")) return "MP4";
            if (m.contains("mpeg") || m.contains("audio")) return "MP3";
            if (m.contains("html")) return "HTML";
            if (m.contains("multipart/related")) return "MHTML";
            if (m.contains("text/plain")) return "TXT";
            if (m.contains("json")) return "JSON";
        }
        return "FILE";
    }

    public static boolean isImageFile(@Nullable String url, @Nullable String fileName, @Nullable String mimeType) {
        if (mimeType != null && mimeType.toLowerCase(Locale.US).startsWith("image/")) {
            return true;
        }
        String ext = extractFileExtension(url, fileName, mimeType);
        return ext.equals("PNG") || ext.equals("JPG") || ext.equals("JPEG")
                || ext.equals("WEBP") || ext.equals("GIF") || ext.equals("BMP")
                || ext.equals("AVIF") || ext.equals("ICO");
    }

    /**
     * Formats URL for TW's resting Omnibox (strips protocol and leading www.).
     */
    @NonNull
    public static String formatDisplayUrl(@Nullable String url) {
        if (url == null || url.isEmpty() || isNewTabUrl(url)) {
            return "";
        }
        if (url.startsWith("tw://")) {
            return url;
        }
        try {
            Uri uri = Uri.parse(url);
            String host = uri.getHost();
            if (host == null || host.isEmpty()) {
                return url;
            }
            if (host.startsWith("www.")) {
                host = host.substring(4);
            }
            String path = uri.getPath();
            if (path == null || path.equals("/")) {
                return host;
            }
            return host + path;
        } catch (Exception e) {
            return url;
        }
    }

    @NonNull
    public static String extractHost(@Nullable String url) {
        if (url == null || url.isEmpty()) return "";
        if (url.startsWith("tw://")) return url;
        try {
            Uri uri = Uri.parse(url);
            String host = uri.getHost();
            if (host == null) return url;
            return host.startsWith("www.") ? host.substring(4) : host;
        } catch (Exception e) {
            return url;
        }
    }

    @NonNull
    public static String extractRawHost(@Nullable String url) {
        if (url == null || url.isEmpty()) return "";
        try {
            Uri uri = Uri.parse(url);
            String host = uri.getHost();
            return host != null ? host.toLowerCase(Locale.US) : "";
        } catch (Exception e) {
            return "";
        }
    }

    @NonNull
    public static String extractScheme(@Nullable String url) {
        if (url == null || url.isEmpty()) return "";
        try {
            String scheme = Uri.parse(url).getScheme();
            return scheme != null ? scheme.toLowerCase(Locale.US) : "";
        } catch (Exception e) {
            int colon = url.indexOf(':');
            return colon > 0 ? url.substring(0, colon).toLowerCase(Locale.US) : "";
        }
    }

    @NonNull
    public static String extractPath(@Nullable String url) {
        if (url == null || url.isEmpty()) return "";
        try {
            String path = Uri.parse(url).getPath();
            return path != null ? path : "";
        } catch (Exception e) {
            return "";
        }
    }

    public static boolean sameRegistrableDomain(@Nullable String hostA, @Nullable String hostB) {
        if (hostA == null || hostB == null || hostA.isEmpty() || hostB.isEmpty()) return false;
        String a = stripCommonSubdomain(hostA.toLowerCase(Locale.US));
        String b = stripCommonSubdomain(hostB.toLowerCase(Locale.US));
        if (a.equals(b)) return true;
        String[] partsA = a.split("\\.");
        String[] partsB = b.split("\\.");
        if (partsA.length >= 2 && partsB.length >= 2) {
            String rootA = partsA[partsA.length - 2] + "." + partsA[partsA.length - 1];
            String rootB = partsB[partsB.length - 2] + "." + partsB[partsB.length - 1];
            return rootA.equals(rootB);
        }
        return false;
    }

    @NonNull
    private static String stripCommonSubdomain(@NonNull String host) {
        if (host.startsWith("www.")) return host.substring(4);
        if (host.startsWith("m.")) return host.substring(2);
        if (host.startsWith("mobile.")) return host.substring(7);
        return host;
    }

    public static boolean isSecureUrl(@Nullable String url) {
        if (url == null) return false;
        String lower = url.toLowerCase(Locale.US);
        return lower.startsWith("https://") || lower.startsWith("tw://");
    }
}
