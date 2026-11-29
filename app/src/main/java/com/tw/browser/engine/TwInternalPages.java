package com.tw.browser.engine;

import androidx.annotation.NonNull;

/**
 * Generates authentic TW Browser internal WebUI HTML pages (tw://version, tw://about,
 * tw://dino, tw://compatibility, and TW offline/error interstitial pages).
 */
public final class TwInternalPages {

    private TwInternalPages() {
    }

    @NonNull
    private static String escapeHtml(@NonNull String input) {
        return input
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    @NonNull
    public static String renderVersionPage(@NonNull TwEngineBridge.EngineRuntimeInfo info, boolean darkMode) {
        String bg = darkMode ? "#202124" : "#FFFFFF";
        String surface = darkMode ? "#292A2D" : "#F8F9FA";
        String border = darkMode ? "#3C4043" : "#DADCE0";
        String text = darkMode ? "#E8EAED" : "#202124";
        String subtext = darkMode ? "#9AA0A6" : "#5F6368";
        String accent = darkMode ? "#8AB4F8" : "#1A73E8";

        String cmdLine = "--app-id=" + info.applicationId
                + " --version=" + info.versionName
                + " --version-code=" + info.versionCode
                + " --creator=\"" + info.creator + "\""
                + " --engine=tw-web-engine"
                + " --blink-runtime=" + info.webViewPackageName;

        return "<!doctype html>\n"
                + "<html lang=\"en\"><head><meta charset=\"utf-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">"
                + "<title>About Version - TW BROWSER</title>"
                + "<style>"
                + "body{margin:0;padding:16px;font-family:Roboto,'Segoe UI',Arial,sans-serif;background:" + bg + ";color:" + text + ";font-size:13px;line-height:1.5;}"
                + ".header{display:flex;align-items:center;justify-content:space-between;border-bottom:1px solid " + border + ";padding-bottom:12px;margin-bottom:16px;}"
                + ".title{font-size:20px;font-weight:500;margin:0;}"
                + ".subtitle{font-size:12px;color:" + subtext + ";margin-top:2px;}"
                + ".badge{display:inline-block;padding:4px 10px;border-radius:16px;background:" + surface + ";border:1px solid " + border + ";font-size:11px;font-weight:500;color:" + accent + ";}"
                + "table{width:100%;border-collapse:collapse;table-layout:fixed;}"
                + "td{padding:7px 8px;vertical-align:top;border-bottom:1px solid " + border + ";word-wrap:break-word;}"
                + "td.label{width:34%;font-weight:600;color:" + subtext + ";text-align:right;padding-right:14px;}"
                + "td.val{font-family:monospace;font-size:12px;color:" + text + ";}"
                + ".creator-row td.val{font-weight:700;color:" + accent + ";font-size:13px;}"
                + ".card{margin-top:18px;padding:14px;border-radius:12px;background:" + surface + ";border:1px solid " + border + ";}"
                + ".card h3{margin:0 0 6px 0;font-size:14px;font-weight:600;}"
                + ".card p{margin:4px 0;color:" + subtext + ";font-size:12px;}"
                + "a{color:" + accent + ";text-decoration:none;}"
                + ".links{margin-top:14px;display:flex;flex-wrap:wrap;gap:10px;}"
                + "</style></head><body>"
                + "<div class=\"header\">"
                + "<div><h1 class=\"title\">TW BROWSER</h1>"
                + "<div class=\"subtitle\">tw://version &middot; Official Build Information</div></div>"
                + "<span class=\"badge\">" + escapeHtml(info.versionName) + " (" + info.versionCode + ")</span>"
                + "</div>"
                + "<table>"
                + "<tr><td class=\"label\">TW BROWSER</td><td class=\"val\">" + escapeHtml(info.versionName) + " (Official Build) (versionCode " + info.versionCode + ") (" + escapeHtml(info.abi) + ")</td></tr>"
                + "<tr class=\"creator-row\"><td class=\"label\">Creator</td><td class=\"val\">" + escapeHtml(info.creator) + "</td></tr>"
                + "<tr><td class=\"label\">Manifest &lt;meta-data&gt;</td><td class=\"val\">com.tw.browser.CREATOR = " + escapeHtml(info.manifestCreator) + "</td></tr>"
                + "<tr><td class=\"label\">Application ID</td><td class=\"val\">" + escapeHtml(info.applicationId) + "</td></tr>"
                + "<tr><td class=\"label\">TW Engine Runtime</td><td class=\"val\">" + escapeHtml(info.engineVersion) + " (" + escapeHtml(info.webViewPackageName) + " " + escapeHtml(info.webViewVersionName) + ")</td></tr>"
                + "<tr><td class=\"label\">Native C++20 Core</td><td class=\"val\">" + escapeHtml(TwNativeCore.isNativeLoaded() ? TwNativeCore.getProperty("tw.native.engine", "libtw_core_native.so") : "Fallback") + " (" + escapeHtml(TwNativeCore.getProperty("tw.native.abi", info.abi)) + ")</td></tr>"
                + "<tr><td class=\"label\">C++ Telemetry</td><td class=\"val\">" + escapeHtml(TwNativeCore.getTelemetrySummary()) + "</td></tr>"
                + "<tr><td class=\"label\">Rendering Engine</td><td class=\"val\">Blink + Skia + TW Native C++20 Shield/Property Core</td></tr>"
                + "<tr><td class=\"label\">JavaScript</td><td class=\"val\">V8 (bundled with Android System WebView)</td></tr>"
                + "<tr><td class=\"label\">OS</td><td class=\"val\">" + escapeHtml(info.osVersion) + "</td></tr>"
                + "<tr><td class=\"label\">User Agent</td><td class=\"val\">" + escapeHtml(info.userAgent) + "</td></tr>"
                + "<tr><td class=\"label\">Command Line</td><td class=\"val\">" + escapeHtml(cmdLine) + "</td></tr>"
                + "<tr><td class=\"label\">Executable Path</td><td class=\"val\">" + escapeHtml(info.executablePath) + "</td></tr>"
                + "<tr><td class=\"label\">Profile Path</td><td class=\"val\">" + escapeHtml(info.profilePath) + "</td></tr>"
                + "<tr><td class=\"label\">WebView Features</td><td class=\"val\">SafeBrowsing=" + info.safeBrowsingSupported + ", AlgorithmicDarkening=" + info.algorithmicDarkeningSupported + "</td></tr>"
                + "</table>"
                + "<div class=\"card\">"
                + "<h3>TW Native C++20 Property Service</h3>"
                + "<pre style=\"margin:6px 0 0 0;font-size:11px;white-space:pre-wrap;word-break:break-all;color:" + text + ";\">" + escapeHtml(TwNativeCore.getAllPropertiesFormatted()) + "</pre>"
                + "</div>"
                + "<div class=\"card\">"
                + "<h3>TW Engine &amp; Architecture Note</h3>"
                + "<p>TW BROWSER uses Android's WebView runtime (Blink/V8/Skia) via Java + Kotlin + Jetpack Compose + HTML/CSS/JS WebUI. "
                + "A full from-source native C++ browser engine checkout requires &ge;100 GB disk space, depot_tools, GN/Siso/Ninja, and Android NDK C++ compilation, which is outside this standalone Gradle APK build.</p>"
                + "<div class=\"links\">"
                + "<a href=\"tw://compatibility\">Feature Compatibility Matrix</a>"
                + "<a href=\"tw://urls\">All tw:// URLs</a>"
                + "<a href=\"tw://dino\">Play Dino Game</a>"
                + "</div></div>"
                + "</body></html>";
    }

    @NonNull
    public static String renderUrlsPage(boolean darkMode) {
        String bg = darkMode ? "#202124" : "#FFFFFF";
        String surface = darkMode ? "#292A2D" : "#F8F9FA";
        String border = darkMode ? "#3C4043" : "#DADCE0";
        String text = darkMode ? "#E8EAED" : "#202124";
        String subtext = darkMode ? "#9AA0A6" : "#5F6368";
        String accent = darkMode ? "#8AB4F8" : "#1A73E8";

        String[][] urls = new String[][]{
                {"tw://version", "Application version, Creator (TW MRMK (arisu)), TW Engine runtime & build info"},
                {"tw://newtab", "New Tab Page with Search, Shortcuts & Discover"},
                {"tw://dino", "Offline T-Rex Dino Runner game"},
                {"tw://flags", "TW BROWSER experimental UI & engine flags"},
                {"tw://compatibility", "TW Browser feature parity & non-replicable capabilities"},
                {"tw://bookmarks", "Open Bookmarks manager"},
                {"tw://history", "Open Browsing History"},
                {"tw://downloads", "Open Downloads manager"},
                {"tw://settings", "Open TW BROWSER Settings"},
                {"tw://about", "List of all internal tw:// URLs"}
        };

        StringBuilder list = new StringBuilder();
        for (String[] item : urls) {
            list.append("<li class=\"item\"><a href=\"").append(item[0]).append("\">")
                    .append(item[0]).append("</a><div class=\"desc\">")
                    .append(item[1]).append("</div></li>");
        }

        return "<!doctype html><html><head><meta charset=\"utf-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">"
                + "<title>TW BROWSER URLs</title>"
                + "<style>"
                + "body{margin:0;padding:20px 16px;font-family:Roboto,Arial,sans-serif;background:" + bg + ";color:" + text + ";}"
                + "h1{font-size:20px;font-weight:500;margin:0 0 4px 0;}"
                + ".sub{font-size:12px;color:" + subtext + ";margin-bottom:16px;}"
                + "ul{list-style:none;padding:0;margin:0;}"
                + ".item{padding:12px 14px;margin-bottom:8px;border-radius:12px;background:" + surface + ";border:1px solid " + border + ";}"
                + "a{color:" + accent + ";font-weight:600;text-decoration:none;font-size:14px;}"
                + ".desc{font-size:12px;color:" + subtext + ";margin-top:3px;}"
                + "</style></head><body>"
                + "<h1>List of TW BROWSER URLs</h1>"
                + "<div class=\"sub\">Created by TW MRMK (arisu) &middot; com.tw.browser V3.0</div>"
                + "<ul>" + list + "</ul>"
                + "</body></html>";
    }

    @NonNull
    public static String renderCompatibilityPage(boolean darkMode) {
        String bg = darkMode ? "#202124" : "#FFFFFF";
        String surface = darkMode ? "#292A2D" : "#F8F9FA";
        String border = darkMode ? "#3C4043" : "#DADCE0";
        String text = darkMode ? "#E8EAED" : "#202124";
        String subtext = darkMode ? "#9AA0A6" : "#5F6368";
        String green = darkMode ? "#81C995" : "#137333";
        String amber = darkMode ? "#FDD663" : "#B06000";

        return "<!doctype html><html><head><meta charset=\"utf-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">"
                + "<title>Compatibility - TW BROWSER</title>"
                + "<style>"
                + "body{margin:0;padding:18px 16px;font-family:Roboto,Arial,sans-serif;background:" + bg + ";color:" + text + ";font-size:13px;line-height:1.5;}"
                + "h1{font-size:20px;font-weight:500;margin:0 0 6px 0;}"
                + "h2{font-size:15px;font-weight:600;margin:18px 0 8px 0;}"
                + ".sub{color:" + subtext + ";font-size:12px;margin-bottom:14px;}"
                + ".card{background:" + surface + ";border:1px solid " + border + ";border-radius:12px;padding:12px 14px;margin-bottom:10px;}"
                + ".ok{color:" + green + ";font-weight:700;}"
                + ".lim{color:" + amber + ";font-weight:700;}"
                + "ul{margin:6px 0 0 18px;padding:0;} li{margin-bottom:6px;}"
                + "</style></head><body>"
                + "<h1>TW Browser Feature Parity</h1>"
                + "<div class=\"sub\">TW BROWSER V3.0 &middot; Creator: TW MRMK (arisu) &middot; Transparent Capability Report</div>"
                + "<div class=\"card\"><div class=\"ok\">Replicated Features (Working)</div><ul>"
                + "<li><b>TW Engine Blink/V8 Rendering:</b> Real Android System WebView (TW Engine engine) with independent multi-tab WebView instances.</li>"
                + "<li><b>TW Material 3 UI &amp; Animations:</b> Omnibox, live search suggestions, tab count button (with :D at 100+), horizontal toolbar tab swipe, pull-to-refresh, smooth progress bar.</li>"
                + "<li><b>Tab Grid Switcher &amp; Tab Groups:</b> Real WebView thumbnail captures, swipe-to-close with Undo, color-coded tab groups, Incognito tab partition.</li>"
                + "<li><b>Incognito Mode:</b> Dedicated dark palette, no history/search recording, cache/storage clearing on close, third-party cookie blocking.</li>"
                + "<li><b>TW Menus &amp; Tools:</b> Find in Page with live counter, Desktop Site UA switching, Page Info sheet, Link Long-Press menu, Bookmarks, History, Downloads, Share, Top/Bottom Address Bar, Dark web pages.</li>"
                + "<li><b>Internal WebUI:</b> tw://version, tw://about, tw://urls, tw://dino, tw://flags, tw://compatibility.</li>"
                + "</ul></div>"
                + "<div class=\"card\"><div class=\"lim\">Not Replicable Without a Custom Native C++ Engine &amp; Proprietary Cloud Services</div><ul>"
                + "<li><b>From-Source Native C++ Engine Compilation:</b> Compiling a full custom C++ engine requires &ge;100 GB disk space and NDK/C++ toolchain; TW BROWSER uses the device's system Android WebView engine instead.</li>"
                + "<li><b>Cloud Account Sync &amp; Services:</b> Cloud Account Sync (bookmarks/history/tabs across devices), cloud password sync, payment autofill sync, and personalized cloud feeds require proprietary cloud APIs and OAuth keys.</li>"
                + "<li><b>Custom C++ Engine Flags &amp; DevTools Protocol:</b> Low-level Blink/V8/GPU command-line flags (e.g. WebGPU/Skia Graphite C++ switches) and remote inspect debugging flags cannot be patched inside Android System WebView.</li>"
                + "<li><b>Proprietary Cloud Features:</b> Visual ML camera search, server-side translate API, cloud telemetry, and Desktop Browser Extensions API.</li>"
                + "<li><b>Process-Isolated Incognito Cookie Jar:</b> Android WebView shares a single process-wide CookieManager; Incognito disables third-party cookies, history, DOM storage, and clears session data on close, but cannot create a separate OS-level multi-process profile directory like a standalone multi-process engine.</li>"
                + "</ul></div>"
                + "</body></html>";
    }

    @NonNull
    public static String renderDinoPage(boolean darkMode, @NonNull String title, @NonNull String subtitle) {
        String bg = darkMode ? "#202124" : "#F7F7F7";
        String fg = darkMode ? "#E8EAED" : "#535353";
        String sub = darkMode ? "#9AA0A6" : "#757575";
        String accent = darkMode ? "#8AB4F8" : "#1A73E8";

        return "<!doctype html><html><head><meta charset=\"utf-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1,user-scalable=no\">"
                + "<title>" + escapeHtml(title) + "</title>"
                + "<style>"
                + "body{margin:0;padding:24px 18px;font-family:Roboto,Arial,sans-serif;background:" + bg + ";color:" + fg + ";text-align:center;user-select:none;}"
                + "canvas{display:block;margin:16px auto;max-width:100%;border-bottom:2px solid " + fg + ";touch-action:manipulation;}"
                + "h1{font-size:20px;font-weight:500;margin:14px 0 6px;}"
                + "p{font-size:13px;color:" + sub + ";margin:4px 0 14px;}"
                + ".hud{font-family:monospace;font-size:15px;font-weight:700;letter-spacing:1px;}"
                + "button{margin-top:12px;padding:10px 22px;border:none;border-radius:20px;background:" + accent + ";color:#fff;font-size:14px;font-weight:500;}"
                + "</style></head><body>"
                + "<div class=\"hud\">HI <span id=\"hi\">00000</span> &nbsp; <span id=\"sc\">00000</span></div>"
                + "<canvas id=\"c\" width=\"340\" height=\"150\"></canvas>"
                + "<h1>" + escapeHtml(title) + "</h1>"
                + "<p>" + escapeHtml(subtitle) + "</p>"
                + "<p>Tap the canvas or press Space to jump</p>"
                + "<button onclick=\"window.location.reload()\">Reload</button>"
                + "<script>"
                + "const cv=document.getElementById('c'),ctx=cv.getContext('2d');"
                + "const FG='" + fg + "';"
                + "let dino={x:34,y:112,w:24,h:32,vy:0,g:0.75,jump:-11.8,ground:112};"
                + "let obs=[],frame=0,score=0,hi=0,speed=4.2,alive=false,started=false;"
                + "function pad(n){return String(Math.floor(n)).padStart(5,'0');}"
                + "function reset(){obs=[];frame=0;score=0;speed=4.2;dino.y=dino.ground;dino.vy=0;alive=true;started=true;}"
                + "function jump(){if(!started||!alive){reset();return;}if(dino.y>=dino.ground-1){dino.vy=dino.jump;}}"
                + "cv.addEventListener('pointerdown',jump);"
                + "window.addEventListener('keydown',e=>{if(e.code==='Space'||e.code==='ArrowUp'){e.preventDefault();jump();}});"
                + "function drawDino(){ctx.fillStyle=FG;ctx.fillRect(dino.x+6,dino.y,16,12);ctx.fillRect(dino.x+2,dino.y+10,18,14);ctx.fillRect(dino.x,dino.y+14,4,8);const leg=alive&&Math.floor(frame/6)%2===0;ctx.fillRect(dino.x+5,dino.y+24,4,leg?8:5);ctx.fillRect(dino.x+13,dino.y+24,4,leg?5:8);ctx.fillStyle='" + bg + "';ctx.fillRect(dino.x+16,dino.y+3,3,3);}"
                + "function drawCactus(o){ctx.fillStyle=FG;ctx.fillRect(o.x+5,o.y,6,o.h);ctx.fillRect(o.x,o.y+8,5,4);ctx.fillRect(o.x,o.y+4,3,8);ctx.fillRect(o.x+11,o.y+10,5,4);ctx.fillRect(o.x+13,o.y+6,3,8);}"
                + "function loop(){ctx.clearRect(0,0,cv.width,cv.height);"
                + "if(alive){frame++;score+=0.15;speed=Math.min(8.5,4.2+score/300);"
                + "dino.vy+=dino.g;dino.y+=dino.vy;if(dino.y>dino.ground){dino.y=dino.ground;dino.vy=0;}"
                + "if(frame%Math.max(48,Math.floor(95-speed*5))===0){const h=22+Math.floor(Math.random()*14);obs.push({x:cv.width+10,y:144-h,w:16,h:h});}"
                + "for(let i=obs.length-1;i>=0;i--){obs[i].x-=speed;if(obs[i].x<-30)obs.splice(i,1);}"
                + "for(const o of obs){if(dino.x+4<o.x+o.w-2&&dino.x+dino.w-4>o.x+2&&dino.y+4<o.y+o.h&&dino.y+dino.h>o.y+2){alive=false;if(score>hi)hi=score;}}"
                + "document.getElementById('sc').textContent=pad(score);document.getElementById('hi').textContent=pad(hi);}"
                + "drawDino();for(const o of obs)drawCactus(o);"
                + "if(!started){ctx.fillStyle=FG;ctx.font='bold 12px monospace';ctx.fillText('TAP TO START',125,74);}"
                + "else if(!alive){ctx.fillStyle=FG;ctx.font='bold 14px monospace';ctx.fillText('GAME OVER - TAP TO RETRY',76,74);}"
                + "requestAnimationFrame(loop);}loop();"
                + "</script></body></html>";
    }

    @NonNull
    public static String renderOfflineErrorPage(@NonNull String failingUrl, @NonNull String errorDescription, boolean darkMode) {
        String raw = errorDescription == null ? "" : errorDescription;
        String lower = raw.toLowerCase(java.util.Locale.US);

        String title;
        String hint;
        if (lower.contains("err_internet_disconnected") || lower.contains("err_network_changed")) {
            title = "No internet connection";
            hint = "Check your Wi-Fi or mobile data and try again.";
        } else if (lower.contains("err_name_not_resolved") || lower.contains("err_name_resolution")) {
            title = "Server not found";
            hint = "We could not look up that address. Check the spelling of the URL.";
        } else if (lower.contains("err_connection_timed_out") || lower.contains("err_timed_out")) {
            title = "This site took too long to respond";
            hint = "The server is not answering. Try again in a moment.";
        } else if (lower.contains("err_connection_refused")) {
            title = "Connection refused";
            hint = "The site refused the connection. It may be down or blocking this network.";
        } else if (lower.contains("err_connection_reset") || lower.contains("err_connection_closed")
                || lower.contains("err_connection_aborted")) {
            title = "Connection was reset";
            hint = "The connection dropped while loading. Reload to try again.";
        } else if (lower.contains("err_cert") || lower.contains("ssl") || lower.contains("certificate")) {
            title = "Your connection is not private";
            hint = "The site's security certificate is not trusted. Do not enter passwords or payment details here.";
        } else if (lower.contains("err_blocked") || lower.contains("blocked by client")) {
            title = "This page was blocked";
            hint = "A tracker or ad blocker rule stopped this request.";
        } else if (lower.contains("err_unsupported_scheme")) {
            title = "This link cannot be opened";
            hint = "No installed app or page can handle this type of address.";
        } else if (lower.contains("err_file_not_found")) {
            title = "File not found";
            hint = "The file you were looking for is no longer on this device.";
        } else if (lower.contains("err_too_many_redirects")) {
            title = "This page isn't working";
            hint = "The site redirected too many times. Clear cookies for this site and retry.";
        } else if (lower.contains("err_empty_response")) {
            title = "The site returned nothing";
            hint = "The server closed the connection without sending any data.";
        } else if (lower.contains("err_cache_miss")) {
            title = "Page could not be loaded";
            hint = "The page was not available in the cache. Reload to fetch it again.";
        } else if (lower.contains("err_address_unreachable")) {
            title = "This site can't be reached";
            hint = "The address is unreachable from this network.";
        } else {
            title = "This site can't be reached";
            hint = "Something went wrong while loading this page. Reload to try again.";
        }

        return renderDinoPage(
                darkMode,
                title,
                failingUrl + "\n\n" + hint + "\n\n" + raw
        );
    }

    /**
     * Chrome-style page for a main-frame HTTP error status (404, 500, ...).
     */
    public static String renderHttpErrorPage(@NonNull String failingUrl, int statusCode, @NonNull String reason, boolean darkMode) {
        String title;
        String hint;
        if (statusCode == 404) {
            title = "This page could not be found";
            hint = "The site returned 404. The page may have been moved or deleted.";
        } else if (statusCode == 403) {
            title = "Access denied";
            hint = "The site returned 403. You may need to sign in, or the site is blocking this network.";
        } else if (statusCode == 429) {
            title = "Too many requests";
            hint = "The site returned 429. Wait a minute before trying again.";
        } else if (statusCode >= 500 && statusCode <= 599) {
            title = "This page isn't working";
            hint = "The server returned $statusCode. It is a problem on their side, not yours.";
        } else {
            title = "This page can't be loaded";
            hint = "The site returned HTTP $statusCode.";
        }
        return renderDinoPage(darkMode, title, failingUrl + "\n\n" + hint + "\n\n" + statusCode + " " + reason);
    }
}
