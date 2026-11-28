package com.tw.browser.engine;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Build;
import android.provider.Browser;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * General-purpose Android External App Navigation Handler for TW BROWSER.
 * Dynamically resolves Android App Links (verified via DomainVerificationManager on API 31+),
 * multi-app choosers, sanitized intent:// URIs, and custom schemes with strict security guards,
 * bounce-back loop protection, and per-package/host overrides (ALWAYS | ASK | NEVER).
 */
public final class TwExternalNavigationHandler {

    private static final long LOOP_GUARD_WINDOW_MS = 1500L;

    private static final int ALL_URI_GRANT_FLAGS =
            Intent.FLAG_GRANT_READ_URI_PERMISSION
                    | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                    | Intent.FLAG_GRANT_PREFIX_URI_PERMISSION;

    // Schemes that must NEVER be handed off to an external app
    private static final Set<String> BLOCKED_SCHEMES = new HashSet<>(Arrays.asList(
            "javascript", "data", "file", "content", "about", "blob",
            "view-source", "tw", "chrome", "chrome-extension", "android-app",
            "vbscript", "filesystem", "ftp", "ws", "wss"
    ));

    private static final Set<String> DOWNLOAD_EXTENSIONS = new HashSet<>(Arrays.asList(
            ".apk", ".zip", ".rar", ".7z", ".tar", ".gz", ".pdf",
            ".mp4", ".mkv", ".mp3", ".wav", ".dmg", ".exe", ".msi", ".iso"
    ));

    public enum Decision {
        STAY_IN_BROWSER,
        LAUNCHED_EXTERNAL,
        PROMPT_USER,
        SHOW_CHOOSER,
        LOAD_FALLBACK_URL,
        NO_APP_FOUND
    }

    public static final class AppCandidate {
        @NonNull public final String packageName;
        @NonNull public final String label;
        @NonNull public final TwAppLinkVerifier.LinkState linkState;
        @NonNull public final Intent launchIntent;
        /** True when the app's matching intent filter names this exact host (not just the scheme). */
        public final boolean hostSpecific;

        public AppCandidate(
                @NonNull String packageName,
                @NonNull String label,
                @NonNull TwAppLinkVerifier.LinkState linkState,
                @NonNull Intent launchIntent
        ) {
            this(packageName, label, linkState, launchIntent, false);
        }

        public AppCandidate(
                @NonNull String packageName,
                @NonNull String label,
                @NonNull TwAppLinkVerifier.LinkState linkState,
                @NonNull Intent launchIntent,
                boolean hostSpecific
        ) {
            this.packageName = packageName;
            this.label = label;
            this.linkState = linkState;
            this.launchIntent = launchIntent;
            this.hostSpecific = hostSpecific;
        }
    }

    public static final class InstalledWebAppInfo {
        @NonNull public final String packageName;
        @NonNull public final String label;
        @NonNull public final Map<String, TwAppLinkVerifier.LinkState> hostStates;

        public InstalledWebAppInfo(
                @NonNull String packageName,
                @NonNull String label,
                @NonNull Map<String, TwAppLinkVerifier.LinkState> hostStates
        ) {
            this.packageName = packageName;
            this.label = label;
            this.hostStates = hostStates;
        }
    }

    public static final class NavigationResult {
        @NonNull public final Decision decision;
        @Nullable public final Intent launchIntent;
        @NonNull public final String targetPackage;
        @NonNull public final String targetAppName;
        @NonNull public final TwAppLinkVerifier.LinkState linkState;
        @NonNull public final List<AppCandidate> candidates;
        @NonNull public final String originalUrl;
        @Nullable public final String fallbackUrl;
        public final boolean isLeavingIncognito;

        public NavigationResult(
                @NonNull Decision decision,
                @Nullable Intent launchIntent,
                @NonNull String targetPackage,
                @NonNull String targetAppName,
                @NonNull TwAppLinkVerifier.LinkState linkState,
                @NonNull List<AppCandidate> candidates,
                @NonNull String originalUrl,
                @Nullable String fallbackUrl,
                boolean isLeavingIncognito
        ) {
            this.decision = decision;
            this.launchIntent = launchIntent;
            this.targetPackage = targetPackage;
            this.targetAppName = targetAppName;
            this.linkState = linkState;
            this.candidates = candidates;
            this.originalUrl = originalUrl;
            this.fallbackUrl = fallbackUrl;
            this.isLeavingIncognito = isLeavingIncognito;
        }
    }

    // Per-tab bounce-back loop guard (1500ms same-URL window) + session no-handoff set
    /** Debug breadcrumb: why the last https link stayed in the browser. */
    @NonNull public static volatile String LAST_REASON = "";
    public static volatile int LAST_RAW = 0;

    private static final Object LOOP_LOCK = new Object();
    private static final Map<String, String> sLastHandoffUrl = new HashMap<>();
    private static final Map<String, Long> sLastHandoffMs = new HashMap<>();
    private static final Map<String, Set<String>> sSessionNoHandoff = new HashMap<>();

    private TwExternalNavigationHandler() {
    }

    public static void markNoHandoffForSession(@NonNull String tabId, @Nullable String url) {
        if (url == null || url.isEmpty()) return;
        synchronized (LOOP_LOCK) {
            Set<String> set = sSessionNoHandoff.get(tabId);
            if (set == null) {
                set = new HashSet<>();
                sSessionNoHandoff.put(tabId, set);
            }
            set.add(normalizeForLoopKey(url));
        }
    }

    public static void onPageCommitted(@NonNull String tabId, @Nullable String committedUrl) {
        synchronized (LOOP_LOCK) {
            String last = sLastHandoffUrl.get(tabId);
            if (last != null && committedUrl != null && !last.equals(normalizeForLoopKey(committedUrl))) {
                sLastHandoffUrl.remove(tabId);
                sLastHandoffMs.remove(tabId);
            }
            Set<String> set = sSessionNoHandoff.get(tabId);
            if (set != null && committedUrl != null) {
                // Keep suppression only for the currently committed page, reset older entries
                String keep = normalizeForLoopKey(committedUrl);
                if (set.contains(keep)) {
                    set.clear();
                    set.add(keep);
                } else {
                    set.clear();
                }
            }
        }
    }

    public static void clearTabState(@NonNull String tabId) {
        synchronized (LOOP_LOCK) {
            sLastHandoffUrl.remove(tabId);
            sLastHandoffMs.remove(tabId);
            sSessionNoHandoff.remove(tabId);
        }
    }

    private static boolean isLoopBlocked(@NonNull String tabId, @NonNull String url, long nowMs) {
        String key = normalizeForLoopKey(url);
        synchronized (LOOP_LOCK) {
            Set<String> noHandoff = sSessionNoHandoff.get(tabId);
            if (noHandoff != null && noHandoff.contains(key)) {
                return true;
            }
            String lastUrl = sLastHandoffUrl.get(tabId);
            Long lastMs = sLastHandoffMs.get(tabId);
            if (lastUrl != null && lastMs != null && lastUrl.equals(key) && (nowMs - lastMs) <= LOOP_GUARD_WINDOW_MS) {
                // Bounce-back detected within 1500ms -> suppress for this session
                if (noHandoff == null) {
                    noHandoff = new HashSet<>();
                    sSessionNoHandoff.put(tabId, noHandoff);
                }
                noHandoff.add(key);
                return true;
            }
        }
        return false;
    }

    private static void recordHandoffAttempt(@NonNull String tabId, @NonNull String url, long nowMs) {
        synchronized (LOOP_LOCK) {
            sLastHandoffUrl.put(tabId, normalizeForLoopKey(url));
            sLastHandoffMs.put(tabId, nowMs);
        }
    }

    @NonNull
    private static String normalizeForLoopKey(@NonNull String url) {
        return url.trim();
    }

    /**
     * Evaluates whether a main-frame WebView navigation should hand off to an installed Android app.
     * Any Throwable fails closed to STAY_IN_BROWSER silently.
     */
    @NonNull
    public static NavigationResult handleNavigation(
            @NonNull Context context,
            @NonNull String tabId,
            @NonNull String url,
            @NonNull String currentPageUrl,
            boolean isMainFrame,
            boolean wasChainUserInitiated,
            boolean isOmniboxDirectLoad,
            boolean isBackForwardOrReload,
            boolean isPost,
            boolean isDownload,
            boolean isIncognito,
            boolean askBeforeExternalApp,
            boolean stayInBrowserForSameSite,
            @Nullable Map<String, String> appLinkOverrides
    ) {
        try {
            if (url.isEmpty() || !isMainFrame || isPost || isDownload) {
                return stay(url);
            }

            String scheme = TwUrlParser.extractScheme(url);
            if (scheme.isEmpty() || BLOCKED_SCHEMES.contains(scheme)) {
                return stay(url);
            }

            // Never hand off obvious file download URLs
            if (looksLikeDownloadPath(url)) {
                return stay(url);
            }

            long nowMs = System.currentTimeMillis();
            if (isLoopBlocked(tabId, url, nowMs)) {
                return stay(url);
            }

            // 1. Handle Android intent:// URI scheme
            if ("intent".equals(scheme)) {
                if (!wasChainUserInitiated) {
                    return stay(url);
                }
                NavigationResult res = handleIntentScheme(context, url, isIncognito, askBeforeExternalApp);
                if (res.decision == Decision.LAUNCHED_EXTERNAL) {
                    recordHandoffAttempt(tabId, url, nowMs);
                }
                return res;
            }

            // 2. HTTP (cleartext) NEVER hands off to external apps — render strictly in browser
            if ("http".equals(scheme)) {
                return stay(url);
            }

            // 3. HTTPS Verified App Links & Specialized Deep Links
            if ("https".equals(scheme)) {
                if (isOmniboxDirectLoad || isBackForwardOrReload) {
                    LAST_REASON = "omnibox=" + isOmniboxDirectLoad + " bf=" + isBackForwardOrReload;
                    return stay(url);
                }
                // Strictly require that the navigation chain was started by a real user gesture
                // (a JS-initiated 302 redirect has wasChainUserInitiated == false and stays in browser)
                if (!wasChainUserInitiated) {
                    LAST_REASON = "no_gesture";
                    return stay(url);
                }
                // Optional Safari-like stay-in-browser for same-site links (default FALSE = Chrome behaviour)
                if (stayInBrowserForSameSite) {
                    String currentHost = TwUrlParser.extractRawHost(currentPageUrl);
                    String targetHost = TwUrlParser.extractRawHost(url);
                    if (!currentHost.isEmpty() && !targetHost.isEmpty()
                            && TwUrlParser.sameRegistrableDomain(currentHost, targetHost)) {
                        LAST_REASON = "same_site_setting";
                        return stay(url);
                    }
                }

                NavigationResult res = handleHttpsAppLink(
                        context, url, isIncognito, askBeforeExternalApp, appLinkOverrides
                );
                if (res.decision == Decision.LAUNCHED_EXTERNAL) {
                    recordHandoffAttempt(tabId, url, nowMs);
                }
                return res;
            }

            // 4. All other custom schemes (upi://, whatsapp://, mailto:, tel:, etc.)
            // Security rule: NEVER auto-launch a non-http(s) scheme; require gesture + ALWAYS PROMPT_USER
            if (!wasChainUserInitiated) {
                return stay(url);
            }
            return handleCustomScheme(context, url, isIncognito);
        } catch (Throwable ignored) {
            return stay(url);
        }
    }

    @NonNull
    private static NavigationResult handleHttpsAppLink(
            @NonNull Context context,
            @NonNull String url,
            boolean isIncognito,
            boolean askBeforeExternalApp,
            @Nullable Map<String, String> appLinkOverrides
    ) {
        PackageManager pm = context.getPackageManager();
        Uri uri = Uri.parse(url);
        String host = TwUrlParser.extractRawHost(url);

        List<AppCandidate> allCandidates = findAllNonBrowserHandlers(context, pm, uri, host);
        if (allCandidates.isEmpty()) {
            // Last resort: let the system pick the single best handler for this exact URL.
            // Catches apps whose App Link filter the generic query does not surface.
            AppCandidate fallback = resolveFallbackCandidate(context, pm, uri, host);
            if (fallback != null) {
                allCandidates = new ArrayList<>();
                allCandidates.add(fallback);
            }
        }
        if (allCandidates.isEmpty()) {
            LAST_REASON = "no_candidates host=" + host + " raw=" + LAST_RAW;
            return stay(url);
        }
        LAST_REASON = "candidates=" + allCandidates.size();

        // Apply per-(pkg|host) overrides: NEVER drops candidate from handoff completely
        List<AppCandidate> eligible = new ArrayList<>();
        Map<String, String> effectiveModes = new HashMap<>();
        for (AppCandidate c : allCandidates) {
            String mode = resolveOverrideMode(c.packageName, host, c.linkState, appLinkOverrides);
            if ("NEVER".equals(mode)) {
                continue;
            }
            eligible.add(c);
            effectiveModes.put(c.packageName, mode);
        }

        if (eligible.isEmpty()) {
            LAST_REASON = "all_never";
            return stay(url);
        }

        // Multiple eligible non-browser apps -> SHOW_CHOOSER (already sorted with VERIFIED first!)
        if (eligible.size() > 1) {
            AppCandidate top = eligible.get(0);
            return new NavigationResult(
                    Decision.SHOW_CHOOSER,
                    top.launchIntent,
                    top.packageName,
                    top.label,
                    top.linkState,
                    eligible,
                    url,
                    null,
                    isIncognito
            );
        }

        // Single eligible non-browser app
        AppCandidate only = eligible.get(0);
        String mode = effectiveModes.get(only.packageName);

        // Strict auto-handoff rule:
        // HTTPS + intent filter + DomainVerificationManager VERIFIED + user setting ALWAYS + not Incognito + not global Ask
        // A single non-browser app claims this host. Auto-launch only when the link is
        // genuinely verified (or the user picked it as default), or when the platform has
        // no verification API at all (API < 31) - Chrome behaves the same way there.
        boolean trustedState = only.linkState == TwAppLinkVerifier.LinkState.VERIFIED
                || only.linkState == TwAppLinkVerifier.LinkState.SELECTED
                || only.linkState == TwAppLinkVerifier.LinkState.UNKNOWN
                || only.hostSpecific;
        boolean canAutoLaunch = trustedState
                && "ALWAYS".equals(mode)
                && !isIncognito
                && !askBeforeExternalApp;

        if (canAutoLaunch) {
            LAST_REASON = "launching " + only.packageName;
            if (safeLaunch(context, only.launchIntent)) {
                return new NavigationResult(
                        Decision.LAUNCHED_EXTERNAL,
                        only.launchIntent,
                        only.packageName,
                        only.label,
                        only.linkState,
                        eligible,
                        url,
                        null,
                        false
                );
            }
            LAST_REASON = "launch_failed " + only.packageName;
            return stay(url);
        }

        // Unverified / UNKNOWN / SELECTED / ASK / Incognito / global Ask -> prompt user cleanly
        return new NavigationResult(
                Decision.PROMPT_USER,
                only.launchIntent,
                only.packageName,
                only.label,
                only.linkState,
                eligible,
                url,
                null,
                isIncognito
        );
    }

    @NonNull
    private static NavigationResult handleIntentScheme(
            @NonNull Context context,
            @NonNull String url,
            boolean isIncognito,
            boolean askBeforeExternalApp
    ) {
        Intent parsed;
        try {
            parsed = Intent.parseUri(url, Intent.URI_INTENT_SCHEME);
        } catch (Throwable t) {
            return stay(url);
        }
        if (parsed == null) {
            return stay(url);
        }

        String fallbackUrl = parsed.getStringExtra("browser_fallback_url");
        if (fallbackUrl != null) {
            String fbScheme = TwUrlParser.extractScheme(fallbackUrl);
            if (!"https".equals(fbScheme) && !"http".equals(fbScheme)) {
                fallbackUrl = null;
            }
        }

        // Security #6: reject intent:// smuggling any URI grant flag (and strip flags unconditionally)
        boolean hadGrantFlags = (parsed.getFlags() & ALL_URI_GRANT_FLAGS) != 0;
        parsed.setFlags(parsed.getFlags() & ~ALL_URI_GRANT_FLAGS);
        if (hadGrantFlags) {
            if (fallbackUrl != null && !fallbackUrl.isEmpty()) {
                return new NavigationResult(
                        Decision.LOAD_FALLBACK_URL, null, "", "",
                        TwAppLinkVerifier.LinkState.UNVERIFIED, Collections.emptyList(),
                        url, fallbackUrl, isIncognito
                );
            }
            return stay(url);
        }

        // Mandatory browser security sanitization: page must NEVER pick a component or selector
        parsed.addCategory(Intent.CATEGORY_BROWSABLE);
        parsed.setComponent(null);
        parsed.setSelector(null);
        parsed.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            parsed.addFlags(Intent.FLAG_ACTIVITY_REQUIRE_NON_BROWSER);
        }

        // Reject blocklisted data schemes inside intent://
        Uri data = parsed.getData();
        if (data != null && data.getScheme() != null) {
            String dataScheme = data.getScheme().toLowerCase(Locale.US);
            if (BLOCKED_SCHEMES.contains(dataScheme)) {
                return stay(url);
            }
        }

        PackageManager pm = context.getPackageManager();
        Set<String> browsers = queryGenericBrowserPackages(context, pm);

        // Security #6: reject if target package is our own package OR any browser role
        String explicitPkg = parsed.getPackage();
        if (explicitPkg != null && (explicitPkg.equals(context.getPackageName()) || browsers.contains(explicitPkg))) {
            return stay(url);
        }

        ResolveInfo resolved = pm.resolveActivity(parsed, PackageManager.MATCH_DEFAULT_ONLY);
        String resolvedPkg = (resolved != null && resolved.activityInfo != null) ? resolved.activityInfo.packageName : null;
        if (resolvedPkg != null && !resolvedPkg.equals(context.getPackageName()) && !browsers.contains(resolvedPkg)) {
            decorateLaunchIntent(context, parsed);
            String label = loadAppLabel(pm, resolved);
            String host = data != null ? TwUrlParser.extractRawHost(data.toString()) : "";
            TwAppLinkVerifier.LinkState state = host.isEmpty()
                    ? TwAppLinkVerifier.LinkState.UNKNOWN
                    : TwAppLinkVerifier.verify(context, resolvedPkg, host);
            boolean isHttpsData = data != null && "https".equalsIgnoreCase(data.getScheme());

            // Non-https schemes always prompt; verified https intent:// can auto-launch unless Incognito/Ask
            if (!isHttpsData || isIncognito || askBeforeExternalApp || state != TwAppLinkVerifier.LinkState.VERIFIED) {
                return new NavigationResult(
                        Decision.PROMPT_USER,
                        parsed,
                        resolvedPkg,
                        label,
                        state,
                        Collections.singletonList(new AppCandidate(resolvedPkg, label, state, parsed)),
                        url,
                        fallbackUrl,
                        isIncognito
                );
            }
            if (safeLaunch(context, parsed)) {
                return new NavigationResult(
                        Decision.LAUNCHED_EXTERNAL,
                        parsed,
                        resolvedPkg,
                        label,
                        state,
                        Collections.singletonList(new AppCandidate(resolvedPkg, label, state, parsed)),
                        url,
                        fallbackUrl,
                        false
                );
            }
        }

        // App missing -> load browser_fallback_url in browser
        if (fallbackUrl != null && !fallbackUrl.isEmpty()) {
            return new NavigationResult(
                    Decision.LOAD_FALLBACK_URL, null, "", "",
                    TwAppLinkVerifier.LinkState.UNVERIFIED, Collections.emptyList(),
                    url, fallbackUrl, isIncognito
            );
        }
        if (data != null && ("http".equalsIgnoreCase(data.getScheme()) || "https".equalsIgnoreCase(data.getScheme()))) {
            return new NavigationResult(
                    Decision.LOAD_FALLBACK_URL, null, "", "",
                    TwAppLinkVerifier.LinkState.UNVERIFIED, Collections.emptyList(),
                    url, data.toString(), isIncognito
            );
        }

        return new NavigationResult(
                Decision.NO_APP_FOUND, null, "", "",
                TwAppLinkVerifier.LinkState.UNVERIFIED, Collections.emptyList(),
                url, null, isIncognito
        );
    }

    /**
     * Security #4: Non-http(s) custom schemes (upi://, whatsapp://, mailto:, tel:, etc.)
     * MUST ALWAYS return PROMPT_USER (never auto-launch, regardless of any setting).
     */
    @NonNull
    private static NavigationResult handleCustomScheme(
            @NonNull Context context,
            @NonNull String url,
            boolean isIncognito
    ) {
        Uri uri;
        try {
            uri = Uri.parse(url);
        } catch (Throwable t) {
            return stay(url);
        }

        Intent intent = new Intent(Intent.ACTION_VIEW, uri);
        intent.addCategory(Intent.CATEGORY_BROWSABLE);
        intent.setComponent(null);
        intent.setSelector(null);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        decorateLaunchIntent(context, intent);

        PackageManager pm = context.getPackageManager();
        ResolveInfo resolved = pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY);
        if (resolved == null || resolved.activityInfo == null) {
            return new NavigationResult(
                    Decision.NO_APP_FOUND, null, "", "",
                    TwAppLinkVerifier.LinkState.UNKNOWN, Collections.emptyList(),
                    url, null, isIncognito
            );
        }
        String pkg = resolved.activityInfo.packageName;
        if (context.getPackageName().equals(pkg)) {
            return stay(url);
        }

        String label = loadAppLabel(pm, resolved);
        AppCandidate candidate = new AppCandidate(pkg, label, TwAppLinkVerifier.LinkState.UNKNOWN, intent);
        return new NavigationResult(
                Decision.PROMPT_USER,
                intent,
                pkg,
                label,
                TwAppLinkVerifier.LinkState.UNKNOWN,
                Collections.singletonList(candidate),
                url,
                null,
                isIncognito
        );
    }

    private static final Object VERIFIED_LOCK = new Object();
    private static final Map<String, List<AppCandidate>> sVerifiedHostCache = new HashMap<>();

    /**
     * Authoritative App Link lookup: ask DomainVerificationManager which installed package actually
     * OWNS this host. This does not depend on queryIntentActivities(), which silently omits packages
     * (and is why a downloader like Snaptube could outrank the real app).
     */
    @NonNull
    private static List<AppCandidate> findVerifiedAppLinkHandlers(
            @NonNull Context context,
            @NonNull PackageManager pm,
            @NonNull Uri uri,
            @NonNull String host
    ) {
        if (host.isEmpty()) {
            return Collections.emptyList();
        }
        synchronized (VERIFIED_LOCK) {
            List<AppCandidate> cached = sVerifiedHostCache.get(host);
            if (cached != null) {
                return cached;
            }
        }

        List<AppCandidate> found = new ArrayList<>();
        try {
            String bare = host.startsWith("www.") ? host.substring(4) : host;
            List<android.content.pm.ApplicationInfo> apps = pm.getInstalledApplications(0);
            for (android.content.pm.ApplicationInfo ai : apps) {
                if (ai == null || ai.packageName == null || ai.packageName.isEmpty()) continue;
                if (ai.packageName.equals(context.getPackageName())) continue;

                Map<String, TwAppLinkVerifier.LinkState> states =
                        TwAppLinkVerifier.getPackageDomainStates(context, ai.packageName);
                if (states.isEmpty()) continue;

                TwAppLinkVerifier.LinkState state = states.get(host);
                if (state == null) {
                    state = states.get(bare);
                }
                if (state == null) continue;
                if (state != TwAppLinkVerifier.LinkState.VERIFIED
                        && state != TwAppLinkVerifier.LinkState.SELECTED) {
                    continue;
                }

                String label;
                try {
                    label = String.valueOf(pm.getApplicationLabel(ai));
                } catch (Throwable t) {
                    label = ai.packageName;
                }
                found.add(new AppCandidate(ai.packageName, label, state,
                        buildSafeExternalIntent(context, uri, ai.packageName)));
            }
            Collections.sort(found, new Comparator<AppCandidate>() {
                @Override
                public int compare(AppCandidate a, AppCandidate b) {
                    int rankDiff = rankOf(a.linkState) - rankOf(b.linkState);
                    if (rankDiff != 0) return rankDiff;
                    return a.label.compareToIgnoreCase(b.label);
                }
            });
        } catch (Throwable ignored) {
        }

        synchronized (VERIFIED_LOCK) {
            sVerifiedHostCache.put(host, found);
        }
        return found;
    }

    /**
     * Asks the system for the single best activity for this exact URL and wraps it as a candidate.
     * Used only when the broader query returns nothing.
     */
    @Nullable
    private static AppCandidate resolveFallbackCandidate(
            @NonNull Context context,
            @NonNull PackageManager pm,
            @NonNull Uri uri,
            @NonNull String host
    ) {
        try {
            Intent probe = new Intent(Intent.ACTION_VIEW, uri);
            probe.addCategory(Intent.CATEGORY_BROWSABLE);
            ResolveInfo resolved = pm.resolveActivity(probe, 0);
            if (resolved == null || resolved.activityInfo == null) {
                return null;
            }
            String pkg = resolved.activityInfo.packageName;
            if (pkg == null || pkg.isEmpty() || pkg.equals(context.getPackageName())) {
                return null;
            }
            if (queryGenericBrowserPackages(context, pm).contains(pkg)) {
                return null;
            }
            int spec = hostSpecificity(resolved, host);
            // On Android 12+ an app that only matched by scheme (downloaders, link savers)
            // must never be offered as the handler for a specific site.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && spec < 2) {
                return null;
            }
            TwAppLinkVerifier.LinkState state = TwAppLinkVerifier.verify(context, pkg, host);
            return new AppCandidate(pkg, loadAppLabel(pm, resolved), state,
                    buildSafeExternalIntent(context, uri, pkg), spec >= 2);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * Returns ALL exported non-browser packages matching this URI, ranked with VERIFIED first.
     */
    @NonNull
    /**
     * How specifically does this app claim the URL?
     * 2 = its filter names this exact host (the real owner, e.g. YouTube for www.youtube.com)
     * 1 = it matched by scheme alone (broad "any https link" filters used by downloaders)
     * 0 = unknown
     */
    private static int hostSpecificity(@Nullable ResolveInfo info, @NonNull String host) {
        if (info == null || info.filter == null) return 0;
        try {
            int authorities = info.filter.countDataAuthorities();
            String target = host.toLowerCase(Locale.US);
            String bare = target.startsWith("www.") ? target.substring(4) : target;
            for (int i = 0; i < authorities; i++) {
                IntentFilter.AuthorityEntry entry = info.filter.getDataAuthority(i);
                if (entry == null || entry.getHost() == null) continue;
                String declared = entry.getHost().toLowerCase(Locale.US);
                if (declared.equals(target) || declared.equals(bare)) return 2;
                if (declared.startsWith("*.")) {
                    String suffix = declared.substring(1);
                    if (target.endsWith(suffix) || bare.endsWith(suffix)) return 2;
                }
            }
            if (authorities == 0) return 1;
        } catch (Throwable ignored) {
        }
        return 0;
    }

    public static List<AppCandidate> findAllNonBrowserHandlers(
            @NonNull Context context,
            @NonNull PackageManager pm,
            @NonNull Uri uri,
            @NonNull String host
    ) {
        List<AppCandidate> results = new ArrayList<>();
        try {
            Set<String> browserPackages = queryGenericBrowserPackages(context, pm);
            Intent targetIntent = new Intent(Intent.ACTION_VIEW, uri);
            targetIntent.addCategory(Intent.CATEGORY_BROWSABLE);

            List<ResolveInfo> candidates = queryActivitiesCompat(pm, targetIntent);
            LAST_RAW = candidates == null ? 0 : candidates.size();
            if (candidates == null || candidates.isEmpty()) {
                return results;
            }

            // One entry per package, keeping the most specific matching filter.
            Map<String, ResolveInfo> bestInfo = new LinkedHashMap<>();
            Map<String, Integer> bestSpec = new LinkedHashMap<>();
            for (ResolveInfo info : candidates) {
                if (info == null || info.activityInfo == null) continue;
                String pkg = info.activityInfo.packageName;
                if (pkg == null || pkg.isEmpty() || pkg.equals(context.getPackageName())) continue;
                if (!info.activityInfo.exported) continue;
                int spec = hostSpecificity(info, host);
                Integer prev = bestSpec.get(pkg);
                if (prev == null || spec > prev) {
                    bestSpec.put(pkg, spec);
                    bestInfo.put(pkg, info);
                }
            }

            int maxSpec = 0;
            for (int spec : bestSpec.values()) {
                if (spec > maxSpec) maxSpec = spec;
            }

            List<AppCandidate> verified = new ArrayList<>();
            List<AppCandidate> others = new ArrayList<>();
            for (Map.Entry<String, Integer> entry : bestSpec.entrySet()) {
                String pkg = entry.getKey();
                int spec = entry.getValue();
                // When some app explicitly names this host, scheme-only apps are not real handlers
                // for it (that is how Snaptube ends up hijacking youtube.com links).
                if (maxSpec >= 2 && spec < maxSpec) continue;

                ResolveInfo info = bestInfo.get(pkg);
                TwAppLinkVerifier.LinkState state = TwAppLinkVerifier.verify(context, pkg, host);
                AppCandidate candidate = new AppCandidate(
                        pkg, loadAppLabel(pm, info), state,
                        buildSafeExternalIntent(context, uri, pkg), spec >= 2);

                if (state == TwAppLinkVerifier.LinkState.VERIFIED
                        || state == TwAppLinkVerifier.LinkState.SELECTED) {
                    verified.add(candidate);
                } else if (!browserPackages.contains(pkg)) {
                    others.add(candidate);
                }
            }

            if (!verified.isEmpty()) {
                results = verified;
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && maxSpec >= 2) {
                // Modern Android: only the app that names this host may claim it.
                results = others;
            } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                results = others;
            } else {
                results = new ArrayList<>();
            }

            Collections.sort(results, new Comparator<AppCandidate>() {
                @Override
                public int compare(AppCandidate a, AppCandidate b) {
                    if (a.hostSpecific != b.hostSpecific) return a.hostSpecific ? -1 : 1;
                    int rankDiff = rankOf(a.linkState) - rankOf(b.linkState);
                    if (rankDiff != 0) return rankDiff;
                    return a.label.compareToIgnoreCase(b.label);
                }
            });
        } catch (Throwable ignored) {
        }
        return results;
    }

    /**
     * Discovers installed non-browser apps that register https web links (used by AppLinksScreen).
     */
    @NonNull
    public static List<InstalledWebAppInfo> discoverInstalledWebLinkApps(@NonNull Context context) {
        List<InstalledWebAppInfo> list = new ArrayList<>();
        try {
            PackageManager pm = context.getPackageManager();
            Set<String> browsers = queryGenericBrowserPackages(context, pm);
            Intent probe = new Intent(Intent.ACTION_VIEW, Uri.parse("https://"));
            probe.addCategory(Intent.CATEGORY_BROWSABLE);
            List<ResolveInfo> resolved = queryActivitiesCompat(pm, probe);
            if (resolved == null) return list;

            Map<String, String> pkgToLabel = new LinkedHashMap<>();
            for (ResolveInfo info : resolved) {
                if (info == null || info.activityInfo == null) continue;
                String pkg = info.activityInfo.packageName;
                if (pkg == null || pkg.equals(context.getPackageName()) || browsers.contains(pkg)) continue;
                if (!pkgToLabel.containsKey(pkg)) {
                    pkgToLabel.put(pkg, loadAppLabel(pm, info));
                }
            }

            for (Map.Entry<String, String> entry : pkgToLabel.entrySet()) {
                Map<String, TwAppLinkVerifier.LinkState> states =
                        TwAppLinkVerifier.getPackageDomainStates(context, entry.getKey());
                if (!states.isEmpty() || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                    list.add(new InstalledWebAppInfo(entry.getKey(), entry.getValue(), states));
                }
            }
            Collections.sort(list, (a, b) -> a.label.compareToIgnoreCase(b.label));
        } catch (Throwable ignored) {
        }
        return list;
    }

    private static int rankOf(@NonNull TwAppLinkVerifier.LinkState state) {
        switch (state) {
            case VERIFIED: return 0;
            case SELECTED: return 1;
            case UNKNOWN: return 2;
            default: return 3;
        }
    }

    @NonNull
    public static String overrideKey(@NonNull String pkg, @NonNull String host) {
        return pkg.trim() + "|" + host.trim().toLowerCase(Locale.US);
    }

    @NonNull
    private static String resolveOverrideMode(
            @NonNull String pkg,
            @NonNull String host,
            @NonNull TwAppLinkVerifier.LinkState linkState,
            @Nullable Map<String, String> overrides
    ) {
        if (overrides != null) {
            String exact = overrides.get(overrideKey(pkg, host));
            if (exact != null) return exact;
            // Also check registrable parent host override (e.g., if DomainVerificationManager lists example.com)
            String stripped = host.startsWith("www.") ? host.substring(4) : host;
            String parent = overrides.get(overrideKey(pkg, stripped));
            if (parent != null) return parent;
        }
        // Default: ALWAYS when VERIFIED, else ASK
        return linkState == TwAppLinkVerifier.LinkState.VERIFIED ? "ALWAYS" : "ASK";
    }

    private static boolean looksLikeDownloadPath(@NonNull String url) {
        String path = TwUrlParser.extractPath(url).toLowerCase(Locale.US);
        for (String ext : DOWNLOAD_EXTENSIONS) {
            if (path.endsWith(ext)) return true;
        }
        return false;
    }

    @NonNull
    private static final Object BROWSER_CACHE_LOCK = new Object();
    private static Set<String> sBrowserCache = null;
    private static long sBrowserCacheAt = 0L;
    private static final long BROWSER_CACHE_TTL_MS = 120_000L;

    private static Set<String> queryGenericBrowserPackages(@NonNull Context context, @NonNull PackageManager pm) {
        // Called on every main-frame navigation; the answer changes only on install/uninstall,
        // so keep it for two minutes instead of doing reflection + two queries each time.
        synchronized (BROWSER_CACHE_LOCK) {
            long now = System.currentTimeMillis();
            if (sBrowserCache != null && (now - sBrowserCacheAt) < BROWSER_CACHE_TTL_MS) {
                return sBrowserCache;
            }
        }
        Set<String> computed = computeGenericBrowserPackages(context, pm);
        synchronized (BROWSER_CACHE_LOCK) {
            sBrowserCache = computed;
            sBrowserCacheAt = System.currentTimeMillis();
        }
        return computed;
    }

    private static Set<String> computeGenericBrowserPackages(@NonNull Context context, @NonNull PackageManager pm) {
        Set<String> browsers = new HashSet<>();
        browsers.add(context.getPackageName());

        // 1. Whatever holds the system browser role is a browser, full stop.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                Object rm = context.getSystemService("role");
                if (rm != null) {
                    Class<?> rmClass = rm.getClass();
                    java.lang.reflect.Field roleField = rmClass.getField("ROLE_BROWSER");
                    Object roleName = roleField.get(null);
                    java.lang.reflect.Method getHolders = rmClass.getMethod("getRoleHolders", String.class);
                    Object holders = getHolders.invoke(rm, roleName);
                    if (holders instanceof List) {
                        for (Object holder : (List<?>) holders) {
                            if (holder instanceof String) {
                                browsers.add((String) holder);
                            }
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        }

        // 2. A browser answers the neutral probe over BOTH http and https.
        //    A normal app (YouTube, Instagram, ...) only claims https for its own hosts,
        //    so requiring both keeps app links from being misclassified as browsers.
        try {
            Set<String> overHttp = packagesFor(pm, "http://www.example.com/");
            Set<String> overHttps = packagesFor(pm, "https://www.example.com/");
            for (String pkg : overHttp) {
                if (overHttps.contains(pkg)) {
                    browsers.add(pkg);
                }
            }
        } catch (Throwable ignored) {
        }
        return browsers;
    }

    @NonNull
    private static Set<String> packagesFor(@NonNull PackageManager pm, @NonNull String probeUrl) {
        Set<String> packages = new HashSet<>();
        try {
            Intent probe = new Intent(Intent.ACTION_VIEW, Uri.parse(probeUrl));
            probe.addCategory(Intent.CATEGORY_BROWSABLE);
            List<ResolveInfo> handlers = queryActivitiesCompat(pm, probe);
            if (handlers != null) {
                for (ResolveInfo info : handlers) {
                    if (info != null && info.activityInfo != null && info.activityInfo.packageName != null) {
                        packages.add(info.activityInfo.packageName);
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return packages;
    }

    @Nullable
    private static List<ResolveInfo> queryActivitiesCompat(@NonNull PackageManager pm, @NonNull Intent intent) {
        // Deliberately NOT using MATCH_DEFAULT_ONLY: several real App Link filters omit
        // CATEGORY_DEFAULT, and MATCH_ALL is a no-op on modern Android. We filter for
        // exported / non-browser / not-self ourselves right after the query.
        try {
            List<ResolveInfo> all = pm.queryIntentActivities(intent, 0);
            if (all != null && !all.isEmpty()) {
                return all;
            }
        } catch (Throwable ignored) {
        }
        try {
            List<ResolveInfo> fallback = pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY);
            return fallback != null ? fallback : Collections.<ResolveInfo>emptyList();
        } catch (Throwable ignored) {
            return Collections.emptyList();
        }
    }

    @NonNull
    private static Intent buildSafeExternalIntent(
            @NonNull Context context,
            @NonNull Uri uri,
            @NonNull String targetPackage
    ) {
        Intent intent = new Intent(Intent.ACTION_VIEW, uri);
        intent.addCategory(Intent.CATEGORY_BROWSABLE);
        intent.setComponent(null);
        intent.setSelector(null);
        intent.setPackage(targetPackage);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            intent.addFlags(Intent.FLAG_ACTIVITY_REQUIRE_NON_BROWSER);
        }
        decorateLaunchIntent(context, intent);
        return intent;
    }

    /**
     * Fix #10: Always attach EXTRA_REFERRER and Browser.EXTRA_APPLICATION_ID, and strip URI grant flags.
     */
    public static void decorateLaunchIntent(@NonNull Context context, @NonNull Intent intent) {
        intent.setFlags(intent.getFlags() & ~ALL_URI_GRANT_FLAGS);
        String pkg = context.getPackageName();
        intent.putExtra(Intent.EXTRA_REFERRER, Uri.parse("android-app://" + pkg));
        intent.putExtra(Browser.EXTRA_APPLICATION_ID, pkg);
    }

    public static boolean safeLaunch(@NonNull Context context, @NonNull Intent intent) {
        try {
            decorateLaunchIntent(context, intent);
            context.startActivity(intent);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    @NonNull
    private static String loadAppLabel(@NonNull PackageManager pm, @NonNull ResolveInfo info) {
        try {
            CharSequence label = info.loadLabel(pm);
            if (label != null && label.length() > 0) {
                return label.toString();
            }
        } catch (Throwable ignored) {
        }
        return "External app";
    }

    @NonNull
    private static NavigationResult stay(@NonNull String url) {
        return new NavigationResult(
                Decision.STAY_IN_BROWSER,
                null,
                "",
                "",
                TwAppLinkVerifier.LinkState.UNKNOWN,
                Collections.emptyList(),
                url,
                null,
                false
        );
    }
}
