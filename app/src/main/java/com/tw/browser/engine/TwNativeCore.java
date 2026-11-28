package com.tw.browser.engine;

import androidx.annotation.NonNull;

/**
 * JNI bridge to TW BROWSER's native C++20 full-power core engine (libtw_core_native.so).
 * Provides native URL resolution, ad/tracker/malware filtering + custom rules,
 * tracking parameter stripping, local password vault encryption, phishing heuristics,
 * power micro-benchmarking, thread-safe property registry, and live telemetry.
 */
public final class TwNativeCore {

    private static volatile boolean sLoaded = false;

    static {
        try {
            System.loadLibrary("tw_core_native");
            sLoaded = nativeInit();
        } catch (Throwable t) {
            sLoaded = false;
        }
    }

    private TwNativeCore() {
    }

    public static boolean isNativeLoaded() {
        return sLoaded;
    }

    public static boolean shouldBlockRequest(@NonNull String url, @NonNull String pageHost) {
        if (!sLoaded) return false;
        try {
            return nativeShouldBlockRequest(url, pageHost);
        } catch (Throwable t) {
            return false;
        }
    }

    public static void addCustomBlockRule(@NonNull String domain) {
        if (!sLoaded) return;
        try {
            nativeAddCustomBlockRule(domain);
        } catch (Throwable ignored) {
        }
    }

    public static int getTotalBlockRulesCount() {
        if (!sLoaded) return 0;
        try {
            return nativeGetTotalBlockRulesCount();
        } catch (Throwable t) {
            return 0;
        }
    }

    @NonNull
    public static String resolveInput(@NonNull String input, @NonNull String searchTemplate, boolean httpsFirst) {
        if (!sLoaded) return "";
        try {
            String out = nativeResolveInput(input, searchTemplate, httpsFirst);
            return out != null ? out : "";
        } catch (Throwable t) {
            return "";
        }
    }

    @NonNull
    public static String evaluateUrlSafety(@NonNull String url) {
        if (!sLoaded) return "SAFE";
        try {
            String out = nativeEvaluateUrlSafety(url);
            return out != null ? out : "SAFE";
        } catch (Throwable t) {
            return "SAFE";
        }
    }

    @NonNull
    public static String encryptVaultValue(@NonNull String plain, @NonNull String salt) {
        if (!sLoaded) return plain;
        try {
            String out = nativeEncryptVaultValue(plain, salt);
            return out != null ? out : plain;
        } catch (Throwable t) {
            return plain;
        }
    }

    @NonNull
    public static String decryptVaultValue(@NonNull String cipher, @NonNull String salt) {
        if (!sLoaded) return cipher;
        try {
            String out = nativeDecryptVaultValue(cipher, salt);
            return out != null ? out : cipher;
        } catch (Throwable t) {
            return cipher;
        }
    }

    @NonNull
    public static String runPowerBenchmark() {
        if (!sLoaded) return "Native C++20 module unavailable";
        try {
            String out = nativeRunPowerBenchmark();
            return out != null ? out : "Benchmark failed";
        } catch (Throwable t) {
            return "Benchmark error";
        }
    }

    @NonNull
    public static String stripTrackingParams(@NonNull String url) {
        if (!sLoaded) return url;
        try {
            String cleaned = nativeStripTrackingParams(url);
            return cleaned != null ? cleaned : url;
        } catch (Throwable t) {
            return url;
        }
    }

    public static void setProperty(@NonNull String key, @NonNull String value) {
        if (!sLoaded) return;
        try {
            nativeSetProperty(key, value);
        } catch (Throwable ignored) {
        }
    }

    @NonNull
    public static String getProperty(@NonNull String key, @NonNull String defaultValue) {
        if (!sLoaded) return defaultValue;
        try {
            String v = nativeGetProperty(key, defaultValue);
            return v != null ? v : defaultValue;
        } catch (Throwable t) {
            return defaultValue;
        }
    }

    @NonNull
    public static String getAllPropertiesFormatted() {
        if (!sLoaded) return "Native C++ core not loaded";
        try {
            String v = nativeGetAllPropertiesFormatted();
            return v != null ? v : "";
        } catch (Throwable t) {
            return "Unavailable";
        }
    }

    public static long getBlockedCount() {
        if (!sLoaded) return 0L;
        try {
            return nativeGetBlockedCount();
        } catch (Throwable t) {
            return 0L;
        }
    }

    public static long getStrippedParamCount() {
        if (!sLoaded) return 0L;
        try {
            return nativeGetStrippedParamCount();
        } catch (Throwable t) {
            return 0L;
        }
    }

    public static void resetCounters() {
        if (!sLoaded) return;
        try {
            nativeResetCounters();
        } catch (Throwable ignored) {
        }
    }

    @NonNull
    public static String getTelemetrySummary() {
        if (!sLoaded) return "Native C++20 module fallback";
        try {
            String v = nativeGetTelemetrySummary();
            return v != null ? v : "";
        } catch (Throwable t) {
            return "Unavailable";
        }
    }

    @NonNull
    public static String getPrivacyInjectionJs(boolean fingerprintGuard, boolean simplifiedView, boolean turboBoost) {
        if (!sLoaded) return "";
        try {
            String v = nativeGetPrivacyInjectionJs(fingerprintGuard, simplifiedView, turboBoost);
            return v != null ? v : "";
        } catch (Throwable t) {
            return "";
        }
    }

    private static native boolean nativeInit();
    private static native boolean nativeShouldBlockRequest(String url, String pageHost);
    private static native void nativeAddCustomBlockRule(String domain);
    private static native int nativeGetTotalBlockRulesCount();
    private static native String nativeResolveInput(String input, String searchTemplate, boolean httpsFirst);
    private static native String nativeEvaluateUrlSafety(String url);
    private static native String nativeEncryptVaultValue(String plain, String salt);
    private static native String nativeDecryptVaultValue(String cipher, String salt);
    private static native String nativeRunPowerBenchmark();
    private static native String nativeStripTrackingParams(String url);
    private static native void nativeSetProperty(String key, String value);
    private static native String nativeGetProperty(String key, String defaultValue);
    private static native String nativeGetAllPropertiesFormatted();
    private static native long nativeGetBlockedCount();
    private static native long nativeGetStrippedParamCount();
    private static native void nativeResetCounters();
    private static native String nativeGetTelemetrySummary();
    private static native String nativeGetPrivacyInjectionJs(boolean fingerprintGuard, boolean simplifiedView, boolean turboBoost);
}
