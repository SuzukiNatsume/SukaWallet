package top.suzuki.sukawallet;

import android.app.Activity;
import android.content.ComponentName;
import android.content.ContentProvider;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import java.util.Iterator;
import java.util.List;

/**
 * LSPosed entry point (scope: com.android.settings only, no self-hook):
 * 1) Answers SukaWallet's live active probe via ContinuityProvider.call().
 * 2) When user opted in, inserts a peer top-level SukaWallet entry immediately below
 *    Xiaomi HyperAI on the Settings homepage.
 */
public final class XposedInit implements IXposedHookLoadPackage {
    private static final String SETTINGS_PKG = "com.android.settings";
    private static final String PROBE_PROVIDER = "com.android.settings.continuity.ContinuityProvider";
    private static final String HYPER_AI_FRAGMENT = "com.android.settings.XiaomiHyperOSAiFragment";
    private static final long SUKA_HEADER_ID = 0x53554B41L;
    private static volatile boolean lastInjectedState = false;

    @Override public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (lpparam == null || !SETTINGS_PKG.equals(lpparam.packageName)) return;
        hookProbeProvider();
        hookSystemSettings(lpparam.classLoader);
    }

    private static void hookProbeProvider() {
        try {
            XposedBridge.hookAllMethods(
                    ContentProvider.class,
                    "call",
                    new XC_MethodHook() {
                        @Override protected void beforeHookedMethod(MethodHookParam param) {
                            if (param.thisObject == null || param.args == null) return;
                            if (!PROBE_PROVIDER.equals(param.thisObject.getClass().getName())) return;
                            String method = null;
                            if (param.args.length == 3 && param.args[0] instanceof String) {
                                method = (String) param.args[0];
                            } else if (param.args.length == 4 && param.args[1] instanceof String) {
                                method = (String) param.args[1];
                            }
                            if (!LspBridge.PROBE_METHOD.equals(method)) return;
                            Bundle reply = new Bundle();
                            reply.putBoolean(LspBridge.PROBE_KEY, true);
                            param.setResult(reply);
                        }
                    });
        } catch (Throwable t) {
            XposedBridge.log(t);
        }
    }

    private static void hookSystemSettings(final ClassLoader classLoader) {
        final Class<?> miuiSettings = XposedHelpers.findClassIfExists("com.android.settings.MiuiSettings", classLoader);
        final Class<?> headerClass = XposedHelpers.findClassIfExists("com.android.settingslib.miuisettings.preference.PreferenceActivity$Header", classLoader);
        final Class<?> headerAdapter = XposedHelpers.findClassIfExists("com.android.settings.MiuiSettings$HeaderAdapter", classLoader);
        if (miuiSettings == null || headerClass == null) return;

        try {
            XposedHelpers.findAndHookMethod(miuiSettings, "updateHeaderList", List.class, new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam param) {
                    try {
                        Activity activity = (Activity) param.thisObject;
                        @SuppressWarnings("unchecked")
                        List<Object> headers = (List<Object>) param.args[0];
                        if (activity == null || headers == null) return;

                        removeExisting(headers);
                        boolean enabled = isIntegrationEnabled(activity);
                        lastInjectedState = enabled;
                        if (!enabled) return;

                        int anchorIndex = findAnchorIndex(activity, headers);
                        Object sukaHeader = buildSukaHeader(activity, headerClass, anchorIndex >= 0 ? headers.get(anchorIndex) : null);
                        if (anchorIndex >= 0 && anchorIndex < headers.size()) {
                            headers.add(anchorIndex + 1, sukaHeader);
                        } else {
                            headers.add(Math.min(3, headers.size()), sukaHeader);
                        }
                    } catch (Throwable t) {
                        XposedBridge.log(t);
                    }
                }
            });
        } catch (Throwable t) {
            XposedBridge.log(t);
        }

        if (headerAdapter != null) {
            try {
                XposedBridge.hookAllMethods(headerAdapter, "setIcon", new XC_MethodHook() {
                    @Override protected void afterHookedMethod(MethodHookParam param) {
                        try {
                            if (param.args == null || param.args.length < 2) return;
                            Object holder = param.args[0];
                            Object header = param.args[1];
                            if (holder == null || header == null) return;
                            if (XposedHelpers.getLongField(header, "id") != SUKA_HEADER_ID) return;

                            ImageView iconView = (ImageView) XposedHelpers.getObjectField(holder, "icon");
                            Context context = (Context) XposedHelpers.getObjectField(param.thisObject, "mContext");
                            if (iconView == null || context == null) return;
                            Drawable icon = loadSukaIcon(context);
                            if (icon != null) {
                                iconView.setVisibility(View.VISIBLE);
                                iconView.setImageDrawable(icon);
                            }
                        } catch (Throwable t) {
                            XposedBridge.log(t);
                        }
                    }
                });
            } catch (Throwable t) {
                XposedBridge.log(t);
            }
        }

        try {
            XposedHelpers.findAndHookMethod(miuiSettings, "onHeaderClick", headerClass, int.class, new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam param) {
                    try {
                        Object header = param.args[0];
                        if (header == null || XposedHelpers.getLongField(header, "id") != SUKA_HEADER_ID) return;
                        Activity activity = (Activity) param.thisObject;
                        Intent intent = (Intent) XposedHelpers.getObjectField(header, "intent");
                        if (activity != null && intent != null) {
                            activity.startActivity(intent);
                        }
                        param.setResult(null);
                    } catch (Throwable t) {
                        XposedBridge.log(t);
                    }
                }
            });
        } catch (Throwable t) {
            XposedBridge.log(t);
        }

        try {
            XposedHelpers.findAndHookMethod(miuiSettings, "onResume", new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam param) {
                    try {
                        Activity activity = (Activity) param.thisObject;
                        if (activity == null) return;
                        boolean current = isIntegrationEnabled(activity);
                        if (current != lastInjectedState) {
                            XposedHelpers.callMethod(activity, "updateHeader");
                        }
                    } catch (Throwable t) {
                        XposedBridge.log(t);
                    }
                }
            });
        } catch (Throwable t) {
            XposedBridge.log(t);
        }
    }

    private static void removeExisting(List<Object> headers) {
        Iterator<Object> it = headers.iterator();
        while (it.hasNext()) {
            Object item = it.next();
            if (item != null && XposedHelpers.getLongField(item, "id") == SUKA_HEADER_ID) {
                it.remove();
            }
        }
    }

    private static boolean isIntegrationEnabled(Context context) {
        try {
            PackageManager pm = context.getPackageManager();
            if (!pm.getApplicationInfo(LspBridge.PACKAGE, 0).enabled) return false;
            int state = pm.getComponentEnabledSetting(new ComponentName(LspBridge.PACKAGE, LspBridge.SETTINGS_FLAG));
            return state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static int findAnchorIndex(Context context, List<Object> headers) {
        Resources res = context.getResources();
        int hyperAiId = res.getIdentifier("xiao_mi_hyperos_ai", "id", SETTINGS_PKG);
        for (int i = 0; i < headers.size(); i++) {
            Object h = headers.get(i);
            if (h == null) continue;
            long id = XposedHelpers.getLongField(h, "id");
            Object fragment = XposedHelpers.getObjectField(h, "fragment");
            if ((hyperAiId != 0 && id == hyperAiId) || HYPER_AI_FRAGMENT.equals(fragment)) {
                return i;
            }
        }
        String[] fallbacks = {"voice_assist", "personalize_settings", "aod_settings", "wireless_settings"};
        for (String name : fallbacks) {
            int fallbackId = res.getIdentifier(name, "id", SETTINGS_PKG);
            if (fallbackId == 0) continue;
            for (int i = 0; i < headers.size(); i++) {
                Object h = headers.get(i);
                if (h != null && XposedHelpers.getLongField(h, "id") == fallbackId) {
                    return i;
                }
            }
        }
        return -1;
    }

    private static Object buildSukaHeader(Context context, Class<?> headerClass, Object anchorHeader) {
        Object header = XposedHelpers.newInstance(headerClass);
        XposedHelpers.setLongField(header, "id", SUKA_HEADER_ID);
        XposedHelpers.setIntField(header, "titleRes", 0);
        XposedHelpers.setIntField(header, "summaryRes", 0);
        XposedHelpers.setIntField(header, "iconRes", 0);
        XposedHelpers.setObjectField(header, "title", loadSukaTitle(context));
        XposedHelpers.setObjectField(header, "fragment", null);
        XposedHelpers.setObjectField(header, "key", "sukawallet_entry");
        if (anchorHeader != null) {
            int groupId = XposedHelpers.getIntField(anchorHeader, "groupId");
            XposedHelpers.setIntField(header, "groupId", groupId);
        }
        Intent intent = new Intent();
        intent.setClassName(LspBridge.PACKAGE, LspBridge.EMBEDDED_ACTIVITY);
        XposedHelpers.setObjectField(header, "intent", intent);
        return header;
    }

    private static CharSequence loadSukaTitle(Context settingsContext) {
        try {
            Context pkgCtx = settingsContext.createPackageContext(LspBridge.PACKAGE, 0);
            Context localized = pkgCtx.createConfigurationContext(settingsContext.getResources().getConfiguration());
            int id = localized.getResources().getIdentifier("app_name", "string", LspBridge.PACKAGE);
            if (id != 0) return localized.getString(id);
        } catch (Throwable ignored) {
        }
        return "SukaWallet";
    }

    private static Drawable loadSukaIcon(Context settingsContext) {
        try {
            Context pkgCtx = settingsContext.createPackageContext(LspBridge.PACKAGE, 0);
            Context localized = pkgCtx.createConfigurationContext(settingsContext.getResources().getConfiguration());
            int id = localized.getResources().getIdentifier("ic_settings_entry", "drawable", LspBridge.PACKAGE);
            if (id != 0) return localized.getDrawable(id);
            return settingsContext.getPackageManager().getApplicationIcon(LspBridge.PACKAGE);
        } catch (Throwable ignored) {
            return null;
        }
    }
}
