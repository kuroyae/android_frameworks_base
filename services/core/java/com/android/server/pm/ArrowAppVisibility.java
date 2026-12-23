// SPDX-License-Identifier: Apache-2.0
package com.android.server.pm;

import android.app.ApplicationPackageManager;
import android.app.role.RoleManager;
import android.content.Context;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Handler;
import android.os.UserHandle;
import android.provider.Settings;

import com.android.server.app.HiddenAppPolicy;
import com.android.server.pm.pkg.PackageStateInternal;
import com.android.server.pm.pkg.SharedUserApi;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Additional, per-user restrictions on package discovery by ordinary apps. */
final class ArrowAppVisibility {
    private static final String KEY = Settings.Secure.ARROW_PRIVATE_PACKAGES;
    // Static because AppsFilterBase has no reference to PackageManagerService.
    private static volatile Map<Integer, Rule> rules = new HashMap<>();

    static final class Rule {
        private final Set<String> targets;
        private final String home;

        Rule(String value, String home) {
            targets = new HashSet<>(Arrays.asList(value.split(":")));
            targets.remove("");
            this.home = home;
        }

        boolean restricts(String target, String caller) {
            return targets.contains(target) && !target.equals(caller) && !caller.equals(home);
        }
    }

    void start(Context context, Handler handler, UserManagerService users,
            DefaultAppProvider defaults) {
        // Never call SettingsProvider or RoleManager while looking up a package.
        final Runnable refresh = () -> {
            Map<Integer, Rule> next = new HashMap<>();
            for (int user : users.getUserIds()) {
                String value = Settings.Secure.getStringForUser(
                        context.getContentResolver(), KEY, user);
                if (value != null && !value.isEmpty()) {
                    next.put(user, new Rule(value, defaults.getDefaultHome(user)));
                }
            }
            rules = next;
            PackageManagerService.invalidatePackageInfoCache();
            ApplicationPackageManager.invalidateGetPackagesForUidCache();
        };
        context.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(KEY),
                false, new ContentObserver(handler) {
                    @Override public void onChange(boolean selfChange, Uri uri) {
                        refresh.run();
                    }
                }, UserHandle.USER_ALL);
        context.getSystemService(RoleManager.class).addOnRoleHoldersChangedListenerAsUser(
                handler::post, (role, user) -> {
                    if (RoleManager.ROLE_HOME.equals(role)) refresh.run();
                }, UserHandle.ALL);
        refresh.run();
    }

    // Called on the same handler that publishes configuration updates.
    void removeUser(int userId) {
        Map<Integer, Rule> next = new HashMap<>(rules);
        next.remove(userId);
        rules = next;
    }

    /**
     * Whether {@code target} must look uninstalled to {@code caller}. Covers both Sharpener's
     * private packages and AppLock's hidden packages. System targets are never filtered here:
     * apps depend on looking up packages such as Play Store directly.
     */
    static boolean shouldFilter(int user, int callerUid, Object caller,
            PackageStateInternal target) {
        if (!UserHandle.isApp(callerUid) || target.isSystem()
                || UserHandle.getAppId(callerUid) == target.getAppId()) return false;
        final String name = target.getPackageName();
        final boolean hidden = HiddenAppPolicy.contains(user, name);
        final Rule rule = rules.get(user);
        if (!hidden && (rule == null || !rule.targets.contains(name))) return false;
        if (caller instanceof PackageStateInternal) {
            return restricts(hidden, rule, name, (PackageStateInternal) caller);
        }
        if (caller instanceof SharedUserApi) {
            boolean any = false;
            for (PackageStateInternal pkg : ((SharedUserApi) caller).getPackageStates()) {
                if (!restricts(hidden, rule, name, pkg)) return false;
                any = true;
            }
            return any;
        }
        return false;
    }

    private static boolean restricts(boolean hidden, Rule rule, String target,
            PackageStateInternal caller) {
        return !caller.isSystem()
                && (hidden || rule.restricts(target, caller.getPackageName()));
    }
}
