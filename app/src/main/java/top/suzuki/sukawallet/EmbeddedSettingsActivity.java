package top.suzuki.sukawallet;

import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.LinearLayout;

/**
 * Miuix-themed unified page opened from System Settings (peer entry below Xiaomi HyperAI)
 * or LSPosed Module Settings. Strictly aligned with compose-miuix-ui/miuix (as used by SukiSU),
 * without liquid/soft-light glass.
 */
public final class EmbeddedSettingsActivity extends SecureActivity {
    private static final String PASSWORD_URL = "https://m.pay.xiaomi.com/home/passManage?from=webEntry";
    private static final String DEDUCTION_URL = "https://m.pay.xiaomi.com/deduct/recission?from=webEntry";

    private UiStyle ui;
    private Miuix.Colors colors;
    private String renderedProtection;

    @Override public void onCreate(Bundle state) {
        ui = UiStyle.of(this);
        colors = Miuix.colors(this);
        if (colors.dark) setTheme(android.R.style.Theme_Material_NoActionBar);
        super.onCreate(state);
        LspBridge.enforceSafeState(this);
        renderedProtection = Auth.mode(this);

        Miuix.Scaffold scaffold = new Miuix.Scaffold(this, colors, getString(R.string.app_name), this::finish);
        LinearLayout body = scaffold.body;

        // Top card: 5 wallet entries arranged as Miuix ArrowPreferences
        LinearLayout walletCard = Miuix.card(this, colors);
        int[] walletLabels = {R.string.transit, R.string.door, R.string.bank, R.string.car, R.string.swipe};
        for (int i = 0; i < walletLabels.length; i++) {
            final int index = i;
            walletCard.addView(Miuix.arrowRow(this, colors, getString(walletLabels[i]), null, () -> launchWallet(index)));
        }
        Miuix.addCard(body, this, walletCard);

        // General preferences card: Appearance & App protection (Miuix OverlayDropdownPreference style)
        LinearLayout generalCard = Miuix.card(this, colors);
        String appearanceValue = getString(ui.material ? R.string.style_material : R.string.style_miuix);
        final LinearLayout[] appearanceRowRef = new LinearLayout[1];
        appearanceRowRef[0] = Miuix.dropdownRow(this, colors, getString(R.string.appearance), appearanceValue, () ->
                Miuix.showDropdownPopup(
                        this,
                        appearanceRowRef[0],
                        new int[]{R.string.style_miuix, R.string.style_material},
                        ui.material ? 1 : 0,
                        index -> {
                            String next = index == 1 ? "material" : "miuix";
                            if (!UiStyle.mode(this).equals(next)) {
                                UiStyle.set(this, next);
                                recreate();
                            }
                        }));
        generalCard.addView(appearanceRowRef[0]);

        String mode = Auth.mode(this);
        String protectionValue = getString(mode.equals("pattern")
                ? R.string.pattern
                : mode.equals("biometric") ? R.string.biometric_short : R.string.off);
        final LinearLayout[] protectionRowRef = new LinearLayout[1];
        protectionRowRef[0] = Miuix.dropdownRow(this, colors, getString(R.string.protection), protectionValue, () ->
                Miuix.showDropdownPopup(
                        this,
                        protectionRowRef[0],
                        new int[]{R.string.off, R.string.biometric, R.string.pattern},
                        mode.equals("pattern") ? 2 : mode.equals("biometric") ? 1 : 0,
                        this::setProtection));
        generalCard.addView(protectionRowRef[0]);

        if (mode.equals("pattern")) {
            generalCard.addView(Miuix.arrowRow(this, colors, getString(R.string.change_pattern), null, this::setupPattern));
        }
        Miuix.addCard(body, this, generalCard);

        // LSPosed integration switches (only shown when LSPosed module is active)
        if (LspBridge.isModuleActive(this)) {
            LinearLayout lspCard = Miuix.card(this, colors);
            final boolean[] syncing = {false};
            Miuix.SwitchView integrateSwitch = new Miuix.SwitchView(this, colors);
            Miuix.SwitchView hideSwitch = new Miuix.SwitchView(this, colors);
            integrateSwitch.setChecked(LspBridge.isSettingsIntegrationEnabled(this));
            hideSwitch.setChecked(LspBridge.isLauncherIconHidden(this));

            integrateSwitch.setOnCheckedChangeListener((view, checked) -> {
                if (syncing[0]) return;
                syncing[0] = true;
                LspBridge.setSettingsIntegrationEnabled(this, checked);
                if (!checked && hideSwitch.isChecked()) {
                    hideSwitch.setChecked(false);
                }
                syncing[0] = false;
            });

            hideSwitch.setOnCheckedChangeListener((view, checked) -> {
                if (syncing[0]) return;
                syncing[0] = true;
                LspBridge.setLauncherIconHidden(this, checked);
                if (checked && !integrateSwitch.isChecked()) {
                    integrateSwitch.setChecked(true);
                }
                syncing[0] = false;
            });

            lspCard.addView(Miuix.switchRow(this, colors, getString(R.string.settings_integration), null, integrateSwitch));
            lspCard.addView(Miuix.switchRow(this, colors, getString(R.string.hide_launcher_icon), null, hideSwitch));
            Miuix.addCard(body, this, lspCard);
        }

        // Xiaomi Account & payment services card
        LinearLayout accountCard = Miuix.card(this, colors);
        accountCard.addView(Miuix.arrowRow(this, colors, getString(R.string.account), null, this::openAccount));
        accountCard.addView(Miuix.arrowRow(this, colors, getString(R.string.payment_password), null, () -> openWeb(PASSWORD_URL)));
        accountCard.addView(Miuix.arrowRow(this, colors, getString(R.string.deduction), null, () -> openWeb(DEDUCTION_URL)));
        accountCard.addView(Miuix.arrowRow(this, colors, getString(R.string.smart_settings), null, () ->
                launchIntent(new Intent(Intent.ACTION_VIEW, Uri.parse("tsmclient://card?type=0&action=uni_settings"))
                        .setComponent(new ComponentName(Routes.PACKAGE, Routes.PACKAGE + ".ui.MainActivity")))));
        Miuix.addCard(body, this, accountCard);

        // About card
        LinearLayout aboutCard = Miuix.card(this, colors);
        aboutCard.addView(Miuix.arrowRow(this, colors, getString(R.string.about), null, () ->
                startActivity(new Intent(this, AboutActivity.class).putExtra("embedded", true))));
        Miuix.addCard(body, this, aboutCard);

        setContentView(scaffold.root);
        Miuix.applySystemBars(this, colors);
    }

    @Override protected void onResume() {
        super.onResume();
        if (renderedProtection != null && !renderedProtection.equals(Auth.mode(this)) && !isFinishing()) {
            recreate();
        }
    }

    private void setProtection(int index) {
        String next = index == 0 ? "off" : index == 1 ? "biometric" : "pattern";
        if (Auth.mode(this).equals(next)) return;
        if (index == 0) {
            Auth.prefs(this).edit().clear().apply();
            WalletApp.unlocked = true;
            recreate();
        } else if (index == 1) {
            Auth.biometric(this, () -> {
                Auth.prefs(this).edit().putString("mode", "biometric").remove("hash").remove("salt").apply();
                WalletApp.unlocked = true;
                recreate();
            }, () -> {});
        } else {
            setupPattern();
        }
    }

    private void setupPattern() {
        startActivity(new Intent(this, PatternActivity.class).putExtra("setup", true).putExtra("embedded", true));
    }

    private boolean smartCardInstalled() {
        try { return getPackageManager().getApplicationInfo(Routes.PACKAGE, 0).enabled; }
        catch (PackageManager.NameNotFoundException e) { return false; }
    }

    private void launchWallet(int index) {
        if (!smartCardInstalled()) {
            new AlertDialog.Builder(this).setTitle(getString(R.string.smart_unavailable))
                    .setMessage(getString(R.string.smart_install))
                    .setPositiveButton(getString(R.string.ok), null).show();
            return;
        }
        try { startActivity(Routes.intent(index)); }
        catch (ActivityNotFoundException | SecurityException e) {
            new AlertDialog.Builder(this).setTitle(getString(R.string.cannot_open))
                    .setMessage(getString(R.string.smart_route_error))
                    .setPositiveButton(getString(R.string.app_info), (d, w) -> {
                        try { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + Routes.PACKAGE))); }
                        catch (ActivityNotFoundException ignored) {}
                    }).setNegativeButton(getString(R.string.close), null).show();
        }
    }

    private void openAccount() {
        launchIntent(new Intent("com.xiaomi.account.action.MI_ACCOUNT_SETTINGS").setPackage("com.xiaomi.account"));
    }

    private void openWeb(String url) {
        launchIntent(new Intent().setComponent(new ComponentName("com.xiaomi.account", "com.xiaomi.account.ui.PassportJsbWebViewActivity"))
                .putExtra("url", url)
                .putExtra("cookie_fill_cookie_set_url", "https://m.mipay.com")
                .putExtra("cookie_fill_login_service_id", "mipaycom")
                .putExtra("cookie_fill_account_device_params", true)
                .putExtra("action_bar_style", "native")
                .putExtra("action_bar_title", PASSWORD_URL.equals(url) ? getString(R.string.payment_password) : getString(R.string.deduction_title)));
    }

    private void launchIntent(Intent intent) {
        try { startActivity(intent); }
        catch (ActivityNotFoundException | SecurityException e) {
            new AlertDialog.Builder(this).setTitle(getString(R.string.cannot_open))
                    .setMessage(getString(R.string.component_error))
                    .setPositiveButton(getString(R.string.ok), null).show();
        }
    }
}
