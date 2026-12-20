package com.amaterasu.notely;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.MotionEvent;
import android.view.View;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Interactive freehand sketch canvas supporting multiple colors, undo & PNG export.
 */
public class SketchPadView extends View {
    private static final class Stroke {
        final Path path = new Path();
        final Paint paint;
        Stroke(int color, float width) {
            paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setColor(color);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(width);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
        }
    }

    private final List<Stroke> strokes = new ArrayList<>();
    private Stroke current;
    private int brushColor = ThemeManager.INK;
    private float brushWidth;

    public SketchPadView(Context ctx) {
        super(ctx);
        brushWidth = UiKit.dpf(ctx, 4.2f);
        setBackground(UiKit.roundRectStroke(ctx, Color.WHITE, 18, 0x22000000, 1));
    }

    public void setBrushColor(int color) {
        this.brushColor = color;
    }

    public void undo() {
        if (!strokes.isEmpty()) {
            strokes.remove(strokes.size() - 1);
            invalidate();
        }
    }

    public void clear() {
        strokes.clear();
        invalidate();
    }

    public boolean hasDrawing() {
        return !strokes.isEmpty();
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        for (Stroke s : strokes) {
            c.drawPath(s.path, s.paint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX();
        float y = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                getParent().requestDisallowInterceptTouchEvent(true);
                current = new Stroke(brushColor, brushWidth);
                current.path.moveTo(x, y);
                current.path.lineTo(x + 0.1f, y + 0.1f);
                strokes.add(current);
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (current != null) {
                    current.path.lineTo(x, y);
                    invalidate();
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                current = null;
                return true;
        }
        return super.onTouchEvent(e);
    }

    public String saveToPng(Context ctx) {
        if (getWidth() <= 0 || getHeight() <= 0) return null;
        try {
            File dir = new File(ctx.getFilesDir(), "sketches");
            if (!dir.exists()) dir.mkdirs();
            File file = new File(dir, "sketch_" + System.currentTimeMillis() + ".png");
            Bitmap bmp = Bitmap.createBitmap(getWidth(), getHeight(), Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bmp);
            canvas.drawColor(Color.WHITE);
            for (Stroke s : strokes) {
                canvas.drawPath(s.path, s.paint);
            }
            try (FileOutputStream fos = new FileOutputStream(file)) {
                bmp.compress(Bitmap.CompressFormat.PNG, 95, fos);
            }
            bmp.recycle();
            return file.getAbsolutePath();
        } catch (Exception e) {
            return null;
        }
    }
}
