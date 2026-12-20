package com.amaterasu.notely;

import android.content.Context;
import android.content.Intent;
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
import android.widget.Toast;

import java.util.List;
import java.util.Map;

public class EditorView extends FrameLayout {
    public interface Listener {
        void onExit(String message);
    }

    private final ThemeManager tm;
    private final NotesDb db;
    private final Models.Note note;
    private final Listener listener;
    private final LinearLayout colorMenu;
    private final LinearLayout tagRow;
    private final LinearLayout checklistWrap;
    private final LinearLayout sketchWrap;
    private final EditText titleInput;
    private final EditText bodyInput;
    private final TextView metaLabel;
    private final FrameLayout starBtn;
    private final FrameLayout bmBtn;
    private boolean colorMenuOpen = false;
    private boolean deleted = false;

    public EditorView(Context ctx, Models.Note note, Listener listener) {
        super(ctx);
        this.tm = ThemeManager.get(ctx);
        this.db = NotesDb.get(ctx);
        this.note = note;
        this.listener = listener;
        setBackgroundColor(ThemeManager.noteColor(note.color));

        int sidePad = UiKit.dp(ctx, UiKit.sidePaddingDp(ctx));

        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);

        // Top Bar
        LinearLayout topBar = new LinearLayout(ctx);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(sidePad, UiKit.dp(ctx, 8), sidePad, UiKit.dp(ctx, 6));

        topBar.addView(UiKit.iconCircle(ctx, "back", 40, 0x1A000000, ThemeManager.INK, 0, v -> saveAndExit(null)));
        topBar.addView(new View(ctx), new LinearLayout.LayoutParams(0, 1, 1f));

        starBtn = UiKit.iconCircle(ctx, note.important ? "star_fill" : "star", 38, 0x1A000000, ThemeManager.INK, 0, v -> {
            note.important = !note.important;
            updateTopToggles();
            db.saveNote(note);
        });
        topBar.addView(starBtn);
        topBar.addView(new View(ctx), new LinearLayout.LayoutParams(UiKit.dp(ctx, 8), 1));

        bmBtn = UiKit.iconCircle(ctx, note.bookmarked ? "bookmark_fill" : "bookmark", 38, 0x1A000000, ThemeManager.INK, 0, v -> {
            note.bookmarked = !note.bookmarked;
            updateTopToggles();
            db.saveNote(note);
        });
        topBar.addView(bmBtn);
        topBar.addView(new View(ctx), new LinearLayout.LayoutParams(UiKit.dp(ctx, 8), 1));

        colorMenu = new LinearLayout(ctx);
        topBar.addView(UiKit.iconCircle(ctx, "palette", 38, 0x1A000000, ThemeManager.INK, 0, v -> {
            colorMenuOpen = !colorMenuOpen;
            colorMenu.setVisibility(colorMenuOpen ? VISIBLE : GONE);
        }));
        col.addView(topBar);

        // Scrollable Color picker popover (safe on narrow 320dp screens)
        HorizontalScrollView colorScroll = new HorizontalScrollView(ctx);
        colorScroll.setHorizontalScrollBarEnabled(false);
        colorMenu.setOrientation(LinearLayout.HORIZONTAL);
        colorMenu.setGravity(Gravity.CENTER_VERTICAL);
        colorMenu.setPadding(UiKit.dp(ctx, 12), UiKit.dp(ctx, 10), UiKit.dp(ctx, 12), UiKit.dp(ctx, 10));
        colorMenu.setBackground(UiKit.roundRectStroke(ctx, 0xEBFFFFFF, 18, 0x22000000, 1));
        LinearLayout.LayoutParams cmLp = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        cmLp.setMargins(sidePad, UiKit.dp(ctx, 4), sidePad, UiKit.dp(ctx, 6));
        colorMenu.setVisibility(GONE);
        buildColorMenu();
        colorScroll.addView(colorMenu);
        col.addView(colorScroll, cmLp);

        // Scrollable editor area
        ScrollView scroll = new ScrollView(ctx);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        LinearLayout content = new LinearLayout(ctx);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(sidePad + UiKit.dp(ctx, 2), UiKit.dp(ctx, 6), sidePad + UiKit.dp(ctx, 2), UiKit.dp(ctx, 136));

        titleInput = new EditText(ctx);
        titleInput.setBackground(null);
        titleInput.setHint("Note title...");
        titleInput.setText(note.title);
        titleInput.setTextSize(25);
        titleInput.setTextColor(ThemeManager.INK);
        titleInput.setHintTextColor(0x66141414);
        titleInput.setTypeface(null, android.graphics.Typeface.BOLD);
        titleInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        titleInput.setPadding(0, UiKit.dp(ctx, 4), 0, UiKit.dp(ctx, 4));
        content.addView(titleInput);

        metaLabel = UiKit.label(ctx, formatMeta(), 12, 0x99141414, true);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        dlp.topMargin = UiKit.dp(ctx, 4);
        content.addView(metaLabel, dlp);

        HorizontalScrollView tagScroll = new HorizontalScrollView(ctx);
        tagScroll.setHorizontalScrollBarEnabled(false);
        tagRow = new LinearLayout(ctx);
        tagRow.setOrientation(LinearLayout.HORIZONTAL);
        tagScroll.addView(tagRow);
        LinearLayout.LayoutParams trLp = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        trLp.topMargin = UiKit.dp(ctx, 8);
        content.addView(tagScroll, trLp);
        buildTagRow();

        bodyInput = new EditText(ctx);
        bodyInput.setBackground(null);
        bodyInput.setHint("Tap here to continue writing...");
        bodyInput.setText(note.body);
        bodyInput.setTextSize(15);
        bodyInput.setTextColor(0xE6141414);
        bodyInput.setHintTextColor(0x66141414);
        bodyInput.setGravity(Gravity.TOP);
        bodyInput.setMinLines(6);
        bodyInput.setLineSpacing(UiKit.dpf(ctx, 4), 1f);
        bodyInput.setPadding(0, UiKit.dp(ctx, 14), 0, UiKit.dp(ctx, 8));
        content.addView(bodyInput);

        checklistWrap = new LinearLayout(ctx);
        checklistWrap.setOrientation(LinearLayout.VERTICAL);
        content.addView(checklistWrap);
        renderChecklist();

        sketchWrap = new LinearLayout(ctx);
        sketchWrap.setOrientation(LinearLayout.VERTICAL);
        content.addView(sketchWrap);
        renderSketch();

        scroll.addView(content);
        col.addView(scroll, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));
        addView(col, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        // Floating Bottom Actions + Toolbar
        LinearLayout bottomWrap = new LinearLayout(ctx);
        bottomWrap.setOrientation(LinearLayout.VERTICAL);
        bottomWrap.setPadding(sidePad, 0, sidePad, UiKit.dp(ctx, 12));

        LinearLayout actionRow = new LinearLayout(ctx);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        actionRow.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        actionRow.setPadding(0, 0, 0, UiKit.dp(ctx, 8));

        TextView delBtn = UiKit.pill(ctx, note.id > 0 ? "Delete" : "Discard", 0x22000000, ThemeManager.INK, 12, 0);
        delBtn.setOnClickListener(v -> {
            UiKit.haptic(v);
            deleted = true;
            if (note.id > 0) {
                db.setNoteTrashed(note.id, true);
                listener.onExit("Moved to Trash");
            } else {
                listener.onExit("Draft discarded");
            }
        });
        actionRow.addView(delBtn);
        actionRow.addView(new View(ctx), new LinearLayout.LayoutParams(UiKit.dp(ctx, 8), 1));

        TextView confirmBtn = UiKit.pill(ctx, "Confirm", ThemeManager.LIME, ThemeManager.LIME_INK, 12.5f, ThemeManager.LIME_INK);
        confirmBtn.setPadding(UiKit.dp(ctx, 20), UiKit.dp(ctx, 8), UiKit.dp(ctx, 20), UiKit.dp(ctx, 8));
        confirmBtn.setOnClickListener(v -> saveAndExit("Note saved"));
        actionRow.addView(confirmBtn);
        bottomWrap.addView(actionRow);

        LinearLayout toolPill = new LinearLayout(ctx);
        toolPill.setOrientation(LinearLayout.HORIZONTAL);
        toolPill.setGravity(Gravity.CENTER_VERTICAL);
        toolPill.setPadding(UiKit.dp(ctx, 10), UiKit.dp(ctx, 7), UiKit.dp(ctx, 10), UiKit.dp(ctx, 7));
        toolPill.setBackground(UiKit.roundRectStroke(ctx, 0x33000000, 999, 0x22000000, 1));

        toolPill.addView(UiKit.iconCircle(ctx, "draw", 40, Color.TRANSPARENT, ThemeManager.INK, 0, v -> openSketchDialog()));
        toolPill.addView(new View(ctx), new LinearLayout.LayoutParams(0, 1, 1f));
        toolPill.addView(UiKit.iconCircle(ctx, "checklist", 40, Color.TRANSPARENT, ThemeManager.INK, 0, v -> addChecklistItem()));
        toolPill.addView(new View(ctx), new LinearLayout.LayoutParams(0, 1, 1f));
        toolPill.addView(UiKit.iconCircle(ctx, "share", 40, Color.TRANSPARENT, ThemeManager.INK, 0, v -> shareNote()));
        toolPill.addView(new View(ctx), new LinearLayout.LayoutParams(0, 1, 1f));
        toolPill.addView(UiKit.iconCircle(ctx, "folder", 40, Color.TRANSPARENT, ThemeManager.INK, 0, v -> pickFolder()));
        toolPill.addView(new View(ctx), new LinearLayout.LayoutParams(0, 1, 1f));
        toolPill.addView(UiKit.iconCircle(ctx, "plus", 42, ThemeManager.INK, Color.WHITE, 0, v -> addChecklistItem()));

        bottomWrap.addView(toolPill);
        addView(bottomWrap, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));

        updateTopToggles();
    }

    private String formatMeta() {
        String d = (note.dateText == null || note.dateText.isEmpty()) ? "Today" : note.dateText;
        String f = (note.folder == null || note.folder.isEmpty()) ? "General" : note.folder;
        return d + "  •  " + f;
    }

    public int getNoteColor() {
        return ThemeManager.noteColor(note.color);
    }

    public long getNoteId() {
        return note.id;
    }

    private void updateTopToggles() {
        starBtn.removeAllViews();
        starBtn.addView(new UiKit.IconView(getContext(), note.important ? "star_fill" : "star", ThemeManager.INK),
                new LayoutParams(UiKit.dp(getContext(), 18), UiKit.dp(getContext(), 18), Gravity.CENTER));
        bmBtn.removeAllViews();
        bmBtn.addView(new UiKit.IconView(getContext(), note.bookmarked ? "bookmark_fill" : "bookmark", ThemeManager.INK),
                new LayoutParams(UiKit.dp(getContext(), 18), UiKit.dp(getContext(), 18), Gravity.CENTER));
    }

    private void buildColorMenu() {
        Context ctx = getContext();
        colorMenu.removeAllViews();
        for (Map.Entry<String, Integer> entry : ThemeManager.NOTE_COLORS.entrySet()) {
            String key = entry.getKey();
            int c = entry.getValue();
            boolean active = key.equals(note.color);
            View dot = new View(ctx);
            dot.setBackground(UiKit.roundRectStroke(ctx, c, 999,
                    active ? ThemeManager.INK : 0x33000000, active ? 2.5f : 1f));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(UiKit.dp(ctx, 28), UiKit.dp(ctx, 28));
            lp.setMargins(UiKit.dp(ctx, 5), 0, UiKit.dp(ctx, 5), 0);
            dot.setOnClickListener(v -> {
                UiKit.haptic(v);
                note.color = key;
                setBackgroundColor(c);
                buildColorMenu();
                db.saveNote(note);
            });
            colorMenu.addView(dot, lp);
        }
    }

    private void buildTagRow() {
        Context ctx = getContext();
        tagRow.removeAllViews();
        String[] tags = {"#Personal", "#Work", "#Fitness", "#Ideas"};
        for (String t : tags) {
            boolean active = t.equals(note.tag);
            TextView chip = UiKit.pill(ctx, t, active ? ThemeManager.INK : 0x1E000000,
                    active ? Color.WHITE : ThemeManager.INK, 11.5f, 0);
            chip.setOnClickListener(v -> {
                UiKit.haptic(v);
                note.tag = t;
                buildTagRow();
                db.saveNote(note);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            lp.rightMargin = UiKit.dp(ctx, 6);
            tagRow.addView(chip, lp);
        }
    }

    private void renderChecklist() {
        Context ctx = getContext();
        checklistWrap.removeAllViews();
        for (int i = 0; i < note.checklist.size(); i++) {
            final int idx = i;
            Models.CheckItem item = note.checklist.get(i);
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(UiKit.dp(ctx, 12), UiKit.dp(ctx, 8), UiKit.dp(ctx, 10), UiKit.dp(ctx, 8));
            row.setBackground(UiKit.roundRect(ctx, 0x18000000, 16));

            FrameLayout box = new FrameLayout(ctx);
            box.setBackground(UiKit.roundRectStroke(ctx, item.done ? ThemeManager.INK : Color.TRANSPARENT,
                    999, ThemeManager.INK, 1.8f));
            if (item.done) {
                View inner = new View(ctx);
                inner.setBackground(UiKit.roundRect(ctx, ThemeManager.LIME, 999));
                box.addView(inner, new LayoutParams(UiKit.dp(ctx, 8), UiKit.dp(ctx, 8), Gravity.CENTER));
            }
            box.setOnClickListener(v -> {
                UiKit.haptic(v);
                item.done = !item.done;
                renderChecklist();
                db.saveNote(note);
            });
            row.addView(box, new LinearLayout.LayoutParams(UiKit.dp(ctx, 22), UiKit.dp(ctx, 22)));

            EditText et = new EditText(ctx);
            et.setBackground(null);
            et.setText(item.text);
            et.setHint("Checklist item...");
            et.setTextSize(14);
            et.setTextColor(ThemeManager.INK);
            et.setHintTextColor(0x66141414);
            if (item.done) {
                et.setPaintFlags(et.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                et.setAlpha(0.55f);
            }
            et.setPadding(UiKit.dp(ctx, 10), 0, UiKit.dp(ctx, 6), 0);
            et.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                    item.text = s.toString();
                }
                @Override public void afterTextChanged(Editable s) {}
            });
            row.addView(et, new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

            TextView rm = UiKit.label(ctx, "✕", 14, 0x88141414, true);
            rm.setPadding(UiKit.dp(ctx, 10), UiKit.dp(ctx, 6), UiKit.dp(ctx, 6), UiKit.dp(ctx, 6));
            rm.setOnClickListener(v -> {
                UiKit.haptic(v);
                note.checklist.remove(idx);
                renderChecklist();
                db.saveNote(note);
            });
            row.addView(rm);

            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            rlp.topMargin = UiKit.dp(ctx, 7);
            checklistWrap.addView(row, rlp);
        }
    }

    private void addChecklistItem() {
        note.checklist.add(new Models.CheckItem("", false));
        renderChecklist();
        db.saveNote(note);
    }

    private void renderSketch() {
        Context ctx = getContext();
        sketchWrap.removeAllViews();
        if (TextUtils.isEmpty(note.sketchPath)) return;
        Bitmap bmp = UiKit.decodeSampledBitmap(note.sketchPath, 960);
        if (bmp == null) return;

        FrameLayout frame = new FrameLayout(ctx);
        frame.setPadding(UiKit.dp(ctx, 8), UiKit.dp(ctx, 8), UiKit.dp(ctx, 8), UiKit.dp(ctx, 8));
        frame.setBackground(UiKit.roundRectStroke(ctx, 0xDDFFFFFF, 16, 0x22000000, 1));
        ImageView iv = new ImageView(ctx);
        iv.setImageBitmap(bmp);
        iv.setAdjustViewBounds(true);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        frame.addView(iv, new LayoutParams(LayoutParams.MATCH_PARENT, UiKit.dp(ctx, 190)));

        TextView remove = UiKit.pill(ctx, "✕", 0xBB141414, Color.WHITE, 11, 0);
        remove.setOnClickListener(v -> {
            note.sketchPath = null;
            renderSketch();
            db.saveNote(note);
        });
        frame.addView(remove, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.END));

        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        fp.topMargin = UiKit.dp(ctx, 12);
        sketchWrap.addView(frame, fp);
    }

    private void openSketchDialog() {
        Context ctx = getContext();
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(UiKit.dp(ctx, 16), UiKit.dp(ctx, 14), UiKit.dp(ctx, 16), UiKit.dp(ctx, 10));

        SketchPadView pad = new SketchPadView(ctx);
        root.addView(pad, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, UiKit.dp(ctx, 250)));

        LinearLayout colors = new LinearLayout(ctx);
        colors.setOrientation(LinearLayout.HORIZONTAL);
        colors.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        clp.topMargin = UiKit.dp(ctx, 10);
        int[] swatches = {ThemeManager.INK, 0xFFEF4444, 0xFF2563EB, 0xFF16A34A, 0xFFF59E0B};
        for (int c : swatches) {
            View dot = new View(ctx);
            dot.setBackground(UiKit.roundRectStroke(ctx, c, 999, 0x44888888, 1.5f));
            LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(UiKit.dp(ctx, 28), UiKit.dp(ctx, 28));
            dp.rightMargin = UiKit.dp(ctx, 8);
            dot.setOnClickListener(v -> pad.setBrushColor(c));
            colors.addView(dot, dp);
        }
        colors.addView(new View(ctx), new LinearLayout.LayoutParams(0, 1, 1f));
        int ctrlBg = tm.isDark() ? 0x26FFFFFF : 0x1A000000;
        int ctrlFg = tm.isDark() ? Color.WHITE : ThemeManager.INK;
        TextView undo = UiKit.pill(ctx, "Undo", ctrlBg, ctrlFg, 11.5f, 0);
        undo.setOnClickListener(v -> pad.undo());
        colors.addView(undo);
        colors.addView(new View(ctx), new LinearLayout.LayoutParams(UiKit.dp(ctx, 6), 1));
        TextView clr = UiKit.pill(ctx, "Clear", ctrlBg, ctrlFg, 11.5f, 0);
        clr.setOnClickListener(v -> pad.clear());
        colors.addView(clr);
        root.addView(colors, clp);

        UiKit.dialogBuilder(ctx, tm)
                .setTitle("Attach Sketch")
                .setView(root)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Attach", (d, w) -> {
                    if (pad.hasDrawing()) {
                        String path = pad.saveToPng(ctx);
                        if (path != null) {
                            note.sketchPath = path;
                            renderSketch();
                            db.saveNote(note);
                        }
                    }
                })
                .show();
    }

    private void pickFolder() {
        List<Models.FolderItem> folders = db.getFolders();
        String[] names = new String[folders.size()];
        for (int i = 0; i < folders.size(); i++) names[i] = folders.get(i).name;
        UiKit.dialogBuilder(getContext(), tm)
                .setTitle("Move to Folder")
                .setItems(names, (d, which) -> {
                    note.folder = names[which];
                    metaLabel.setText(formatMeta());
                    db.saveNote(note);
                })
                .show();
    }

    private void shareNote() {
        StringBuilder sb = new StringBuilder();
        if (!TextUtils.isEmpty(titleInput.getText())) sb.append(titleInput.getText()).append("\n\n");
        if (!TextUtils.isEmpty(bodyInput.getText())) sb.append(bodyInput.getText()).append("\n");
        for (Models.CheckItem ci : note.checklist) {
            sb.append(ci.done ? "[x] " : "[ ] ").append(ci.text).append("\n");
        }
        String text = sb.toString().trim();
        if (text.isEmpty()) {
            Toast.makeText(getContext(), "Nothing to share yet", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_TEXT, text);
            getContext().startActivity(Intent.createChooser(send, "Share note"));
        } catch (Exception e) {
            Toast.makeText(getContext(), "No app available to share", Toast.LENGTH_SHORT).show();
        }
    }

    public void persistNow() {
        if (deleted) return;
        note.title = titleInput.getText().toString().trim();
        note.body = bodyInput.getText().toString();
        boolean empty = note.title.isEmpty() && note.body.trim().isEmpty()
                && note.checklist.isEmpty() && TextUtils.isEmpty(note.sketchPath);
        if (!empty || note.id > 0) {
            db.saveNote(note);
        }
    }

    public void saveAndExit(String msg) {
        persistNow();
        listener.onExit(msg);
    }
}
