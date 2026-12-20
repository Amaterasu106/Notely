package com.amaterasu.notely;

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

public class FoldersView extends LinearLayout {
    public interface Listener {
        void onOpenFolder(String folderName);
        void onOpenCreator();
        void onOpenSettings();
        void onToast(String msg);
    }

    private final ThemeManager tm;
    private final NotesDb db;
    private final Listener listener;
    private final LinearLayout body;
    private final LinearLayout listWrap;
    private final int sidePad;

    public FoldersView(Context ctx, Listener listener) {
        super(ctx);
        this.tm = ThemeManager.get(ctx);
        this.db = NotesDb.get(ctx);
        this.listener = listener;
        this.sidePad = UiKit.dp(ctx, UiKit.sidePaddingDp(ctx));
        setOrientation(VERTICAL);
        setBackgroundColor(tm.isDark() ? 0xFF0B0B0D : Color.WHITE);

        LinearLayout top = new LinearLayout(ctx);
        top.setOrientation(HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(sidePad, UiKit.dp(ctx, 8), sidePad, UiKit.dp(ctx, 6));

        TextView creatorChip = UiKit.pill(ctx, "☕  Creator",
                tm.isDark() ? 0x22FFFFFF : ThemeManager.BUTTER,
                tm.isDark() ? Color.WHITE : ThemeManager.INK, 11.5f, tm.borderSubtle());
        creatorChip.setOnClickListener(v -> {
            UiKit.haptic(v);
            listener.onOpenCreator();
        });
        top.addView(creatorChip);
        top.addView(new View(ctx), new LayoutParams(0, 1, 1f));

        top.addView(UiKit.iconCircle(ctx, "settings", 38, tm.surfaceAlt(), tm.textPrimary(), tm.borderSubtle(),
                v -> listener.onOpenSettings()));
        top.addView(new View(ctx), new LayoutParams(UiKit.dp(ctx, 8), 1));
        top.addView(UiKit.iconCircle(ctx, "plus", 38, ThemeManager.LIME, ThemeManager.LIME_INK, ThemeManager.LIME_INK,
                v -> openNewFolderDialog()));
        addView(top);

        ScrollView scroll = new ScrollView(ctx);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);

        body = new LinearLayout(ctx);
        body.setOrientation(VERTICAL);
        body.setPadding(sidePad, UiKit.dp(ctx, 6), sidePad, UiKit.navSafeBottomPx(ctx, 0));

        TextView heading = UiKit.label(ctx, "Folders", 30, tm.textPrimary(), true);
        heading.setLetterSpacing(-0.02f);
        body.addView(heading);
        body.addView(UiKit.label(ctx, "Long-press a custom folder to remove it", 12, tm.textMuted(), false));

        listWrap = new LinearLayout(ctx);
        listWrap.setOrientation(VERTICAL);
        LayoutParams lwp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        lwp.topMargin = UiKit.dp(ctx, 14);
        body.addView(listWrap, lwp);

        scroll.addView(body);
        addView(scroll, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));

        refresh();
    }

    public void applyBottomInset(int bottomInsetPx) {
        body.setPadding(sidePad, UiKit.dp(getContext(), 6), sidePad,
                UiKit.navSafeBottomPx(getContext(), bottomInsetPx));
    }

    public void refresh() {
        Context ctx = getContext();
        listWrap.removeAllViews();
        List<Models.FolderItem> folders = db.getFolders();
        int cols = UiKit.gridColumns(ctx, 1, 2);
        int gap = UiKit.dp(ctx, 12);
        for (int i = 0; i < folders.size(); i += cols) {
            if (cols == 1) {
                View card = buildFolderCard(folders.get(i));
                LayoutParams clp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
                clp.bottomMargin = gap;
                listWrap.addView(card, clp);
            } else {
                LinearLayout row = new LinearLayout(ctx);
                row.setOrientation(HORIZONTAL);
                row.setBaselineAligned(false);
                row.addView(buildFolderCard(folders.get(i)), new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
                row.addView(new View(ctx), new LayoutParams(gap, 1));
                if (i + 1 < folders.size()) {
                    row.addView(buildFolderCard(folders.get(i + 1)), new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
                } else {
                    row.addView(new View(ctx), new LayoutParams(0, 1, 1f));
                }
                LayoutParams rlp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
                rlp.bottomMargin = gap;
                listWrap.addView(row, rlp);
            }
        }
    }

    private View buildFolderCard(Models.FolderItem f) {
        Context ctx = getContext();
        int count = db.countNotesInFolder(f.name);

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(VERTICAL);
        card.setPadding(UiKit.dp(ctx, 18), UiKit.dp(ctx, 16), UiKit.dp(ctx, 18), UiKit.dp(ctx, 16));
        UiKit.applyCardStyle(card, tm, ThemeManager.noteColor(f.color), 24, true);
        card.setElevation(UiKit.dpf(ctx, 4));

        LinearLayout topRow = new LinearLayout(ctx);
        topRow.setOrientation(HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        topRow.addView(new UiKit.IconView(ctx, "folder", ThemeManager.INK),
                new LayoutParams(UiKit.dp(ctx, 20), UiKit.dp(ctx, 20)));
        topRow.addView(new View(ctx), new LayoutParams(0, 1, 1f));
        topRow.addView(UiKit.pill(ctx, count + (count == 1 ? " note" : " notes"),
                0x22000000, ThemeManager.INK, 11, 0));
        card.addView(topRow);

        TextView name = UiKit.label(ctx, f.name, 20, ThemeManager.INK, true);
        LayoutParams nlp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        nlp.topMargin = UiKit.dp(ctx, 10);
        card.addView(name, nlp);

        TextView desc = UiKit.label(ctx, f.description, 12, 0xBB141414, false);
        LayoutParams dlp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        dlp.topMargin = UiKit.dp(ctx, 2);
        card.addView(desc, dlp);

        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(v -> {
            UiKit.haptic(v);
            listener.onOpenFolder(f.name);
        });
        card.setOnLongClickListener(v -> {
            UiKit.haptic(v);
            if ("General".equalsIgnoreCase(f.name)) {
                listener.onToast("Default folder can't be removed");
                return true;
            }
            UiKit.dialogBuilder(ctx, tm)
                    .setTitle("Delete \"" + f.name + "\"?")
                    .setMessage("Any notes inside will be moved safely to General.")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Delete", (d, w) -> {
                        db.deleteFolderAndReassign(f.id, f.name);
                        listener.onToast("Folder removed");
                        refresh();
                    })
                    .show();
            return true;
        });
        return card;
    }

    private void openNewFolderDialog() {
        Context ctx = getContext();
        String[] colors = {"butter", "ice", "coral", "mint", "lavender", "sand"};
        final String[] selColor = {"ice"};

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(VERTICAL);
        root.setPadding(UiKit.dp(ctx, 18), UiKit.dp(ctx, 12), UiKit.dp(ctx, 18), UiKit.dp(ctx, 8));

        EditText nameEt = new EditText(ctx);
        nameEt.setHint("Folder name (e.g. Work, Travel)");
        nameEt.setSingleLine(true);
        root.addView(nameEt);

        EditText descEt = new EditText(ctx);
        descEt.setHint("Short description");
        descEt.setSingleLine(true);
        root.addView(descEt);

        HorizontalScrollView hs = new HorizontalScrollView(ctx);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout dots = new LinearLayout(ctx);
        dots.setOrientation(HORIZONTAL);
        LayoutParams dlp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        dlp.topMargin = UiKit.dp(ctx, 12);
        final Runnable[] renderDots = new Runnable[1];
        renderDots[0] = () -> {
            dots.removeAllViews();
            for (String c : colors) {
                boolean active = c.equals(selColor[0]);
                int ring = active ? (tm.isDark() ? Color.WHITE : ThemeManager.INK) : 0x33888888;
                View dot = new View(ctx);
                dot.setBackground(UiKit.roundRectStroke(ctx, ThemeManager.noteColor(c), 999, ring, active ? 3f : 1f));
                LayoutParams lp = new LayoutParams(UiKit.dp(ctx, 30), UiKit.dp(ctx, 30));
                lp.rightMargin = UiKit.dp(ctx, 8);
                dot.setOnClickListener(v -> {
                    selColor[0] = c;
                    renderDots[0].run();
                });
                dots.addView(dot, lp);
            }
        };
        renderDots[0].run();
        hs.addView(dots);
        root.addView(hs, dlp);

        UiKit.dialogBuilder(ctx, tm)
                .setTitle("Create Folder")
                .setView(root)
                .setPositiveButton("Create", (d, w) -> {
                    String n = nameEt.getText().toString().trim();
                    if (n.isEmpty()) return;
                    if (db.addFolder(n, selColor[0], descEt.getText().toString())) {
                        listener.onToast("Created " + n);
                        refresh();
                    } else {
                        listener.onToast("Folder already exists");
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
