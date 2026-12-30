package hud.back;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.Path;
import android.hardware.HardwareBuffer;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.Display;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

/**
 * Makes the car's Back button close the current Android Auto sub-screen.
 *
 * If Back reaches the key filter, it is swallowed and replaced by a tap on screen.
 * If the box exits to its launcher anyway, Android Auto is reopened and then tapped.
 */
public class BackService extends AccessibilityService {
    private static final String TAG = "HudBack";
    private static final String AA = "com.liaoyuan.mylink";
    private static final String LAUNCHER = "com.android.launcher3";
    /** A second Back inside this window really leaves Android Auto. */
    private static final long LEAVE_WINDOW_MS = 2500;
    /** Sidebar buttons on the box's 1280x480 screen. */
    private static final int SIDEBAR_X = 1240, APPS_Y = 436;
    /** The small player card's two page dots. Tapping one moves the knob there. */
    private static final int DOT_PLAYER_X = 372, DOT_OTHER_X = 390, DOT_Y = 38;
    private static final long NEXT_TAP_MS = 700;
    private static final long REOPEN_SETTLE_MS = 550;
    /** Android 12 refuses screenshots closer together than about a second. */
    private static final long RETRY_MS = 1100;

    static volatile boolean connected;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private String foreground = "";
    private long lastBack;
    private long lastExit;
    private long leaveUntil;
    private boolean swallowing;
    /** Set after moving the knob to the small player, so the next tilt moves on. */
    private boolean onPlayer;

    /** adb-only test hook: does what a Back press does, without the key. */
    private final BroadcastReceiver test = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            goBack();
        }
    };

    @Override
    protected void onServiceConnected() {
        registerReceiver(test, new IntentFilter("hud.back.TEST"), "android.permission.DUMP", null);
        // No window event arrives for an app that is already open.
        foreground = AA;
        connected = true;
        Log.i(TAG, "connected");
    }

    @Override
    public void onDestroy() {
        connected = false;
        unregisterReceiver(test);
        super.onDestroy();
    }

    @Override
    protected boolean onKeyEvent(KeyEvent event) {
        // Logged so a press in the car shows whether Back gets this far.
        Log.i(TAG, "key " + event.getKeyCode() + " scan " + event.getScanCode()
                + " action " + event.getAction() + " foreground " + foreground);
        if (event.getKeyCode() != KeyEvent.KEYCODE_BACK) return false;
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            if (event.getRepeatCount() > 0) return swallowing;
            long now = SystemClock.uptimeMillis();
            boolean twice = now - lastBack < LEAVE_WINDOW_MS;
            if (twice) leaveUntil = now + LEAVE_WINDOW_MS;
            swallowing = AA.equals(foreground) && !twice;
            lastBack = now;
            return swallowing;
        }
        if (!swallowing) return false;
        swallowing = false;
        goBack();
        return true;
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        CharSequence name = event.getPackageName();
        if (name == null) return;
        String pkg = name.toString();
        // Overlays (status bar, keyboard, floating ball) do not change which app is open.
        if (!pkg.equals(AA) && !pkg.equals(LAUNCHER)) return;
        boolean exited = AA.equals(foreground) && LAUNCHER.equals(pkg);
        foreground = pkg;
        if (!exited) return;
        long now = SystemClock.uptimeMillis();
        boolean meantIt = now < leaveUntil || now - lastExit < LEAVE_WINDOW_MS;
        lastExit = now;
        if (meantIt) {
            Log.i(TAG, "second exit: staying on the launcher");
            return;
        }
        Log.i(TAG, "exit seen: reopening");
        startActivity(new Intent()
                .setComponent(new ComponentName(AA, AA + ".MainActivity"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        handler.postDelayed(this::goBack, REOPEN_SETTLE_MS);
    }

    @Override
    public void onInterrupt() {
    }

    private void goBack() {
        capture(true);
    }

    private void capture(boolean retry) {
        final long asked = SystemClock.uptimeMillis();
        takeScreenshot(Display.DEFAULT_DISPLAY, getMainExecutor(), new TakeScreenshotCallback() {
            @Override
            public void onSuccess(ScreenshotResult result) {
                HardwareBuffer buffer = result.getHardwareBuffer();
                Bitmap hardware = Bitmap.wrapHardwareBuffer(buffer, result.getColorSpace());
                Bitmap screen = hardware.copy(Bitmap.Config.ARGB_8888, false);
                buffer.close();
                long got = SystemClock.uptimeMillis();
                boolean done = tapWayBack(screen);
                Log.i(TAG, "screenshot " + (got - asked) + "ms, match "
                        + (SystemClock.uptimeMillis() - got) + "ms");
                if (!done && retry) {
                    handler.postDelayed(() -> capture(false), RETRY_MS);
                }
            }

            @Override
            public void onFailure(int error) {
                Log.w(TAG, "screenshot failed " + error);
            }
        });
    }

    /**
     * Tilt left steps round: map, then the small player, then the apps page.
     * Anywhere else it goes back. Returns false if Android Auto is not on screen yet.
     */
    private boolean tapWayBack(Bitmap screen) {
        int w = screen.getWidth(), h = screen.getHeight();
        if (w != 1280 || h != 480) {
            Log.w(TAG, "unexpected screen " + w + "x" + h);
            return true;
        }
        int[] lum = new int[w * h];
        screen.getPixels(lum, 0, w, 0, 0, w, h);
        for (int i = 0; i < lum.length; i++) {
            int c = lum[i];
            lum[i] = (((c >> 16) & 255) * 3 + ((c >> 8) & 255) * 6 + (c & 255)) / 10;
        }
        // The arrow only appears at the top left of the whole screen or of the right pane.
        int[] arrow = Matcher.find(lum, w, h, Glyphs.BACK_ARROW, 25, 30, 80, 65);
        if (arrow == null) arrow = Matcher.find(lum, w, h, Glyphs.BACK_ARROW, 440, 30, 480, 65);
        int[] split = Matcher.find(lum, w, h, Glyphs.SPLIT_VIEW, 1205, 400, 1250, 440);
        int[] grid = Matcher.find(lum, w, h, Glyphs.APP_GRID, 1205, 400, 1250, 440);
        int[] hit;
        String what;
        // Leaving an app in one step beats walking back through its screens.
        if (split != null) {
            hit = split;
            what = "split view";
        } else if (arrow != null) {
            hit = arrow;
            what = "back arrow";
        } else if (grid != null && !onPlayer) {
            // Turn the card's page over and back: the knob ends up on the player controls.
            hit = new int[] {DOT_OTHER_X, DOT_Y};
            what = "small player";
            handler.postDelayed(() -> tap(DOT_PLAYER_X, DOT_Y), NEXT_TAP_MS);
        } else if (grid != null) {
            hit = new int[] {SIDEBAR_X, APPS_Y};
            what = "app launcher";
        } else {
            Log.i(TAG, "nothing to go back from");
            return false;
        }
        onPlayer = what.equals("small player");
        Log.i(TAG, "tap " + what + " at " + hit[0] + "," + hit[1]);
        tap(hit[0], hit[1]);
        return true;
    }

    private void tap(int x, int y) {
        Path path = new Path();
        path.moveTo(x, y);
        dispatchGesture(new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(path, 0, 50))
                .build(), null, null);
    }
}
