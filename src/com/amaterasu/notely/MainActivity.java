package com.amaterasu.notely;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;

public class MainActivity extends Activity {
    private static final String SCREEN_ONBOARDING = "onboarding";
    private static final String SCREEN_HOME = "home";
    private static final String SCREEN_EDITOR = "editor";
    private static final String SCREEN_STICKY = "sticky";
    private static final String SCREEN_FOLDERS = "folders";
    private static final String SCREEN_TIMELINE = "timeline";
    private static final String SCREEN_NOTIFS = "notifs";
    private static final String SCREEN_CREATOR = "creator";

    private ThemeManager tm;
    private NotesDb db;
    private FrameLayout root;
    private FrameLayout screenHost;
    private FrameLayout navHost;
    private String currentScreen = SCREEN_HOME;
    private String previousScreen = SCREEN_HOME;
    private EditorView activeEditor;
    private View activeScreenView;
    private HomeView cachedHome;
    private long editingNoteId = -1L;
    private int insetTop = 0;
    private int insetBottom = 0;
    private int navBarBottom = 0;
    private OnBackInvokedCallback backCallback;

    @SuppressWarnings("deprecation")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        tm = ThemeManager.get(this);
        db = NotesDb.get(this);

        Window w = getWindow();
        if (Build.VERSION.SDK_INT >= 30 && Build.VERSION.SDK_INT < 35) {
            w.setDecorFitsSystemWindows(false);
        }
        if (Build.VERSION.SDK_INT < 35) {
            w.setStatusBarColor(Color.TRANSPARENT);
            w.setNavigationBarColor(Color.TRANSPARENT);
        }

        root = new FrameLayout(this);
        screenHost = new FrameLayout(this);
        root.addView(screenHost, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        navHost = new FrameLayout(this);
        root.addView(navHost, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));

        root.setOnApplyWindowInsetsListener((v, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets sys = insets.getInsets(WindowInsets.Type.systemBars());
                android.graphics.Insets ime = insets.getInsets(WindowInsets.Type.ime());
                insetTop = sys.top;
                navBarBottom = sys.bottom;
                insetBottom = Math.max(sys.bottom, ime.bottom);
            } else {
                insetTop = insets.getSystemWindowInsetTop();
                navBarBottom = insets.getSystemWindowInsetBottom();
                insetBottom = navBarBottom;
            }
            applyInsets();
            return insets;
        });

        setContentView(root);

        if (Build.VERSION.SDK_INT >= 33) {
            backCallback = this::handleBackAction;
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT, backCallback);
        }

        if (savedInstanceState != null) {
            currentScreen = savedInstanceState.getString("screen", SCREEN_HOME);
            previousScreen = savedInstanceState.getString("prev_screen", SCREEN_HOME);
            editingNoteId = savedInstanceState.getLong("editing_note_id", -1L);
            if (SCREEN_EDITOR.equals(currentScreen)) {
                Models.Note n = editingNoteId > 0 ? db.getNoteById(editingNoteId) : null;
                if (n != null) {
                    openEditor(n);
                    return;
                }
                currentScreen = SCREEN_HOME;
            }
        } else if (!tm.isOnboarded()) {
            currentScreen = SCREEN_ONBOARDING;
        } else {
            currentScreen = SCREEN_HOME;
        }
        navigate(currentScreen, false);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (activeEditor != null) {
            activeEditor.persistNow();
            editingNoteId = activeEditor.getNoteId();
        }
        outState.putString("screen", currentScreen);
        outState.putString("prev_screen", previousScreen);
        outState.putLong("editing_note_id", editingNoteId);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (activeEditor != null) {
            activeEditor.persistNow();
            editingNoteId = activeEditor.getNoteId();
        }
    }

    @Override
    protected void onDestroy() {
        if (Build.VERSION.SDK_INT >= 33 && backCallback != null) {
            getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(backCallback);
        }
        super.onDestroy();
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        handleBackAction();
    }

    private void handleBackAction() {
        if (SCREEN_EDITOR.equals(currentScreen) && activeEditor != null) {
            activeEditor.saveAndExit(null);
        } else if (SCREEN_CREATOR.equals(currentScreen) || SCREEN_NOTIFS.equals(currentScreen)) {
            navigate(previousScreen.equals(currentScreen) ? SCREEN_HOME : previousScreen, true);
        } else if (!SCREEN_HOME.equals(currentScreen) && !SCREEN_ONBOARDING.equals(currentScreen)) {
            navigate(SCREEN_HOME, true);
        } else {
            finish();
        }
    }

    private void applyInsets() {
        if (activeScreenView instanceof OnboardingView) {
            activeScreenView.setPadding(0, 0, 0, 0);
            ((OnboardingView) activeScreenView).applyInsets(insetTop, navBarBottom);
        } else if (activeScreenView instanceof TimelineView) {
            activeScreenView.setPadding(0, 0, 0, 0);
            ((TimelineView) activeScreenView).applyInsets(insetTop, navBarBottom);
        } else if (activeScreenView instanceof NotificationsView) {
            activeScreenView.setPadding(0, 0, 0, 0);
            ((NotificationsView) activeScreenView).applyInsets(insetTop, navBarBottom);
        } else if (activeScreenView instanceof EditorView) {
            activeScreenView.setPadding(0, insetTop, 0, insetBottom);
        } else if (activeScreenView != null) {
            activeScreenView.setPadding(0, insetTop, 0, 0);
            if (activeScreenView instanceof HomeView) {
                ((HomeView) activeScreenView).applyBottomInset(navBarBottom);
            } else if (activeScreenView instanceof CreatorView) {
                ((CreatorView) activeScreenView).applyBottomInset(navBarBottom);
            } else if (activeScreenView instanceof StickyBoardView) {
                ((StickyBoardView) activeScreenView).applyBottomInset(navBarBottom);
            } else if (activeScreenView instanceof FoldersView) {
                ((FoldersView) activeScreenView).applyBottomInset(navBarBottom);
            }
        }

        int side = UiKit.dp(this, UiKit.sidePaddingDp(this));
        FrameLayout.LayoutParams nlp = (FrameLayout.LayoutParams) navHost.getLayoutParams();
        nlp.bottomMargin = navBarBottom + UiKit.dp(this, 10);
        nlp.leftMargin = side;
        nlp.rightMargin = side;
        navHost.setLayoutParams(nlp);
    }

    @SuppressWarnings("deprecation")
    private void updateSystemBarAppearance(int bgColor, boolean lightBars) {
        root.setBackgroundColor(bgColor);
        Window w = getWindow();
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController ctrl = w.getInsetsController();
            if (ctrl != null) {
                int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                ctrl.setSystemBarsAppearance(lightBars ? mask : 0, mask);
            }
        } else {
            int flags = 0;
            if (lightBars) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                if (Build.VERSION.SDK_INT >= 26) {
                    flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                }
            }
            w.getDecorView().setSystemUiVisibility(flags);
        }
    }

    private void navigate(String target, boolean animate) {
        if (SCREEN_HOME.equals(currentScreen) || SCREEN_STICKY.equals(currentScreen)
                || SCREEN_FOLDERS.equals(currentScreen) || SCREEN_TIMELINE.equals(currentScreen)) {
            previousScreen = currentScreen;
        }

        if (activeEditor != null && !SCREEN_EDITOR.equals(target)) {
            activeEditor.persistNow();
            activeEditor = null;
            editingNoteId = -1L;
        }

        currentScreen = target;
        View view;
        boolean showNav = false;
        int statusBg = tm.bg();
        boolean lightIcons = !tm.isDark();

        switch (target) {
            case SCREEN_ONBOARDING:
                view = new OnboardingView(this, () -> {
                    tm.setOnboarded(true);
                    navigate(SCREEN_HOME, true);
                });
                statusBg = ThemeManager.PAPER_NOTE_YELLOW;
                lightIcons = true;
                break;

            case SCREEN_STICKY:
                view = new StickyBoardView(this, new StickyBoardView.Listener() {
                    @Override public void onBack() { handleBackAction(); }
                    @Override public void onOpenCreator() { navigate(SCREEN_CREATOR, true); }
                    @Override public void onToast(String msg) { toast(msg); }
                });
                statusBg = tm.isDark() ? 0xFF121215 : Color.WHITE;
                showNav = true;
                break;

            case SCREEN_FOLDERS:
                view = new FoldersView(this, new FoldersView.Listener() {
                    @Override public void onOpenFolder(String folderName) {
                        navigate(SCREEN_HOME, true);
                        if (cachedHome != null) cachedHome.setFolderFilter(folderName);
                    }
                    @Override public void onOpenCreator() { navigate(SCREEN_CREATOR, true); }
                    @Override public void onOpenSettings() { showSettingsDialog(); }
                    @Override public void onToast(String msg) { toast(msg); }
                });
                statusBg = tm.isDark() ? 0xFF0B0B0D : Color.WHITE;
                showNav = true;
                break;

            case SCREEN_TIMELINE:
                view = new TimelineView(this, new TimelineView.Listener() {
                    @Override public void onOpenCreator() { navigate(SCREEN_CREATOR, true); }
                    @Override public void onToast(String msg) { toast(msg); }
                });
                statusBg = ThemeManager.OLIVE;
                lightIcons = false;
                showNav = true;
                break;

            case SCREEN_NOTIFS:
                view = new NotificationsView(this, new NotificationsView.Listener() {
                    @Override public void onBack() { handleBackAction(); }
                    @Override public void onToast(String msg) { toast(msg); }
                });
                statusBg = ThemeManager.OLIVE;
                lightIcons = false;
                break;

            case SCREEN_CREATOR:
                view = new CreatorView(this, new CreatorView.Listener() {
                    @Override public void onBack() { handleBackAction(); }
                    @Override public void onToast(String msg) { toast(msg); }
                });
                statusBg = tm.bg();
                showNav = true;
                break;

            case SCREEN_HOME:
            default:
                HomeView hv = new HomeView(this, new HomeView.Listener() {
                    @Override public void onOpenNote(long noteId) {
                        Models.Note n = db.getNoteById(noteId);
                        if (n != null) openEditor(n);
                    }
                    @Override public void onCreateNote() {
                        Models.Note n = new Models.Note();
                        n.title = "";
                        n.body = "";
                        n.color = nextColor();
                        n.tag = "#Personal";
                        n.folder = "General";
                        openEditor(n);
                    }
                    @Override public void onOpenCreator() { navigate(SCREEN_CREATOR, true); }
                    @Override public void onOpenNotifications() { navigate(SCREEN_NOTIFS, true); }
                    @Override public void onOpenSettings() { showSettingsDialog(); }
                    @Override public void onToast(String msg) { toast(msg); }
                });
                cachedHome = hv;
                view = hv;
                statusBg = tm.bg();
                showNav = true;
                break;
        }

        swapScreen(view, animate);
        updateSystemBarAppearance(statusBg, lightIcons);
        renderBottomNav(showNav ? target : null);
        applyInsets();
    }

    private void openEditor(Models.Note note) {
        if (SCREEN_HOME.equals(currentScreen) || SCREEN_FOLDERS.equals(currentScreen)) {
            previousScreen = currentScreen;
        }
        currentScreen = SCREEN_EDITOR;
        editingNoteId = note.id;
        EditorView ev = new EditorView(this, note, msg -> {
            if (msg != null) toast(msg);
            navigate(SCREEN_HOME, true);
        });
        activeEditor = ev;
        swapScreen(ev, true);
        updateSystemBarAppearance(ev.getNoteColor(), true);
        renderBottomNav(null);
        applyInsets();
    }

    private void swapScreen(View view, boolean animate) {
        activeScreenView = view;
        screenHost.removeAllViews();
        screenHost.addView(view, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        if (animate) {
            view.setAlpha(0f);
            view.setTranslationY(UiKit.dpf(this, 10));
            view.animate().alpha(1f).translationY(0f).setDuration(190).start();
        }
    }

    private void renderBottomNav(String activeId) {
        navHost.removeAllViews();
        if (activeId == null) {
            navHost.setVisibility(View.GONE);
            return;
        }
        navHost.setVisibility(View.VISIBLE);

        LinearLayout pill = new LinearLayout(this);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setPadding(UiKit.dp(this, 8), UiKit.dp(this, 7), UiKit.dp(this, 8), UiKit.dp(this, 7));
        pill.setBackground(UiKit.roundRectStroke(this, tm.navBg(), 999, tm.borderSubtle(), 1));
        pill.setElevation(UiKit.dpf(this, 10));

        String[][] tabs = {
                {SCREEN_HOME, "Notes", "grid"},
                {SCREEN_STICKY, "Board", "board"},
                {SCREEN_FOLDERS, "Folders", "folder"},
                {SCREEN_TIMELINE, "Tasks", "calendar"}
        };
        for (String[] tab : tabs) {
            final String id = tab[0];
            String label = tab[1];
            String icon = tab[2];
            boolean active = id.equals(activeId);

            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.HORIZONTAL);
            item.setGravity(Gravity.CENTER);
            int fg = active ? ThemeManager.LIME_INK : tm.textMuted();
            item.setPadding(UiKit.dp(this, active ? 16 : 12), UiKit.dp(this, 10), UiKit.dp(this, active ? 16 : 12), UiKit.dp(this, 10));
            item.setBackground(active
                    ? UiKit.roundRect(this, ThemeManager.LIME, 999)
                    : UiKit.rippleRound(this, Color.TRANSPARENT, 999, 0x22888888));
            item.addView(new UiKit.IconView(this, icon, fg),
                    new LinearLayout.LayoutParams(UiKit.dp(this, 18), UiKit.dp(this, 18)));
            if (active) {
                TextView tv = UiKit.label(this, label, 12, fg, true);
                LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                tlp.leftMargin = UiKit.dp(this, 6);
                item.addView(tv, tlp);
            }
            item.setOnClickListener(v -> {
                UiKit.haptic(v);
                if (!id.equals(currentScreen)) navigate(id, true);
            });

            pill.addView(item, new LinearLayout.LayoutParams(
                    active ? LinearLayout.LayoutParams.WRAP_CONTENT : 0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    active ? 0f : 1f));
        }

        // Cap nav pill width nicely on tablets/landscape
        FrameLayout.LayoutParams pLp = new FrameLayout.LayoutParams(
                UiKit.screenWidthDp(this) >= 600 ? UiKit.dp(this, 440) : FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL);
        navHost.addView(pill, pLp);
    }

    private void showSettingsDialog() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(UiKit.dp(this, 20), UiKit.dp(this, 14), UiKit.dp(this, 20), UiKit.dp(this, 8));

        int muted = tm.isDark() ? 0xAAFFFFFF : 0xFF71717A;
        int inactiveBg = tm.isDark() ? 0x22FFFFFF : 0x14000000;
        int inactiveFg = tm.isDark() ? Color.WHITE : ThemeManager.INK;

        root.addView(UiKit.label(this, "Appearance", 11.5f, muted, true));
        LinearLayout themeRow = new LinearLayout(this);
        themeRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams trp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        trp.topMargin = UiKit.dp(this, 8);
        trp.bottomMargin = UiKit.dp(this, 14);

        TextView darkBtn = UiKit.pill(this, "Obsidian Dark",
                tm.isDark() ? ThemeManager.LIME : inactiveBg,
                tm.isDark() ? ThemeManager.LIME_INK : inactiveFg, 12, 0);
        TextView lightBtn = UiKit.pill(this, "Paper Light",
                !tm.isDark() ? ThemeManager.INK : inactiveBg,
                !tm.isDark() ? ThemeManager.LIME : inactiveFg, 12, 0);
        themeRow.addView(darkBtn, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        themeRow.addView(new View(this), new LinearLayout.LayoutParams(UiKit.dp(this, 8), 1));
        themeRow.addView(lightBtn, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(themeRow, trp);

        root.addView(UiKit.label(this, "Card Style", 11.5f, muted, true));
        LinearLayout styleRow = new LinearLayout(this);
        styleRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams srp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        srp.topMargin = UiKit.dp(this, 8);
        srp.bottomMargin = UiKit.dp(this, 14);

        TextView bentoBtn = UiKit.pill(this, "Soft Bento",
                !tm.isNeo() ? (tm.isDark() ? ThemeManager.LIME : ThemeManager.INK) : inactiveBg,
                !tm.isNeo() ? (tm.isDark() ? ThemeManager.LIME_INK : ThemeManager.LIME) : inactiveFg, 12, 0);
        TextView neoBtn = UiKit.pill(this, "Outlined Neo",
                tm.isNeo() ? (tm.isDark() ? ThemeManager.LIME : ThemeManager.INK) : inactiveBg,
                tm.isNeo() ? (tm.isDark() ? ThemeManager.LIME_INK : ThemeManager.LIME) : inactiveFg, 12, 0);
        styleRow.addView(bentoBtn, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        styleRow.addView(new View(this), new LinearLayout.LayoutParams(UiKit.dp(this, 8), 1));
        styleRow.addView(neoBtn, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(styleRow, srp);

        root.addView(UiKit.label(this, "Your Greeting Name", 11.5f, muted, true));
        EditText nameEt = new EditText(this);
        nameEt.setText(tm.getUserName());
        nameEt.setSingleLine(true);
        root.addView(nameEt);

        TextView creatorBtn = UiKit.pill(this, "☕  Open Creator Page (Amaterasu106)",
                ThemeManager.BUTTER, ThemeManager.INK, 12, ThemeManager.INK);
        LinearLayout.LayoutParams cbp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cbp.topMargin = UiKit.dp(this, 12);
        root.addView(creatorBtn, cbp);

        AlertDialog dialog = UiKit.dialogBuilder(this, tm)
                .setTitle("Notely Settings")
                .setView(root)
                .setPositiveButton("Save", (d, which) -> {
                    tm.setUserName(nameEt.getText().toString());
                    navigate(currentScreen, false);
                })
                .setNegativeButton("Close", null)
                .create();

        darkBtn.setOnClickListener(v -> {
            tm.setDark(true);
            dialog.dismiss();
            navigate(currentScreen, false);
        });
        lightBtn.setOnClickListener(v -> {
            tm.setDark(false);
            dialog.dismiss();
            navigate(currentScreen, false);
        });
        bentoBtn.setOnClickListener(v -> {
            tm.setNeo(false);
            dialog.dismiss();
            navigate(currentScreen, false);
        });
        neoBtn.setOnClickListener(v -> {
            tm.setNeo(true);
            dialog.dismiss();
            navigate(currentScreen, false);
        });
        creatorBtn.setOnClickListener(v -> {
            dialog.dismiss();
            navigate(SCREEN_CREATOR, true);
        });
        dialog.show();
    }

    private String nextColor() {
        String[] keys = {"butter", "coral", "ice", "mint", "lavender", "sand", "peach"};
        return keys[(int) ((System.currentTimeMillis() / 100) % keys.length)];
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}
