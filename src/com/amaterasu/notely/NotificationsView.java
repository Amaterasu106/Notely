package com.amaterasu.notely;

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

public class NotificationsView extends LinearLayout {
    public interface Listener {
        void onBack();
        void onToast(String msg);
    }

    private final ThemeManager tm;
    private final NotesDb db;
    private final Listener listener;
    private String filter = "All";
    private final LinearLayout top;
    private final LinearLayout filterRow;
    private final LinearLayout listWrap;
    private final int sidePad;

    public NotificationsView(Context ctx, Listener listener) {
        super(ctx);
        this.tm = ThemeManager.get(ctx);
        this.db = NotesDb.get(ctx);
        this.listener = listener;
        this.sidePad = UiKit.dp(ctx, UiKit.sidePaddingDp(ctx));
        setOrientation(VERTICAL);
        setBackgroundColor(ThemeManager.OLIVE);

        top = new LinearLayout(ctx);
        top.setOrientation(HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(sidePad, UiKit.dp(ctx, 10), sidePad, UiKit.dp(ctx, 14));

        top.addView(UiKit.iconCircle(ctx, "back", 38, 0x22FFFFFF, Color.WHITE, 0, v -> listener.onBack()));
        TextView title = UiKit.label(ctx, "Alerts", 22, Color.WHITE, true);
        LayoutParams tlp = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = UiKit.dp(ctx, 12);
        top.addView(title, tlp);

        TextView markAll = UiKit.pill(ctx, "Mark read", 0x22FFFFFF, ThemeManager.LIME, 11.5f, 0);
        markAll.setOnClickListener(v -> {
            UiKit.haptic(v);
            db.markAllRemindersRead();
            listener.onToast("All alerts marked read");
            refresh();
        });
        top.addView(markAll);
        top.addView(new View(ctx), new LayoutParams(UiKit.dp(ctx, 6), 1));
        top.addView(UiKit.iconCircle(ctx, "plus", 36, ThemeManager.LIME, ThemeManager.LIME_INK, 0,
                v -> openAddReminderDialog()));
        addView(top);

        LinearLayout sheet = new LinearLayout(ctx);
        sheet.setOrientation(VERTICAL);
        sheet.setPadding(sidePad, UiKit.dp(ctx, 18), sidePad, 0);
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(0xFFF2F1EC);
        float r = UiKit.dpf(ctx, 28);
        bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        sheet.setBackground(bg);

        filterRow = new LinearLayout(ctx);
        filterRow.setOrientation(HORIZONTAL);
        sheet.addView(filterRow);

        ScrollView scroll = new ScrollView(ctx);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        listWrap = new LinearLayout(ctx);
        listWrap.setOrientation(VERTICAL);
        listWrap.setPadding(0, UiKit.dp(ctx, 14), 0, UiKit.dp(ctx, 32));
        scroll.addView(listWrap);
        sheet.addView(scroll, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));

        addView(sheet, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));
        refresh();
    }

    public void applyInsets(int topPx, int bottomPx) {
        top.setPadding(sidePad, topPx + UiKit.dp(getContext(), 10), sidePad, UiKit.dp(getContext(), 14));
        listWrap.setPadding(0, UiKit.dp(getContext(), 14), 0, bottomPx + UiKit.dp(getContext(), 28));
    }

    public void refresh() {
        buildFilters();
        buildList();
    }

    private void buildFilters() {
        Context ctx = getContext();
        filterRow.removeAllViews();
        for (String f : new String[]{"All", "Reminders", "Pinned"}) {
            boolean active = filter.equals(f);
            TextView p = UiKit.pill(ctx, f,
                    active ? ThemeManager.OLIVE : 0x14000000,
                    active ? ThemeManager.LIME : ThemeManager.INK, 12, 0);
            p.setOnClickListener(v -> {
                UiKit.haptic(v);
                filter = f;
                refresh();
            });
            LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            lp.rightMargin = UiKit.dp(ctx, 7);
            filterRow.addView(p, lp);
        }
    }

    private void buildList() {
        Context ctx = getContext();
        listWrap.removeAllViews();
        List<Models.ReminderItem> items = db.getReminders();
        String lastGroup = "";
        int shown = 0;

        for (Models.ReminderItem r : items) {
            if (!"All".equals(filter) && !filter.equals(r.category)) continue;
            shown++;
            if (!r.groupLabel.equals(lastGroup)) {
                lastGroup = r.groupLabel;
                TextView g = UiKit.label(ctx, lastGroup.toUpperCase(), 11, 0xFF52525B, true);
                LayoutParams glp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
                glp.topMargin = shown == 1 ? 0 : UiKit.dp(ctx, 10);
                glp.bottomMargin = UiKit.dp(ctx, 8);
                listWrap.addView(g, glp);
            }

            LinearLayout card = new LinearLayout(ctx);
            card.setOrientation(VERTICAL);
            card.setPadding(UiKit.dp(ctx, 14), UiKit.dp(ctx, 12), UiKit.dp(ctx, 14), UiKit.dp(ctx, 12));
            int bg = r.read ? Color.WHITE : ThemeManager.noteColor(r.color);
            card.setBackground(UiKit.rippleRoundStroke(ctx, bg, 18, 0x1A141414, 1, 0x22000000));

            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.addView(UiKit.label(ctx, r.title, 13.5f, ThemeManager.INK, true),
                    new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
            if (!r.read) {
                View dot = new View(ctx);
                dot.setBackground(UiKit.roundRect(ctx, 0xFFFF5A5A, 999));
                row.addView(dot, new LayoutParams(UiKit.dp(ctx, 8), UiKit.dp(ctx, 8)));
            }
            card.addView(row);

            if (r.body != null && !r.body.isEmpty()) {
                TextView body = UiKit.label(ctx, r.body, 12, 0xCC141414, false);
                LayoutParams blp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
                blp.topMargin = UiKit.dp(ctx, 3);
                card.addView(body, blp);
            }

            TextView meta = UiKit.label(ctx, r.category + "  •  " + r.timeText, 10.5f, 0x88141414, true);
            LayoutParams mlp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            mlp.topMargin = UiKit.dp(ctx, 6);
            card.addView(meta, mlp);

            card.setOnClickListener(v -> {
                UiKit.haptic(v);
                db.markReminderRead(r.id);
                refresh();
            });
            card.setOnLongClickListener(v -> {
                UiKit.haptic(v);
                UiKit.dialogBuilder(ctx, tm)
                        .setTitle("Delete reminder?")
                        .setMessage(r.title)
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Delete", (d, w) -> {
                            db.deleteReminder(r.id);
                            listener.onToast("Reminder deleted");
                            refresh();
                        })
                        .show();
                return true;
            });

            LayoutParams clp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            clp.bottomMargin = UiKit.dp(ctx, 9);
            listWrap.addView(card, clp);
        }

        if (shown == 0) {
            LinearLayout empty = new LinearLayout(ctx);
            empty.setOrientation(VERTICAL);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(UiKit.dp(ctx, 20), UiKit.dp(ctx, 56), UiKit.dp(ctx, 20), UiKit.dp(ctx, 32));
            empty.addView(UiKit.label(ctx, "No alerts yet", 15, ThemeManager.INK, true));
            TextView sub = UiKit.label(ctx, "Save quick reminders or pinned nudges for later.", 12, 0xFF52525B, false);
            LayoutParams slp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            slp.topMargin = UiKit.dp(ctx, 5);
            empty.addView(sub, slp);
            TextView cta = UiKit.pill(ctx, "+  Add Reminder", ThemeManager.OLIVE, ThemeManager.LIME, 12.5f, 0);
            cta.setPadding(UiKit.dp(ctx, 20), UiKit.dp(ctx, 10), UiKit.dp(ctx, 20), UiKit.dp(ctx, 10));
            cta.setOnClickListener(v -> {
                UiKit.haptic(v);
                openAddReminderDialog();
            });
            LayoutParams cp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            cp.topMargin = UiKit.dp(ctx, 14);
            empty.addView(cta, cp);
            listWrap.addView(empty);
        }
    }

    private void openAddReminderDialog() {
        Context ctx = getContext();
        final String[] selCat = {"Reminders"};
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(VERTICAL);
        root.setPadding(UiKit.dp(ctx, 18), UiKit.dp(ctx, 12), UiKit.dp(ctx, 18), UiKit.dp(ctx, 8));

        EditText title = new EditText(ctx);
        title.setHint("Reminder title");
        title.setSingleLine(true);
        root.addView(title);

        EditText body = new EditText(ctx);
        body.setHint("Details (optional)");
        body.setSingleLine(true);
        root.addView(body);

        LinearLayout cats = new LinearLayout(ctx);
        cats.setOrientation(HORIZONTAL);
        final Runnable[] renderCats = new Runnable[1];
        renderCats[0] = () -> {
            cats.removeAllViews();
            for (String c : new String[]{"Reminders", "Pinned"}) {
                boolean active = c.equals(selCat[0]);
                TextView p = UiKit.pill(ctx, c,
                        active ? ThemeManager.LIME : (tm.isDark() ? 0x22FFFFFF : 0x14000000),
                        active ? ThemeManager.LIME_INK : (tm.isDark() ? Color.WHITE : ThemeManager.INK),
                        11.5f, 0);
                p.setOnClickListener(v -> {
                    selCat[0] = c;
                    renderCats[0].run();
                });
                LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
                lp.rightMargin = UiKit.dp(ctx, 8);
                cats.addView(p, lp);
            }
        };
        renderCats[0].run();
        LayoutParams cp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        cp.topMargin = UiKit.dp(ctx, 10);
        root.addView(cats, cp);

        UiKit.dialogBuilder(ctx, tm)
                .setTitle("Add Reminder")
                .setView(root)
                .setPositiveButton("Save", (d, w) -> {
                    String t = title.getText().toString().trim();
                    if (t.isEmpty()) return;
                    db.addReminder(t, body.getText().toString().trim(), selCat[0],
                            "Pinned".equals(selCat[0]) ? "sand" : "butter");
                    refresh();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
