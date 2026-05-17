package com.example.vnre;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import androidx.annotation.Nullable;

/**
 * Lightweight SQLite helper for persisting tutorial resume data.
 * Uses a single-row table to store the current flow + stepIndex with an updated timestamp.
 */
public class TutorialDatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "vnre_tutorial.db";
    private static final int DB_VERSION = 1;

    private static final String TABLE_PROGRESS = "tutorial_progress";
    private static final String COL_ID = "id";
    private static final String COL_FLOW = "flow";
    private static final String COL_STEP = "step_index";
    private static final String COL_UPDATED = "updated_at";

    public TutorialDatabaseHelper(@Nullable Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String sql = "CREATE TABLE " + TABLE_PROGRESS + " ("
                + COL_ID + " INTEGER PRIMARY KEY, "
                + COL_FLOW + " TEXT, "
                + COL_STEP + " INTEGER, "
                + COL_UPDATED + " INTEGER" + ")";
        db.execSQL(sql);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // No-op for v1. Keep simple; future migrations can be added here.
    }

    /** Upsert the tutorial progress into single-row table (id = 1) */
    public void saveProgress(String flowName, int stepIndex) {
        if (flowName == null) return;
        SQLiteDatabase db = null;
        try {
            db = getWritableDatabase();
            db.beginTransaction();
            ContentValues cv = new ContentValues();
            cv.put(COL_ID, 1);
            cv.put(COL_FLOW, flowName);
            cv.put(COL_STEP, stepIndex);
            cv.put(COL_UPDATED, System.currentTimeMillis());
            // Use insertWithOnConflict to replace existing row
            db.insertWithOnConflict(TABLE_PROGRESS, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
            db.setTransactionSuccessful();
        } catch (Exception e) {
            Log.e("TutorialDB", "saveProgress error", e);
        } finally {
            if (db != null) {
                try { db.endTransaction(); } catch (Exception ignored) {}
                db.close();
            }
        }
    }

    /** Read saved progress; returns null if none. */
    @Nullable
    public TutorialManager.TutorialResumeData getProgress() {
        SQLiteDatabase db = null;
        Cursor c = null;
        try {
            db = getReadableDatabase();
            c = db.query(TABLE_PROGRESS, new String[]{COL_FLOW, COL_STEP}, COL_ID + "=?", new String[]{"1"}, null, null, null);
            if (c.moveToFirst()) {
                String flow = c.getString(0);
                int step = c.getInt(1);
                try {
                    TutorialFlow tf = TutorialFlow.valueOf(flow);
                    return new TutorialManager.TutorialResumeData(tf, step);
                } catch (IllegalArgumentException e) {
                    Log.e("TutorialDB", "Invalid tutorial flow in DB: " + flow, e);
                    return null;
                }
            }
        } catch (Exception e) {
            Log.e("TutorialDB", "getProgress error", e);
        } finally {
            if (c != null) c.close();
            if (db != null) db.close();
        }
        return null;
    }

    /** Clear saved progress */
    public void clearProgress() {
        SQLiteDatabase db = null;
        try {
            db = getWritableDatabase();
            db.beginTransaction();
            db.delete(TABLE_PROGRESS, null, null);
            db.setTransactionSuccessful();
        } catch (Exception e) {
            Log.e("TutorialDB", "clearProgress error", e);
        } finally {
            if (db != null) {
                try { db.endTransaction(); } catch (Exception ignored) {}
                db.close();
            }
        }
    }
}

