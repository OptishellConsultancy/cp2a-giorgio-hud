package hud.back;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.View;

/** Animated backdrop and glitching title, drawn by hand. Redraws only while on screen. */
final class NeonView extends View {
    static final int YELLOW = 0xFFFCEE0A, BLACK = 0xFF0A0A0F, CYAN = 0xFF02D7F2, RED = 0xFFFF2A6D;
    private static final long FRAME_MS = 33;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final boolean title;

    NeonView(Context context, boolean title) {
        super(context);
        this.title = title;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        long t = SystemClock.uptimeMillis();
        if (title) drawTitle(canvas, t);
        else drawBackdrop(canvas, t);
        postInvalidateDelayed(FRAME_MS);
    }

    private void drawBackdrop(Canvas canvas, long t) {
        int w = getWidth(), h = getHeight();
        canvas.drawColor(BLACK);
        // Perspective floor rolling towards the viewer.
        float horizon = h * 0.45f;
        paint.setStrokeWidth(2);
        paint.setColor(0x3802D7F2);
        for (int i = -12; i <= 12; i++) {
            canvas.drawLine(w / 2f + i * 22, horizon, w / 2f + i * 220, h, paint);
        }
        float roll = (t % 1200) / 1200f;
        for (int i = 0; i < 10; i++) {
            float depth = (i + roll) / 10f;
            float y = horizon + (h - horizon) * depth * depth;
            canvas.drawLine(0, y, w, y, paint);
        }
        // Scan line sweeping down, with a fading tail.
        float scan = (t % 3200) / 3200f * (h + 80);
        for (int i = 0; i < 8; i++) {
            paint.setColor(((40 - i * 5) << 24) | 0xFCEE0A);
            canvas.drawRect(0, scan - i * 8 - 8, w, scan - i * 8, paint);
        }
        // Hazard stripes down both edges.
        paint.setColor(0x55FCEE0A);
        paint.setStrokeWidth(10);
        float slide = (t % 900) / 900f * 36;
        canvas.save();
        canvas.clipRect(0, 0, 18, h);
        for (float y = slide - 36; y < h + 36; y += 36) canvas.drawLine(-4, y + 22, 22, y - 4, paint);
        canvas.restore();
        canvas.save();
        canvas.clipRect(w - 18, 0, w, h);
        for (float y = slide - 36; y < h + 36; y += 36) canvas.drawLine(w - 22, y - 4, w + 4, y + 22, paint);
        canvas.restore();
    }

    private void drawTitle(Canvas canvas, long t) {
        float w = getWidth(), h = getHeight(), cx = w / 2f;
        float cut = 36, left = 60, right = w - 60;
        path.rewind();
        path.moveTo(left, 8);
        path.lineTo(right - cut, 8);
        path.lineTo(right, 8 + cut);
        path.lineTo(right, h - 8);
        path.lineTo(left + cut, h - 8);
        path.lineTo(left, h - 8 - cut);
        path.close();
        paint.setColor(YELLOW);
        canvas.drawPath(path, paint);

        paint.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD_ITALIC));
        paint.setTextSize(64);
        paint.setTextAlign(Paint.Align.CENTER);
        String text = "ANDROID AUTO PATCHER";
        float y = h / 2f + 22;
        boolean glitch = t % 2400 < 260;
        float jolt = glitch ? (float) Math.sin(t * 0.9) * 14 : 3;
        paint.setColor(CYAN);
        canvas.drawText(text, cx - jolt, y, paint);
        paint.setColor(RED);
        canvas.drawText(text, cx + jolt, y, paint);
        paint.setColor(BLACK);
        canvas.drawText(text, cx, y, paint);
        if (glitch) {
            // Slice a band of the title sideways.
            float band = 20 + (t / 60 % 5) * (h - 60) / 5;
            canvas.save();
            canvas.clipRect(left, band, right, band + 14);
            canvas.drawColor(YELLOW);
            canvas.drawText(text, cx + jolt * 2, y, paint);
            canvas.restore();
        }
    }
}
