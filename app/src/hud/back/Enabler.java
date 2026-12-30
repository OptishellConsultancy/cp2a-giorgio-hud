package hud.back;

import android.content.ContentResolver;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;

/**
 * Switches the Back service on. The box looks for accessibility services before
 * storage is unlocked at boot, skips ours and never looks again, so the setting
 * has to be taken out and put back. Needs, once, from a computer:
 *   adb shell pm grant hud.back android.permission.WRITE_SECURE_SETTINGS
 */
final class Enabler {
    private static final String TAG = "HudBack";
    private static final int ATTEMPTS = 3;
    private static final long WAIT_MS = 2500;

    static void ensureOn(Context context, Runnable done) {
        attempt(context.getApplicationContext(), new Handler(Looper.getMainLooper()), 1, done);
    }

    private static void attempt(Context context, Handler handler, int number, Runnable done) {
        if (BackService.connected || number > ATTEMPTS
                || context.checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS")
                        != PackageManager.PERMISSION_GRANTED) {
            Log.i(TAG, "startup switch-on: connected=" + BackService.connected);
            done.run();
            return;
        }
        ContentResolver resolver = context.getContentResolver();
        String ours = context.getPackageName() + "/" + BackService.class.getName();
        // Other apps' accessibility services stay listed.
        StringBuilder others = new StringBuilder();
        String current = Settings.Secure.getString(resolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (current != null) {
            for (String one : current.split(":")) {
                if (one.isEmpty() || one.startsWith(context.getPackageName() + "/")) continue;
                others.append(one).append(':');
            }
        }
        Log.i(TAG, "startup switch-on: attempt " + number);
        Settings.Secure.putString(resolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, others.toString());
        handler.postDelayed(() -> {
            Settings.Secure.putString(resolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, others + ours);
            Settings.Secure.putInt(resolver, Settings.Secure.ACCESSIBILITY_ENABLED, 1);
            handler.postDelayed(() -> attempt(context, handler, number + 1, done), WAIT_MS);
        }, 500);
    }
}
