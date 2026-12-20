package com.amaterasu.notely;

import android.app.AlertDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

public final class UiKit {
    private UiKit() {}

    public static int dp(Context ctx, float dp) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, ctx.getResources().getDisplayMetrics()));
    }

    public static int screenWidthDp(Context ctx) {
        return ctx.getResources().getConfiguration().screenWidthDp;
    }

    public static int gridColumns(Context ctx, int phoneCols, int tabletCols) {
        return screenWidthDp(ctx) >= 600 ? tabletCols : phoneCols;
    }

    public static int sidePaddingDp(Context ctx) {
        int sw = screenWidthDp(ctx);
        if (sw >= 840) return 36;
        if (sw >= 600) return 28;
        if (sw <= 340) return 14;
        return 18;
    }

    public static int navSafeBottomPx(Context ctx, int insetBottomPx) {
        return insetBottomPx + dp(ctx, 88);
    }

    /**
     * Theme-aware AlertDialog builder so text is always crisp in Dark & Light modes.
     */
    public static AlertDialog.Builder dialogBuilder(Context ctx, ThemeManager tm) {
        int themeRes = tm.isDark()
                ? android.R.style.Theme_DeviceDefault_Dialog_Alert
                : android.R.style.Theme_DeviceDefault_Light_Dialog_Alert;
        return new AlertDialog.Builder(ctx, themeRes);
    }

    /**
     * Memory-safe downsampled bitmap loader for sketch thumbnails & editor previews.
     */
    public static Bitmap decodeSampledBitmap(String path, int reqMaxPx) {
        if (path == null || path.isEmpty()) return null;
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
            int sample = 1;
            int maxDim = Math.max(bounds.outWidth, bounds.outHeight);
            while (maxDim / sample > reqMaxPx) {
                sample *= 2;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            return BitmapFactory.decodeFile(path, opts);
        } catch (OutOfMemoryError | Exception e) {
            return null;
        }
    }

    public static float dpf(Context ctx, float dp) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, ctx.getResources().getDisplayMetrics());
    }

    public static void haptic(View v) {
        v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
    }

    public static GradientDrawable roundRect(Context ctx, int fillColor, float radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setColor(fillColor);
        gd.setCornerRadius(dpf(ctx, radiusDp));
        return gd;
    }

    public static GradientDrawable roundRectStroke(Context ctx, int fillColor, float radiusDp, int strokeColor, float strokeDp) {
        GradientDrawable gd = roundRect(ctx, fillColor, radiusDp);
        gd.setStroke(Math.max(1, dp(ctx, strokeDp)), strokeColor);
        return gd;
    }

    public static RippleDrawable rippleRound(Context ctx, int fillColor, float radiusDp, int rippleColor) {
        GradientDrawable content = roundRect(ctx, fillColor, radiusDp);
        GradientDrawable mask = roundRect(ctx, Color.WHITE, radiusDp);
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), content, mask);
    }

    public static RippleDrawable rippleRoundStroke(Context ctx, int fillColor, float radiusDp, int strokeColor, float strokeDp, int rippleColor) {
        GradientDrawable content = roundRectStroke(ctx, fillColor, radiusDp, strokeColor, strokeDp);
        GradientDrawable mask = roundRect(ctx, Color.WHITE, radiusDp);
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), content, mask);
    }

    /**
     * Styles a note card with Soft Bento or true Outlined Neo (crisp offset hard shadow) aesthetic.
     */
    public static void applyCardStyle(View card, ThemeManager tm, int fillColor, float radiusDp, boolean interactive) {
        Context ctx = card.getContext();
        int ripple = tm.isDark() ? 0x22FFFFFF : 0x22141414;
        if (tm.isNeo()) {
            int stroke = tm.isDark() ? 0x44FFFFFF : 0xFF18181B;
            int shadowColor = tm.isDark() ? 0x77D8FA4E : 0xFF18181B;
            GradientDrawable shadow = roundRect(ctx, shadowColor, radiusDp);
            Drawable top = interactive
                    ? rippleRoundStroke(ctx, fillColor, radiusDp, stroke, 1.6f, ripple)
                    : roundRectStroke(ctx, fillColor, radiusDp, stroke, 1.6f);
            LayerDrawable layers = new LayerDrawable(new Drawable[]{shadow, top});
            int ox = dp(ctx, 2.5f);
            int oy = dp(ctx, 3.5f);
            layers.setLayerInset(0, ox, oy, 0, 0);
            layers.setLayerInset(1, 0, 0, ox, oy);
            card.setBackground(layers);
            card.setElevation(0f);
            card.setClipToOutline(false);
        } else {
            if (interactive) {
                card.setBackground(rippleRound(ctx, fillColor, radiusDp, ripple));
            } else {
                card.setBackground(roundRect(ctx, fillColor, radiusDp));
            }
            card.setElevation(dpf(ctx, tm.isDark() ? 1 : 2));
            card.setClipToOutline(true);
        }
    }

    public static TextView label(Context ctx, String text, float sp, int color, boolean bold) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTextColor(color);
        tv.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        return tv;
    }

    public static TextView monoLabel(Context ctx, String text, float sp, int color, boolean bold) {
        TextView tv = label(ctx, text, sp, color, bold);
        tv.setTypeface(Typeface.create("monospace", bold ? Typeface.BOLD : Typeface.NORMAL));
        return tv;
    }

    public static TextView pill(Context ctx, String text, int bg, int fg, float sp, int strokeColor) {
        TextView tv = label(ctx, text, sp, fg, true);
        tv.setGravity(Gravity.CENTER);
        int ph = dp(ctx, 12);
        int pv = dp(ctx, 6);
        tv.setPadding(ph, pv, ph, pv);
        if (strokeColor != 0) {
            tv.setBackground(rippleRoundStroke(ctx, bg, 999, strokeColor, 1f, 0x22000000));
        } else {
            tv.setBackground(rippleRound(ctx, bg, 999, 0x22000000));
        }
        return tv;
    }

    public static FrameLayout iconCircle(Context ctx, String iconType, int sizeDp, int bg, int fg, int strokeColor, View.OnClickListener onClick) {
        FrameLayout frame = new FrameLayout(ctx);
        int px = dp(ctx, sizeDp);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(px, px);
        frame.setLayoutParams(lp);
        if (strokeColor != 0) {
            frame.setBackground(rippleRoundStroke(ctx, bg, 999, strokeColor, 1f, 0x22000000));
        } else {
            frame.setBackground(rippleRound(ctx, bg, 999, 0x22000000));
        }
        IconView iv = new IconView(ctx, iconType, fg);
        int iconPx = dp(ctx, sizeDp * 0.48f);
        FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(iconPx, iconPx, Gravity.CENTER);
        frame.addView(iv, ilp);
        frame.setClickable(true);
        frame.setFocusable(true);
        if (onClick != null) {
            frame.setOnClickListener(v -> {
                haptic(v);
                onClick.onClick(v);
            });
        }
        return frame;
    }

    /**
     * Crisp vector-style Canvas icons so the APK has zero external icon library bloat.
     */
    public static class IconView extends View {
        private final String type;
        private int color;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fillP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF rf = new RectF();

        public IconView(Context ctx, String type, int color) {
            super(ctx);
            this.type = type;
            this.color = color;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
            fillP.setStyle(Paint.Style.FILL);
        }

        public void setIconColor(int color) {
            this.color = color;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            super.onDraw(c);
            float w = getWidth();
            float h = getHeight();
            float s = Math.min(w, h) / 24f;
            c.save();
            c.translate((w - 24f * s) / 2f, (h - 24f * s) / 2f);
            p.setColor(color);
            p.setStrokeWidth(2.1f * s);
            fillP.setColor(color);
            path.reset();

            switch (type) {
                case "back":
                    path.moveTo(15 * s, 5 * s);
                    path.lineTo(8 * s, 12 * s);
                    path.lineTo(15 * s, 19 * s);
                    c.drawPath(path, p);
                    break;
                case "plus":
                    c.drawLine(12 * s, 5 * s, 12 * s, 19 * s, p);
                    c.drawLine(5 * s, 12 * s, 19 * s, 12 * s, p);
                    break;
                case "search":
                    c.drawCircle(11 * s, 11 * s, 6.5f * s, p);
                    c.drawLine(16 * s, 16 * s, 20.5f * s, 20.5f * s, p);
                    break;
                case "bell":
                    path.moveTo(6 * s, 10 * s);
                    path.cubicTo(6 * s, 5 * s, 18 * s, 5 * s, 18 * s, 10 * s);
                    path.lineTo(19.5f * s, 16.5f * s);
                    path.lineTo(4.5f * s, 16.5f * s);
                    path.close();
                    c.drawPath(path, p);
                    rf.set(9.5f * s, 17 * s, 14.5f * s, 20.5f * s);
                    c.drawArc(rf, 0, 180, false, p);
                    break;
                case "share":
                    c.drawCircle(18 * s, 5.5f * s, 2.5f * s, p);
                    c.drawCircle(6 * s, 12 * s, 2.5f * s, p);
                    c.drawCircle(18 * s, 18.5f * s, 2.5f * s, p);
                    c.drawLine(8.3f * s, 10.8f * s, 15.7f * s, 6.8f * s, p);
                    c.drawLine(8.3f * s, 13.2f * s, 15.7f * s, 17.2f * s, p);
                    break;
                case "star":
                case "star_fill":
                    for (int i = 0; i < 10; i++) {
                        double a = -Math.PI / 2 + i * Math.PI / 5;
                        float r = (i % 2 == 0 ? 9f : 4f) * s;
                        float px = (float) (12 * s + Math.cos(a) * r);
                        float py = (float) (12 * s + Math.sin(a) * r);
                        if (i == 0) path.moveTo(px, py); else path.lineTo(px, py);
                    }
                    path.close();
                    if ("star_fill".equals(type)) c.drawPath(path, fillP);
                    else c.drawPath(path, p);
                    break;
                case "bookmark":
                case "bookmark_fill":
                    path.moveTo(6 * s, 3.5f * s);
                    path.lineTo(18 * s, 3.5f * s);
                    path.lineTo(18 * s, 20.5f * s);
                    path.lineTo(12 * s, 16 * s);
                    path.lineTo(6 * s, 20.5f * s);
                    path.close();
                    if ("bookmark_fill".equals(type)) c.drawPath(path, fillP);
                    else c.drawPath(path, p);
                    break;
                case "palette":
                    c.drawCircle(12 * s, 12 * s, 8.5f * s, p);
                    c.drawCircle(8.5f * s, 10 * s, 1.3f * s, fillP);
                    c.drawCircle(12 * s, 7.5f * s, 1.3f * s, fillP);
                    c.drawCircle(15.5f * s, 10 * s, 1.3f * s, fillP);
                    c.drawCircle(9.5f * s, 14.5f * s, 1.3f * s, fillP);
                    break;
                case "trash":
                    c.drawLine(4 * s, 7 * s, 20 * s, 7 * s, p);
                    c.drawLine(9 * s, 7 * s, 9 * s, 4 * s, p);
                    c.drawLine(9 * s, 4 * s, 15 * s, 4 * s, p);
                    c.drawLine(15 * s, 4 * s, 15 * s, 7 * s, p);
                    path.moveTo(6 * s, 7 * s);
                    path.lineTo(7 * s, 20 * s);
                    path.lineTo(17 * s, 20 * s);
                    path.lineTo(18 * s, 7 * s);
                    c.drawPath(path, p);
                    break;
                case "external":
                    c.drawLine(7 * s, 17 * s, 17 * s, 7 * s, p);
                    path.moveTo(9 * s, 7 * s);
                    path.lineTo(17 * s, 7 * s);
                    path.lineTo(17 * s, 15 * s);
                    c.drawPath(path, p);
                    break;
                case "grid":
                    rf.set(4 * s, 4 * s, 10.5f * s, 10.5f * s); c.drawRoundRect(rf, 1.8f * s, 1.8f * s, p);
                    rf.set(13.5f * s, 4 * s, 20 * s, 10.5f * s); c.drawRoundRect(rf, 1.8f * s, 1.8f * s, p);
                    rf.set(4 * s, 13.5f * s, 10.5f * s, 20 * s); c.drawRoundRect(rf, 1.8f * s, 1.8f * s, p);
                    rf.set(13.5f * s, 13.5f * s, 20 * s, 20 * s); c.drawRoundRect(rf, 1.8f * s, 1.8f * s, p);
                    break;
                case "list":
                    c.drawLine(5 * s, 7 * s, 19 * s, 7 * s, p);
                    c.drawLine(5 * s, 12 * s, 19 * s, 12 * s, p);
                    c.drawLine(5 * s, 17 * s, 19 * s, 17 * s, p);
                    break;
                case "board":
                    rf.set(4.5f * s, 4.5f * s, 19.5f * s, 19.5f * s);
                    c.drawRoundRect(rf, 3 * s, 3 * s, p);
                    c.drawLine(8.5f * s, 9.5f * s, 15.5f * s, 9.5f * s, p);
                    c.drawLine(8.5f * s, 14.5f * s, 13.5f * s, 14.5f * s, p);
                    break;
                case "folder":
                    path.moveTo(3.5f * s, 7.5f * s);
                    path.lineTo(3.5f * s, 18 * s);
                    path.lineTo(20.5f * s, 18 * s);
                    path.lineTo(20.5f * s, 8.5f * s);
                    path.lineTo(12 * s, 8.5f * s);
                    path.lineTo(10 * s, 6 * s);
                    path.lineTo(4.5f * s, 6 * s);
                    path.close();
                    c.drawPath(path, p);
                    break;
                case "calendar":
                    rf.set(4 * s, 5.5f * s, 20 * s, 19.5f * s);
                    c.drawRoundRect(rf, 2.5f * s, 2.5f * s, p);
                    c.drawLine(4 * s, 10 * s, 20 * s, 10 * s, p);
                    c.drawLine(8 * s, 3.5f * s, 8 * s, 7 * s, p);
                    c.drawLine(16 * s, 3.5f * s, 16 * s, 7 * s, p);
                    break;
                case "check":
                    path.moveTo(5.5f * s, 12.5f * s);
                    path.lineTo(10 * s, 17 * s);
                    path.lineTo(18.5f * s, 7.5f * s);
                    c.drawPath(path, p);
                    break;
                case "draw":
                    path.moveTo(4 * s, 20 * s);
                    path.lineTo(5 * s, 15.5f * s);
                    path.lineTo(16 * s, 4.5f * s);
                    path.lineTo(19.5f * s, 8 * s);
                    path.lineTo(8.5f * s, 19 * s);
                    path.close();
                    c.drawPath(path, p);
                    break;
                case "checklist":
                    c.drawLine(9 * s, 7 * s, 20 * s, 7 * s, p);
                    c.drawLine(9 * s, 12 * s, 20 * s, 12 * s, p);
                    c.drawLine(9 * s, 17 * s, 20 * s, 17 * s, p);
                    c.drawCircle(5 * s, 7 * s, 1.3f * s, fillP);
                    c.drawCircle(5 * s, 12 * s, 1.3f * s, fillP);
                    c.drawCircle(5 * s, 17 * s, 1.3f * s, fillP);
                    break;
                case "settings":
                    c.drawCircle(12 * s, 12 * s, 3.2f * s, p);
                    for (int i = 0; i < 8; i++) {
                        double a = i * Math.PI / 4;
                        float x1 = (float) (12 * s + Math.cos(a) * 6.2f * s);
                        float y1 = (float) (12 * s + Math.sin(a) * 6.2f * s);
                        float x2 = (float) (12 * s + Math.cos(a) * 9.0f * s);
                        float y2 = (float) (12 * s + Math.sin(a) * 9.0f * s);
                        c.drawLine(x1, y1, x2, y2, p);
                    }
                    break;
                case "coffee":
                    path.moveTo(6 * s, 10 * s);
                    path.lineTo(16.5f * s, 10 * s);
                    path.lineTo(15.2f * s, 18.5f * s);
                    path.quadTo(11.2f * s, 20.5f * s, 7.2f * s, 18.5f * s);
                    path.close();
                    c.drawPath(path, p);
                    rf.set(15.8f * s, 11 * s, 20 * s, 16 * s);
                    c.drawArc(rf, -90, 180, false, p);
                    c.drawLine(8.5f * s, 6.5f * s, 8.5f * s, 4.5f * s, p);
                    c.drawLine(11.5f * s, 6.5f * s, 11.5f * s, 4 * s, p);
                    c.drawLine(14.5f * s, 6.5f * s, 14.5f * s, 4.5f * s, p);
                    break;
                case "sun":
                    c.drawCircle(12 * s, 12 * s, 4 * s, p);
                    for (int i = 0; i < 8; i++) {
                        double a = i * Math.PI / 4;
                        c.drawLine(
                                (float) (12 * s + Math.cos(a) * 6.8f * s),
                                (float) (12 * s + Math.sin(a) * 6.8f * s),
                                (float) (12 * s + Math.cos(a) * 9.2f * s),
                                (float) (12 * s + Math.sin(a) * 9.2f * s), p);
                    }
                    break;
                case "moon":
                    path.moveTo(19.5f * s, 14.5f * s);
                    path.cubicTo(12 * s, 16.5f * s, 7.5f * s, 12 * s, 9.5f * s, 4.5f * s);
                    path.cubicTo(4 * s, 7 * s, 3.5f * s, 16 * s, 10 * s, 19.5f * s);
                    path.cubicTo(14.5f * s, 21.5f * s, 18 * s, 18.5f * s, 19.5f * s, 14.5f * s);
                    c.drawPath(path, p);
                    break;
            }
            c.restore();
        }
    }

    /**
     * Illustrated avatar matching the prototype's avatarSvg() character portrait.
     */
    public static class AvatarBadgeView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF rf = new RectF();

        public AvatarBadgeView(Context ctx, String name) {
            super(ctx);
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth();
            float h = getHeight();
            float s = Math.min(w, h) / 40f;
            c.save();
            c.translate((w - 40f * s) / 2f, (h - 40f * s) / 2f);

            // Circular clip
            path.reset();
            path.addCircle(20 * s, 20 * s, 20 * s, Path.Direction.CW);
            c.clipPath(path);

            // Warm yellow circle background
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFFDE68A);
            c.drawRect(0, 0, 40 * s, 40 * s, p);

            // Shoulders / dark shirt
            p.setColor(0xFF141A09);
            path.reset();
            path.moveTo(8 * s, 40 * s);
            path.cubicTo(10 * s, 29 * s, 14.5f * s, 26.5f * s, 20 * s, 26.5f * s);
            path.cubicTo(25.5f * s, 26.5f * s, 30 * s, 29 * s, 32 * s, 40 * s);
            path.close();
            c.drawPath(path, p);

            // Face
            p.setColor(0xFFF1C27D);
            c.drawCircle(20 * s, 17 * s, 7.6f * s, p);

            // Hair cap
            p.setColor(0xFF1F2937);
            path.reset();
            path.moveTo(12.2f * s, 16.2f * s);
            path.cubicTo(12.2f * s, 10.5f * s, 15.8f * s, 8.2f * s, 20 * s, 8.2f * s);
            path.cubicTo(24.2f * s, 8.2f * s, 27.8f * s, 10.5f * s, 27.8f * s, 16.2f * s);
            path.cubicTo(26.1f * s, 14.1f * s, 23.4f * s, 12.8f * s, 20 * s, 12.8f * s);
            path.cubicTo(16.6f * s, 12.8f * s, 13.9f * s, 14.1f * s, 12.2f * s, 16.2f * s);
            path.close();
            c.drawPath(path, p);

            // Eyes
            p.setColor(0xFF111827);
            c.drawCircle(17.4f * s, 17.3f * s, 1.15f * s, p);
            c.drawCircle(22.6f * s, 17.3f * s, 1.15f * s, p);

            // Smile
            p.setStyle(Paint.Style.STROKE);
            p.setColor(0xFF92400E);
            p.setStrokeWidth(1.3f * s);
            p.setStrokeCap(Paint.Cap.ROUND);
            rf.set(17.2f * s, 18.6f * s, 22.8f * s, 21.8f * s);
            c.drawArc(rf, 18, 144, false, p);

            c.restore();
        }
    }

    /**
     * 3D Push-pin graphic matching pushPinSvg() from the Notely prototype.
     */
    public static class PushPinView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rf = new RectF();
        private final boolean isRed;

        public PushPinView(Context ctx, boolean isRed) {
            super(ctx);
            this.isRed = isRed;
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth();
            float h = getHeight();
            float s = Math.min(w / 28f, h / 32f);
            c.save();
            c.translate((w - 28f * s) / 2f, (h - 32f * s) / 2f);

            // Needle
            p.setStyle(Paint.Style.STROKE);
            p.setColor(0xFF475569);
            p.setStrokeWidth(2.3f * s);
            p.setStrokeCap(Paint.Cap.ROUND);
            c.drawLine(14 * s, 17.5f * s, 14 * s, 30 * s, p);

            // Base flange
            p.setStyle(Paint.Style.FILL);
            p.setColor(isRed ? 0xFFDC2626 : 0xFF2563EB);
            rf.set(5.5f * s, 12.5f * s, 22.5f * s, 21.5f * s);
            c.drawOval(rf, p);

            // Head ball
            p.setColor(isRed ? 0xFFEF4444 : 0xFF3B82F6);
            c.drawCircle(14 * s, 10 * s, 6.2f * s, p);

            // Specular highlight
            p.setColor(0x99FFFFFF);
            c.drawCircle(12 * s, 8 * s, 2.0f * s, p);
            c.restore();
        }
    }

    /**
     * Metallic paperclip graphic matching paperClipSvg() from the Notely prototype.
     */
    public static class PaperClipView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        public PaperClipView(Context ctx) {
            super(ctx);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(0xFF64748B);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth();
            float h = getHeight();
            float s = Math.min(w / 24f, h / 38f);
            c.save();
            c.translate((w - 24f * s) / 2f, (h - 38f * s) / 2f);
            p.setStrokeWidth(2.4f * s);
            path.reset();
            path.moveTo(16 * s, 10 * s);
            path.lineTo(16 * s, 26 * s);
            path.arcTo(6 * s, 21 * s, 16 * s, 31 * s, 0, 180, false);
            path.lineTo(6 * s, 8 * s);
            path.arcTo(6 * s, 4.5f * s, 13 * s, 11.5f * s, 180, 180, false);
            path.lineTo(13 * s, 23 * s);
            path.arcTo(9 * s, 21 * s, 13 * s, 25 * s, 0, 180, false);
            path.lineTo(9 * s, 11 * s);
            c.drawPath(path, p);
            c.restore();
        }
    }

    /**
     * Cute Coffee Cup vector artwork for the Creator yellow checklist note.
     */
    public static class CoffeeCupArtView extends View {
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF rf = new RectF();

        public CoffeeCupArtView(Context ctx) {
            super(ctx);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setColor(ThemeManager.INK);
            stroke.setStrokeCap(Paint.Cap.ROUND);
            stroke.setStrokeJoin(Paint.Join.ROUND);
            fill.setStyle(Paint.Style.FILL);
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth();
            float h = getHeight();
            float s = Math.min(w, h) / 64f;
            c.save();
            c.translate((w - 64f * s) / 2f, (h - 64f * s) / 2f);
            stroke.setStrokeWidth(2.8f * s);

            // Steam
            for (float x : new float[]{23, 32, 41}) {
                path.reset();
                path.moveTo(x * s, 18 * s);
                path.cubicTo((x - 3) * s, 14 * s, (x + 3) * s, 12 * s, x * s, 8 * s);
                c.drawPath(path, stroke);
            }
            // Handle
            rf.set(40 * s, 30 * s, 51 * s, 42 * s);
            c.drawArc(rf, -90, 180, false, stroke);
            // Cup body
            path.reset();
            path.moveTo(16 * s, 25 * s);
            path.lineTo(46 * s, 25 * s);
            path.lineTo(43 * s, 49 * s);
            path.quadTo(31 * s, 56 * s, 19 * s, 49 * s);
            path.close();
            fill.setColor(Color.WHITE);
            c.drawPath(path, fill);
            c.drawPath(path, stroke);
            // Sleeve
            path.reset();
            path.moveTo(17.4f * s, 34 * s);
            path.lineTo(44.6f * s, 34 * s);
            path.lineTo(43.2f * s, 44.5f * s);
            path.lineTo(18.8f * s, 44.5f * s);
            path.close();
            fill.setColor(0xFFFFDD00);
            c.drawPath(path, fill);
            c.drawPath(path, stroke);
            // Dot heart
            fill.setColor(ThemeManager.INK);
            c.drawCircle(31 * s, 39.2f * s, 3.2f * s, fill);
            // Lid
            fill.setColor(ThemeManager.INK);
            rf.set(13 * s, 21 * s, 49 * s, 27 * s);
            c.drawRoundRect(rf, 3 * s, 3 * s, fill);
            c.restore();
        }
    }
}
