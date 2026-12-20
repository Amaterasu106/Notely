package com.amaterasu.notely;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Matches the prototype's "Today's Notes" Sticky Board:
 * - ← Back button + "Today's Notes" heading + lime "+ Pin Note" pill
 * - Rounded cork/clean board container (#1A1A1F dark / #FAF9F4 light)
 * - Freeform staggered tilted square sticky notes with sharp sticky-note corners
 * - Real 3D Push-Pins (red/blue), metal Paperclips, and Rose/Orange Washi Tape
 * - Drag anywhere on the board (saved to SQLite!) or tap to edit/recolor/unpin
 */
public class StickyBoardView extends LinearLayout {
    public interface Listener {
        void onBack();
        void onOpenCreator();
        void onToast(String msg);
    }

    // Staggered organic slots matching the prototype board layout (x%, yDp, tiltDeg*10)
    private static final int[][] SLOTS = {
            {4, 28, -50},
            {49, 18, 45},
            {9, 186, 32},
            {47, 200, -40},
            {5, 348, -28},
            {48, 362, 50},
            {12, 510, 22},
            {46, 524, -35}
    };

    private static final String[] PIN_TYPES = {"pin_red", "tape_red", "clip", "tape_orange", "pin_blue"};

    private final ThemeManager tm;
    private final NotesDb db;
    private final Listener listener;
    private final FrameLayout boardFrame;
    private final FrameLayout canvas;
    private final LinearLayout boardWrap;
    private final int sidePad;
    private final int touchSlop;
    private int bottomInsetPx = 0;

    public StickyBoardView(Context ctx, Listener listener) {
        super(ctx);
        this.tm = ThemeManager.get(ctx);
        this.db = NotesDb.get(ctx);
        this.listener = listener;
        this.sidePad = UiKit.dp(ctx, UiKit.sidePaddingDp(ctx));
        this.touchSlop = ViewConfiguration.get(ctx).getScaledTouchSlop();
        setOrientation(VERTICAL);
        setBackgroundColor(tm.isDark() ? 0xFF121215 : Color.WHITE);

        // Header matching prototype: [←] Today's Notes      [+ Pin Note]
        LinearLayout top = new LinearLayout(ctx);
        top.setOrientation(HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(sidePad, UiKit.dp(ctx, 8), sidePad, UiKit.dp(ctx, 10));

        top.addView(UiKit.iconCircle(ctx, "back", 38,
                tm.isDark() ? 0x1AFFFFFF : ThemeManager.INK,
                Color.WHITE, 0,
                v -> listener.onBack()));

        TextView title = UiKit.label(ctx, "Today's Notes", 21, tm.textPrimary(), true);
        LayoutParams tlp = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = UiKit.dp(ctx, 11);
        top.addView(title, tlp);

        TextView pinBtn = UiKit.pill(ctx, "+ Pin Note", ThemeManager.LIME, ThemeManager.LIME_INK, 12, ThemeManager.LIME_INK);
        pinBtn.setPadding(UiKit.dp(ctx, 15), UiKit.dp(ctx, 8), UiKit.dp(ctx, 15), UiKit.dp(ctx, 8));
        pinBtn.setOnClickListener(v -> {
            UiKit.haptic(v);
            openStickyDialog(null);
        });
        top.addView(pinBtn);
        addView(top);

        // Cork / Clean Board container (rounded-3xl framed panel)
        boardWrap = new LinearLayout(ctx);
        boardWrap.setOrientation(VERTICAL);
        boardWrap.setPadding(UiKit.dp(ctx, 10), 0, UiKit.dp(ctx, 10), UiKit.navSafeBottomPx(ctx, 0));

        boardFrame = new FrameLayout(ctx);
        int boardBg = tm.isDark() ? 0xFF1A1A1F : 0xFFFAF9F4;
        int boardBorder = tm.isDark() ? 0x1CFFFFFF : 0x18141414;
        boardFrame.setBackground(UiKit.roundRectStroke(ctx, boardBg, 26, boardBorder, 1));
        boardFrame.setClipToOutline(true);

        ScrollView scroll = new ScrollView(ctx);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setFillViewport(true);

        canvas = new FrameLayout(ctx);
        canvas.setClipChildren(false);
        canvas.setClipToPadding(false);
        canvas.setPadding(0, UiKit.dp(ctx, 8), 0, UiKit.dp(ctx, 24));
        scroll.addView(canvas, new FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        boardFrame.addView(scroll, new FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        boardWrap.addView(boardFrame, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));
        addView(boardWrap, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));

        refresh();
    }

    public void applyBottomInset(int bottomInsetPx) {
        this.bottomInsetPx = bottomInsetPx;
        boardWrap.setPadding(UiKit.dp(getContext(), 10), 0, UiKit.dp(getContext(), 10),
                UiKit.navSafeBottomPx(getContext(), bottomInsetPx) - UiKit.dp(getContext(), 10));
    }

    public void refresh() {
        canvas.removeAllViews();
        List<Models.StickyItem> items = db.getStickies();
        if (items.isEmpty()) {
            LinearLayout empty = new LinearLayout(getContext());
            empty.setOrientation(VERTICAL);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(UiKit.dp(getContext(), 28), UiKit.dp(getContext(), 90), UiKit.dp(getContext(), 28), UiKit.dp(getContext(), 90));

            // Mini preview pinned sticky outline
            FrameLayout preview = new FrameLayout(getContext());
            preview.setClipChildren(false);
            FrameLayout noteBox = new FrameLayout(getContext());
            noteBox.setBackground(UiKit.roundRectStroke(getContext(), ThemeManager.BUTTER, 4, 0x33141414, 1));
            noteBox.setRotation(-4f);
            noteBox.setElevation(UiKit.dpf(getContext(), 4));
            TextView noteHint = UiKit.label(getContext(), "Pin your\nfirst note", 13, 0xCC141414, true);
            noteHint.setGravity(Gravity.CENTER);
            noteBox.addView(noteHint, new FrameLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER));
            FrameLayout.LayoutParams nbLp = new FrameLayout.LayoutParams(UiKit.dp(getContext(), 120), UiKit.dp(getContext(), 112));
            nbLp.topMargin = UiKit.dp(getContext(), 14);
            preview.addView(noteBox, nbLp);
            preview.addView(new UiKit.PushPinView(getContext(), true),
                    new FrameLayout.LayoutParams(UiKit.dp(getContext(), 28), UiKit.dp(getContext(), 32), Gravity.TOP | Gravity.CENTER_HORIZONTAL));
            empty.addView(preview);

            TextView sub = UiKit.label(getContext(),
                    "Tap \"+ Pin Note\" to stick notes anywhere on the board.\nDrag to rearrange, tap to edit.",
                    12.5f, tm.textMuted(), false);
            sub.setGravity(Gravity.CENTER);
            sub.setLineSpacing(UiKit.dpf(getContext(), 2.5f), 1f);
            LayoutParams slp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            slp.topMargin = UiKit.dp(getContext(), 22);
            empty.addView(sub, slp);

            TextView cta = UiKit.pill(getContext(), "+ Pin Note", ThemeManager.LIME, ThemeManager.LIME_INK, 12.5f, ThemeManager.LIME_INK);
            cta.setPadding(UiKit.dp(getContext(), 20), UiKit.dp(getContext(), 10), UiKit.dp(getContext(), 20), UiKit.dp(getContext(), 10));
            cta.setOnClickListener(v -> {
                UiKit.haptic(v);
                openStickyDialog(null);
            });
            LayoutParams cp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            cp.topMargin = UiKit.dp(getContext(), 16);
            empty.addView(cta, cp);

            canvas.addView(empty, new FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.CENTER_HORIZONTAL));
            return;
        }

        // Wait for board width so percentage x-positions map accurately across all screens & tablets
        boardFrame.post(() -> {
            int boardW = Math.max(UiKit.dp(getContext(), 300), boardFrame.getWidth());
            boolean wide = UiKit.screenWidthDp(getContext()) >= 600;
            int noteW = UiKit.dp(getContext(), wide ? 176 : 146);
            int noteH = UiKit.dp(getContext(), wide ? 164 : 142);
            int maxY = UiKit.dp(getContext(), 540);

            canvas.removeAllViews();
            for (int i = 0; i < items.size(); i++) {
                Models.StickyItem s = items.get(i);
                int[] slot = SLOTS[i % SLOTS.length];
                int rowLoop = i / SLOTS.length;

                int xPct = s.posX >= 0 ? s.posX : slot[0];
                int yDp = s.posY >= 0 ? s.posY : (slot[1] + rowLoop * 640);
                int leftPx = Math.max(UiKit.dp(getContext(), 8),
                        Math.min(boardW - noteW - UiKit.dp(getContext(), 8), Math.round(boardW * (xPct / 100f))));
                int topPx = UiKit.dp(getContext(), Math.max(8, yDp));

                View sticky = buildFreeformSticky(s, noteW, noteH, boardW);
                FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(noteW, noteH + UiKit.dp(getContext(), 18));
                lp.leftMargin = leftPx;
                lp.topMargin = topPx;
                canvas.addView(sticky, lp);

                maxY = Math.max(maxY, topPx + noteH + UiKit.dp(getContext(), 48));
            }
            canvas.setMinimumHeight(maxY);
        });
    }

    @SuppressLint("ClickableViewAccessibility")
    private View buildFreeformSticky(Models.StickyItem s, int noteW, int noteH, int boardW) {
        Context ctx = getContext();
        FrameLayout wrap = new FrameLayout(ctx);
        wrap.setClipChildren(false);
        wrap.setClipToPadding(false);
        float rot = (s.tilt == 0 ? 25 : s.tilt) / 10f;
        wrap.setRotation(rot);

        // Crisp sharp-cornered sticky square (rounded-[3px] like real Post-it notes!)
        LinearLayout note = new LinearLayout(ctx);
        note.setOrientation(VERTICAL);
        note.setPadding(UiKit.dp(ctx, 13), UiKit.dp(ctx, 18), UiKit.dp(ctx, 13), UiKit.dp(ctx, 12));
        note.setBackground(UiKit.roundRectStroke(ctx, ThemeManager.noteColor(s.color), 4, 0x1A141414, 0.8f));
        note.setElevation(UiKit.dpf(ctx, 7));

        TextView body = UiKit.label(ctx, s.text, 13.5f, 0xFF18181B, true);
        body.setMaxLines(4);
        body.setLineSpacing(UiKit.dpf(ctx, 2), 1f);
        note.addView(body, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));

        String ts = new SimpleDateFormat("hh:mm a", Locale.US).format(new Date(s.updatedAt > 0 ? s.updatedAt : System.currentTimeMillis()));
        TextView time = UiKit.label(ctx, ts, 10.5f, 0xB318181B, false);
        note.addView(time);

        FrameLayout.LayoutParams nLp = new FrameLayout.LayoutParams(noteW, noteH);
        nLp.topMargin = UiKit.dp(ctx, 14);
        wrap.addView(note, nLp);

        // Authentic pin / clip / washi tape matching prototype
        String deco = s.tape == null ? "pin_red" : s.tape;
        if ("pin_red".equals(deco) || "red".equals(deco)) {
            wrap.addView(new UiKit.PushPinView(ctx, true),
                    new FrameLayout.LayoutParams(UiKit.dp(ctx, 28), UiKit.dp(ctx, 32), Gravity.TOP | Gravity.CENTER_HORIZONTAL));
        } else if ("pin_blue".equals(deco)) {
            wrap.addView(new UiKit.PushPinView(ctx, false),
                    new FrameLayout.LayoutParams(UiKit.dp(ctx, 28), UiKit.dp(ctx, 32), Gravity.TOP | Gravity.CENTER_HORIZONTAL));
        } else if ("clip".equals(deco)) {
            FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(UiKit.dp(ctx, 22), UiKit.dp(ctx, 34), Gravity.TOP | Gravity.START);
            cp.leftMargin = UiKit.dp(ctx, 14);
            wrap.addView(new UiKit.PaperClipView(ctx), cp);
        } else if ("tape_orange".equals(deco) || "orange".equals(deco)) {
            FrameLayout.LayoutParams tp = new FrameLayout.LayoutParams(UiKit.dp(ctx, 50), UiKit.dp(ctx, 15), Gravity.TOP | Gravity.END);
            tp.topMargin = UiKit.dp(ctx, 6);
            tp.rightMargin = UiKit.dp(ctx, 16);
            wrap.addView(new WashiTapeView(ctx, "orange", 10f), tp);
        } else {
            FrameLayout.LayoutParams tp = new FrameLayout.LayoutParams(UiKit.dp(ctx, 52), UiKit.dp(ctx, 15), Gravity.TOP | Gravity.CENTER_HORIZONTAL);
            tp.topMargin = UiKit.dp(ctx, 6);
            wrap.addView(new WashiTapeView(ctx, "mint".equals(deco) ? "mint" : "red", -3f), tp);
        }

        // Smooth drag-to-reposition + tap-to-edit
        final float[] startRaw = new float[2];
        final int[] startMargin = new int[2];
        final boolean[] dragging = new boolean[1];

        wrap.setOnTouchListener((v, ev) -> {
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) v.getLayoutParams();
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    startRaw[0] = ev.getRawX();
                    startRaw[1] = ev.getRawY();
                    startMargin[0] = lp.leftMargin;
                    startMargin[1] = lp.topMargin;
                    dragging[0] = false;
                    v.bringToFront();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float dx = ev.getRawX() - startRaw[0];
                    float dy = ev.getRawY() - startRaw[1];
                    if (!dragging[0] && (Math.abs(dx) > touchSlop || Math.abs(dy) > touchSlop)) {
                        dragging[0] = true;
                        v.getParent().requestDisallowInterceptTouchEvent(true);
                        v.animate().scaleX(1.05f).scaleY(1.05f).setDuration(100).start();
                    }
                    if (dragging[0]) {
                        int maxLeft = Math.max(0, boardW - noteW - UiKit.dp(ctx, 6));
                        lp.leftMargin = Math.max(UiKit.dp(ctx, 6), Math.min(maxLeft, Math.round(startMargin[0] + dx)));
                        lp.topMargin = Math.max(UiKit.dp(ctx, 6), Math.round(startMargin[1] + dy));
                        v.setLayoutParams(lp);
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.animate().scaleX(1f).scaleY(1f).setDuration(120).start();
                    if (dragging[0]) {
                        s.posX = Math.max(0, Math.min(72, Math.round(100f * lp.leftMargin / Math.max(1, boardW))));
                        float density = ctx.getResources().getDisplayMetrics().density;
                        s.posY = Math.max(6, Math.round(lp.topMargin / Math.max(1f, density)));
                        db.saveSticky(s);
                    } else if (ev.getActionMasked() == MotionEvent.ACTION_UP) {
                        UiKit.haptic(v);
                        openStickyDialog(s);
                    }
                    return true;
            }
            return false;
        });

        return wrap;
    }

    private void openStickyDialog(Models.StickyItem existing) {
        Context ctx = getContext();
        String[] colors = {"mint", "butter", "coral", "lavender", "ice", "peach"};
        final String[] selColor = {existing != null ? existing.color : colors[(int) (System.currentTimeMillis() % colors.length)]};
        final String[] selPin = {existing != null && existing.tape != null ? existing.tape : PIN_TYPES[(int) (System.currentTimeMillis() % PIN_TYPES.length)]};

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(VERTICAL);
        root.setPadding(UiKit.dp(ctx, 18), UiKit.dp(ctx, 12), UiKit.dp(ctx, 18), UiKit.dp(ctx, 8));

        EditText et = new EditText(ctx);
        et.setHint("Write a quick sticky note...");
        if (existing != null) et.setText(existing.text);
        et.setMinLines(3);
        root.addView(et);

        // Color swatches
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

        // Pin / Tape style selector
        HorizontalScrollView pinScroll = new HorizontalScrollView(ctx);
        pinScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout pinRow = new LinearLayout(ctx);
        pinRow.setOrientation(HORIZONTAL);
        final Runnable[] renderPins = new Runnable[1];
        renderPins[0] = () -> {
            pinRow.removeAllViews();
            String[][] defs = {
                    {"pin_red", "Red Pin"},
                    {"pin_blue", "Blue Pin"},
                    {"clip", "Paperclip"},
                    {"tape_red", "Rose Tape"},
                    {"tape_orange", "Orange Tape"}
            };
            for (String[] def : defs) {
                boolean active = def[0].equals(selPin[0]);
                TextView p = UiKit.pill(ctx, def[1],
                        active ? ThemeManager.LIME : (tm.isDark() ? 0x22FFFFFF : 0x14000000),
                        active ? ThemeManager.LIME_INK : (tm.isDark() ? Color.WHITE : ThemeManager.INK),
                        11, 0);
                p.setOnClickListener(v -> {
                    selPin[0] = def[0];
                    renderPins[0].run();
                });
                LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
                lp.rightMargin = UiKit.dp(ctx, 6);
                pinRow.addView(p, lp);
            }
        };
        renderPins[0].run();
        pinScroll.addView(pinRow);
        LayoutParams prp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        prp.topMargin = UiKit.dp(ctx, 10);
        root.addView(pinScroll, prp);

        AlertDialog.Builder b = UiKit.dialogBuilder(ctx, tm)
                .setTitle(existing == null ? "Pin a Sticky Note" : "Edit Sticky Note")
                .setView(root)
                .setPositiveButton("Pin", (d, w) -> {
                    String txt = et.getText().toString().trim();
                    if (txt.isEmpty()) return;
                    Models.StickyItem s = existing != null ? existing : new Models.StickyItem();
                    s.text = txt;
                    s.color = selColor[0];
                    s.tape = selPin[0];
                    if (existing == null) {
                        int slotIdx = db.getStickies().size() % SLOTS.length;
                        s.tilt = SLOTS[slotIdx][2];
                        s.posX = -1;
                        s.posY = -1;
                    }
                    db.saveSticky(s);
                    refresh();
                })
                .setNegativeButton("Cancel", null);
        if (existing != null) {
            b.setNeutralButton("Unpin", (d, w) -> {
                db.deleteSticky(existing.id);
                listener.onToast("Sticky unpinned");
                refresh();
            });
        }
        b.show();
    }
}
