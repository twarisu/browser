#include <jni.h>
#include <android/log.h>
#include <algorithm>
#include <atomic>
#include <cctype>
#include <chrono>
#include <cstdint>
#include <fstream>
#include <iomanip>
#include <mutex>
#include <sstream>
#include <string>
#include <thread>
#include <unistd.h>
#include <unordered_map>
#include <unordered_set>
#include <vector>

#define TW_LOG_TAG "TwCoreNative"
#define TW_LOGI(...) __android_log_print(ANDROID_LOG_INFO, TW_LOG_TAG, __VA_ARGS__)

namespace tw::core {

static std::mutex g_prop_mutex;
static std::mutex g_rules_mutex;
static std::unordered_map<std::string, std::string> g_properties;
static std::unordered_set<std::string> g_custom_blocked_domains;
static std::atomic<int64_t> g_blocked_requests{0};
static std::atomic<int64_t> g_stripped_params{0};
static std::atomic<int64_t> g_url_resolves{0};
static std::atomic<bool> g_initialized{false};

// Expanded native C++20 Ad, Tracker, Telemetry, Malvertising & Cryptominer Shield
static const std::unordered_set<std::string> kBlockedDomains = {
    "doubleclick.net", "googlesyndication.com", "googleadservices.com",
    "google-analytics.com", "googletagmanager.com", "adservice.google.com",
    "pagead2.googlesyndication.com", "tpc.googlesyndication.com", "partner.googleadservices.com",
    "ads.pubmatic.com", "pubmatic.com", "adnxs.com", "adsrvr.org", "advertising.com",
    "amazon-adsystem.com", "criteo.com", "criteo.net", "outbrain.com", "taboola.com",
    "scorecardresearch.com", "quantserve.com", "rubiconproject.com", "openx.net",
    "casalemedia.com", "moatads.com", "hotjar.com", "mixpanel.com", "segment.io",
    "segment.com", "amplitude.com", "fullstory.com", "crazyegg.com", "newrelic.com",
    "nr-data.net", "facebook.net", "connect.facebook.net", "pixel.facebook.com",
    "analytics.tiktok.com", "ads.tiktok.com", "ads.twitter.com", "analytics.twitter.com",
    "ads.linkedin.com", "px.ads.linkedin.com", "bat.bing.com", "clarity.ms",
    "mc.yandex.ru", "an.yandex.ru", "coinhive.com", "coin-hive.com", "cryptoloot.pro",
    "authedmine.com", "minero.cc", "webminepool.com", "popads.net", "popcash.net",
    "propellerads.com", "revcontent.com", "mgid.com", "zedo.com", "bidswitch.net",
    "sharethrough.com", "smartadserver.com", "yieldmo.com", "33across.com",
    "indexww.com", "liadm.com", "rlcdn.com", "bluekai.com", "exelator.com",
    "krxd.net", "demdex.net", "omtrdc.net", "2o7.net", "branch.io", "app.link",
    "adjust.com", "appsflyer.com", "flurry.com", "crashlytics.com", "bugsnag.com",
    "sentry.io", "adroll.com", "mediavine.com", "adthrive.com", "ezoic.net",
    "adcolony.com", "vungle.com", "applovin.com", "unityads.unity3d.com",
    "inmobi.com", "mopub.com", "chartboost.com", "tapjoy.com", "ironsrc.com",
    "smaato.net", "fyber.com", "mintegral.com", "pangle-global.com",
    "doubleverify.com", "iasds01.com", "adsafeprotected.com", "eyeota.net",
    "tapad.com", "liveramp.com", "lotame.com", "crwdcntrl.net", "mathtag.com",
    "turn.com", "mediamath.com", "zemanta.com", "teads.tv", "spotxchange.com",
    "springserve.com", "freewheel.tv", "vidible.tv", "jwpltx.com", "chartbeat.net",
    "parsely.com", "kissmetrics.com", "optimizely.com", "mouseflow.com", "luckyorange.com"
};

static const std::unordered_set<std::string> kTrackingParams = {
    "utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content",
    "utm_id", "utm_cid", "utm_reader", "utm_name", "utm_brand", "utm_social",
    "fbclid", "gclid", "dclid", "gbraid", "wbraid",
    "msclkid", "yclid", "twclid", "ttclid", "li_fat_id", "sclid",
    "mc_cid", "mc_eid", "igshid", "si", "spm", "scm",
    "_hsenc", "_hsmi", "vero_id", "oly_enc_id", "oly_anon_id",
    "ref_src", "ref_url", "mkt_tok", "trk", "tracking_id"
};

static std::string toLowerAscii(std::string s) {
    std::transform(s.begin(), s.end(), s.begin(), [](unsigned char c) {
        return static_cast<char>(std::tolower(c));
    });
    return s;
}

static std::string trimAscii(const std::string& input) {
    std::string cleaned;
    cleaned.reserve(input.size());
    for (char c : input) {
        if (c != '\n' && c != '\r') cleaned.push_back(c);
    }
    size_t start = 0;
    while (start < cleaned.size() && std::isspace(static_cast<unsigned char>(cleaned[start]))) {
        start++;
    }
    size_t end = cleaned.size();
    while (end > start && std::isspace(static_cast<unsigned char>(cleaned[end - 1]))) {
        end--;
    }
    return cleaned.substr(start, end - start);
}

static std::string extractHostFast(const std::string& url) {
    size_t schemePos = url.find("://");
    size_t start = (schemePos == std::string::npos) ? 0 : schemePos + 3;
    size_t end = url.find_first_of(":/?#", start);
    std::string host = (end == std::string::npos) ? url.substr(start) : url.substr(start, end - start);
    return toLowerAscii(host);
}

static bool matchesBlockedHost(const std::string& host) {
    if (host.empty()) return false;
    if (kBlockedDomains.find(host) != kBlockedDomains.end()) {
        return true;
    }
    {
        std::lock_guard<std::mutex> lock(g_rules_mutex);
        if (g_custom_blocked_domains.find(host) != g_custom_blocked_domains.end()) {
            return true;
        }
    }
    size_t dot = host.find('.');
    while (dot != std::string::npos) {
        std::string suffix = host.substr(dot + 1);
        if (kBlockedDomains.find(suffix) != kBlockedDomains.end()) {
            return true;
        }
        {
            std::lock_guard<std::mutex> lock(g_rules_mutex);
            if (g_custom_blocked_domains.find(suffix) != g_custom_blocked_domains.end()) {
                return true;
            }
        }
        dot = host.find('.', dot + 1);
    }
    return false;
}

static bool isValidDomainCandidate(const std::string& input) {
    if (input.empty() || input.find(' ') != std::string::npos) return false;
    size_t cut = input.find_first_of("/?#");
    std::string authority = (cut == std::string::npos) ? input : input.substr(0, cut);
    if (authority.empty()) return false;

    size_t colon = authority.rfind(':');
    std::string host = authority;
    if (colon != std::string::npos) {
        std::string portStr = authority.substr(colon + 1);
        if (portStr.empty() || portStr.size() > 5) return false;
        for (char c : portStr) {
            if (!std::isdigit(static_cast<unsigned char>(c))) return false;
        }
        host = authority.substr(0, colon);
    }
    std::string lowerHost = toLowerAscii(host);
    if (lowerHost == "localhost") return true;

    // IPv4 check
    int dots = 0;
    bool allIpChars = true;
    for (char c : lowerHost) {
        if (c == '.') dots++;
        else if (!std::isdigit(static_cast<unsigned char>(c))) { allIpChars = false; break; }
    }
    if (allIpChars && dots == 3 && lowerHost.front() != '.' && lowerHost.back() != '.') {
        return true;
    }

    // Standard domain check: must have a dot and a valid 2..24 alphabetic TLD
    size_t lastDot = lowerHost.rfind('.');
    if (lastDot == std::string::npos || lastDot == 0 || lastDot >= lowerHost.size() - 2) {
        return false;
    }
    std::string tld = lowerHost.substr(lastDot + 1);
    if (tld.size() < 2 || tld.size() > 24) return false;
    for (char c : tld) {
        if (!std::isalpha(static_cast<unsigned char>(c))) return false;
    }
    for (char c : lowerHost) {
        if (!std::isalnum(static_cast<unsigned char>(c)) && c != '.' && c != '-' && c != '_') {
            return false;
        }
    }
    return lowerHost.find("..") == std::string::npos;
}

static std::string percentEncodeQuery(const std::string& raw) {
    std::ostringstream oss;
    oss << std::uppercase << std::hex;
    for (unsigned char c : raw) {
        if (std::isalnum(c) || c == '-' || c == '_' || c == '.' || c == '~') {
            oss << static_cast<char>(c);
        } else if (c == ' ') {
            oss << '+';
        } else {
            oss << '%' << std::setw(2) << std::setfill('0') << static_cast<int>(c);
        }
    }
    return oss.str();
}

// Fast keyed stream cipher (SplitMix64 keystream) for local C++20 password vault obfuscation
static uint64_t splitMix64(uint64_t& state) {
    uint64_t z = (state += 0x9E3779B97F4A7C15ULL);
    z = (z ^ (z >> 30)) * 0xBF58476D1CE4E5B9ULL;
    z = (z ^ (z >> 27)) * 0x94D049BB133111EBULL;
    return z ^ (z >> 31);
}

static uint64_t deriveVaultSeed(const std::string& salt) {
    uint64_t h = 0x545742524F575345ULL; // "TWBROWSE"
    for (unsigned char c : salt) {
        h ^= static_cast<uint64_t>(c) + 0x9E3779B9ULL + (h << 6) + (h >> 2);
    }
    return h ^ 0xA5A55A5AF0F00F0FULL;
}

static std::string encryptVaultHex(const std::string& plain, const std::string& salt) {
    uint64_t state = deriveVaultSeed(salt);
    std::ostringstream oss;
    oss << "twv2:";
    oss << std::hex << std::setfill('0');
    for (size_t i = 0; i < plain.size(); ++i) {
        uint8_t k = static_cast<uint8_t>(splitMix64(state) & 0xFF);
        uint8_t enc = static_cast<uint8_t>(plain[i]) ^ k;
        oss << std::setw(2) << static_cast<int>(enc);
    }
    return oss.str();
}

static std::string decryptVaultHex(const std::string& cipher, const std::string& salt) {
    if (cipher.rfind("twv2:", 0) != 0) {
        return cipher; // Backwards-compatible with pre-V2.5 plain entries
    }
    std::string hex = cipher.substr(5);
    if (hex.size() % 2 != 0) return "";
    uint64_t state = deriveVaultSeed(salt);
    std::string out;
    out.reserve(hex.size() / 2);
    for (size_t i = 0; i < hex.size(); i += 2) {
        int byteVal = 0;
        std::istringstream iss(hex.substr(i, 2));
        iss >> std::hex >> byteVal;
        uint8_t k = static_cast<uint8_t>(splitMix64(state) & 0xFF);
        out.push_back(static_cast<char>(static_cast<uint8_t>(byteVal) ^ k));
    }
    return out;
}

static void initDefaultProperties() {
    bool expected = false;
    if (!g_initialized.compare_exchange_strong(expected, true)) {
        return;
    }
    std::lock_guard<std::mutex> lock(g_prop_mutex);
    g_properties["tw.app.name"] = "TW BROWSER";
    g_properties["tw.app.id"] = "com.tw.browser";
    g_properties["tw.app.version"] = "V3.0";
    g_properties["tw.app.version_code"] = "3000";
    g_properties["tw.app.creator"] = "TW MRMK (arisu)";
    g_properties["tw.native.engine"] = "libtw_core_native.so (C++20 Full Power / Android NDK)";
    g_properties["tw.native.compiler"] = __VERSION__;
#if defined(__aarch64__)
    g_properties["tw.native.abi"] = "arm64-v8a";
#elif defined(__arm__)
    g_properties["tw.native.abi"] = "armeabi-v7a";
#elif defined(__x86_64__)
    g_properties["tw.native.abi"] = "x86_64";
#elif defined(__i386__)
    g_properties["tw.native.abi"] = "x86";
#else
    g_properties["tw.native.abi"] = "unknown";
#endif
    g_properties["tw.shield.adblock"] = "true";
    g_properties["tw.shield.rules_builtin"] = std::to_string(kBlockedDomains.size());
    g_properties["tw.shield.fingerprint_guard"] = "true";
    g_properties["tw.shield.phishing_heuristic"] = "true";
    g_properties["tw.vault.cipher"] = "TW-C++20-SplitMix64-Stream";
    g_properties["tw.net.strip_tracking_params"] = "true";
    g_properties["tw.perf.turbo_mode"] = "true";
    g_properties["tw.perf.hardware_accel"] = "true";
    g_properties["tw.security.https_first"] = "true";
    TW_LOGI("TW Core Native C++20 V3.0 initialized (%s)", g_properties["tw.native.abi"].c_str());
}

static long readProcessRssKb() {
    std::ifstream f("/proc/self/statm");
    long totalPages = 0;
    long rssPages = 0;
    if (f >> totalPages >> rssPages) {
        long pageSizeKb = sysconf(_SC_PAGESIZE) / 1024;
        return rssPages * (pageSizeKb > 0 ? pageSizeKb : 4);
    }
    return 0;
}

static long readAvailableMemMb() {
    std::ifstream f("/proc/meminfo");
    std::string key;
    long valKb = 0;
    std::string unit;
    while (f >> key >> valKb >> unit) {
        if (key == "MemAvailable:") {
            return valKb / 1024;
        }
    }
    return 0;
}

} // namespace tw::core

extern "C" {

JNIEXPORT jboolean JNICALL
Java_com_tw_browser_engine_TwNativeCore_nativeInit(JNIEnv*, jclass) {
    tw::core::initDefaultProperties();
    return JNI_TRUE;
}

JNIEXPORT jboolean JNICALL
Java_com_tw_browser_engine_TwNativeCore_nativeShouldBlockRequest(
        JNIEnv* env,
        jclass,
        jstring jUrl,
        jstring jPageHost
) {
    tw::core::initDefaultProperties();
    if (!jUrl) return JNI_FALSE;

    const char* rawUrl = env->GetStringUTFChars(jUrl, nullptr);
    std::string url(rawUrl ? rawUrl : "");
    if (rawUrl) env->ReleaseStringUTFChars(jUrl, rawUrl);

    std::string pageHost;
    if (jPageHost) {
        const char* rawHost = env->GetStringUTFChars(jPageHost, nullptr);
        if (rawHost) {
            pageHost = tw::core::toLowerAscii(rawHost);
            env->ReleaseStringUTFChars(jPageHost, rawHost);
        }
    }

    std::string reqHost = tw::core::extractHostFast(url);
    if (reqHost.empty() || (!pageHost.empty() && reqHost == pageHost)) {
        return JNI_FALSE;
    }

    if (tw::core::matchesBlockedHost(reqHost)) {
        tw::core::g_blocked_requests.fetch_add(1, std::memory_order_relaxed);
        return JNI_TRUE;
    }

    std::string lowerUrl = tw::core::toLowerAscii(url);
    if (lowerUrl.find("/pagead/") != std::string::npos ||
        lowerUrl.find("/adservice") != std::string::npos ||
        lowerUrl.find("adsense.js") != std::string::npos ||
        lowerUrl.find("prebid.js") != std::string::npos ||
        lowerUrl.find("/pixel/track") != std::string::npos ||
        lowerUrl.find("/telemetry/") != std::string::npos) {
        tw::core::g_blocked_requests.fetch_add(1, std::memory_order_relaxed);
        return JNI_TRUE;
    }

    return JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_com_tw_browser_engine_TwNativeCore_nativeAddCustomBlockRule(
        JNIEnv* env,
        jclass,
        jstring jDomain
) {
    tw::core::initDefaultProperties();
    if (!jDomain) return;
    const char* raw = env->GetStringUTFChars(jDomain, nullptr);
    if (!raw) return;
    std::string host = tw::core::extractHostFast(tw::core::trimAscii(raw));
    env->ReleaseStringUTFChars(jDomain, raw);
    if (!host.empty()) {
        std::lock_guard<std::mutex> lock(tw::core::g_rules_mutex);
        tw::core::g_custom_blocked_domains.insert(host);
    }
    std::lock_guard<std::mutex> lock(tw::core::g_prop_mutex);
    std::lock_guard<std::mutex> rlock(tw::core::g_rules_mutex);
    tw::core::g_properties["tw.shield.rules_custom"] = std::to_string(tw::core::g_custom_blocked_domains.size());
}

JNIEXPORT jint JNICALL
Java_com_tw_browser_engine_TwNativeCore_nativeGetTotalBlockRulesCount(JNIEnv*, jclass) {
    std::lock_guard<std::mutex> lock(tw::core::g_rules_mutex);
    return static_cast<jint>(tw::core::kBlockedDomains.size() + tw::core::g_custom_blocked_domains.size());
}

JNIEXPORT jstring JNICALL
Java_com_tw_browser_engine_TwNativeCore_nativeResolveInput(
        JNIEnv* env,
        jclass,
        jstring jInput,
        jstring jSearchTemplate,
        jboolean httpsFirst
) {
    tw::core::initDefaultProperties();
    tw::core::g_url_resolves.fetch_add(1, std::memory_order_relaxed);
    if (!jInput) return env->NewStringUTF("tw://newtab");

    const char* rawIn = env->GetStringUTFChars(jInput, nullptr);
    std::string input = tw::core::trimAscii(rawIn ? rawIn : "");
    if (rawIn) env->ReleaseStringUTFChars(jInput, rawIn);

    const char* rawTpl = jSearchTemplate ? env->GetStringUTFChars(jSearchTemplate, nullptr) : nullptr;
    std::string tpl = (rawTpl && rawTpl[0] != '\0') ? std::string(rawTpl) : "https://www.google.com/search?q=%s";
    if (rawTpl) env->ReleaseStringUTFChars(jSearchTemplate, rawTpl);

    if (input.empty()) return env->NewStringUTF("tw://newtab");

    std::string lower = tw::core::toLowerAscii(input);
    if (lower.rfind("tw://", 0) == 0) {
        return env->NewStringUTF(lower.c_str());
    }
    if (lower == "about:blank" || lower.rfind("data:", 0) == 0 ||
        lower.rfind("javascript:", 0) == 0 || lower.rfind("view-source:", 0) == 0) {
        return env->NewStringUTF(input.c_str());
    }
    if (lower.rfind("https://", 0) == 0) {
        std::string out = "https://" + input.substr(8);
        return env->NewStringUTF(out.c_str());
    }
    if (lower.rfind("http://", 0) == 0) {
        std::string rest = input.substr(7);
        bool isLocal = lower.rfind("http://localhost", 0) == 0 ||
                lower.rfind("http://127.", 0) == 0 ||
                lower.rfind("http://192.168.", 0) == 0 ||
                lower.rfind("http://10.", 0) == 0;
        std::string out = (httpsFirst && !isLocal ? "https://" : "http://") + rest;
        return env->NewStringUTF(out.c_str());
    }

    if (tw::core::isValidDomainCandidate(input)) {
        bool isLocal = lower.rfind("localhost", 0) == 0 || lower.rfind("127.", 0) == 0 || lower.rfind("192.168.", 0) == 0;
        std::string out = (httpsFirst && !isLocal ? "https://" : "http://") + input;
        return env->NewStringUTF(out.c_str());
    }

    std::string encoded = tw::core::percentEncodeQuery(input);
    size_t ph = tpl.find("%s");
    std::string searchUrl = (ph != std::string::npos)
            ? tpl.substr(0, ph) + encoded + tpl.substr(ph + 2)
            : tpl + encoded;
    return env->NewStringUTF(searchUrl.c_str());
}

JNIEXPORT jstring JNICALL
Java_com_tw_browser_engine_TwNativeCore_nativeEvaluateUrlSafety(
        JNIEnv* env,
        jclass,
        jstring jUrl
) {
    if (!jUrl) return env->NewStringUTF("SAFE");
    const char* raw = env->GetStringUTFChars(jUrl, nullptr);
    std::string url = tw::core::toLowerAscii(raw ? raw : "");
    if (raw) env->ReleaseStringUTFChars(jUrl, raw);

    if (url.rfind("tw://", 0) == 0) return env->NewStringUTF("INTERNAL");
    std::string host = tw::core::extractHostFast(url);
    if (tw::core::matchesBlockedHost(host)) return env->NewStringUTF("BLOCKED_TRACKER");
    if (url.find("xn--") != std::string::npos || url.find('@') != std::string::npos) {
        return env->NewStringUTF("SUSPICIOUS");
    }
    if (url.rfind("http://", 0) == 0 && host != "localhost" && host.rfind("127.", 0) != 0) {
        return env->NewStringUTF("UNENCRYPTED_HTTP");
    }
    return env->NewStringUTF("SAFE");
}

JNIEXPORT jstring JNICALL
Java_com_tw_browser_engine_TwNativeCore_nativeEncryptVaultValue(
        JNIEnv* env,
        jclass,
        jstring jPlain,
        jstring jSalt
) {
    const char* p = jPlain ? env->GetStringUTFChars(jPlain, nullptr) : nullptr;
    const char* s = jSalt ? env->GetStringUTFChars(jSalt, nullptr) : nullptr;
    std::string res = tw::core::encryptVaultHex(p ? p : "", s ? s : "com.tw.browser");
    if (p) env->ReleaseStringUTFChars(jPlain, p);
    if (s) env->ReleaseStringUTFChars(jSalt, s);
    return env->NewStringUTF(res.c_str());
}

JNIEXPORT jstring JNICALL
Java_com_tw_browser_engine_TwNativeCore_nativeDecryptVaultValue(
        JNIEnv* env,
        jclass,
        jstring jCipher,
        jstring jSalt
) {
    const char* c = jCipher ? env->GetStringUTFChars(jCipher, nullptr) : nullptr;
    const char* s = jSalt ? env->GetStringUTFChars(jSalt, nullptr) : nullptr;
    std::string res = tw::core::decryptVaultHex(c ? c : "", s ? s : "com.tw.browser");
    if (c) env->ReleaseStringUTFChars(jCipher, c);
    if (s) env->ReleaseStringUTFChars(jSalt, s);
    return env->NewStringUTF(res.c_str());
}

JNIEXPORT jstring JNICALL
Java_com_tw_browser_engine_TwNativeCore_nativeRunPowerBenchmark(JNIEnv* env, jclass) {
    tw::core::initDefaultProperties();
    constexpr int kIterations = 40000;
    const std::string samples[4] = {
        "https://ads.pubmatic.com/pagead/view?utm_source=test",
        "https://en.m.wikipedia.org/wiki/Android?fbclid=12345",
        "https://doubleclick.net/pixel/track?gclid=abc",
        "https://github.com/explore"
    };
    auto t0 = std::chrono::steady_clock::now();
    int hits = 0;
    for (int i = 0; i < kIterations; ++i) {
        std::string h = tw::core::extractHostFast(samples[i & 3]);
        if (tw::core::matchesBlockedHost(h)) hits++;
    }
    auto t1 = std::chrono::steady_clock::now();
    double ms = std::chrono::duration<double, std::milli>(t1 - t0).count();
    if (ms < 0.01) ms = 0.01;
    double mops = (static_cast<double>(kIterations) / (ms / 1000.0)) / 1e6;

    std::ostringstream oss;
    oss << std::fixed << std::setprecision(2)
        << kIterations << " C++20 shield ops in " << ms << " ms (" << mops
        << "M ops/sec • " << hits << " threats detected)";
    return env->NewStringUTF(oss.str().c_str());
}

JNIEXPORT jstring JNICALL
Java_com_tw_browser_engine_TwNativeCore_nativeStripTrackingParams(
        JNIEnv* env,
        jclass,
        jstring jUrl
) {
    tw::core::initDefaultProperties();
    if (!jUrl) return env->NewStringUTF("");

    const char* rawUrl = env->GetStringUTFChars(jUrl, nullptr);
    std::string url(rawUrl ? rawUrl : "");
    if (rawUrl) env->ReleaseStringUTFChars(jUrl, rawUrl);

    size_t qPos = url.find('?');
    if (qPos == std::string::npos) {
        return env->NewStringUTF(url.c_str());
    }

    size_t hashPos = url.find('#', qPos);
    std::string base = url.substr(0, qPos);
    std::string query = (hashPos == std::string::npos)
            ? url.substr(qPos + 1)
            : url.substr(qPos + 1, hashPos - qPos - 1);
    std::string fragment = (hashPos == std::string::npos) ? "" : url.substr(hashPos);

    std::vector<std::string> kept;
    size_t start = 0;
    int removedHere = 0;
    while (start <= query.size()) {
        size_t amp = query.find('&', start);
        std::string pair = (amp == std::string::npos) ? query.substr(start) : query.substr(start, amp - start);
        if (!pair.empty()) {
            size_t eq = pair.find('=');
            std::string key = tw::core::toLowerAscii(eq == std::string::npos ? pair : pair.substr(0, eq));
            if (tw::core::kTrackingParams.find(key) == tw::core::kTrackingParams.end()) {
                kept.push_back(pair);
            } else {
                removedHere++;
            }
        }
        if (amp == std::string::npos) break;
        start = amp + 1;
    }

    if (removedHere > 0) {
        tw::core::g_stripped_params.fetch_add(removedHere, std::memory_order_relaxed);
    }

    std::string rebuilt = base;
    if (!kept.empty()) {
        rebuilt += '?';
        for (size_t i = 0; i < kept.size(); ++i) {
            if (i > 0) rebuilt += '&';
            rebuilt += kept[i];
        }
    }
    rebuilt += fragment;
    return env->NewStringUTF(rebuilt.c_str());
}

JNIEXPORT void JNICALL
Java_com_tw_browser_engine_TwNativeCore_nativeSetProperty(
        JNIEnv* env,
        jclass,
        jstring jKey,
        jstring jValue
) {
    tw::core::initDefaultProperties();
    if (!jKey || !jValue) return;
    const char* rawKey = env->GetStringUTFChars(jKey, nullptr);
    const char* rawVal = env->GetStringUTFChars(jValue, nullptr);
    {
        std::lock_guard<std::mutex> lock(tw::core::g_prop_mutex);
        if (rawKey && rawVal) {
            tw::core::g_properties[rawKey] = rawVal;
        }
    }
    if (rawKey) env->ReleaseStringUTFChars(jKey, rawKey);
    if (rawVal) env->ReleaseStringUTFChars(jValue, rawVal);
}

JNIEXPORT jstring JNICALL
Java_com_tw_browser_engine_TwNativeCore_nativeGetProperty(
        JNIEnv* env,
        jclass,
        jstring jKey,
        jstring jDefault
) {
    tw::core::initDefaultProperties();
    std::string defVal;
    if (jDefault) {
        const char* d = env->GetStringUTFChars(jDefault, nullptr);
        if (d) {
            defVal = d;
            env->ReleaseStringUTFChars(jDefault, d);
        }
    }
    if (!jKey) return env->NewStringUTF(defVal.c_str());

    const char* rawKey = env->GetStringUTFChars(jKey, nullptr);
    std::string key(rawKey ? rawKey : "");
    if (rawKey) env->ReleaseStringUTFChars(jKey, rawKey);

    std::lock_guard<std::mutex> lock(tw::core::g_prop_mutex);
    auto it = tw::core::g_properties.find(key);
    return env->NewStringUTF((it != tw::core::g_properties.end() ? it->second : defVal).c_str());
}

JNIEXPORT jstring JNICALL
Java_com_tw_browser_engine_TwNativeCore_nativeGetAllPropertiesFormatted(JNIEnv* env, jclass) {
    tw::core::initDefaultProperties();
    std::lock_guard<std::mutex> lock(tw::core::g_prop_mutex);
    std::vector<std::pair<std::string, std::string>> sorted(
            tw::core::g_properties.begin(),
            tw::core::g_properties.end()
    );
    std::sort(sorted.begin(), sorted.end(), [](const auto& a, const auto& b) {
        return a.first < b.first;
    });
    std::ostringstream oss;
    for (size_t i = 0; i < sorted.size(); ++i) {
        if (i > 0) oss << "\n";
        oss << sorted[i].first << " = " << sorted[i].second;
    }
    return env->NewStringUTF(oss.str().c_str());
}

JNIEXPORT jlong JNICALL
Java_com_tw_browser_engine_TwNativeCore_nativeGetBlockedCount(JNIEnv*, jclass) {
    return static_cast<jlong>(tw::core::g_blocked_requests.load(std::memory_order_relaxed));
}

JNIEXPORT jlong JNICALL
Java_com_tw_browser_engine_TwNativeCore_nativeGetStrippedParamCount(JNIEnv*, jclass) {
    return static_cast<jlong>(tw::core::g_stripped_params.load(std::memory_order_relaxed));
}

JNIEXPORT void JNICALL
Java_com_tw_browser_engine_TwNativeCore_nativeResetCounters(JNIEnv*, jclass) {
    tw::core::g_blocked_requests.store(0, std::memory_order_relaxed);
    tw::core::g_stripped_params.store(0, std::memory_order_relaxed);
}

JNIEXPORT jstring JNICALL
Java_com_tw_browser_engine_TwNativeCore_nativeGetTelemetrySummary(JNIEnv* env, jclass) {
    tw::core::initDefaultProperties();
    unsigned int cores = std::thread::hardware_concurrency();
    long rssMb = tw::core::readProcessRssKb() / 1024;
    long availMb = tw::core::readAvailableMemMb();
    long long blocked = tw::core::g_blocked_requests.load(std::memory_order_relaxed);
    long long stripped = tw::core::g_stripped_params.load(std::memory_order_relaxed);
    long long resolves = tw::core::g_url_resolves.load(std::memory_order_relaxed);
    int totalRules = static_cast<int>(tw::core::kBlockedDomains.size());
    {
        std::lock_guard<std::mutex> rlock(tw::core::g_rules_mutex);
        totalRules += static_cast<int>(tw::core::g_custom_blocked_domains.size());
    }
    std::string abi;
    int propCount = 0;
    {
        std::lock_guard<std::mutex> lock(tw::core::g_prop_mutex);
        abi = tw::core::g_properties["tw.native.abi"];
        propCount = static_cast<int>(tw::core::g_properties.size());
    }
    std::ostringstream oss;
    oss << "C++20 (" << abi << ") • " << cores << " cores • RSS: "
        << rssMb << " MB • Free RAM: " << availMb << " MB • Rules: " << totalRules
        << " • Props: " << propCount << " • Blocked: " << blocked
        << " • Stripped: " << stripped << " • URLs: " << resolves;
    return env->NewStringUTF(oss.str().c_str());
}

JNIEXPORT jstring JNICALL
Java_com_tw_browser_engine_TwNativeCore_nativeGetPrivacyInjectionJs(
        JNIEnv* env,
        jclass,
        jboolean fingerprintGuard,
        jboolean simplifiedView,
        jboolean turboBoost
) {
    std::ostringstream js;
    js << "(function(){try{";
    if (fingerprintGuard) {
        js << "Object.defineProperty(navigator,'doNotTrack',{get:()=>'1',configurable:true});"
           << "if(navigator.getBattery){navigator.getBattery=()=>Promise.reject('Blocked by TW Shield');}"
           << "Object.defineProperty(navigator,'webdriver',{get:()=>false,configurable:true});"
           << "if(navigator.sendBeacon){var _sb=navigator.sendBeacon.bind(navigator);"
           << "navigator.sendBeacon=function(u,d){if(/analytics|pixel|telemetry|doubleclick/i.test(String(u)))return true;return _sb(u,d);};}";
    }
    if (turboBoost) {
        js << "document.querySelectorAll('img:not([loading])').forEach(function(i){i.loading='lazy';i.decoding='async';});";
    }
    if (simplifiedView) {
        js << "if(!document.getElementById('tw-reader-style')){"
           << "var s=document.createElement('style');s.id='tw-reader-style';"
           << "s.textContent='body{max-width:740px!important;margin:0 auto!important;line-height:1.65!important;padding:10px 14px!important;}img{max-width:100%!important;height:auto!important;}';"
           << "document.head&&document.head.appendChild(s);}";
    }
    js << "}catch(e){}})();";
    return env->NewStringUTF(js.str().c_str());
}

} // extern "C"
