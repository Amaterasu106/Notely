package com.amaterasu.notely;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;

import java.util.LinkedHashMap;
import java.util.Map;

public final class ThemeManager {
    private static final String PREFS = "notely_prefs";
    private static final String KEY_DARK = "dark_mode";
    private static final String KEY_NEO = "neo_style";
    private static final String KEY_ONBOARDED = "onboarded";
    private static final String KEY_USER_NAME = "user_name";
    private static final String KEY_GRID = "layout_grid";
    private static final String KEY_COFFEE_TIER = "coffee_tier";

    private static ThemeManager instance;
    private final SharedPreferences prefs;

    // Signature Notely palette tokens
    public static final int LIME = 0xFFD8FA4E;
    public static final int LIME_INK = 0xFF141A09;
    public static final int INK = 0xFF141414;
    public static final int OLIVE = 0xFF1B240E;
    public static final int PAPER_NOTE_YELLOW = 0xFFFFF07C;
    public static final int BUTTER = 0xFFFFF685;
    public static final int CORAL = 0xFFFF9F8E;
    public static final int ICE = 0xFFCBE8EF;
    public static final int SAND = 0xFFF5DFAC;
    public static final int MINT = 0xFFA2F8B4;
    public static final int LAVENDER = 0xFFD3B2FF;
    public static final int PEACH = 0xFFFFD1A9;

    public static final Map<String, Integer> NOTE_COLORS = new LinkedHashMap<>();
    public static final Map<String, String> NOTE_COLOR_LABELS = new LinkedHashMap<>();

    static {
        NOTE_COLORS.put("butter", BUTTER);
        NOTE_COLORS.put("coral", CORAL);
        NOTE_COLORS.put("ice", ICE);
        NOTE_COLORS.put("sand", SAND);
        NOTE_COLORS.put("mint", MINT);
        NOTE_COLORS.put("lavender", LAVENDER);
        NOTE_COLORS.put("peach", PEACH);

        NOTE_COLOR_LABELS.put("butter", "Butter");
        NOTE_COLOR_LABELS.put("coral", "Coral");
        NOTE_COLOR_LABELS.put("ice", "Ice Blue");
        NOTE_COLOR_LABELS.put("sand", "Warm Sand");
        NOTE_COLOR_LABELS.put("mint", "Mint");
        NOTE_COLOR_LABELS.put("lavender", "Lavender");
        NOTE_COLOR_LABELS.put("peach", "Peach");
    }

    public static synchronized ThemeManager get(Context ctx) {
        if (instance == null) {
            instance = new ThemeManager(ctx.getApplicationContext());
        }
        return instance;
    }

    private ThemeManager(Context ctx) {
        prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static int noteColor(String key) {
        Integer c = NOTE_COLORS.get(key);
        return c != null ? c : BUTTER;
    }

    public boolean isDark() {
        return prefs.getBoolean(KEY_DARK, true);
    }

    public void setDark(boolean dark) {
        prefs.edit().putBoolean(KEY_DARK, dark).apply();
    }

    public boolean isNeo() {
        return prefs.getBoolean(KEY_NEO, false);
    }

    public void setNeo(boolean neo) {
        prefs.edit().putBoolean(KEY_NEO, neo).apply();
    }

    public boolean isOnboarded() {
        return prefs.getBoolean(KEY_ONBOARDED, false);
    }

    public void setOnboarded(boolean done) {
        prefs.edit().putBoolean(KEY_ONBOARDED, done).apply();
    }

    public String getUserName() {
        String name = prefs.getString(KEY_USER_NAME, "Builder");
        return (name == null || name.trim().isEmpty()) ? "Builder" : name.trim();
    }

    public void setUserName(String name) {
        prefs.edit().putString(KEY_USER_NAME, name == null ? "Builder" : name.trim()).apply();
    }

    public boolean isGrid() {
        return prefs.getBoolean(KEY_GRID, true);
    }

    public void setGrid(boolean grid) {
        prefs.edit().putBoolean(KEY_GRID, grid).apply();
    }

    public int getCoffeeTier() {
        return prefs.getInt(KEY_COFFEE_TIER, 3);
    }

    public void setCoffeeTier(int tier) {
        prefs.edit().putInt(KEY_COFFEE_TIER, tier).apply();
    }

    // Dynamic semantic colors
    public int bg() {
        return isDark() ? 0xFF0A0A0C : 0xFFFBFBF9;
    }

    public int surface() {
        return isDark() ? 0xFF17171B : 0xFFFFFFFF;
    }

    public int surfaceAlt() {
        return isDark() ? 0xFF1D1D22 : 0xFFEFEFED;
    }

    public int textPrimary() {
        return isDark() ? Color.WHITE : INK;
    }

    public int textMuted() {
        return isDark() ? 0x99FFFFFF : 0xFF52525B;
    }

    public int borderSubtle() {
        return isDark() ? 0x1FFFFFFF : 0x2618181B;
    }

    public int navBg() {
        return isDark() ? 0xF017171B : 0xF5FFFFFF;
    }
}
