package com.tw.browser.engine;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Chromium-inspired per-tab Navigation, Redirect Chain & Popup Rate-Limit State Machine.
 * - Tracks committed browsing entries separately from transient HTTP/JS redirect hops
 *   so intermediate redirects never pollute Back/Forward history.
 * - Detects and throttles abusive/infinite redirect chains and unsolicited popup bursts.
 * - Preserves exact Back/Forward navigation within each independent tab or popup context.
 */
public final class TwNavigationStateMachine {

    private static final long CLIENT_REDIRECT_WINDOW_MS = 1400L;
    private static final long GESTURE_VALID_WINDOW_MS = 3000L;
    private static final long POPUP_BURST_COOLDOWN_MS = 900L;
    private static final int MAX_REDIRECT_CHAIN_HOPS = 8;

    private final List<String> committedHistory = new ArrayList<>();
    private int historyIndex = -1;

    private long lastUserGestureMs = 0L;
    private long lastGestureConsumedByPopupMs = 0L;
    private long lastPageStartMs = 0L;
    private long lastPageFinishedMs = 0L;
    private int currentRedirectHops = 0;
    private boolean currentPageSettled = false;
    private boolean navigatingBackOrForward = false;
    // True ONLY when the current navigation/redirect chain originated from a real user gesture.
    // A JS-initiated navigation followed by a 302 redirect keeps this false and can NEVER open an app!
    private boolean chainUserInitiated = false;

    @Nullable
    private String pendingTransientUrl = null;

    public void onUserGesture(long nowMs) {
        lastUserGestureMs = nowMs;
        currentRedirectHops = 0;
    }

    public boolean hasRecentUserGesture(long nowMs, boolean frameworkHasGesture) {
        return frameworkHasGesture || (nowMs - lastUserGestureMs) <= GESTURE_VALID_WINDOW_MS;
    }

    public boolean wasChainUserInitiated() {
        return chainUserInitiated;
    }

    /**
     * Evaluates whether a window.open() / target="_blank" popup request should be permitted.
     * Allows legitimate user-initiated auth/payment/link popups while blocking unsolicited or burst ad popups.
     */
    public boolean evaluatePopupAllowance(boolean frameworkHasGesture, boolean blockPopups, long nowMs) {
        if (!blockPopups) {
            return true;
        }
        boolean hasGesture = hasRecentUserGesture(nowMs, frameworkHasGesture);
        if (!hasGesture) {
            return false;
        }
        // Prevent a single tap from spawning multiple chained ad popups in rapid succession
        if ((nowMs - lastGestureConsumedByPopupMs) < POPUP_BURST_COOLDOWN_MS) {
            return false;
        }
        lastGestureConsumedByPopupMs = nowMs;
        return true;
    }

    /**
     * Evaluates an incoming main-frame HTTP(S) navigation to classify whether it is:
     * - A transient server/client redirect hop inside the current chain
     * - An excessive/abusive redirect chain that should be blocked
     * - A fresh user-initiated navigation
     */
    public enum RedirectDecision {
        ALLOW_NORMAL,
        ALLOW_TRANSIENT_REDIRECT,
        BLOCK_EXCESSIVE_REDIRECT_CHAIN
    }

    @NonNull
    public RedirectDecision evaluateMainFrameNavigation(
            @NonNull String url,
            boolean isServerRedirect,
            boolean frameworkHasGesture,
            long nowMs
    ) {
        if (navigatingBackOrForward) {
            currentRedirectHops = 0;
            chainUserInitiated = false;
            return RedirectDecision.ALLOW_NORMAL;
        }

        boolean hasGesture = hasRecentUserGesture(nowMs, frameworkHasGesture);
        boolean isRapidClientRedirect = !hasGesture
                && lastPageStartMs > 0L
                && (nowMs - lastPageStartMs) < CLIENT_REDIRECT_WINDOW_MS;

        if (isServerRedirect) {
            // Preserve chainUserInitiated from the chain's start; if JS started it without a gesture,
            // chainUserInitiated stays false across all 302 hops!
            currentRedirectHops++;
            if (currentRedirectHops > MAX_REDIRECT_CHAIN_HOPS && !chainUserInitiated) {
                return RedirectDecision.BLOCK_EXCESSIVE_REDIRECT_CHAIN;
            }
            pendingTransientUrl = url;
            return RedirectDecision.ALLOW_TRANSIENT_REDIRECT;
        }

        if (isRapidClientRedirect) {
            // Unsolicited JS/meta client redirect breaks user-initiated status
            chainUserInitiated = false;
            currentRedirectHops++;
            if (currentRedirectHops > MAX_REDIRECT_CHAIN_HOPS) {
                return RedirectDecision.BLOCK_EXCESSIVE_REDIRECT_CHAIN;
            }
            pendingTransientUrl = url;
            return RedirectDecision.ALLOW_TRANSIENT_REDIRECT;
        }

        // Fresh navigation: chain is user-initiated if and only if a real user gesture started it
        chainUserInitiated = hasGesture;
        currentRedirectHops = 0;
        pendingTransientUrl = null;
        return RedirectDecision.ALLOW_NORMAL;
    }

    public void onPageStarted(@NonNull String url, long nowMs) {
        if (isIgnorableUrl(url)) return;
        lastPageStartMs = nowMs;
        currentPageSettled = false;
        if (!navigatingBackOrForward) {
            pendingTransientUrl = url;
        }
    }

    /**
     * Commits a finished page into the clean committed history stack.
     * If the previous entry never settled (was just a transient redirect hop), replaces it in place
     * so intermediate redirects NEVER pollute Back/Forward history!
     */
    public void onPageCommitted(@NonNull String url, long nowMs) {
        if (isIgnorableUrl(url)) {
            navigatingBackOrForward = false;
            return;
        }

        if (navigatingBackOrForward) {
            navigatingBackOrForward = false;
            currentPageSettled = true;
            lastPageFinishedMs = nowMs;
            syncIndexToUrl(url);
            return;
        }

        boolean wasFastRedirectFromPrevious = !currentPageSettled
                && lastPageFinishedMs > 0L
                && (nowMs - lastPageFinishedMs) < CLIENT_REDIRECT_WINDOW_MS
                && currentRedirectHops > 0;

        if (historyIndex >= 0 && historyIndex < committedHistory.size()) {
            String current = committedHistory.get(historyIndex);
            if (current.equals(url)) {
                currentPageSettled = true;
                lastPageFinishedMs = nowMs;
                currentRedirectHops = 0;
                return;
            }
            if (wasFastRedirectFromPrevious) {
                // Replace the intermediate redirect hop cleanly instead of polluting history!
                committedHistory.set(historyIndex, url);
                currentPageSettled = true;
                lastPageFinishedMs = nowMs;
                currentRedirectHops = 0;
                return;
            }
            // Standard browser forward-stack truncation on new navigation
            while (committedHistory.size() > historyIndex + 1) {
                committedHistory.remove(committedHistory.size() - 1);
            }
        }

        committedHistory.add(url);
        if (committedHistory.size() > 80) {
            committedHistory.remove(0);
        }
        historyIndex = committedHistory.size() - 1;
        currentPageSettled = true;
        lastPageFinishedMs = nowMs;
        currentRedirectHops = 0;
        chainUserInitiated = false;
        pendingTransientUrl = null;
    }

    /**
     * Records an explicit user-committed URL (e.g. Omnibox load or pre-redirect anchor page).
     */
    public void ensureCommittedAnchor(@NonNull String url) {
        if (isIgnorableUrl(url)) return;
        if (historyIndex >= 0 && historyIndex < committedHistory.size()
                && committedHistory.get(historyIndex).equals(url)) {
            return;
        }
        while (committedHistory.size() > historyIndex + 1) {
            committedHistory.remove(committedHistory.size() - 1);
        }
        committedHistory.add(url);
        if (committedHistory.size() > 80) {
            committedHistory.remove(0);
        }
        historyIndex = committedHistory.size() - 1;
        currentPageSettled = true;
    }

    public boolean canStepBack() {
        // Either we have a previous committed entry, OR we are mid-load on a new URL and can cancel back to current committed entry
        if (historyIndex > 0) return true;
        return !currentPageSettled && pendingTransientUrl != null
                && historyIndex == 0
                && !pendingTransientUrl.equals(committedHistory.get(0));
    }

    public boolean canStepForward() {
        return historyIndex >= 0 && historyIndex < committedHistory.size() - 1;
    }

    @Nullable
    public String stepBack() {
        // Mid-load on a redirect/new page before commit -> restore the last committed page immediately!
        if (!currentPageSettled && pendingTransientUrl != null
                && historyIndex >= 0 && historyIndex < committedHistory.size()
                && !pendingTransientUrl.equals(committedHistory.get(historyIndex))) {
            navigatingBackOrForward = true;
            pendingTransientUrl = null;
            currentRedirectHops = 0;
            return committedHistory.get(historyIndex);
        }
        if (historyIndex > 0) {
            historyIndex--;
            navigatingBackOrForward = true;
            pendingTransientUrl = null;
            currentRedirectHops = 0;
            return committedHistory.get(historyIndex);
        }
        return null;
    }

    @Nullable
    public String stepForward() {
        if (historyIndex >= 0 && historyIndex < committedHistory.size() - 1) {
            historyIndex++;
            navigatingBackOrForward = true;
            pendingTransientUrl = null;
            currentRedirectHops = 0;
            return committedHistory.get(historyIndex);
        }
        return null;
    }

    public boolean isNavigatingBackOrForward() {
        return navigatingBackOrForward;
    }

    public void clearBackForwardFlag() {
        navigatingBackOrForward = false;
    }

    private void syncIndexToUrl(@NonNull String url) {
        for (int i = committedHistory.size() - 1; i >= 0; i--) {
            if (committedHistory.get(i).equals(url)) {
                historyIndex = i;
                return;
            }
        }
    }

    private static boolean isIgnorableUrl(@Nullable String url) {
        if (url == null || url.isEmpty()) return true;
        return url.equals("about:blank")
                || url.startsWith("data:")
                || url.startsWith("javascript:")
                || url.startsWith("tw://newtab");
    }
}
