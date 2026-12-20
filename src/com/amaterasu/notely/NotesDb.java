package com.amaterasu.notely;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class NotesDb extends SQLiteOpenHelper {
    private static final String DB_NAME = "notely.db";
    private static final int DB_VERSION = 3;

    private static NotesDb instance;

    public static synchronized NotesDb get(Context ctx) {
        if (instance == null) {
            instance = new NotesDb(ctx.getApplicationContext());
        }
        return instance;
    }

    private NotesDb(Context ctx) {
        super(ctx, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        // Enable Write-Ahead Logging for smoother UI scrolling & safer writes.
        db.enableWriteAheadLogging();
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE notes (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "title TEXT NOT NULL," +
                "body TEXT NOT NULL," +
                "color TEXT NOT NULL," +
                "tag TEXT NOT NULL," +
                "folder TEXT NOT NULL," +
                "date_text TEXT NOT NULL," +
                "important INTEGER NOT NULL DEFAULT 0," +
                "bookmarked INTEGER NOT NULL DEFAULT 0," +
                "trashed INTEGER NOT NULL DEFAULT 0," +
                "checklist_json TEXT," +
                "sketch_path TEXT," +
                "updated_at INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE stickies (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "text TEXT NOT NULL," +
                "color TEXT NOT NULL," +
                "tape TEXT NOT NULL," +
                "tilt INTEGER NOT NULL DEFAULT 0," +
                "pos_x INTEGER NOT NULL DEFAULT -1," +
                "pos_y INTEGER NOT NULL DEFAULT -1," +
                "updated_at INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE folders (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "name TEXT NOT NULL UNIQUE," +
                "color TEXT NOT NULL," +
                "description TEXT NOT NULL)");

        db.execSQL("CREATE TABLE tasks (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "title TEXT NOT NULL," +
                "subtitle TEXT NOT NULL," +
                "day_label TEXT NOT NULL," +
                "color TEXT NOT NULL," +
                "done INTEGER NOT NULL DEFAULT 0," +
                "progress INTEGER NOT NULL DEFAULT 0)");

        db.execSQL("CREATE TABLE reminders (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "title TEXT NOT NULL," +
                "body TEXT NOT NULL," +
                "group_label TEXT NOT NULL," +
                "category TEXT NOT NULL," +
                "time_text TEXT NOT NULL," +
                "is_read INTEGER NOT NULL DEFAULT 0," +
                "color TEXT NOT NULL)");

        // Minimal clean start: only the default "General" folder, zero fake notes/tasks/stickies/alerts.
        ensureDefaultFolder(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            // Safely remove ONLY untouched factory-seeded demo records from v1.0.0.
            // User-created or edited entries are preserved untouched.
            db.beginTransaction();
            try {
                db.delete("notes",
                        "(title=? AND body=?) OR (title=? AND body=?) OR (title=? AND body=?) OR " +
                                "(title=? AND body=?) OR (title=? AND body=?) OR (title=? AND body=?)",
                        new String[]{
                                "Weekly Grocery Run", "Check organic produce & raw wildflower honey at the farmer's market.",
                                "Weekend Sketch Trip", "Coastal drive, sketchbook, harbor coffee stop, and sunset photo walk.",
                                "Ship Notely v1.0", "Polish edge-to-edge layout, SQLite offline persistence, sketch pad attachment, and native Creator Notes screen with Buy Me a Coffee support.",
                                "Morning Routine", "10 min sunlight, hydrate before espresso, review top 3 priorities for deep work, and log wins in the evening.",
                                "App Design Ideas", "Keep cards rounded, high contrast, zero clutter. Use electric lime only for primary actions and active tags.",
                                "Gym Split", "Push / Pull / Legs with progressive overload tracking and 8k daily steps."
                        });

                db.delete("stickies",
                        "text IN (?,?,?,?)",
                        new String[]{
                                "Drink more water & stretch every 90 min!",
                                "Remember: simplicity beats feature bloat.",
                                "Idea: custom paper texture toggle for v1.1",
                                "Push release tag & APK to GitHub Releases!"
                        });

                db.delete("tasks",
                        "(title=? AND subtitle=?) OR (title=? AND subtitle=?) OR (title=? AND subtitle=?) OR (title=? AND subtitle=?)",
                        new String[]{
                                "Finalize Notely UI", "Verify dark & light contrast",
                                "Test Offline SQLite", "CRUD, checklists & trash restore",
                                "Backup Projects", "Push latest commits to GitHub",
                                "Write Release Notes", "Highlight zero-tracking design"
                        });

                db.delete("reminders",
                        "(title=? AND body=?) OR (title=? AND body=?) OR (title=? AND body=?)",
                        new String[]{
                                "Pinned Note Reminder", "Check 'Ship Notely v1.0' checklist before publishing.",
                                "Evening Reflection", "Jot down 3 highlights in your Journal folder.",
                                "Backup Complete", "Your notes stay 100% offline on this device."
                        });

                // Remove empty unused seeded folders (Work, Ideas, Journal) while keeping General.
                for (String seeded : new String[]{"Work", "Ideas", "Journal"}) {
                    try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM notes WHERE folder=?", new String[]{seeded})) {
                        if (c.moveToFirst() && c.getInt(0) == 0) {
                            db.delete("folders", "name=?", new String[]{seeded});
                        }
                    }
                }
                ensureDefaultFolder(db);
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        }
        if (oldVersion < 3) {
            try { db.execSQL("ALTER TABLE stickies ADD COLUMN pos_x INTEGER NOT NULL DEFAULT -1"); } catch (Exception ignored) {}
            try { db.execSQL("ALTER TABLE stickies ADD COLUMN pos_y INTEGER NOT NULL DEFAULT -1"); } catch (Exception ignored) {}
        }
    }

    private void ensureDefaultFolder(SQLiteDatabase db) {
        ContentValues cv = new ContentValues();
        cv.put("name", "General");
        cv.put("color", "butter");
        cv.put("description", "All your notes");
        db.insertWithOnConflict("folders", null, cv, SQLiteDatabase.CONFLICT_IGNORE);
    }

    private String todayShort() {
        return new SimpleDateFormat("dd MMM yyyy", Locale.US).format(new Date());
    }

    // ---------- NOTES CRUD ----------
    public List<Models.Note> getNotes(boolean includeTrashedOnly) {
        List<Models.Note> out = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        String where = includeTrashedOnly ? "trashed=1" : "trashed=0";
        try (Cursor c = db.query("notes", null, where, null, null, null, "updated_at DESC")) {
            while (c.moveToNext()) {
                out.add(readNote(c));
            }
        }
        return out;
    }

    public int countNotesInFolder(String folderName) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM notes WHERE trashed=0 AND folder=?", new String[]{folderName})) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    public int countTrashedNotes() {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM notes WHERE trashed=1", null)) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    public Models.Note getNoteById(long id) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query("notes", null, "id=?", new String[]{String.valueOf(id)}, null, null, null)) {
            return c.moveToFirst() ? readNote(c) : null;
        }
    }

    private Models.Note readNote(Cursor c) {
        Models.Note n = new Models.Note();
        n.id = c.getLong(c.getColumnIndexOrThrow("id"));
        n.title = c.getString(c.getColumnIndexOrThrow("title"));
        n.body = c.getString(c.getColumnIndexOrThrow("body"));
        n.color = c.getString(c.getColumnIndexOrThrow("color"));
        n.tag = c.getString(c.getColumnIndexOrThrow("tag"));
        n.folder = c.getString(c.getColumnIndexOrThrow("folder"));
        n.dateText = c.getString(c.getColumnIndexOrThrow("date_text"));
        n.important = c.getInt(c.getColumnIndexOrThrow("important")) == 1;
        n.bookmarked = c.getInt(c.getColumnIndexOrThrow("bookmarked")) == 1;
        n.trashed = c.getInt(c.getColumnIndexOrThrow("trashed")) == 1;
        n.checklist = Models.Note.parseChecklist(c.getString(c.getColumnIndexOrThrow("checklist_json")));
        n.sketchPath = c.getString(c.getColumnIndexOrThrow("sketch_path"));
        n.updatedAt = c.getLong(c.getColumnIndexOrThrow("updated_at"));
        return n;
    }

    public long saveNote(Models.Note n) {
        SQLiteDatabase db = getWritableDatabase();
        if (n.dateText == null || n.dateText.isEmpty()) n.dateText = todayShort();
        if (n.folder == null || n.folder.isEmpty()) n.folder = "General";
        if (n.tag == null || n.tag.isEmpty()) n.tag = "#Personal";
        if (n.color == null || n.color.isEmpty()) n.color = "butter";
        n.updatedAt = System.currentTimeMillis();

        ContentValues cv = new ContentValues();
        cv.put("title", n.title == null ? "" : n.title);
        cv.put("body", n.body == null ? "" : n.body);
        cv.put("color", n.color);
        cv.put("tag", n.tag);
        cv.put("folder", n.folder);
        cv.put("date_text", n.dateText);
        cv.put("important", n.important ? 1 : 0);
        cv.put("bookmarked", n.bookmarked ? 1 : 0);
        cv.put("trashed", n.trashed ? 1 : 0);
        cv.put("checklist_json", n.checklistToJson());
        cv.put("sketch_path", n.sketchPath);
        cv.put("updated_at", n.updatedAt);

        if (n.id <= 0) {
            n.id = db.insert("notes", null, cv);
        } else {
            db.update("notes", cv, "id=?", new String[]{String.valueOf(n.id)});
        }
        return n.id;
    }

    public void setNoteTrashed(long id, boolean trashed) {
        ContentValues cv = new ContentValues();
        cv.put("trashed", trashed ? 1 : 0);
        cv.put("updated_at", System.currentTimeMillis());
        getWritableDatabase().update("notes", cv, "id=?", new String[]{String.valueOf(id)});
    }

    public void deleteNoteForever(long id) {
        Models.Note existing = getNoteById(id);
        if (existing != null && existing.sketchPath != null) {
            try {
                new java.io.File(existing.sketchPath).delete();
            } catch (Exception ignored) {}
        }
        getWritableDatabase().delete("notes", "id=?", new String[]{String.valueOf(id)});
    }

    public void emptyTrash() {
        List<Models.Note> trashed = getNotes(true);
        for (Models.Note n : trashed) {
            if (n.sketchPath != null) {
                try {
                    new java.io.File(n.sketchPath).delete();
                } catch (Exception ignored) {}
            }
        }
        getWritableDatabase().delete("notes", "trashed=1", null);
    }

    // ---------- STICKIES CRUD ----------
    public List<Models.StickyItem> getStickies() {
        List<Models.StickyItem> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query("stickies", null, null, null, null, null, "updated_at DESC")) {
            while (c.moveToNext()) {
                Models.StickyItem s = new Models.StickyItem();
                s.id = c.getLong(c.getColumnIndexOrThrow("id"));
                s.text = c.getString(c.getColumnIndexOrThrow("text"));
                s.color = c.getString(c.getColumnIndexOrThrow("color"));
                s.tape = c.getString(c.getColumnIndexOrThrow("tape"));
                s.tilt = c.getInt(c.getColumnIndexOrThrow("tilt"));
                int pxIdx = c.getColumnIndex("pos_x");
                int pyIdx = c.getColumnIndex("pos_y");
                s.posX = pxIdx >= 0 ? c.getInt(pxIdx) : -1;
                s.posY = pyIdx >= 0 ? c.getInt(pyIdx) : -1;
                s.updatedAt = c.getLong(c.getColumnIndexOrThrow("updated_at"));
                out.add(s);
            }
        }
        return out;
    }

    public void saveSticky(Models.StickyItem s) {
        ContentValues cv = new ContentValues();
        cv.put("text", s.text == null ? "" : s.text);
        cv.put("color", s.color == null ? "butter" : s.color);
        cv.put("tape", s.tape == null ? "pin_red" : s.tape);
        cv.put("tilt", s.tilt);
        cv.put("pos_x", s.posX);
        cv.put("pos_y", s.posY);
        cv.put("updated_at", System.currentTimeMillis());
        if (s.id <= 0) {
            s.id = getWritableDatabase().insert("stickies", null, cv);
        } else {
            getWritableDatabase().update("stickies", cv, "id=?", new String[]{String.valueOf(s.id)});
        }
    }

    public void deleteSticky(long id) {
        getWritableDatabase().delete("stickies", "id=?", new String[]{String.valueOf(id)});
    }

    // ---------- FOLDERS CRUD ----------
    public List<Models.FolderItem> getFolders() {
        List<Models.FolderItem> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query("folders", null, null, null, null, null, "id ASC")) {
            while (c.moveToNext()) {
                Models.FolderItem f = new Models.FolderItem();
                f.id = c.getLong(c.getColumnIndexOrThrow("id"));
                f.name = c.getString(c.getColumnIndexOrThrow("name"));
                f.color = c.getString(c.getColumnIndexOrThrow("color"));
                f.description = c.getString(c.getColumnIndexOrThrow("description"));
                out.add(f);
            }
        }
        return out;
    }

    public boolean addFolder(String name, String color, String description) {
        if (name == null || name.trim().isEmpty()) return false;
        ContentValues cv = new ContentValues();
        cv.put("name", name.trim());
        cv.put("color", color == null ? "butter" : color);
        cv.put("description", description == null || description.trim().isEmpty() ? "Custom folder" : description.trim());
        return getWritableDatabase().insertWithOnConflict("folders", null, cv, SQLiteDatabase.CONFLICT_IGNORE) != -1;
    }

    public void deleteFolderAndReassign(long id, String name) {
        if ("General".equalsIgnoreCase(name)) return;
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues cv = new ContentValues();
            cv.put("folder", "General");
            db.update("notes", cv, "folder=?", new String[]{name});
            db.delete("folders", "id=?", new String[]{String.valueOf(id)});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    // ---------- TASKS CRUD ----------
    public List<Models.TaskItem> getTasks() {
        List<Models.TaskItem> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query("tasks", null, null, null, null, null, "done ASC, id DESC")) {
            while (c.moveToNext()) {
                Models.TaskItem t = new Models.TaskItem();
                t.id = c.getLong(c.getColumnIndexOrThrow("id"));
                t.title = c.getString(c.getColumnIndexOrThrow("title"));
                t.subtitle = c.getString(c.getColumnIndexOrThrow("subtitle"));
                t.dayLabel = c.getString(c.getColumnIndexOrThrow("day_label"));
                t.color = c.getString(c.getColumnIndexOrThrow("color"));
                t.done = c.getInt(c.getColumnIndexOrThrow("done")) == 1;
                t.progress = c.getInt(c.getColumnIndexOrThrow("progress"));
                out.add(t);
            }
        }
        return out;
    }

    public void saveTask(Models.TaskItem t) {
        ContentValues cv = new ContentValues();
        cv.put("title", t.title == null ? "" : t.title);
        cv.put("subtitle", t.subtitle == null ? "" : t.subtitle);
        cv.put("day_label", t.dayLabel == null ? "Today" : t.dayLabel);
        cv.put("color", t.color == null ? "butter" : t.color);
        cv.put("done", t.done ? 1 : 0);
        cv.put("progress", t.done ? 100 : t.progress);
        if (t.id <= 0) {
            t.id = getWritableDatabase().insert("tasks", null, cv);
        } else {
            getWritableDatabase().update("tasks", cv, "id=?", new String[]{String.valueOf(t.id)});
        }
    }

    public void deleteTask(long id) {
        getWritableDatabase().delete("tasks", "id=?", new String[]{String.valueOf(id)});
    }

    // ---------- REMINDERS CRUD ----------
    public List<Models.ReminderItem> getReminders() {
        List<Models.ReminderItem> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query("reminders", null, null, null, null, null, "id DESC")) {
            while (c.moveToNext()) {
                Models.ReminderItem r = new Models.ReminderItem();
                r.id = c.getLong(c.getColumnIndexOrThrow("id"));
                r.title = c.getString(c.getColumnIndexOrThrow("title"));
                r.body = c.getString(c.getColumnIndexOrThrow("body"));
                r.groupLabel = c.getString(c.getColumnIndexOrThrow("group_label"));
                r.category = c.getString(c.getColumnIndexOrThrow("category"));
                r.timeText = c.getString(c.getColumnIndexOrThrow("time_text"));
                r.read = c.getInt(c.getColumnIndexOrThrow("is_read")) == 1;
                r.color = c.getString(c.getColumnIndexOrThrow("color"));
                out.add(r);
            }
        }
        return out;
    }

    public int countUnreadReminders() {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM reminders WHERE is_read=0", null)) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    public void markReminderRead(long id) {
        ContentValues cv = new ContentValues();
        cv.put("is_read", 1);
        getWritableDatabase().update("reminders", cv, "id=?", new String[]{String.valueOf(id)});
    }

    public void markAllRemindersRead() {
        ContentValues cv = new ContentValues();
        cv.put("is_read", 1);
        getWritableDatabase().update("reminders", cv, null, null);
    }

    public void deleteReminder(long id) {
        getWritableDatabase().delete("reminders", "id=?", new String[]{String.valueOf(id)});
    }

    public void addReminder(String title, String body, String category, String color) {
        ContentValues cv = new ContentValues();
        cv.put("title", title == null ? "" : title);
        cv.put("body", body == null ? "" : body);
        cv.put("group_label", "Today");
        cv.put("category", category == null ? "Reminders" : category);
        cv.put("time_text", new SimpleDateFormat("hh:mm a", Locale.US).format(new Date()));
        cv.put("is_read", 0);
        cv.put("color", color == null ? "butter" : color);
        getWritableDatabase().insert("reminders", null, cv);
    }
}
