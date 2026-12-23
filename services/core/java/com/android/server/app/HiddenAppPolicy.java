package com.android.server.app;

import android.app.ApplicationPackageManager;
import android.app.Notification;
import android.content.pm.PackageManager;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Per-user snapshots. Package and notification queries must never wait on AppLock's mutex. */
public final class HiddenAppPolicy {
    private static final ConcurrentHashMap<Integer, Set<String>> HIDDEN = new ConcurrentHashMap<>();

    private HiddenAppPolicy() {}

    static void publish(int userId, Collection<String> packages) {
        final Set<String> next = new HashSet<>(packages);
        final Set<String> previous = next.isEmpty()
                ? HIDDEN.remove(userId) : HIDDEN.put(userId, next);
        if (!next.equals(previous == null ? Set.of() : previous)) {
            // Apps cache direct package lookups, which depend on this policy.
            PackageManager.invalidatePackageInfoCache();
            ApplicationPackageManager.invalidateGetPackagesForUidCache();
        }
    }

    public static boolean contains(int userId, String pkg) {
        Set<String> packages = HIDDEN.get(userId);
        return packages != null && packages.contains(pkg);
    }

    public static boolean suppress(int userId, String pkg, Notification notification) {
        return contains(userId, pkg)
                && (notification.flags & Notification.FLAG_FOREGROUND_SERVICE) == 0
                && !notification.isMediaNotification()
                && !notification.isStyle(Notification.CallStyle.class)
                && !Notification.CATEGORY_CALL.equals(notification.category)
                && !Notification.CATEGORY_ALARM.equals(notification.category);
    }
}
