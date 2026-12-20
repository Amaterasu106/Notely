package com.amaterasu.notely;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/**
 * Translucent washi tape strip drawn natively to give sticky/polaroid notes tactile depth.
 */
public class WashiTapeView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rf = new RectF();

    public WashiTapeView(Context ctx, String variant, float degrees) {
        super(ctx);
        int color = 0xBBFF6E78; // rose/coral tape
        if ("mint".equals(variant)) color = 0xB04AD29B;
        else if ("orange".equals(variant)) color = 0xBBFF9838;
        paint.setColor(color);
        setRotation(degrees);
    }

    @Override
    protected void onDraw(Canvas c) {
        rf.set(0, 0, getWidth(), getHeight());
        float r = UiKit.dpf(getContext(), 2.5f);
        c.drawRoundRect(rf, r, r, paint);
    }
}
