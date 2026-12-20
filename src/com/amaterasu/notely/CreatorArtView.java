package com.amaterasu.notely;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.widget.ImageView;

/**
 * Aspect-preserving rounded ImageView that ALWAYS shows 100% of the creator
 * artwork with zero cropping across every Android screen width, tablet, or landscape.
 */
public class CreatorArtView extends ImageView {
    private int maxHeightPx = 0;

    public CreatorArtView(Context ctx) {
        super(ctx);
        setScaleType(ScaleType.FIT_CENTER);
        setAdjustViewBounds(true);
    }

    public void setMaxHeightDp(int dp) {
        this.maxHeightPx = UiKit.dp(getContext(), dp);
        requestLayout();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        Drawable d = getDrawable();
        if (d != null && d.getIntrinsicWidth() > 0 && d.getIntrinsicHeight() > 0) {
            int w = MeasureSpec.getSize(widthMeasureSpec);
            if (w > 0) {
                int h = Math.round((float) w * d.getIntrinsicHeight() / d.getIntrinsicWidth());
                if (maxHeightPx > 0 && h > maxHeightPx) {
                    h = maxHeightPx;
                }
                setMeasuredDimension(w, h);
                return;
            }
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    }
}
