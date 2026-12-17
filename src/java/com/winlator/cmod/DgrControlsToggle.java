package com.winlator.cmod;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;

public final class DgrControlsToggle {
    private static final Paint FILL_PAINT = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint STROKE_PAINT = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint TEXT_PAINT = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final RectF RECT = new RectF();

    private static volatile boolean controlsHidden = false;
    private static int activePointerId = -1;

    static {
        FILL_PAINT.setStyle(Paint.Style.FILL);
        STROKE_PAINT.setStyle(Paint.Style.STROKE);
        TEXT_PAINT.setTextAlign(Paint.Align.CENTER);
        TEXT_PAINT.setFakeBoldText(true);
    }

    public static boolean isHidden() {
        return controlsHidden;
    }

    public static void reset() {
        controlsHidden = false;
        activePointerId = -1;
    }

    private static void computeRect(int width, int height, RectF out) {
        float btnH = Math.max(54f, Math.min(height * 0.088f, 118f));
        float btnW = btnH * 1.38f;
        float marginX = Math.max(18f, width * 0.016f);
        float centerY = height * 0.14f;
        float top = Math.max(16f, centerY - btnH * 0.5f);
        out.set(marginX, top, marginX + btnW, top + btnH);
    }

    public static void drawButton(Canvas canvas, int width, int height) {
        if (canvas == null || width <= 0 || height <= 0) return;
        computeRect(width, height, RECT);
        float radius = RECT.height() * 0.24f;
        boolean hidden = controlsHidden;

        FILL_PAINT.setColor(hidden ? 0x4812161C : 0x7A12161C);
        canvas.drawRoundRect(RECT, radius, radius, FILL_PAINT);

        STROKE_PAINT.setStrokeWidth(Math.max(2f, RECT.height() * 0.032f));
        STROKE_PAINT.setColor(hidden ? 0x6EE0E8F0 : 0xA8E0E8F0);
        canvas.drawRoundRect(RECT, radius, radius, STROKE_PAINT);

        TEXT_PAINT.setColor(hidden ? 0xA8FFFFFF : 0xE8FFFFFF);
        TEXT_PAINT.setTextSize(RECT.height() * 0.34f);
        Paint.FontMetrics fm = TEXT_PAINT.getFontMetrics();
        float textY = RECT.centerY() - (fm.ascent + fm.descent) * 0.5f;
        canvas.drawText(hidden ? "HIỆN" : "ẨN", RECT.centerX(), textY, TEXT_PAINT);
    }

    /**
     * Returns:
     *   0 = not handled by toggle button (normal dispatch)
     *   1 = consumed by toggle button (do not forward to game/elements; no state flip)
     *   2 = consumed AND just toggled to HIDDEN (caller should release active controls & invalidate)
     *   3 = consumed AND just toggled to VISIBLE (caller should invalidate)
     */
    public static int handleTouch(MotionEvent event, int width, int height) {
        if (event == null || width <= 0 || height <= 0) return 0;
        int action = event.getActionMasked();
        int idx = event.getActionIndex();
        int pid = event.getPointerId(idx);

        if (action == MotionEvent.ACTION_CANCEL) {
            if (activePointerId != -1) {
                activePointerId = -1;
                return 1;
            }
            return 0;
        }

        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
            computeRect(width, height, RECT);
            float pad = Math.max(12f, RECT.height() * 0.15f);
            float x = event.getX(idx);
            float y = event.getY(idx);
            if (x >= RECT.left - pad && x <= RECT.right + pad
                    && y >= RECT.top - pad && y <= RECT.bottom + pad) {
                activePointerId = pid;
                controlsHidden = !controlsHidden;
                return controlsHidden ? 2 : 3;
            }
            return 0;
        }

        if (activePointerId != -1) {
            if (action == MotionEvent.ACTION_MOVE) {
                if (event.findPointerIndex(activePointerId) >= 0 && event.getPointerCount() == 1) {
                    return 1;
                }
                return 0;
            }
            if ((action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP)
                    && pid == activePointerId) {
                activePointerId = -1;
                return 1;
            }
        }
        return 0;
    }
}
