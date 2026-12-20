package com.amaterasu.notely;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Native Notes-App Style Creator Page (Screen 8 / 8)
 * Optimized for phones, narrow 320dp displays, landscape & tablets.
 */
public class CreatorView extends LinearLayout {
    public interface Listener {
        void onBack();
        void onToast(String msg);
    }

    private final ThemeManager tm;
    private final Listener listener;
    private String activeTag = "#All";
    private final ScrollView scroll;
    private final LinearLayout body;
    private final LinearLayout tagsRow;
    private final LinearLayout notesWrap;
    private final TextView countPill;
    private final int sidePad;

    private static final String BMC_BASE = "https://buymeacoffee.com/amaterasu_106";
    private static final String BMC_DISPLAY = "buymeacoffee.com/amaterasu_106";

    private static final class CoffeeTier {
        final int count;
        final String label;
        final String badge;
        CoffeeTier(int count, String label, String badge) {
            this.count = count;
            this.label = label;
            this.badge = badge;
        }
    }

    private static final CoffeeTier[] TIERS = {
            new CoffeeTier(1, "Single Espresso", "Boost"),
            new CoffeeTier(3, "Late-Night Brew", "Popular"),
            new CoffeeTier(5, "Developer Fuel", "Supporter"),
            new CoffeeTier(10, "Open-Source Patron", "Legend")
    };

    public CreatorView(Context ctx, Listener listener) {
        super(ctx);
        this.tm = ThemeManager.get(ctx);
        this.listener = listener;
        this.sidePad = UiKit.dp(ctx, UiKit.sidePaddingDp(ctx));
        setOrientation(VERTICAL);
        setBackgroundColor(tm.bg());

        // Top Bar matching My Notes
        LinearLayout topBar = new LinearLayout(ctx);
        topBar.setOrientation(HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(sidePad, UiKit.dp(ctx, 8), sidePad, UiKit.dp(ctx, 6));

        topBar.addView(UiKit.iconCircle(ctx, "back", 38, tm.surfaceAlt(), tm.textPrimary(), tm.borderSubtle(),
                v -> listener.onBack()));
        topBar.addView(new View(ctx), new LayoutParams(0, 1, 1f));

        topBar.addView(UiKit.iconCircle(ctx, "share", 38, tm.surfaceAlt(), tm.textPrimary(), tm.borderSubtle(),
                v -> copyBmcLink()));
        topBar.addView(new View(ctx), new LayoutParams(UiKit.dp(ctx, 8), 1));

        TextView supportChip = UiKit.pill(ctx, "☕  Support", ThemeManager.LIME, ThemeManager.LIME_INK, 12, ThemeManager.LIME_INK);
        supportChip.setPadding(UiKit.dp(ctx, 14), UiKit.dp(ctx, 9), UiKit.dp(ctx, 14), UiKit.dp(ctx, 9));
        supportChip.setOnClickListener(v -> {
            UiKit.haptic(v);
            openUrl(BMC_BASE + "?coffees=" + tm.getCoffeeTier());
        });
        topBar.addView(supportChip);
        addView(topBar);

        scroll = new ScrollView(ctx);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);

        body = new LinearLayout(ctx);
        body.setOrientation(VERTICAL);
        body.setClipChildren(false);
        body.setClipToPadding(false);
        body.setPadding(sidePad, UiKit.dp(ctx, 4), sidePad, UiKit.navSafeBottomPx(ctx, 0));

        // Bold Notes-Style Heading
        LinearLayout titleRow = new LinearLayout(ctx);
        titleRow.setOrientation(HORIZONTAL);
        titleRow.setGravity(Gravity.BOTTOM);

        LinearLayout titleCol = new LinearLayout(ctx);
        titleCol.setOrientation(VERTICAL);
        TextView heading = UiKit.label(ctx, "Creator", 30, tm.textPrimary(), true);
        heading.setLetterSpacing(-0.02f);
        titleCol.addView(heading);
        titleCol.addView(UiKit.label(ctx, "Pinned notes about the maker", 12, tm.textMuted(), false));
        titleRow.addView(titleCol, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

        countPill = UiKit.pill(ctx, "7 notes", tm.surfaceAlt(), tm.textPrimary(), 11, tm.borderSubtle());
        titleRow.addView(countPill);
        body.addView(titleRow);

        // Interactive #Hashtag Filter Chips
        HorizontalScrollView tagScroll = new HorizontalScrollView(ctx);
        tagScroll.setHorizontalScrollBarEnabled(false);
        tagsRow = new LinearLayout(ctx);
        tagsRow.setOrientation(HORIZONTAL);
        tagScroll.addView(tagsRow);
        LayoutParams tsLp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        tsLp.topMargin = UiKit.dp(ctx, 12);
        body.addView(tagScroll, tsLp);

        notesWrap = new LinearLayout(ctx);
        notesWrap.setOrientation(VERTICAL);
        notesWrap.setClipChildren(false);
        notesWrap.setClipToPadding(false);
        LayoutParams nwLp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        nwLp.topMargin = UiKit.dp(ctx, 14);
        body.addView(notesWrap, nwLp);

        scroll.addView(body);
        addView(scroll, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));

        refresh();
    }

    public void applyBottomInset(int bottomInsetPx) {
        body.setPadding(sidePad, UiKit.dp(getContext(), 4), sidePad,
                UiKit.navSafeBottomPx(getContext(), bottomInsetPx));
    }

    private void refresh() {
        buildTagRow();
        buildNotes(false);
    }

    private boolean show(String tag) {
        return "#All".equals(activeTag) || activeTag.equals(tag);
    }

    private void buildTagRow() {
        Context ctx = getContext();
        tagsRow.removeAllViews();
        String[] tags = {"#All", "#About", "#Support", "#Projects", "#Stack"};
        for (String t : tags) {
            boolean active = activeTag.equals(t);
            int bg = active ? ThemeManager.LIME : tm.surface();
            int fg = active ? ThemeManager.LIME_INK : tm.textPrimary();
            int st = active ? ThemeManager.LIME_INK : tm.borderSubtle();
            TextView chip = UiKit.pill(ctx, t, bg, fg, 11.5f, st);
            chip.setOnClickListener(v -> {
                UiKit.haptic(v);
                activeTag = t;
                refresh();
            });
            LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            lp.rightMargin = UiKit.dp(ctx, 7);
            tagsRow.addView(chip, lp);
        }
    }

    private void buildNotes(boolean preserveScroll) {
        final int prevY = preserveScroll ? scroll.getScrollY() : 0;
        notesWrap.removeAllViews();
        int gap = UiKit.dp(getContext(), 12);
        int visibleCount = 0;

        if (show("#About")) {
            visibleCount++;
            notesWrap.addView(buildPinnedAboutNote(), withBottomGap(gap));
        }

        if (show("#Support")) {
            visibleCount++;
            notesWrap.addView(buildBuyMeACoffeeChecklistNote(), withBottomGap(gap));
        }

        if (show("#Projects")) {
            visibleCount += 3;
            notesWrap.addView(
                    buildProjectNote("GitHub", "@Amaterasu106 — Public repos, source code & releases.",
                            "#Code", "github.com", ThemeManager.ICE,
                            "https://github.com/Amaterasu106", -0.4f),
                    withBottomGap(gap));

            notesWrap.addView(buildProjectRow(
                    buildProjectNote("ExpressiveCalc", "Material 3 Expressive Android calculator with 8 themes.",
                            "#Android", "Java / APK", ThemeManager.MINT,
                            "https://github.com/Amaterasu106/ExpressiveCalc", -0.8f),
                    buildProjectNote("FinTrack", "Handwritten money ledger with UPI alert parsing.",
                            "#App", "React / APK", ThemeManager.CORAL,
                            "https://github.com/Amaterasu106/FinTrackApp", 1.0f)
            ), withBottomGap(gap));
        }

        if (show("#Stack")) {
            visibleCount++;
            notesWrap.addView(buildStackNote(), withBottomGap(gap));
        }

        countPill.setText(visibleCount + (visibleCount == 1 ? " note" : " notes"));
        if (preserveScroll && prevY > 0) {
            scroll.post(() -> scroll.scrollTo(0, prevY));
        }
    }

    private LayoutParams withBottomGap(int gap) {
        LayoutParams lp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = gap;
        return lp;
    }

    private View buildPinnedAboutNote() {
        Context ctx = getContext();
        FrameLayout outer = new FrameLayout(ctx);
        outer.setClipChildren(false);
        outer.setClipToPadding(false);

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(VERTICAL);
        card.setPadding(UiKit.dp(ctx, 15), UiKit.dp(ctx, 18), UiKit.dp(ctx, 15), UiKit.dp(ctx, 13));
        UiKit.applyCardStyle(card, tm, ThemeManager.SAND, 22, false);
        if (tm.isNeo()) card.setRotation(-0.5f);

        LinearLayout head = new LinearLayout(ctx);
        head.setOrientation(HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout nameCol = new LinearLayout(ctx);
        nameCol.setOrientation(VERTICAL);
        LinearLayout nameRow = new LinearLayout(ctx);
        nameRow.setOrientation(HORIZONTAL);
        nameRow.setGravity(Gravity.CENTER_VERTICAL);
        nameRow.addView(UiKit.label(ctx, "Amaterasu106", 18, ThemeManager.INK, true));
        View dot = new View(ctx);
        dot.setBackground(UiKit.roundRect(ctx, ThemeManager.INK, 999));
        LayoutParams dlp = new LayoutParams(UiKit.dp(ctx, 7), UiKit.dp(ctx, 7));
        dlp.leftMargin = UiKit.dp(ctx, 7);
        nameRow.addView(dot, dlp);
        nameCol.addView(nameRow);
        nameCol.addView(UiKit.label(ctx, "Full-Stack Shinobi & Open-Source Builder", 11.5f, 0xB8141414, true));
        head.addView(nameCol, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
        head.addView(new UiKit.IconView(ctx, "bookmark_fill", ThemeManager.INK),
                new LayoutParams(UiKit.dp(ctx, 18), UiKit.dp(ctx, 18)));
        card.addView(head);

        // Polaroid frame showing 100% of creator_art.jpg uncropped across phones & tablets
        FrameLayout polaroid = new FrameLayout(ctx);
        polaroid.setPadding(UiKit.dp(ctx, 7), UiKit.dp(ctx, 7), UiKit.dp(ctx, 7), UiKit.dp(ctx, 7));
        polaroid.setBackground(UiKit.roundRectStroke(ctx, 0xDDFFFFFF, 18, 0x22000000, 1));
        polaroid.setElevation(UiKit.dpf(ctx, 2));

        CreatorArtView art = new CreatorArtView(ctx);
        art.setImageResource(R.drawable.creator_art);
        art.setMaxHeightDp(420); // prevents oversized banner on tablets while keeping full aspect uncropped
        art.setBackground(UiKit.roundRect(ctx, ThemeManager.INK, 14));
        art.setClipToOutline(true);
        polaroid.addView(art, new FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        LayoutParams polLp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        polLp.topMargin = UiKit.dp(ctx, 12);
        card.addView(polaroid, polLp);

        TextView bio = UiKit.label(ctx,
                "Focused on crafting fast, tactile, offline-first software without tracking or bloat. Every release is built independently — send feedback or fuel future updates with a coffee.",
                12.5f, 0xDE141414, false);
        bio.setLineSpacing(UiKit.dpf(ctx, 2.5f), 1f);
        LayoutParams bioLp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        bioLp.topMargin = UiKit.dp(ctx, 12);
        card.addView(bio, bioLp);

        TextView privacy = UiKit.label(ctx,
                "Open-source developer • Personal identity & location kept private",
                11, 0xA6141414, false);
        privacy.setTypeface(privacy.getTypeface(), Typeface.ITALIC);
        LayoutParams prLp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        prLp.topMargin = UiKit.dp(ctx, 6);
        card.addView(privacy, prLp);

        card.addView(noteFooter("#About", "Pinned", 0xAA141414));

        FrameLayout.LayoutParams cLp = new FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        cLp.topMargin = UiKit.dp(ctx, 7);
        outer.addView(card, cLp);

        WashiTapeView tape = new WashiTapeView(ctx, "red", -1.5f);
        outer.addView(tape, new FrameLayout.LayoutParams(UiKit.dp(ctx, 62), UiKit.dp(ctx, 14), Gravity.TOP | Gravity.CENTER_HORIZONTAL));
        return outer;
    }

    private View buildBuyMeACoffeeChecklistNote() {
        Context ctx = getContext();
        int selected = tm.getCoffeeTier();
        CoffeeTier active = TIERS[1];
        for (CoffeeTier t : TIERS) {
            if (t.count == selected) {
                active = t;
                break;
            }
        }
        final CoffeeTier activeTier = active;

        FrameLayout outer = new FrameLayout(ctx);
        outer.setClipChildren(false);
        outer.setClipToPadding(false);

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(VERTICAL);
        card.setPadding(UiKit.dp(ctx, 15), UiKit.dp(ctx, 16), UiKit.dp(ctx, 15), UiKit.dp(ctx, 13));
        UiKit.applyCardStyle(card, tm, ThemeManager.BUTTER, 22, false);
        if (tm.isNeo()) card.setRotation(0.6f);

        LinearLayout head = new LinearLayout(ctx);
        head.setOrientation(HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout tCol = new LinearLayout(ctx);
        tCol.setOrientation(VERTICAL);
        tCol.addView(UiKit.label(ctx, "Buy me a coffee!", 16, ThemeManager.INK, true));
        tCol.addView(UiKit.label(ctx, "Pick a cup to fuel late-night updates:", 11.5f, 0xBB141414, false));
        head.addView(tCol, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
        head.addView(new UiKit.CoffeeCupArtView(ctx), new LayoutParams(UiKit.dp(ctx, 48), UiKit.dp(ctx, 48)));
        card.addView(head);

        LinearLayout rows = new LinearLayout(ctx);
        rows.setOrientation(VERTICAL);
        LayoutParams rsLp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        rsLp.topMargin = UiKit.dp(ctx, 10);

        for (CoffeeTier t : TIERS) {
            boolean isSel = t.count == selected;
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(UiKit.dp(ctx, 10), UiKit.dp(ctx, 9), UiKit.dp(ctx, 10), UiKit.dp(ctx, 9));
            row.setBackground(UiKit.rippleRound(ctx, isSel ? 0x26000000 : 0x16000000, 999, 0x22000000));

            FrameLayout box = new FrameLayout(ctx);
            box.setBackground(UiKit.roundRectStroke(ctx, isSel ? ThemeManager.INK : Color.TRANSPARENT,
                    999, ThemeManager.INK, 1.4f));
            if (isSel) {
                View inner = new View(ctx);
                inner.setBackground(UiKit.roundRect(ctx, ThemeManager.BUTTER, 999));
                box.addView(inner, new FrameLayout.LayoutParams(UiKit.dp(ctx, 6), UiKit.dp(ctx, 6), Gravity.CENTER));
            }
            row.addView(box, new LayoutParams(UiKit.dp(ctx, 18), UiKit.dp(ctx, 18)));

            TextView lbl = UiKit.label(ctx, t.count + " ☕  " + t.label, 12.5f, ThemeManager.INK, isSel);
            lbl.setSingleLine(true);
            lbl.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LayoutParams lLp = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
            lLp.leftMargin = UiKit.dp(ctx, 9);
            row.addView(lbl, lLp);

            TextView badge = UiKit.pill(ctx, t.badge,
                    isSel ? ThemeManager.INK : 0x1A000000,
                    isSel ? ThemeManager.BUTTER : 0xB8141414,
                    10, 0);
            badge.setPadding(UiKit.dp(ctx, 9), UiKit.dp(ctx, 3), UiKit.dp(ctx, 9), UiKit.dp(ctx, 3));
            row.addView(badge);

            row.setOnClickListener(v -> {
                UiKit.haptic(v);
                tm.setCoffeeTier(t.count);
                buildNotes(true);
            });

            LayoutParams rLp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            rLp.bottomMargin = UiKit.dp(ctx, 6);
            rows.addView(row, rLp);
        }
        card.addView(rows, rsLp);

        LinearLayout cta = new LinearLayout(ctx);
        cta.setOrientation(HORIZONTAL);
        cta.setGravity(Gravity.CENTER);
        cta.setPadding(UiKit.dp(ctx, 16), UiKit.dp(ctx, 12), UiKit.dp(ctx, 16), UiKit.dp(ctx, 12));
        cta.setBackground(UiKit.rippleRound(ctx, ThemeManager.INK, 999, 0x33FFF685));
        cta.addView(UiKit.label(ctx, "Open Buy Me a Coffee (" + activeTier.count + " ☕)", 12.5f, ThemeManager.BUTTER, true));
        UiKit.IconView ext = new UiKit.IconView(ctx, "external", ThemeManager.BUTTER);
        LayoutParams extLp = new LayoutParams(UiKit.dp(ctx, 15), UiKit.dp(ctx, 15));
        extLp.leftMargin = UiKit.dp(ctx, 7);
        cta.addView(ext, extLp);
        cta.setOnClickListener(v -> {
            UiKit.haptic(v);
            openUrl(BMC_BASE + "?coffees=" + activeTier.count);
        });
        LayoutParams ctaLp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        ctaLp.topMargin = UiKit.dp(ctx, 8);
        card.addView(cta, ctaLp);

        card.addView(noteFooter("#Support", BMC_DISPLAY, 0xAA141414));

        FrameLayout.LayoutParams cLp = new FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        cLp.topMargin = UiKit.dp(ctx, 7);
        outer.addView(card, cLp);

        WashiTapeView tape = new WashiTapeView(ctx, "mint", 3.0f);
        FrameLayout.LayoutParams tLp = new FrameLayout.LayoutParams(UiKit.dp(ctx, 56), UiKit.dp(ctx, 14), Gravity.TOP | Gravity.END);
        tLp.rightMargin = UiKit.dp(ctx, 24);
        outer.addView(tape, tLp);
        return outer;
    }

    private LinearLayout buildProjectRow(View left, View right) {
        LinearLayout row = new LinearLayout(getContext());
        row.setOrientation(HORIZONTAL);
        row.setBaselineAligned(false);
        row.setClipChildren(false);
        row.setClipToPadding(false);
        row.addView(left, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
        row.addView(new View(getContext()), new LayoutParams(UiKit.dp(getContext(), 10), 1));
        row.addView(right, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
        return row;
    }

    private View buildProjectNote(String title, String body, String tag, String meta, int color, String url, float tilt) {
        Context ctx = getContext();
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(VERTICAL);
        card.setPadding(UiKit.dp(ctx, 14), UiKit.dp(ctx, 13), UiKit.dp(ctx, 14), UiKit.dp(ctx, 12));
        card.setMinimumHeight(UiKit.dp(ctx, 132));
        UiKit.applyCardStyle(card, tm, color, 22, true);
        if (tm.isNeo()) card.setRotation(tilt);

        LinearLayout top = new LinearLayout(ctx);
        top.setOrientation(HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView tTv = UiKit.label(ctx, title, 14.5f, ThemeManager.INK, true);
        tTv.setSingleLine(true);
        tTv.setEllipsize(android.text.TextUtils.TruncateAt.END);
        top.addView(tTv, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
        top.addView(new UiKit.IconView(ctx, "external", 0xBB141414), new LayoutParams(UiKit.dp(ctx, 14), UiKit.dp(ctx, 14)));
        card.addView(top);

        TextView desc = UiKit.label(ctx, body, 12, 0xCC141414, false);
        desc.setLineSpacing(UiKit.dpf(ctx, 2), 1f);
        LayoutParams dlp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        dlp.topMargin = UiKit.dp(ctx, 6);
        card.addView(desc, dlp);

        card.addView(noteFooter(tag, meta, 0xAA141414));

        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(v -> {
            UiKit.haptic(v);
            openUrl(url);
        });
        return card;
    }

    private View buildStackNote() {
        Context ctx = getContext();
        FrameLayout outer = new FrameLayout(ctx);
        outer.setClipChildren(false);
        outer.setClipToPadding(false);

        int bg = tm.isDark() ? tm.surface() : 0xFFF2F1EC;
        int fg = tm.textPrimary();
        int muted = tm.textMuted();

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(VERTICAL);
        card.setPadding(UiKit.dp(ctx, 15), UiKit.dp(ctx, 16), UiKit.dp(ctx, 15), UiKit.dp(ctx, 13));
        UiKit.applyCardStyle(card, tm, bg, 22, false);

        LinearLayout head = new LinearLayout(ctx);
        head.setOrientation(HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(UiKit.label(ctx, "Builder notes & stack", 14.5f, fg, true), new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
        head.addView(UiKit.monoLabel(ctx, "v1.2.2", 11, muted, true));
        card.addView(head);

        String[] bullets = {
                "• Web: React, Vite & Tailwind backed by Node, Express, MongoDB Atlas, MySQL & Python.",
                "• Apps: Independent utilities built for fast state handling and zero bloat.",
                "• Setup: CachyOS / Arch Linux with Hyprland, Niri & Quickshell."
        };
        for (String b : bullets) {
            TextView tv = UiKit.label(ctx, b, 12, tm.isDark() ? 0xCCFFFFFF : 0xFF3F3F46, false);
            tv.setLineSpacing(UiKit.dpf(ctx, 2), 1f);
            LayoutParams lp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            lp.topMargin = UiKit.dp(ctx, 7);
            card.addView(tv, lp);
        }

        // Wrapped multi-row hashtag grid so all tech tags are readable without horizontal scrolling
        String[][] chipLines = {
                {"#React", "#Vite", "#Tailwind", "#Node"},
                {"#Express", "#MongoDB", "#MySQL", "#Python"},
                {"#CachyOS", "#Wayland", "#Android"}
        };
        LinearLayout chipsWrap = new LinearLayout(ctx);
        chipsWrap.setOrientation(VERTICAL);
        LayoutParams cwLp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        cwLp.topMargin = UiKit.dp(ctx, 10);
        for (String[] line : chipLines) {
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(HORIZONTAL);
            for (String s : line) {
                TextView chip = UiKit.pill(ctx, s, tm.isDark() ? 0x1AFFFFFF : Color.WHITE, fg, 10.5f, tm.borderSubtle());
                chip.setPadding(UiKit.dp(ctx, 9), UiKit.dp(ctx, 4), UiKit.dp(ctx, 9), UiKit.dp(ctx, 4));
                LayoutParams cp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
                cp.rightMargin = UiKit.dp(ctx, 6);
                row.addView(chip, cp);
            }
            LayoutParams rlp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = UiKit.dp(ctx, 6);
            chipsWrap.addView(row, rlp);
        }
        card.addView(chipsWrap, cwLp);

        card.addView(noteFooter("#Stack", "Notely v1.2.2", muted));

        FrameLayout.LayoutParams cLp = new FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        cLp.topMargin = UiKit.dp(ctx, 7);
        outer.addView(card, cLp);

        WashiTapeView tape = new WashiTapeView(ctx, "orange", -2.2f);
        FrameLayout.LayoutParams tLp = new FrameLayout.LayoutParams(UiKit.dp(ctx, 56), UiKit.dp(ctx, 13), Gravity.TOP | Gravity.START);
        tLp.leftMargin = UiKit.dp(ctx, 20);
        outer.addView(tape, tLp);
        return outer;
    }

    private LinearLayout noteFooter(String left, String right, int color) {
        LinearLayout foot = new LinearLayout(getContext());
        foot.setOrientation(HORIZONTAL);
        foot.setGravity(Gravity.CENTER_VERTICAL);
        LayoutParams flp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        flp.topMargin = UiKit.dp(getContext(), 11);
        foot.setLayoutParams(flp);
        TextView l = UiKit.label(getContext(), left, 11, color, true);
        TextView r = UiKit.monoLabel(getContext(), right, 10.5f, color, false);
        r.setSingleLine(true);
        r.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        foot.addView(l, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
        foot.addView(r);
        return foot;
    }

    private void copyBmcLink() {
        ClipboardManager cm = (ClipboardManager) getContext().getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("Buy Me a Coffee", BMC_BASE));
        }
        listener.onToast("Copied " + BMC_DISPLAY);
    }

    private void openUrl(String url) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            getContext().startActivity(i);
        } catch (Exception e) {
            listener.onToast("No browser available to open link");
        }
    }
}
