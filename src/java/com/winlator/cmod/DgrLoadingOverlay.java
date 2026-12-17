package com.winlator.cmod;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.View;

public final class DgrLoadingOverlay {
    private static final long MIN_FREE_DISMISS_MS = 3500L;
    private static final long MIN_TRANSITION_DISMISS_MS = 1800L;
    private static final long MIN_TOUCH_DISMISS_MS = 6000L;
    private static final long FREE_SETTLE_DELAY_MS = 900L;
    private static final long MAX_DISPLAY_MS = 45000L;
    private static final long FADE_DURATION_MS = 450L;

    private static final Paint BG_PAINT = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint BORDER_PAINT = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint TRACK_PAINT = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint ARC_PAINT = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint TITLE_PAINT = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint SUB_PAINT = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final RectF CARD_RECT = new RectF();
    private static final RectF SPIN_RECT = new RectF();

    private static volatile boolean active = false;
    private static volatile boolean startedThisSession = false;
    private static volatile boolean sawLockedCursor = false;
    private static volatile long startMs = 0L;
    private static volatile long fadeStartMs = 0L;
    private static volatile View attachedView = null;

    static {
        BG_PAINT.setStyle(Paint.Style.FILL);
        BORDER_PAINT.setStyle(Paint.Style.STROKE);
        TRACK_PAINT.setStyle(Paint.Style.STROKE);
        ARC_PAINT.setStyle(Paint.Style.STROKE);
        ARC_PAINT.setStrokeCap(Paint.Cap.ROUND);
        TITLE_PAINT.setFakeBoldText(true);
        TITLE_PAINT.setTextAlign(Paint.Align.LEFT);
        SUB_PAINT.setTextAlign(Paint.Align.LEFT);
    }

    public static void start() {
        start(null);
    }

    public static void start(View view) {
        if (view != null) {
            attachedView = view;
        }
        if (startedThisSession) {
            View v = attachedView;
            if (v != null && active) v.postInvalidate();
            return;
        }
        startedThisSession = true;
        startMs = SystemClock.uptimeMillis();
        fadeStartMs = 0L;
        sawLockedCursor = false;
        active = true;
        View v = attachedView;
        if (v != null) {
            v.postInvalidate();
        }
    }

    public static void reset() {
        active = false;
        startedThisSession = false;
        sawLockedCursor = false;
        startMs = 0L;
        fadeStartMs = 0L;
        attachedView = null;
    }

    public static void onCursorState(boolean isFree) {
        if (!active) return;
        if (!isFree) {
            sawLockedCursor = true;
            return;
        }
        long now = SystemClock.uptimeMillis();
        long elapsed = now - startMs;
        if (elapsed >= MIN_FREE_DISMISS_MS || (sawLockedCursor && elapsed >= MIN_TRANSITION_DISMISS_MS)) {
            scheduleFade(now + FREE_SETTLE_DELAY_MS);
        }
    }

    public static void onUserTouchDown() {
        if (!active) return;
        long now = SystemClock.uptimeMillis();
        if (now - startMs >= MIN_TOUCH_DISMISS_MS) {
            scheduleFade(now);
        }
    }

    private static void scheduleFade(long targetFadeStartMs) {
        long cur = fadeStartMs;
        if (cur == 0L || targetFadeStartMs < cur) {
            fadeStartMs = targetFadeStartMs;
        }
    }

    public static void draw(Canvas canvas, int width, int height, View view) {
        if (view != null) {
            attachedView = view;
        }
        if (!active || canvas == null || width <= 0 || height <= 0) {
            return;
        }

        long now = SystemClock.uptimeMillis();
        long elapsed = now - startMs;
        if (elapsed < 0L) elapsed = 0L;

        if (fadeStartMs == 0L && elapsed >= MAX_DISPLAY_MS) {
            fadeStartMs = now;
        }

        float alpha = 1.0f;
        long fs = fadeStartMs;
        if (fs != 0L && now >= fs) {
            long fadeElapsed = now - fs;
            if (fadeElapsed >= FADE_DURATION_MS) {
                active = false;
                return;
            }
            alpha = 1.0f - ((float) fadeElapsed / (float) FADE_DURATION_MS);
            if (alpha < 0.0f) alpha = 0.0f;
        }

        int sec = (int) (elapsed / 1000L) + 1;
        int dotCount = (int) ((elapsed / 450L) % 4L);
        String dots = dotCount == 0 ? "" : (dotCount == 1 ? "." : (dotCount == 2 ? ".." : "..."));
        String title = "Chờ xíu, load khúc này hơi lâu" + dots;
        String titleMeasureRef = "Chờ xíu, load khúc này hơi lâu...";
        String sub = "Đang nạp dữ liệu & shader (" + sec + "s) — không phải bị đơ đâu nhé";

        float scale = Math.max(0.75f, Math.min(height / 1080.0f, 1.35f));
        float titleSize = 32.0f * scale;
        float subSize = 23.0f * scale;
        float spinRadius = 18.0f * scale;
        float spinStroke = 4.2f * scale;
        float padH = 32.0f * scale;
        float padV = 22.0f * scale;
        float gapSpin = 22.0f * scale;
        float lineGap = 8.0f * scale;
        float cornerR = 18.0f * scale;

        TITLE_PAINT.setTextSize(titleSize);
        SUB_PAINT.setTextSize(subSize);

        float textW = Math.max(TITLE_PAINT.measureText(titleMeasureRef), SUB_PAINT.measureText(sub));
        float maxCardW = width * 0.78f;
        float contentW = spinRadius * 2.0f + gapSpin + textW;
        float cardW = Math.min(maxCardW, contentW + padH * 2.0f);

        // Shrink text cleanly if screen is very narrow
        if (contentW + padH * 2.0f > maxCardW) {
            float shrink = (maxCardW - padH * 2.0f - spinRadius * 2.0f - gapSpin) / Math.max(1.0f, textW);
            shrink = Math.max(0.65f, shrink);
            TITLE_PAINT.setTextSize(titleSize * shrink);
            SUB_PAINT.setTextSize(subSize * shrink);
            textW = Math.max(TITLE_PAINT.measureText(titleMeasureRef), SUB_PAINT.measureText(sub));
            cardW = Math.min(maxCardW, spinRadius * 2.0f + gapSpin + textW + padH * 2.0f);
        }

        Paint.FontMetrics titleFm = TITLE_PAINT.getFontMetrics();
        Paint.FontMetrics subFm = SUB_PAINT.getFontMetrics();
        float titleH = titleFm.descent - titleFm.ascent;
        float subH = subFm.descent - subFm.ascent;
        float blockH = titleH + lineGap + subH;
        float cardH = Math.max(spinRadius * 2.0f, blockH) + padV * 2.0f;

        float left = (width - cardW) * 0.5f;
        float top = (height - cardH) * 0.5f;
        CARD_RECT.set(left, top, left + cardW, top + cardH);

        int aBg = Math.round(0xD4 * alpha);
        int aBorder = Math.round(0x62 * alpha);
        int aTrack = Math.round(0x38 * alpha);
        int aArc = Math.round(0xEB * alpha);
        int aTitle = Math.round(0xF0 * alpha);
        int aSub = Math.round(0xC8 * alpha);

        BG_PAINT.setColor((aBg << 24) | 0x12161C);
        canvas.drawRoundRect(CARD_RECT, cornerR, cornerR, BG_PAINT);

        BORDER_PAINT.setStrokeWidth(Math.max(2.0f, 2.2f * scale));
        BORDER_PAINT.setColor((aBorder << 24) | 0xE0E8F0);
        canvas.drawRoundRect(CARD_RECT, cornerR, cornerR, BORDER_PAINT);

        float spinCx = left + padH + spinRadius;
        float spinCy = top + cardH * 0.5f;
        SPIN_RECT.set(spinCx - spinRadius, spinCy - spinRadius, spinCx + spinRadius, spinCy + spinRadius);

        TRACK_PAINT.setStrokeWidth(spinStroke);
        TRACK_PAINT.setColor((aTrack << 24) | 0xFFFFFF);
        canvas.drawOval(SPIN_RECT, TRACK_PAINT);

        ARC_PAINT.setStrokeWidth(spinStroke);
        ARC_PAINT.setColor((aArc << 24) | 0xFFFFFF);
        float sweepAngle = (elapsed * 0.36f) % 360.0f;
        canvas.drawArc(SPIN_RECT, sweepAngle - 90.0f, 250.0f, false, ARC_PAINT);

        float textX = spinCx + spinRadius + gapSpin;
        float blockTop = top + (cardH - blockH) * 0.5f;
        float titleBaseline = blockTop - titleFm.ascent;
        float subBaseline = blockTop + titleH + lineGap - subFm.ascent;

        TITLE_PAINT.setColor((aTitle << 24) | 0xFFFFFF);
        canvas.drawText(title, textX, titleBaseline, TITLE_PAINT);

        SUB_PAINT.setColor((aSub << 24) | 0xD2DCE8);
        canvas.drawText(sub, textX, subBaseline, SUB_PAINT);

        if (view != null) {
            view.postInvalidateDelayed(33L);
        }
    }
}
