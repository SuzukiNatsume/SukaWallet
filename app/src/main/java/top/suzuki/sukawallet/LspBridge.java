package top.suzuki.sukawallet;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;

/**
 * Manages live LSPosed active detection (via com.android.settings provider probe, no self-hook)
 * and the coupled states of:
 * 1) System Settings integration (SettingsIntegrationFlag component)
 * 2) Hiding the desktop launcher icon (LauncherAlias component)
 *
 * Invariants:
 * - Without LSPosed actively hooking com.android.settings, both features are inactive and launcher icon is forced visible.
 * - Hiding launcher icon always enables System Settings integration.
 * - Disabling System Settings integration always restores the launcher icon.
 */
public final class LspBridge {
    static final String PACKAGE = "top.suzuki.sukawallet";
    static final String LAUNCHER_ALIAS = PACKAGE + ".LauncherAlias";
    static final String SETTINGS_FLAG = PACKAGE + ".SettingsIntegrationFlag";
    static final String EMBEDDED_ACTIVITY = PACKAGE + ".EmbeddedSettingsActivity";
    static final String PROBE_AUTHORITY = "com.android.settings.continuity.ContinuityProvider";
    static final String PROBE_METHOD = "sukawallet_lsp_ping";
    static final String PROBE_KEY = "active";

    /**
     * Live probe against com.android.settings: returns true only when LSPosed has loaded
     * XposedInit inside com.android.settings right now.
     */
    public static boolean isModuleActive(Context context) {
        if (context == null) return false;
        try {
            Bundle reply = context.getContentResolver().call(
                    Uri.parse("content://" + PROBE_AUTHORITY),
                    PROBE_METHOD,
                    null,
                    null);
            return reply != null && reply.getBoolean(PROBE_KEY, false);
        } catch (Throwable ignored) {
            return false;
        }
    }

    static boolean isSettingsIntegrationEnabled(Context context) {
        if (!isModuleActive(context)) return false;
        return isFlagEnabled(context);
    }

    static boolean isLauncherIconHidden(Context context) {
        if (!isModuleActive(context)) return false;
        return isAliasDisabled(context);
    }

    static void setSettingsIntegrationEnabled(Context context, boolean enabled) {
        if (!isModuleActive(context)) {
            enforceSafeState(context);
            return;
        }
        setComponent(context, SETTINGS_FLAG, enabled);
        if (!enabled) {
            setComponent(context, LAUNCHER_ALIAS, true);
        }
    }

    static void setLauncherIconHidden(Context context, boolean hidden) {
        if (!isModuleActive(context)) {
            enforceSafeState(context);
            return;
        }
        if (hidden) {
            setComponent(context, SETTINGS_FLAG, true);
        }
        setComponent(context, LAUNCHER_ALIAS, !hidden);
    }

    static void enforceSafeState(Context context) {
        if (!isModuleActive(context)) {
            if (isAliasDisabled(context)) setComponent(context, LAUNCHER_ALIAS, true);
            if (isFlagEnabled(context)) setComponent(context, SETTINGS_FLAG, false);
            return;
        }
        if (isAliasDisabled(context) && !isFlagEnabled(context)) {
            setComponent(context, SETTINGS_FLAG, true);
        }
    }

    private static boolean isFlagEnabled(Context context) {
        try {
            int state = context.getPackageManager().getComponentEnabledSetting(
                    new ComponentName(context.getPackageName(), SETTINGS_FLAG));
            return state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
        } catch (Exception ignored) {
            return false;
        }
    }

    private static boolean isAliasDisabled(Context context) {
        try {
            int state = context.getPackageManager().getComponentEnabledSetting(
                    new ComponentName(context.getPackageName(), LAUNCHER_ALIAS));
            return state == PackageManager.COMPONENT_ENABLED_STATE_DISABLED;
        } catch (Exception ignored) {
            return false;
        }
    }

    private static void setComponent(Context context, String className, boolean enabled) {
        try {
            int target = enabled
                    ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                    : PackageManager.COMPONENT_ENABLED_STATE_DISABLED;
            ComponentName component = new ComponentName(context.getPackageName(), className);
            PackageManager pm = context.getPackageManager();
            if (pm.getComponentEnabledSetting(component) != target) {
                pm.setComponentEnabledSetting(component, target, PackageManager.DONT_KILL_APP);
            }
        } catch (Exception ignored) {
        }
    }

    private LspBridge() {}
}
