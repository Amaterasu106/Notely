package com.amaterasu.notely;

import android.content.Context;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

public class OnboardingView extends FrameLayout {
    public interface Callback {
        void onGetStarted();
    }

    private final TextView skip;
    private final LinearLayout bottom;

    public OnboardingView(Context ctx, Callback cb) {
        super(ctx);
        // Full-bleed yellow lined paper extends cleanly behind status & navigation bars.
        addView(new LinedPaperView(ctx), new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        skip = UiKit.pill(ctx, "Skip", 0x22000000, ThemeManager.INK, 12.5f, 0);
        skip.setMinimumWidth(UiKit.dp(ctx, 56));
        skip.setMinimumHeight(UiKit.dp(ctx, 36));
        skip.setOnClickListener(v -> {
            UiKit.haptic(v);
            cb.onGetStarted();
        });
        LayoutParams skipLp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.END);
        skipLp.setMargins(0, UiKit.dp(ctx, 16), UiKit.dp(ctx, 20), 0);
        addView(skip, skipLp);

        bottom = new LinearLayout(ctx);
        bottom.setOrientation(LinearLayout.VERTICAL);
        bottom.setGravity(Gravity.CENTER_HORIZONTAL);
        int side = UiKit.dp(ctx, UiKit.sidePaddingDp(ctx) + 22);
        bottom.setPadding(side, 0, side - UiKit.dp(ctx, 8), UiKit.dp(ctx, 44));

        TextView desc = UiKit.label(ctx,
                "Capture thoughts, checklists, sketches, and pinned reminders in one bold, 100% offline space.",
                14, 0xFF23200B, true);
        desc.setGravity(Gravity.CENTER);
        desc.setLineSpacing(UiKit.dpf(ctx, 3), 1f);
        bottom.addView(desc);

        TextView cta = UiKit.pill(ctx, "Get Started", 0xFF111113, 0xFFFFFFFF, 15, 0);
        cta.setPadding(UiKit.dp(ctx, 36), UiKit.dp(ctx, 14), UiKit.dp(ctx, 36), UiKit.dp(ctx, 14));
        cta.setOnClickListener(v -> {
            UiKit.haptic(v);
            cb.onGetStarted();
        });
        LinearLayout.LayoutParams ctaLp = new LinearLayout.LayoutParams(
                UiKit.screenWidthDp(ctx) >= 600 ? UiKit.dp(ctx, 320) : LayoutParams.MATCH_PARENT,
                LayoutParams.WRAP_CONTENT);
        ctaLp.topMargin = UiKit.dp(ctx, 20);
        bottom.addView(cta, ctaLp);

        TextView hint = UiKit.label(ctx, "Pin • Checklist • Sketch • Offline", 12, 0xFF4A4212, false);
        LinearLayout.LayoutParams hintLp = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        hintLp.topMargin = UiKit.dp(ctx, 12);
        bottom.addView(hint, hintLp);

        addView(bottom, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
    }

    public void applyInsets(int topPx, int bottomPx) {
        LayoutParams skipLp = (LayoutParams) skip.getLayoutParams();
        skipLp.topMargin = topPx + UiKit.dp(getContext(), 12);
        skip.setLayoutParams(skipLp);

        int side = UiKit.dp(getContext(), UiKit.sidePaddingDp(getContext()) + 22);
        bottom.setPadding(side, 0, side - UiKit.dp(getContext(), 8), bottomPx + UiKit.dp(getContext(), 34));
    }
}
