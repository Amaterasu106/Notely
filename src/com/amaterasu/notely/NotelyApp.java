package com.amaterasu.notely;

import android.app.Application;

public class NotelyApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        // Ensure singleton preferences & database initialize cleanly.
        ThemeManager.get(this);
        NotesDb.get(this);
    }
}
