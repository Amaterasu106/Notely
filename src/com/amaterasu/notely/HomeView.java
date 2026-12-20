package com.amaterasu.notely;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Paint;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * Redesigned My Notes screen:
 * - Zero collapsed/clipped cards: uses WRAP_CONTENT horizontal rows with explicit spacing
 *   instead of MATCH_PARENT / weight spacers inside ScrollView.
 * - Crystal-clear note hierarchy: bold title, readable body preview, interactive checklists
 *   (+N more indicator), sketch previews, folder & #tag pills, date, star & bookmark icons.
 * - Always shows active count + one-tap "Clear filters" so notes never look "missing".
 */
public class HomeView extends LinearLayout {
    public interface Listener {
        void onOpenNote(long noteId);
        void onCreateNote();
        void onOpenCreator();
        void onOpenNotifications();
        void onOpenSettings();
        void onToast(String msg);
    }

    private final ThemeManager tm;
    private final NotesDb db;
    private final Listener listener;
    private String activeFilter = "All"; // All, Important, Bookmarked, Trash
    private String activeTag = "#All";
    private String activeFolderFilter = null;
    private boolean searchOpen = false;
    private String searchQuery = "";

    private final ScrollView scroll;
    private final LinearLayout headerWrap;
    private final LinearLayout listContainer;
    private final LinearLayout filtersRow;
    private final LinearLayout tagsRow;
    private final EditText searchInput;
    private final TextView titleView;
    private final TextView totalBadge;
    private final TextView unreadBadge;
    private final FrameLayout gridBtn;
    private final FrameLayout listBtn;
    private final int sidePad;

    public HomeView(Context ctx, Listener listener) {
        super(ctx);
        this.tm = ThemeManager.get(ctx);
        this.db = NotesDb.get(ctx);
        this.listener = listener;
        this.sidePad = UiKit.dp(ctx, UiKit.sidePaddingDp(ctx));
        setOrientation(VERTICAL);
        setBackgroundColor(tm.bg());

        // Top Bar matching prototype: Avatar + Welcome back / Name  |  Search • Bell • Lime +
        LinearLayout topBar = new LinearLayout(ctx);
        topBar.setOrientation(HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(sidePad, UiKit.dp(ctx, 8), sidePad, UiKit.dp(ctx, 6));

        LinearLayout profile = new LinearLayout(ctx);
        profile.setOrientation(HORIZONTAL);
        profile.setGravity(Gravity.CENTER_VERTICAL);
        profile.setClickable(true);
        profile.setFocusable(true);
        profile.setOnClickListener(v -> {
            UiKit.haptic(v);
            listener.onOpenCreator();
        });

        profile.addView(new UiKit.AvatarBadgeView(ctx, "A"),
                new LayoutParams(UiKit.dp(ctx, 38), UiKit.dp(ctx, 38)));

        LinearLayout greetCol = new LinearLayout(ctx);
        greetCol.setOrientation(VERTICAL);
        greetCol.setPadding(UiKit.dp(ctx, 10), 0, UiKit.dp(ctx, 6), 0);
        TextView sub = UiKit.label(ctx, "Welcome back", 11f, tm.textMuted(), false);
        sub.setSingleLine(true);
        TextView nm = UiKit.label(ctx, tm.getUserName() + "  ☕", 14.5f, tm.textPrimary(), true);
        nm.setSingleLine(true);
        nm.setEllipsize(TextUtils.TruncateAt.END);
        greetCol.addView(sub);
        greetCol.addView(nm);
        profile.addView(greetCol, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
        topBar.addView(profile, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

        int btnSize = UiKit.screenWidthDp(ctx) <= 340 ? 35 : 38;
        int btnGap = UiKit.dp(ctx, 7);

        searchInput = new EditText(ctx);
        topBar.addView(UiKit.iconCircle(ctx, "search", btnSize, tm.surfaceAlt(), tm.textPrimary(), tm.borderSubtle(), v -> {
            searchOpen = !searchOpen;
            if (!searchOpen) {
                searchQuery = "";
                searchInput.setText("");
            }
            refresh();
        }));
        topBar.addView(new View(ctx), new LayoutParams(btnGap, 1));

        FrameLayout bellWrap = new FrameLayout(ctx);
        bellWrap.addView(UiKit.iconCircle(ctx, "bell", btnSize, tm.surfaceAlt(), tm.textPrimary(), tm.borderSubtle(),
                v -> listener.onOpenNotifications()));
        unreadBadge = new TextView(ctx);
        unreadBadge.setBackground(UiKit.roundRect(ctx, 0xFFFF6B6B, 999));
        FrameLayout.LayoutParams bLp = new FrameLayout.LayoutParams(UiKit.dp(ctx, 8), UiKit.dp(ctx, 8), Gravity.TOP | Gravity.END);
        bLp.setMargins(0, UiKit.dp(ctx, 4), UiKit.dp(ctx, 4), 0);
        bellWrap.addView(unreadBadge, bLp);
        topBar.addView(bellWrap);
        topBar.addView(new View(ctx), new LayoutParams(btnGap, 1));

        topBar.addView(UiKit.iconCircle(ctx, "plus", btnSize, ThemeManager.LIME, ThemeManager.LIME_INK, ThemeManager.LIME_INK,
                v -> listener.onCreateNote()));
        addView(topBar);

        // Scrollable Body
        scroll = new ScrollView(ctx);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);

        headerWrap = new LinearLayout(ctx);
        headerWrap.setOrientation(VERTICAL);
        headerWrap.setClipChildren(false);
        headerWrap.setClipToPadding(false);
        headerWrap.setPadding(sidePad, UiKit.dp(ctx, 6), sidePad, UiKit.navSafeBottomPx(ctx, 0));

        // Title + Count + Settings + Layout Toggle row
        LinearLayout titleRow = new LinearLayout(ctx);
        titleRow.setOrientation(HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titleGroup = new LinearLayout(ctx);
        titleGroup.setOrientation(HORIZONTAL);
        titleGroup.setGravity(Gravity.CENTER_VERTICAL);
        titleView = UiKit.label(ctx, "My Notes", 30, tm.textPrimary(), true);
        titleView.setLetterSpacing(-0.02f);
        titleView.setSingleLine(true);
        titleView.setEllipsize(TextUtils.TruncateAt.END);
        titleGroup.addView(titleView);

        totalBadge = UiKit.pill(ctx, "0", tm.surfaceAlt(), tm.textMuted(), 11.5f, tm.borderSubtle());
        totalBadge.setPadding(UiKit.dp(ctx, 9), UiKit.dp(ctx, 3), UiKit.dp(ctx, 9), UiKit.dp(ctx, 3));
        LayoutParams tbLp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        tbLp.leftMargin = UiKit.dp(ctx, 8);
        titleGroup.addView(totalBadge, tbLp);
        titleRow.addView(titleGroup, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

        FrameLayout settingsMini = UiKit.iconCircle(ctx, "settings", 34, tm.surfaceAlt(), tm.textPrimary(), tm.borderSubtle(),
                v -> listener.onOpenSettings());
        titleRow.addView(settingsMini);
        titleRow.addView(new View(ctx), new LayoutParams(UiKit.dp(ctx, 6), 1));

        LinearLayout toggleWrap = new LinearLayout(ctx);
        toggleWrap.setOrientation(HORIZONTAL);
        toggleWrap.setPadding(UiKit.dp(ctx, 3), UiKit.dp(ctx, 3), UiKit.dp(ctx, 3), UiKit.dp(ctx, 3));
        toggleWrap.setBackground(UiKit.roundRectStroke(ctx, tm.surfaceAlt(), 12, tm.borderSubtle(), 1));

        gridBtn = UiKit.iconCircle(ctx, "grid", 30, Color.TRANSPARENT, tm.textPrimary(), 0, v -> {
            tm.setGrid(true);
            refresh();
        });
        listBtn = UiKit.iconCircle(ctx, "list", 30, Color.TRANSPARENT, tm.textPrimary(), 0, v -> {
            tm.setGrid(false);
            refresh();
        });
        toggleWrap.addView(gridBtn);
        toggleWrap.addView(listBtn);
        titleRow.addView(toggleWrap);
        headerWrap.addView(titleRow);

        // Search bar
        searchInput.setHint("Search titles, content, or #tags...");
        searchInput.setTextSize(13.5f);
        searchInput.setTextColor(tm.textPrimary());
        searchInput.setHintTextColor(tm.textMuted());
        searchInput.setSingleLine(true);
        searchInput.setPadding(UiKit.dp(ctx, 16), UiKit.dp(ctx, 11), UiKit.dp(ctx, 16), UiKit.dp(ctx, 11));
        searchInput.setBackground(UiKit.roundRectStroke(ctx, tm.surface(), 999, tm.borderSubtle(), 1));
        LayoutParams siLp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        siLp.topMargin = UiKit.dp(ctx, 10);
        headerWrap.addView(searchInput, siLp);
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s.toString();
                renderNotes(false);
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        // Segmented Filter Pills
        HorizontalScrollView filterScroll = new HorizontalScrollView(ctx);
        filterScroll.setHorizontalScrollBarEnabled(false);
        filtersRow = new LinearLayout(ctx);
        filtersRow.setOrientation(HORIZONTAL);
        filterScroll.addView(filtersRow);
        LayoutParams fLp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        fLp.topMargin = UiKit.dp(ctx, 12);
        headerWrap.addView(filterScroll, fLp);

        // Hashtag chips row
        HorizontalScrollView tagScroll = new HorizontalScrollView(ctx);
        tagScroll.setHorizontalScrollBarEnabled(false);
        tagsRow = new LinearLayout(ctx);
        tagsRow.setOrientation(HORIZONTAL);
        tagScroll.addView(tagsRow);
        LayoutParams tLp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        tLp.topMargin = UiKit.dp(ctx, 8);
        headerWrap.addView(tagScroll, tLp);

        // Notes List / Grid Container
        listContainer = new LinearLayout(ctx);
        listContainer.setOrientation(VERTICAL);
        listContainer.setClipChildren(false);
        listContainer.setClipToPadding(false);
        LayoutParams lLp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        lLp.topMargin = UiKit.dp(ctx, 14);
        headerWrap.addView(listContainer, lLp);

        scroll.addView(headerWrap, new FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        addView(scroll, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));

        refresh();
    }

    public void applyBottomInset(int bottomInsetPx) {
        headerWrap.setPadding(sidePad, UiKit.dp(getContext(), 6), sidePad,
                UiKit.navSafeBottomPx(getContext(), bottomInsetPx));
    }

    public void setFolderFilter(String folderName) {
        this.activeFolderFilter = folderName;
        this.activeFilter = "All";
        this.activeTag = "#All";
        refresh();
    }

    public void refresh() {
        unreadBadge.setVisibility(db.countUnreadReminders() > 0 ? VISIBLE : GONE);
        searchInput.setVisibility(searchOpen ? VISIBLE : GONE);
        titleView.setText(activeFolderFilter != null ? activeFolderFilter : "My Notes");

        boolean grid = tm.isGrid();
        int activeBg = tm.isDark() ? Color.WHITE : ThemeManager.INK;
        int activeFg = tm.isDark() ? ThemeManager.INK : Color.WHITE;
        gridBtn.setBackground(UiKit.roundRect(getContext(), grid ? activeBg : Color.TRANSPARENT, 9));
        ((UiKit.IconView) gridBtn.getChildAt(0)).setIconColor(grid ? activeFg : tm.textMuted());
        listBtn.setBackground(UiKit.roundRect(getContext(), !grid ? activeBg : Color.TRANSPARENT, 9));
        ((UiKit.IconView) listBtn.getChildAt(0)).setIconColor(!grid ? activeFg : tm.textMuted());

        buildFilterPills();
        buildTagChips();
        renderNotes(true);
    }

    private void clearAllFilters() {
        activeFilter = "All";
        activeTag = "#All";
        activeFolderFilter = null;
        searchQuery = "";
        searchInput.setText("");
        searchOpen = false;
        refresh();
    }

    private void buildFilterPills() {
        Context ctx = getContext();
        filtersRow.removeAllViews();
        List<Models.Note> activeNotes = db.getNotes(false);
        totalBadge.setText(String.valueOf(activeNotes.size()));
        int impCount = 0, bmCount = 0;
        for (Models.Note n : activeNotes) {
            if (n.important) impCount++;
            if (n.bookmarked) bmCount++;
        }
        int trashCount = db.countTrashedNotes();

        if (activeFolderFilter != null) {
            TextView clear = UiKit.pill(ctx, "✕ " + activeFolderFilter, ThemeManager.LIME, ThemeManager.LIME_INK, 12, ThemeManager.LIME_INK);
            clear.setOnClickListener(v -> {
                UiKit.haptic(v);
                activeFolderFilter = null;
                refresh();
            });
            LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            lp.rightMargin = UiKit.dp(ctx, 7);
            filtersRow.addView(clear, lp);
        }

        List<String[]> defs = new ArrayList<>();
        defs.add(new String[]{"All", "All (" + activeNotes.size() + ")"});
        defs.add(new String[]{"Important", "Important (" + impCount + ")"});
        defs.add(new String[]{"Bookmarked", "Bookmarked (" + bmCount + ")"});
        if (trashCount > 0 || "Trash".equals(activeFilter)) {
            defs.add(new String[]{"Trash", "Trash (" + trashCount + ")"});
        }
        for (String[] def : defs) {
            boolean active = activeFilter.equals(def[0]);
            int bg = active ? (tm.isDark() ? Color.WHITE : ThemeManager.INK) : Color.TRANSPARENT;
            int fg = active ? (tm.isDark() ? 0xFF0A0A0C : Color.WHITE) : tm.textMuted();
            int st = active ? 0 : tm.borderSubtle();
            TextView p = UiKit.pill(ctx, def[1], bg, fg, 12, st);
            p.setOnClickListener(v -> {
                UiKit.haptic(v);
                activeFilter = def[0];
                refresh();
            });
            LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            lp.rightMargin = UiKit.dp(ctx, 7);
            filtersRow.addView(p, lp);
        }
    }

    private void buildTagChips() {
        Context ctx = getContext();
        tagsRow.removeAllViews();
        String[] tags = {"#All", "#Work", "#Personal", "#Fitness", "#Ideas"};
        for (String t : tags) {
            boolean active = activeTag.equals(t);
            int bg = active ? ThemeManager.LIME : tm.surface();
            int fg = active ? ThemeManager.LIME_INK : tm.textPrimary();
            int st = active ? ThemeManager.LIME_INK : (tm.isDark() ? 0x26FFFFFF : 0xFF18181B);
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

    private void renderNotes(boolean preserveScroll) {
        final int prevY = preserveScroll ? scroll.getScrollY() : 0;
        Context ctx = getContext();
        listContainer.removeAllViews();

        boolean showingTrash = "Trash".equals(activeFilter);
        List<Models.Note> raw = db.getNotes(showingTrash);
        List<Models.Note> filtered = new ArrayList<>();
        String q = searchQuery.trim().toLowerCase();
        boolean hasFilter = !showingTrash && (!"All".equals(activeFilter) || !"#All".equals(activeTag)
                || activeFolderFilter != null || !q.isEmpty());

        for (Models.Note n : raw) {
            if (!showingTrash) {
                if ("Important".equals(activeFilter) && !n.important) continue;
                if ("Bookmarked".equals(activeFilter) && !n.bookmarked) continue;
                if (activeFolderFilter != null && !activeFolderFilter.equalsIgnoreCase(n.folder)) continue;
            }
            if (!"#All".equals(activeTag) && !activeTag.equalsIgnoreCase(n.tag)) continue;
            if (!q.isEmpty()) {
                boolean hit = (n.title != null && n.title.toLowerCase().contains(q))
                        || (n.body != null && n.body.toLowerCase().contains(q))
                        || (n.tag != null && n.tag.toLowerCase().contains(q))
                        || (n.folder != null && n.folder.toLowerCase().contains(q));
                if (!hit) continue;
            }
            filtered.add(n);
        }

        // Subtle status bar when filtering or viewing Trash
        if (showingTrash && !filtered.isEmpty()) {
            LinearLayout bar = new LinearLayout(ctx);
            bar.setOrientation(HORIZONTAL);
            bar.setGravity(Gravity.CENTER_VERTICAL);
            bar.addView(UiKit.label(ctx, filtered.size() + " in Trash", 12, tm.textMuted(), true),
                    new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
            TextView emptyBtn = UiKit.pill(ctx, "Empty Trash", 0xFFFF6B6B, Color.WHITE, 11.5f, 0);
            emptyBtn.setOnClickListener(v -> {
                UiKit.haptic(v);
                UiKit.dialogBuilder(ctx, tm)
                        .setTitle("Empty Trash?")
                        .setMessage("All trashed notes will be permanently deleted.")
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Delete All", (d, w) -> {
                            db.emptyTrash();
                            listener.onToast("Trash emptied");
                            refresh();
                        })
                        .show();
            });
            bar.addView(emptyBtn);
            LayoutParams bp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            bp.bottomMargin = UiKit.dp(ctx, 10);
            listContainer.addView(bar, bp);
        } else if (hasFilter && !raw.isEmpty()) {
            LinearLayout bar = new LinearLayout(ctx);
            bar.setOrientation(HORIZONTAL);
            bar.setGravity(Gravity.CENTER_VERTICAL);
            bar.addView(UiKit.label(ctx, "Showing " + filtered.size() + " of " + raw.size() + " notes", 12, tm.textMuted(), true),
                    new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
            TextView clr = UiKit.pill(ctx, "Show all", tm.surfaceAlt(), tm.textPrimary(), 11, tm.borderSubtle());
            clr.setOnClickListener(v -> {
                UiKit.haptic(v);
                clearAllFilters();
            });
            bar.addView(clr);
            LayoutParams bp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            bp.bottomMargin = UiKit.dp(ctx, 10);
            listContainer.addView(bar, bp);
        }

        if (filtered.isEmpty()) {
            LinearLayout emptyBox = new LinearLayout(ctx);
            emptyBox.setOrientation(VERTICAL);
            emptyBox.setGravity(Gravity.CENTER);
            emptyBox.setPadding(UiKit.dp(ctx, 24), UiKit.dp(ctx, 56), UiKit.dp(ctx, 24), UiKit.dp(ctx, 48));

            String heading = showingTrash ? "Trash is empty"
                    : (hasFilter ? "No notes match this filter" : "Your notebook is empty");
            String sub = showingTrash ? "Deleted notes will appear here for recovery."
                    : (hasFilter ? "Tap \"Show all\" to view all " + raw.size() + " of your notes."
                    : "Capture an idea, checklist, or quick sketch — 100% offline.");
            emptyBox.addView(UiKit.label(ctx, heading, 16, tm.textPrimary(), true));
            TextView subTv = UiKit.label(ctx, sub, 12.5f, tm.textMuted(), false);
            subTv.setGravity(Gravity.CENTER);
            LayoutParams slp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            slp.topMargin = UiKit.dp(ctx, 6);
            emptyBox.addView(subTv, slp);

            if (hasFilter) {
                TextView cta = UiKit.pill(ctx, "Show All Notes", ThemeManager.LIME, ThemeManager.LIME_INK, 12.5f, ThemeManager.LIME_INK);
                cta.setPadding(UiKit.dp(ctx, 20), UiKit.dp(ctx, 10), UiKit.dp(ctx, 20), UiKit.dp(ctx, 10));
                cta.setOnClickListener(v -> {
                    UiKit.haptic(v);
                    clearAllFilters();
                });
                LayoutParams cp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
                cp.topMargin = UiKit.dp(ctx, 16);
                emptyBox.addView(cta, cp);
            } else if (!showingTrash) {
                TextView cta = UiKit.pill(ctx, "+  Create First Note", ThemeManager.LIME, ThemeManager.LIME_INK, 12.5f, ThemeManager.LIME_INK);
                cta.setPadding(UiKit.dp(ctx, 20), UiKit.dp(ctx, 10), UiKit.dp(ctx, 20), UiKit.dp(ctx, 10));
                cta.setOnClickListener(v -> {
                    UiKit.haptic(v);
                    listener.onCreateNote();
                });
                LayoutParams cp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
                cp.topMargin = UiKit.dp(ctx, 16);
                emptyBox.addView(cta, cp);
            }
            listContainer.addView(emptyBox);
            return;
        }

        boolean grid = tm.isGrid();
        int cols = grid ? UiKit.gridColumns(ctx, 2, 3) : 1;
        int gap = UiKit.dp(ctx, 12);

        if (!grid) {
            // Full-width readable list view — zero truncation clutter
            for (int i = 0; i < filtered.size(); i++) {
                View card = buildNoteCard(filtered.get(i), i, true, showingTrash);
                LayoutParams lp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = gap;
                listContainer.addView(card, lp);
            }
        } else {
            // Safe Bento grid: WRAP_CONTENT rows with baselineAligned=false so NO card ever clips or collapses!
            int i = 0;
            while (i < filtered.size()) {
                Models.Note first = filtered.get(i);
                boolean firstWide = (cols == 2) && ("ice".equals(first.color) || "sand".equals(first.color));
                if (firstWide) {
                    View card = buildNoteCard(first, i, true, showingTrash);
                    LayoutParams lp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
                    lp.bottomMargin = gap;
                    listContainer.addView(card, lp);
                    i++;
                    continue;
                }

                LinearLayout row = new LinearLayout(ctx);
                row.setOrientation(HORIZONTAL);
                row.setBaselineAligned(false);
                row.setClipChildren(false);
                row.setClipToPadding(false);

                int taken = 0;
                for (int c = 0; c < cols; c++) {
                    if (c > 0) row.addView(new View(ctx), new LayoutParams(gap, 1));
                    if (i + taken < filtered.size()) {
                        Models.Note cur = filtered.get(i + taken);
                        boolean curWide = (cols == 2) && ("ice".equals(cur.color) || "sand".equals(cur.color));
                        if (taken > 0 && curWide) {
                            row.addView(new View(ctx), new LayoutParams(0, 1, 1f));
                        } else {
                            View card = buildNoteCard(cur, i + taken, false, showingTrash);
                            // CRITICAL: WRAP_CONTENT height inside horizontal row inside ScrollView!
                            row.addView(card, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
                            taken++;
                        }
                    } else {
                        row.addView(new View(ctx), new LayoutParams(0, 1, 1f));
                    }
                }
                i += taken;
                LayoutParams rlp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
                rlp.bottomMargin = gap;
                listContainer.addView(row, rlp);
            }
        }

        if (preserveScroll && prevY > 0) {
            scroll.post(() -> scroll.scrollTo(0, prevY));
        }
    }

    private View buildNoteCard(Models.Note n, int idx, boolean fullWidth, boolean inTrash) {
        Context ctx = getContext();
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(VERTICAL);
        int padH = UiKit.dp(ctx, fullWidth ? 16 : 14);
        int padV = UiKit.dp(ctx, 14);
        card.setPadding(padH, padV, padH, UiKit.dp(ctx, 12));
        card.setMinimumHeight(UiKit.dp(ctx, fullWidth ? 88 : 132));
        UiKit.applyCardStyle(card, tm, ThemeManager.noteColor(n.color), 22, true);
        if (tm.isNeo() && !fullWidth) {
            card.setRotation(idx % 2 == 0 ? -0.9f : 0.9f);
        }

        // Title Row + Bookmark / Important indicator
        LinearLayout top = new LinearLayout(ctx);
        top.setOrientation(HORIZONTAL);
        top.setGravity(Gravity.TOP);

        String displayTitle = TextUtils.isEmpty(n.title) ? "Untitled note" : n.title.trim();
        TextView tvTitle = UiKit.label(ctx, displayTitle, fullWidth ? 16f : 15f, ThemeManager.INK, true);
        tvTitle.setMaxLines(2);
        tvTitle.setEllipsize(TextUtils.TruncateAt.END);
        tvTitle.setLineSpacing(UiKit.dpf(ctx, 1.5f), 1f);
        top.addView(tvTitle, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

        if (n.bookmarked) {
            UiKit.IconView bm = new UiKit.IconView(ctx, "bookmark_fill", ThemeManager.INK);
            LayoutParams blp = new LayoutParams(UiKit.dp(ctx, 15), UiKit.dp(ctx, 15));
            blp.leftMargin = UiKit.dp(ctx, 6);
            blp.topMargin = UiKit.dp(ctx, 2);
            top.addView(bm, blp);
        }
        if (n.important) {
            UiKit.IconView st = new UiKit.IconView(ctx, "star_fill", 0xFF141414);
            LayoutParams slp = new LayoutParams(UiKit.dp(ctx, 14), UiKit.dp(ctx, 14));
            slp.leftMargin = UiKit.dp(ctx, 5);
            slp.topMargin = UiKit.dp(ctx, 2);
            top.addView(st, slp);
        }
        card.addView(top);

        // Checklist Items (up to 5 visible + "+N more" count so nothing feels hidden)
        if (n.checklist != null && !n.checklist.isEmpty()) {
            LinearLayout checks = new LinearLayout(ctx);
            checks.setOrientation(VERTICAL);
            LayoutParams clp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            clp.topMargin = UiKit.dp(ctx, 9);
            int max = Math.min(fullWidth ? 6 : 4, n.checklist.size());
            for (int cIdx = 0; cIdx < max; cIdx++) {
                Models.CheckItem item = n.checklist.get(cIdx);
                LinearLayout row = new LinearLayout(ctx);
                row.setOrientation(HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(UiKit.dp(ctx, 9), UiKit.dp(ctx, 6), UiKit.dp(ctx, 9), UiKit.dp(ctx, 6));
                row.setBackground(UiKit.roundRect(ctx, 0x1A000000, 999));

                FrameLayout box = new FrameLayout(ctx);
                int bsz = UiKit.dp(ctx, 16);
                box.setBackground(UiKit.roundRectStroke(ctx, item.done ? ThemeManager.INK : Color.TRANSPARENT,
                        999, ThemeManager.INK, 1.4f));
                if (item.done) {
                    View inner = new View(ctx);
                    inner.setBackground(UiKit.roundRect(ctx, ThemeManager.BUTTER, 999));
                    box.addView(inner, new FrameLayout.LayoutParams(UiKit.dp(ctx, 6), UiKit.dp(ctx, 6), Gravity.CENTER));
                }
                row.addView(box, new LayoutParams(bsz, bsz));

                String itemText = TextUtils.isEmpty(item.text) ? "Checklist item" : item.text;
                TextView txt = UiKit.label(ctx, itemText, 12f, ThemeManager.INK, false);
                txt.setSingleLine(true);
                txt.setEllipsize(TextUtils.TruncateAt.END);
                if (item.done) {
                    txt.setPaintFlags(txt.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                    txt.setAlpha(0.55f);
                }
                LayoutParams tlp = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
                tlp.leftMargin = UiKit.dp(ctx, 8);
                row.addView(txt, tlp);

                if (!inTrash) {
                    row.setOnClickListener(v -> {
                        UiKit.haptic(v);
                        item.done = !item.done;
                        db.saveNote(n);
                        renderNotes(true);
                    });
                }
                LayoutParams rlp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
                rlp.bottomMargin = UiKit.dp(ctx, 5);
                checks.addView(row, rlp);
            }
            if (n.checklist.size() > max) {
                TextView more = UiKit.label(ctx, "+" + (n.checklist.size() - max) + " more items", 11f, 0xA6141414, true);
                more.setPadding(UiKit.dp(ctx, 4), UiKit.dp(ctx, 1), 0, 0);
                checks.addView(more);
            }
            card.addView(checks, clp);
        }

        // Body text preview (always shown if present, even alongside checklists in fullWidth!)
        if (!TextUtils.isEmpty(n.body) && (n.checklist == null || n.checklist.isEmpty() || fullWidth)) {
            TextView body = UiKit.label(ctx, n.body.trim(), fullWidth ? 13f : 12.5f, 0xD9141414, false);
            body.setMaxLines(fullWidth ? 5 : 4);
            body.setEllipsize(TextUtils.TruncateAt.END);
            body.setLineSpacing(UiKit.dpf(ctx, 2.5f), 1f);
            LayoutParams blp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            blp.topMargin = UiKit.dp(ctx, 7);
            card.addView(body, blp);
        }

        // Sketch thumbnail preview
        if (!TextUtils.isEmpty(n.sketchPath)) {
            Bitmap bmp = UiKit.decodeSampledBitmap(n.sketchPath, 480);
            if (bmp != null) {
                ImageView iv = new ImageView(ctx);
                iv.setImageBitmap(bmp);
                iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
                iv.setBackground(UiKit.roundRectStroke(ctx, Color.WHITE, 12, 0x18000000, 1));
                LayoutParams ilp = new LayoutParams(LayoutParams.MATCH_PARENT, UiKit.dp(ctx, fullWidth ? 110 : 72));
                ilp.topMargin = UiKit.dp(ctx, 8);
                card.addView(iv, ilp);
            }
        }

        // Clean Footer Row (explicit topMargin — NO weight=1f collapse bug!)
        if (inTrash) {
            LinearLayout actions = new LinearLayout(ctx);
            actions.setOrientation(HORIZONTAL);
            LayoutParams alp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            alp.topMargin = UiKit.dp(ctx, 12);
            TextView restore = UiKit.pill(ctx, "Restore", ThemeManager.INK, ThemeManager.LIME, 11, 0);
            restore.setOnClickListener(v -> {
                UiKit.haptic(v);
                db.setNoteTrashed(n.id, false);
                listener.onToast("Note restored");
                refresh();
            });
            TextView del = UiKit.pill(ctx, "Delete", 0x33000000, ThemeManager.INK, 11, 0);
            del.setOnClickListener(v -> {
                UiKit.haptic(v);
                db.deleteNoteForever(n.id);
                listener.onToast("Deleted forever");
                refresh();
            });
            actions.addView(restore);
            actions.addView(new View(ctx), new LayoutParams(UiKit.dp(ctx, 6), 1));
            actions.addView(del);
            card.addView(actions, alp);
        } else {
            LinearLayout foot = new LinearLayout(ctx);
            foot.setOrientation(HORIZONTAL);
            foot.setGravity(Gravity.CENTER_VERTICAL);
            LayoutParams flp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            flp.topMargin = UiKit.dp(ctx, 12);

            TextView tagChip = UiKit.pill(ctx, TextUtils.isEmpty(n.tag) ? "#Note" : n.tag,
                    0x18000000, 0xCC141414, 10.5f, 0);
            tagChip.setPadding(UiKit.dp(ctx, 8), UiKit.dp(ctx, 3), UiKit.dp(ctx, 8), UiKit.dp(ctx, 3));
            foot.addView(tagChip);

            if (fullWidth && !TextUtils.isEmpty(n.folder) && !"General".equalsIgnoreCase(n.folder)) {
                TextView fld = UiKit.label(ctx, "  •  " + n.folder, 10.5f, 0x99141414, true);
                foot.addView(fld);
            }

            foot.addView(new View(ctx), new LayoutParams(0, 1, 1f));
            String shortDate = n.dateText != null && n.dateText.length() >= 6
                    ? n.dateText.substring(0, 6)
                    : (n.dateText == null ? "" : n.dateText);
            foot.addView(UiKit.label(ctx, shortDate, 10.5f, 0x99141414, false));
            card.addView(foot, flp);

            card.setClickable(true);
            card.setFocusable(true);
            card.setOnClickListener(v -> {
                UiKit.haptic(v);
                listener.onOpenNote(n.id);
            });
        }
        return card;
    }
}
