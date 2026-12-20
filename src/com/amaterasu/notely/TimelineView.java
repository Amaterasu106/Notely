package com.amaterasu.notely;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public class TimelineView extends LinearLayout {
    public interface Listener {
        void onOpenCreator();
        void onToast(String msg);
    }

    private final ThemeManager tm;
    private final NotesDb db;
    private final Listener listener;
    private boolean showCompleted = false;
    private final LinearLayout header;
    private final LinearLayout tasksWrap;
    private final LinearLayout tabsRow;
    private final TextView summaryLabel;
    private final StripedProgressBar progressBar;
    private final int sidePad;

    public TimelineView(Context ctx, Listener listener) {
        super(ctx);
        this.tm = ThemeManager.get(ctx);
        this.db = NotesDb.get(ctx);
        this.listener = listener;
        this.sidePad = UiKit.dp(ctx, UiKit.sidePaddingDp(ctx));
        setOrientation(VERTICAL);
        setBackgroundColor(ThemeManager.OLIVE);

        header = new LinearLayout(ctx);
        header.setOrientation(VERTICAL);
        header.setPadding(sidePad, UiKit.dp(ctx, 10), sidePad, UiKit.dp(ctx, 18));

        LinearLayout top = new LinearLayout(ctx);
        top.setOrientation(HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        UiKit.AvatarBadgeView av = new UiKit.AvatarBadgeView(ctx, "A");
        av.setOnClickListener(v -> {
            UiKit.haptic(v);
            listener.onOpenCreator();
        });
        top.addView(av, new LayoutParams(UiKit.dp(ctx, 36), UiKit.dp(ctx, 36)));
        TextView hTitle = UiKit.label(ctx, "Tasks", 24, Color.WHITE, true);
        LayoutParams hlp = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        hlp.leftMargin = UiKit.dp(ctx, 12);
        top.addView(hTitle, hlp);
        top.addView(UiKit.iconCircle(ctx, "plus", 38, ThemeManager.LIME, ThemeManager.LIME_INK, 0,
                v -> openNewTaskDialog()));
        header.addView(top);

        summaryLabel = UiKit.label(ctx, "0 tasks", 12, 0xCCFFFFFF, true);
        LayoutParams slp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        slp.topMargin = UiKit.dp(ctx, 16);
        header.addView(summaryLabel, slp);

        progressBar = new StripedProgressBar(ctx);
        LayoutParams pbp = new LayoutParams(LayoutParams.MATCH_PARENT, UiKit.dp(ctx, 14));
        pbp.topMargin = UiKit.dp(ctx, 8);
        header.addView(progressBar, pbp);
        addView(header);

        LinearLayout sheet = new LinearLayout(ctx);
        sheet.setOrientation(VERTICAL);
        sheet.setPadding(sidePad, UiKit.dp(ctx, 18), sidePad, 0);
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(0xFFF2F1EC);
        float r = UiKit.dpf(ctx, 28);
        bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        sheet.setBackground(bg);

        tabsRow = new LinearLayout(ctx);
        tabsRow.setOrientation(HORIZONTAL);
        sheet.addView(tabsRow);

        ScrollView scroll = new ScrollView(ctx);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        tasksWrap = new LinearLayout(ctx);
        tasksWrap.setOrientation(VERTICAL);
        tasksWrap.setPadding(0, UiKit.dp(ctx, 14), 0, UiKit.navSafeBottomPx(ctx, 0));
        scroll.addView(tasksWrap);
        sheet.addView(scroll, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));

        addView(sheet, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));
        refresh();
    }

    public void applyInsets(int topPx, int bottomPx) {
        header.setPadding(sidePad, topPx + UiKit.dp(getContext(), 10), sidePad, UiKit.dp(getContext(), 18));
        tasksWrap.setPadding(0, UiKit.dp(getContext(), 14), 0, UiKit.navSafeBottomPx(getContext(), bottomPx));
    }

    public void refresh() {
        List<Models.TaskItem> all = db.getTasks();
        int done = 0;
        for (Models.TaskItem t : all) if (t.done) done++;
        int pct = all.isEmpty() ? 0 : Math.round(100f * done / all.size());
        summaryLabel.setText(all.isEmpty()
                ? "No tasks yet — add your first one"
                : done + " of " + all.size() + " tasks complete  •  " + pct + "%");
        progressBar.setProgress(pct / 100f);

        buildTabs(all.size() - done, done);
        buildTasks(all);
    }

    private void buildTabs(int activeCount, int doneCount) {
        Context ctx = getContext();
        tabsRow.removeAllViews();
        TextView inProg = UiKit.pill(ctx, "In Progress (" + activeCount + ")",
                !showCompleted ? ThemeManager.OLIVE : 0x14000000,
                !showCompleted ? ThemeManager.LIME : ThemeManager.INK, 12, 0);
        inProg.setOnClickListener(v -> {
            UiKit.haptic(v);
            showCompleted = false;
            refresh();
        });
        TextView comp = UiKit.pill(ctx, "Completed (" + doneCount + ")",
                showCompleted ? ThemeManager.OLIVE : 0x14000000,
                showCompleted ? ThemeManager.LIME : ThemeManager.INK, 12, 0);
        comp.setOnClickListener(v -> {
            UiKit.haptic(v);
            showCompleted = true;
            refresh();
        });
        tabsRow.addView(inProg);
        tabsRow.addView(new View(ctx), new LayoutParams(UiKit.dp(ctx, 8), 1));
        tabsRow.addView(comp);
    }

    private void buildTasks(List<Models.TaskItem> all) {
        Context ctx = getContext();
        tasksWrap.removeAllViews();
        List<Models.TaskItem> list = new ArrayList<>();
        for (Models.TaskItem t : all) if (t.done == showCompleted) list.add(t);
        if (list.isEmpty()) {
            LinearLayout empty = new LinearLayout(ctx);
            empty.setOrientation(VERTICAL);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(UiKit.dp(ctx, 20), UiKit.dp(ctx, 48), UiKit.dp(ctx, 20), UiKit.dp(ctx, 32));
            empty.addView(UiKit.label(ctx, showCompleted ? "No completed tasks yet" : "Your task list is clear", 15, ThemeManager.INK, true));
            if (!showCompleted) {
                TextView cta = UiKit.pill(ctx, "+  Add Task", ThemeManager.OLIVE, ThemeManager.LIME, 12.5f, 0);
                cta.setPadding(UiKit.dp(ctx, 20), UiKit.dp(ctx, 10), UiKit.dp(ctx, 20), UiKit.dp(ctx, 10));
                cta.setOnClickListener(v -> {
                    UiKit.haptic(v);
                    openNewTaskDialog();
                });
                LayoutParams cp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
                cp.topMargin = UiKit.dp(ctx, 14);
                empty.addView(cta, cp);
            }
            tasksWrap.addView(empty);
            return;
        }
        for (Models.TaskItem t : list) {
            LinearLayout card = new LinearLayout(ctx);
            card.setOrientation(HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(UiKit.dp(ctx, 14), UiKit.dp(ctx, 14), UiKit.dp(ctx, 14), UiKit.dp(ctx, 14));
            card.setBackground(UiKit.rippleRoundStroke(ctx, ThemeManager.noteColor(t.color), 20, 0x1A141414, 1, 0x22000000));

            FrameLayout chk = new FrameLayout(ctx);
            chk.setBackground(UiKit.roundRectStroke(ctx, t.done ? ThemeManager.OLIVE : Color.TRANSPARENT,
                    999, ThemeManager.INK, 1.8f));
            if (t.done) {
                chk.addView(new UiKit.IconView(ctx, "check", ThemeManager.LIME),
                        new FrameLayout.LayoutParams(UiKit.dp(ctx, 14), UiKit.dp(ctx, 14), Gravity.CENTER));
            }
            card.addView(chk, new LayoutParams(UiKit.dp(ctx, 24), UiKit.dp(ctx, 24)));

            LinearLayout info = new LinearLayout(ctx);
            info.setOrientation(VERTICAL);
            info.setPadding(UiKit.dp(ctx, 12), 0, UiKit.dp(ctx, 8), 0);
            info.addView(UiKit.label(ctx, t.title, 14, ThemeManager.INK, true));
            if (t.subtitle != null && !t.subtitle.isEmpty()) {
                info.addView(UiKit.label(ctx, t.subtitle, 11.5f, 0xBB141414, false));
            }
            card.addView(info, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
            card.addView(UiKit.pill(ctx, t.dayLabel, 0x22000000, ThemeManager.INK, 10.5f, 0));

            card.setOnClickListener(v -> {
                UiKit.haptic(v);
                t.done = !t.done;
                db.saveTask(t);
                refresh();
            });
            card.setOnLongClickListener(v -> {
                UiKit.haptic(v);
                UiKit.dialogBuilder(ctx, tm)
                        .setTitle("Delete task?")
                        .setMessage(t.title)
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Delete", (d, w) -> {
                            db.deleteTask(t.id);
                            listener.onToast("Task deleted");
                            refresh();
                        })
                        .show();
                return true;
            });

            LayoutParams lp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = UiKit.dp(ctx, 10);
            tasksWrap.addView(card, lp);
        }
    }

    private void openNewTaskDialog() {
        Context ctx = getContext();
        String[] days = {"Today", "Tomorrow", "This Week", "Later"};
        String[] colors = {"butter", "mint", "ice", "lavender", "coral"};
        final String[] selDay = {"Today"};
        final String[] selColor = {"butter"};

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(VERTICAL);
        root.setPadding(UiKit.dp(ctx, 18), UiKit.dp(ctx, 12), UiKit.dp(ctx, 18), UiKit.dp(ctx, 8));

        EditText title = new EditText(ctx);
        title.setHint("Task title");
        title.setSingleLine(true);
        root.addView(title);

        EditText sub = new EditText(ctx);
        sub.setHint("Short note (optional)");
        sub.setSingleLine(true);
        root.addView(sub);

        HorizontalScrollView dayScroll = new HorizontalScrollView(ctx);
        dayScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout dayRow = new LinearLayout(ctx);
        dayRow.setOrientation(HORIZONTAL);
        final Runnable[] renderDays = new Runnable[1];
        renderDays[0] = () -> {
            dayRow.removeAllViews();
            for (String d : days) {
                boolean active = d.equals(selDay[0]);
                TextView p = UiKit.pill(ctx, d,
                        active ? ThemeManager.LIME : (tm.isDark() ? 0x22FFFFFF : 0x14000000),
                        active ? ThemeManager.LIME_INK : (tm.isDark() ? Color.WHITE : ThemeManager.INK),
                        11, 0);
                p.setOnClickListener(v -> {
                    selDay[0] = d;
                    renderDays[0].run();
                });
                LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
                lp.rightMargin = UiKit.dp(ctx, 6);
                dayRow.addView(p, lp);
            }
        };
        renderDays[0].run();
        dayScroll.addView(dayRow);
        LayoutParams drp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        drp.topMargin = UiKit.dp(ctx, 10);
        root.addView(dayScroll, drp);

        LinearLayout dots = new LinearLayout(ctx);
        dots.setOrientation(HORIZONTAL);
        final Runnable[] renderDots = new Runnable[1];
        renderDots[0] = () -> {
            dots.removeAllViews();
            for (String c : colors) {
                boolean active = c.equals(selColor[0]);
                int ring = active ? (tm.isDark() ? Color.WHITE : ThemeManager.INK) : 0x33888888;
                View dot = new View(ctx);
                dot.setBackground(UiKit.roundRectStroke(ctx, ThemeManager.noteColor(c), 999, ring, active ? 3f : 1f));
                LayoutParams lp = new LayoutParams(UiKit.dp(ctx, 28), UiKit.dp(ctx, 28));
                lp.rightMargin = UiKit.dp(ctx, 8);
                dot.setOnClickListener(v -> {
                    selColor[0] = c;
                    renderDots[0].run();
                });
                dots.addView(dot, lp);
            }
        };
        renderDots[0].run();
        LayoutParams dp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        dp.topMargin = UiKit.dp(ctx, 10);
        root.addView(dots, dp);

        UiKit.dialogBuilder(ctx, tm)
                .setTitle("New Task")
                .setView(root)
                .setPositiveButton("Add", (d, w) -> {
                    String s = title.getText().toString().trim();
                    if (s.isEmpty()) return;
                    Models.TaskItem t = new Models.TaskItem();
                    t.title = s;
                    t.subtitle = sub.getText().toString().trim();
                    t.dayLabel = selDay[0];
                    t.color = selColor[0];
                    t.done = false;
                    t.progress = 20;
                    db.saveTask(t);
                    refresh();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private static class StripedProgressBar extends View {
        private float progress = 0f;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rf = new RectF();

        StripedProgressBar(Context ctx) {
            super(ctx);
        }

        void setProgress(float prog) {
            this.progress = Math.max(0f, Math.min(1f, prog));
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth();
            float h = getHeight();
            float r = h / 2f;
            p.setColor(0x2BFFFFFF);
            rf.set(0, 0, w, h);
            c.drawRoundRect(rf, r, r, p);
            if (progress <= 0f) return;

            float fillW = Math.max(h, w * progress);
            c.save();
            android.graphics.Path clip = new android.graphics.Path();
            rf.set(0, 0, fillW, h);
            clip.addRoundRect(rf, r, r, android.graphics.Path.Direction.CW);
            c.clipPath(clip);
            p.setColor(ThemeManager.LIME);
            c.drawRect(0, 0, fillW, h, p);

            p.setColor(0x26141C0A);
            p.setStrokeWidth(UiKit.dpf(getContext(), 4));
            for (float x = -h; x < fillW + h; x += UiKit.dpf(getContext(), 12)) {
                c.drawLine(x, h, x + h, 0, p);
            }
            c.restore();
        }
    }
}
