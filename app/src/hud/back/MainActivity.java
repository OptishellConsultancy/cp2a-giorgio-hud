package hud.back;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** The app's screen: whether the service is on, and what it does. */
public class MainActivity extends Activity {
    private static final long STARTUP_MS = 120_000;

    private TextView status;
    private ScrollView scroll;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER_HORIZONTAL);
        page.setPadding(0, 16, 0, 40);

        page.addView(new NeonView(this, true), new LinearLayout.LayoutParams(-1, 130));
        status = text(page, "", 26, NeonView.CYAN, true);
        status.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        ObjectAnimator pulse = ObjectAnimator.ofFloat(status, View.ALPHA, 1f, 0.35f);
        pulse.setDuration(800);
        pulse.setRepeatMode(ValueAnimator.REVERSE);
        pulse.setRepeatCount(ValueAnimator.INFINITE);
        pulse.start();

        panel(page, 0, "WHAT IT DOES",
                "Tilting the knob left used to throw you out of Android Auto.\n"
                        + "Now Android Auto comes straight back.");
        panel(page, 1, "TILT LEFT",
                "Map  ▸  small player  ▸  apps page\n"
                        + "Any other screen  ▸  map + music");
        panel(page, 2, "THEN", "Turn the knob to move, press to choose.");
        panel(page, 3, "EXIT TO THE APP SCREEN",
                "Tilt left, then tilt again as soon as\nAndroid Auto reappears (within 2.5 s).");
        panel(page, 4, "LIMITS",
                "Tilt right, up and down send the box nothing.\n"
                        + "After a restart the patcher switches itself on.");

        scroll = new ScrollView(this);
        scroll.addView(page);
        FrameLayout root = new FrameLayout(this);
        root.addView(new NeonView(this, false));
        root.addView(scroll);
        setContentView(root);
    }

    /** The car's knob sends Tab clockwise and Shift+Tab anticlockwise: scroll with it. */
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getKeyCode() != KeyEvent.KEYCODE_TAB) return super.dispatchKeyEvent(event);
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            scroll.smoothScrollBy(0, event.isShiftPressed() ? -90 : 90);
        }
        return true;
    }

    /** A centred box with a neon edge that slides in after the ones above it. */
    private void panel(LinearLayout page, int order, String heading, String body) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(24, 12, 24, 16);
        GradientDrawable edge = new GradientDrawable();
        edge.setColor(0xD9101018);
        edge.setStroke(2, order % 2 == 0 ? NeonView.CYAN : NeonView.RED);
        edge.setCornerRadii(new float[] {0, 0, 28, 28, 0, 0, 28, 28});
        box.setBackground(edge);
        text(box, "// " + heading + " //", 26, NeonView.YELLOW, true);
        text(box, body, 22, Color.WHITE, false);

        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(860, -2);
        size.topMargin = 18;
        page.addView(box, size);
        box.setAlpha(0f);
        box.setTranslationX(order % 2 == 0 ? -220 : 220);
        box.animate().alpha(1f).translationX(0).setStartDelay(150 + order * 140L).setDuration(380);
    }

    private TextView text(LinearLayout parent, String value, int size, int colour, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(colour);
        view.setGravity(Gravity.CENTER);
        view.setTypeface(Typeface.create("sans-serif-condensed", bold ? Typeface.BOLD : Typeface.NORMAL));
        if (bold) view.setShadowLayer(14, 0, 0, colour);
        view.setPadding(8, 8, 8, 4);
        parent.addView(view, new LinearLayout.LayoutParams(-1, -2));
        return view;
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Opened by the box as its startup app: switch on, then get out of the way.
        boolean startup = SystemClock.elapsedRealtime() < STARTUP_MS;
        Enabler.ensureOn(this, () -> {
            showStatus();
            if (startup && BackService.connected) openAndroidAuto();
        });
        KeepOnJob.schedule(this);
        showStatus();
    }

    private void openAndroidAuto() {
        startActivity(new Intent()
                .setComponent(new ComponentName("com.liaoyuan.mylink",
                        "com.liaoyuan.mylink.MainActivity"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    private void showStatus() {
        String enabled = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        boolean on = enabled != null && enabled.contains(getPackageName() + "/");
        status.setText(on ? "◢ SYSTEM ONLINE ◣" : "◢ OFFLINE · TAP TO SWITCH ON ◣");
        int colour = on ? NeonView.CYAN : NeonView.RED;
        status.setTextColor(colour);
        status.setShadowLayer(14, 0, 0, colour);
    }
}
