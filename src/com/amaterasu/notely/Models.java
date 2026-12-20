package com.amaterasu.notely;

import java.util.ArrayList;
import java.util.List;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public final class Models {
    private Models() {}

    public static final class CheckItem {
        public String text;
        public boolean done;

        public CheckItem(String text, boolean done) {
            this.text = text == null ? "" : text;
            this.done = done;
        }
    }

    public static final class Note {
        public long id;
        public String title;
        public String body;
        public String color;      // coral, butter, ice, sand, mint, lavender, peach
        public String tag;        // #Personal, #Work, #Fitness, #Ideas
        public String folder;     // General, Work, Ideas, Journal
        public String dateText;
        public boolean important;
        public boolean bookmarked;
        public boolean trashed;
        public long updatedAt;
        public String sketchPath; // optional internal PNG file path
        public List<CheckItem> checklist = new ArrayList<>();

        public String checklistToJson() {
            JSONArray arr = new JSONArray();
            for (CheckItem item : checklist) {
                try {
                    JSONObject o = new JSONObject();
                    o.put("t", item.text);
                    o.put("d", item.done);
                    arr.put(o);
                } catch (JSONException ignored) {}
            }
            return arr.toString();
        }

        public static List<CheckItem> parseChecklist(String json) {
            List<CheckItem> list = new ArrayList<>();
            if (json == null || json.isEmpty()) return list;
            try {
                JSONArray arr = new JSONArray(json);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o != null) {
                        list.add(new CheckItem(o.optString("t", ""), o.optBoolean("d", false)));
                    }
                }
            } catch (JSONException ignored) {}
            return list;
        }
    }

    public static final class StickyItem {
        public long id;
        public String text;
        public String color;
        public String tape;  // pin_red, pin_blue, clip, tape_red, tape_orange
        public int tilt;     // degrees * 10
        public int posX = -1; // percent 0..60 (-1 = auto staggered slot)
        public int posY = -1; // dp from top (-1 = auto staggered slot)
        public long updatedAt;
    }

    public static final class FolderItem {
        public long id;
        public String name;
        public String color;
        public String description;
    }

    public static final class TaskItem {
        public long id;
        public String title;
        public String subtitle;
        public String dayLabel; // e.g. "Mon 21"
        public String color;
        public boolean done;
        public int progress;    // 0..100
    }

    public static final class ReminderItem {
        public long id;
        public String title;
        public String body;
        public String groupLabel; // Today, Earlier
        public String category;   // Reminders, Pinned
        public String timeText;
        public boolean read;
        public String color;
    }
}
