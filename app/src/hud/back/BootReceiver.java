package hud.back;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Runs after a box restart and after an app update. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        PendingResult pending = goAsync();
        Enabler.ensureOn(context, pending::finish);
    }
}
