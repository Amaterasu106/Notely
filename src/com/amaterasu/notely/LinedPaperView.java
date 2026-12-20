package com.amaterasu.notely;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;

/**
 * Onboarding yellow lined notepad background with binder holes, rotated outlined
 * NOTES typography, and a peeled corner.
 */
public class LinedPaperView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    public LinedPaperView(Context ctx) {
        super(ctx);
    }

    @Override
    protected void onDraw(Canvas c) {
        int w = getWidth();
        int h = getHeight();
        c.drawColor(ThemeManager.PAPER_NOTE_YELLOW);

        // Horizontal ruled lines
        p.setColor(0x47B49814);
        p.setStrokeWidth(UiKit.dpf(getContext(), 1));
        int step = UiKit.dp(getContext(), 28);
        for (int y = step; y < h; y += step) {
            c.drawLine(0, y, w, y, p);
        }

        // Left spiral binder holes
        int holeR = UiKit.dp(getContext(), 8);
        int holeX = UiKit.dp(getContext(), 22);
        int count = 13;
        int topPad = UiKit.dp(getContext(), 64);
        int usableH = Math.max(1, h - topPad * 2);
        for (int i = 0; i < count; i++) {
            float cy = topPad + (usableH * i / (float) (count - 1));
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.WHITE);
            c.drawCircle(holeX, cy, holeR, p);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(0x28000000);
            p.setStrokeWidth(UiKit.dpf(getContext(), 1));
            c.drawCircle(holeX, cy, holeR, p);
        }

        // Rotated outlined display text
        c.save();
        c.translate(w * 0.14f, h * 0.34f);
        c.rotate(-10f);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(ThemeManager.INK);
        p.setStrokeWidth(UiKit.dpf(getContext(), 2.2f));
        p.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        float textSize = Math.min(w * 0.18f, UiKit.dpf(getContext(), 62));
        p.setTextSize(textSize);
        c.drawText("NOTES", 0, 0, p);
        c.drawText("NOTES N", -textSize * 0.45f, textSize * 0.98f, p);
        c.drawText("NOTES", 0, textSize * 1.96f, p);
        c.restore();

        // Peeled bottom-right corner
        float peel = UiKit.dpf(getContext(), 86);
        path.reset();
        path.moveTo(w - peel, h);
        path.lineTo(w, h - peel);
        path.lineTo(w, h);
        path.close();
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(w - peel, h - peel, w, h,
                new int[]{0xFFF5E25B, 0xFFE7CE32, 0xFFFFF9C4, 0xFFFFFFFF},
                new float[]{0f, 0.45f, 0.65f, 1f}, Shader.TileMode.CLAMP));
        c.drawPath(path, p);
        p.setShader(null);
    }
}
