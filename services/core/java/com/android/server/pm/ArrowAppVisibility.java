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

import com.android.server.pm.pkg.PackageStateInternal;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Additional, per-user restrictions on package discovery by ordinary apps. */
final class ArrowAppVisibility {
    private static final String KEY = "arrow_private_packages";
    private volatile Map<Integer, Rule> rules = new HashMap<>();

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

    boolean shouldFilter(int user, int callerUid, SettingBase caller, PackageStateInternal target) {
        Rule rule = rules.get(user);
        if (rule == null || !UserHandle.isApp(callerUid) || target.isSystem()
                || UserHandle.getAppId(callerUid) == target.getAppId()) return false;
        if (caller instanceof PackageSetting) {
            PackageSetting pkg = (PackageSetting) caller;
            return !pkg.isSystem() && rule.restricts(target.getPackageName(), pkg.getPackageName());
        }
        if (caller instanceof SharedUserSetting) {
            boolean any = false;
            for (PackageStateInternal pkg : ((SharedUserSetting) caller).getPackageStates()) {
                if (pkg.isSystem() || !rule.restricts(target.getPackageName(), pkg.getPackageName())) {
                    return false;
                }
                any = true;
            }
            return any;
        }
        return false;
    }
}
