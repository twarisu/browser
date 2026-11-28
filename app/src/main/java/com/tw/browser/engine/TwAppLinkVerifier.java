package com.tw.browser.engine;

import android.content.Context;
import android.content.pm.verify.domain.DomainVerificationManager;
import android.content.pm.verify.domain.DomainVerificationUserState;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Verifies Android App Link domain ownership using Android 12+ (API 31+) DomainVerificationManager.
 * On API < 31 returns LinkState.UNKNOWN. Unparseable or errored states return LinkState.UNVERIFIED.
 */
public final class TwAppLinkVerifier {

    public enum LinkState {
        VERIFIED,
        SELECTED,
        UNVERIFIED,
        UNKNOWN
    }

    private TwAppLinkVerifier() {
    }

    @NonNull
    public static LinkState verify(@NonNull Context context, @Nullable String packageName, @Nullable String host) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return LinkState.UNKNOWN;
        }
        if (packageName == null || packageName.isEmpty() || host == null || host.isEmpty()) {
            return LinkState.UNVERIFIED;
        }
        try {
            DomainVerificationManager manager = context.getSystemService(DomainVerificationManager.class);
            if (manager == null) {
                return LinkState.UNVERIFIED;
            }
            DomainVerificationUserState userState = manager.getDomainVerificationUserState(packageName);
            if (userState == null || !userState.isLinkHandlingAllowed()) {
                return LinkState.UNVERIFIED;
            }
            Map<String, Integer> hostMap = userState.getHostToStateMap();
            if (hostMap == null || hostMap.isEmpty()) {
                return LinkState.UNVERIFIED;
            }

            String normalizedHost = host.trim().toLowerCase(Locale.US);
            Integer state = hostMap.get(normalizedHost);
            if (state == null) {
                // Check wildcard host entries such as "*.example.com"
                int dot = normalizedHost.indexOf('.');
                while (dot > 0 && state == null) {
                    String wildcard = "*." + normalizedHost.substring(dot + 1);
                    state = hostMap.get(wildcard);
                    dot = normalizedHost.indexOf('.', dot + 1);
                }
            }
            if (state == null) {
                return LinkState.UNVERIFIED;
            }
            if (state == DomainVerificationUserState.DOMAIN_STATE_VERIFIED) {
                return LinkState.VERIFIED;
            }
            if (state == DomainVerificationUserState.DOMAIN_STATE_SELECTED) {
                return LinkState.SELECTED;
            }
            return LinkState.UNVERIFIED;
        } catch (Throwable ignored) {
            // Unparseable verification or missing package -> strictly UNVERIFIED
            return LinkState.UNVERIFIED;
        }
    }

    /**
     * Returns all verified/selected/unverified host mappings for an installed package (API 31+).
     * On API < 31 returns an empty map.
     */
    @NonNull
    public static Map<String, LinkState> getPackageDomainStates(
            @NonNull Context context,
            @Nullable String packageName
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || packageName == null || packageName.isEmpty()) {
            return Collections.emptyMap();
        }
        try {
            DomainVerificationManager manager = context.getSystemService(DomainVerificationManager.class);
            if (manager == null) return Collections.emptyMap();
            DomainVerificationUserState userState = manager.getDomainVerificationUserState(packageName);
            if (userState == null) return Collections.emptyMap();
            Map<String, Integer> raw = userState.getHostToStateMap();
            if (raw == null || raw.isEmpty()) return Collections.emptyMap();

            boolean allowed = userState.isLinkHandlingAllowed();
            Map<String, LinkState> result = new LinkedHashMap<>();
            for (Map.Entry<String, Integer> entry : raw.entrySet()) {
                String domain = entry.getKey();
                Integer val = entry.getValue();
                if (domain == null || domain.isEmpty() || val == null) continue;
                LinkState mapped;
                if (!allowed) {
                    mapped = LinkState.UNVERIFIED;
                } else if (val == DomainVerificationUserState.DOMAIN_STATE_VERIFIED) {
                    mapped = LinkState.VERIFIED;
                } else if (val == DomainVerificationUserState.DOMAIN_STATE_SELECTED) {
                    mapped = LinkState.SELECTED;
                } else {
                    mapped = LinkState.UNVERIFIED;
                }
                result.put(domain.toLowerCase(Locale.US), mapped);
            }
            return result;
        } catch (Throwable ignored) {
            return Collections.emptyMap();
        }
    }
}
