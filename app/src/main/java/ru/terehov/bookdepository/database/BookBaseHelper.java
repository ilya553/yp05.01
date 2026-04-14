package ru.terehov.bookdepository.database;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import ru.terehov.bookdepository.database.BookDbSchema.BookTable;

public class BookBaseHelper extends SQLiteOpenHelper {
    private static final int VERSION = 1;
    private static final String DATABASE_NAME = "bookBase.db";

    public BookBaseHelper(Context context) {
        super(context, DATABASE_NAME, null, VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + BookTable.NAME + "(" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                BookTable.Cols.UUID + " TEXT, " +
                BookTable.Cols.TITLE + " TEXT, " +
                BookTable.Cols.DATE + " INTEGER, " +
                BookTable.Cols.READED + " INTEGER" +
                ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Пока не используется, но при изменении VERSION здесь будет код миграции
    }
}