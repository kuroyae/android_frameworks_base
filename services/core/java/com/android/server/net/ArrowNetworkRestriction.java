// SPDX-License-Identifier: Apache-2.0
package com.android.server.net;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.UserInfo;
import android.database.ContentObserver;
import android.net.ConnectivityManager;
import android.os.Handler;
import android.os.UserHandle;
import android.os.UserManager;
import android.provider.Settings;
import android.util.Slog;

import java.util.HashSet;
import java.util.Set;

/** Dedicated OEM denylist for Sharpener. All changes run on the network policy handler. */
final class ArrowNetworkRestriction {
    private static final String TAG = "ArrowNetworkRestriction";
    private static final String KEY = Settings.Secure.ARROW_NETWORK_BLOCKED_PACKAGES;
    private static final String ERROR = "arrow_network_restriction_error";
    // Android 13 ConnectivityManager.FIREWALL_CHAIN_OEM_DENY_3 is hidden in module stubs.
    private static final int CHAIN = 9;
    private static final int DENY = 2; // ConnectivityManager.FIREWALL_RULE_DENY
    private final Context mContext;
    private final Handler mHandler;
    private final ConnectivityManager mConnectivity;
    private final Runnable mUpdate = this::update;
    private int mRetries;

    ArrowNetworkRestriction(Context context, Handler handler, ConnectivityManager cm) {
        mContext = context;
        mHandler = handler;
        mConnectivity = cm;
    }

    void start() {
        mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(KEY),
                false, new ContentObserver(mHandler) {
                    @Override public void onChange(boolean selfChange) { schedule(); }
                }, UserHandle.USER_ALL);
        BroadcastReceiver receiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) { schedule(); }
        };
        IntentFilter packages = new IntentFilter();
        packages.addAction(Intent.ACTION_PACKAGE_ADDED);
        packages.addAction(Intent.ACTION_PACKAGE_REMOVED);
        packages.addDataScheme("package");
        mContext.registerReceiverAsUser(receiver, UserHandle.ALL, packages, null, mHandler);
        IntentFilter users = new IntentFilter();
        users.addAction(Intent.ACTION_USER_REMOVED);
        users.addAction(Intent.ACTION_USER_UNLOCKED);
        users.addAction(Intent.ACTION_UID_REMOVED);
        mContext.registerReceiverAsUser(receiver, UserHandle.ALL, users, null, mHandler);
        update();
    }

    private void schedule() {
        mRetries = 0;
        mHandler.removeCallbacks(mUpdate);
        mHandler.post(mUpdate);
    }

    private void update() {
        try {
            PackageManager pm = mContext.getPackageManager();
            Set<Integer> denied = new HashSet<>();
            for (UserInfo user : mContext.getSystemService(UserManager.class).getUsers()) {
                String value = Settings.Secure.getStringForUser(
                        mContext.getContentResolver(), KEY, user.id);
                if (value == null || value.isEmpty()) continue;
                for (String name : value.split(":")) {
                    try {
                        ApplicationInfo app = pm.getApplicationInfoAsUser(name,
                                PackageManager.MATCH_DIRECT_BOOT_AWARE
                                | PackageManager.MATCH_DIRECT_BOOT_UNAWARE, user.id);
                        if (eligible(user.id, name, app, pm.getPackagesForUid(app.uid))) {
                            denied.add(app.uid);
                        }
                    } catch (PackageManager.NameNotFoundException ignored) {
                        // Never reuse a stale UID after uninstall.
                    }
                }
            }
            int[] uids = denied.stream().mapToInt(Integer::intValue).sorted().toArray();
            // Replace the whole chain so a removed package/user cannot leave stale rules.
            if (uids.length == 0) mConnectivity.setFirewallChainEnabled(CHAIN, false);
            mConnectivity.replaceFirewallChain(CHAIN, uids);
            if (uids.length != 0) {
                mConnectivity.setFirewallChainEnabled(CHAIN, true);
                // T logs some native replace errors without throwing. Per-UID writes
                // propagate failures, so a failed denial can be retried and reported.
                for (int uid : uids) mConnectivity.setUidFirewallRule(CHAIN, uid, DENY);
            }
            mRetries = 0;
            reportError(false);
        } catch (RuntimeException e) {
            Slog.e(TAG, "Unable to update application network restrictions", e);
            reportError(true);
            if (mRetries++ < 3) mHandler.postDelayed(mUpdate, 5000);
        }
    }

    private void reportError(boolean failed) {
        try {
            int state = failed ? 1 : 0;
            if (Settings.Global.getInt(mContext.getContentResolver(), ERROR, -1) != state) {
                Settings.Global.putInt(mContext.getContentResolver(), ERROR, state);
            }
        } catch (RuntimeException e) {
            Slog.w(TAG, "Cannot update firewall status", e);
        }
    }

    static boolean eligible(int user, String name, ApplicationInfo app, String[] packages) {
        return UserHandle.isApp(app.uid) && UserHandle.getUserId(app.uid) == user
                && (app.flags & (ApplicationInfo.FLAG_SYSTEM
                        | ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) == 0
                && packages != null && packages.length == 1 && name.equals(packages[0]);
    }
}
