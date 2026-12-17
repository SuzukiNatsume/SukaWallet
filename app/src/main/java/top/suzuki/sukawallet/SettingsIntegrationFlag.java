package top.suzuki.sukawallet;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;

/**
 * Inert manifest component toggled via PackageManager as a zero-IPC persistent flag
 * indicating whether the user enabled System Settings integration under LSPosed.
 */
public final class SettingsIntegrationFlag extends Service {
    @Override public IBinder onBind(Intent intent) {
        return null;
    }
}
