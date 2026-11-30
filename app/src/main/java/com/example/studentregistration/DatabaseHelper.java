package com.example.studentregistration;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "student_registration.db";
    private static final int DATABASE_VERSION = 1;

    public static final String TABLE_STUDENTS = "students";
    public static final String COLUMN_ID = "id";
    public static final String COLUMN_NAME = "student_name";
    public static final String COLUMN_REG_NUMBER = "reg_number";
    public static final String COLUMN_EMAIL = "email";
    public static final String COLUMN_GENDER = "gender";
    public static final String COLUMN_PROGRAMME = "programme";
    public static final String COLUMN_STUDY_MODE = "study_mode";
    public static final String COLUMN_NOTIFICATIONS = "notifications";
    public static final String COLUMN_CREATED_AT = "created_at";

    private static DatabaseHelper instance;

    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTable = "CREATE TABLE " + TABLE_STUDENTS + " ("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_NAME + " TEXT NOT NULL, "
                + COLUMN_REG_NUMBER + " TEXT NOT NULL, "
                + COLUMN_EMAIL + " TEXT NOT NULL, "
                + COLUMN_GENDER + " TEXT NOT NULL, "
                + COLUMN_PROGRAMME + " TEXT NOT NULL, "
                + COLUMN_STUDY_MODE + " TEXT NOT NULL, "
                + COLUMN_NOTIFICATIONS + " INTEGER NOT NULL DEFAULT 0, "
                + COLUMN_CREATED_AT + " DATETIME DEFAULT CURRENT_TIMESTAMP"
                + ")";
        db.execSQL(createTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_STUDENTS);
        onCreate(db);
    }

    public long insertStudent(Student student) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_NAME, student.getName());
        values.put(COLUMN_REG_NUMBER, student.getRegNumber());
        values.put(COLUMN_EMAIL, student.getEmail());
        values.put(COLUMN_GENDER, student.getGender());
        values.put(COLUMN_PROGRAMME, student.getProgramme());
        values.put(COLUMN_STUDY_MODE, student.getStudyMode());
        values.put(COLUMN_NOTIFICATIONS, student.isNotificationsEnabled() ? 1 : 0);

        long id = db.insert(TABLE_STUDENTS, null, values);
        db.close();
        return id;
    }

    public List<Student> getAllStudents() {
        List<Student> studentList = new ArrayList<>();
        String selectQuery = "SELECT * FROM " + TABLE_STUDENTS + " ORDER BY " + COLUMN_ID + " DESC";
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(selectQuery, null);

        if (cursor.moveToFirst()) {
            do {
                int id = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_ID));
                String name = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NAME));
                String regNumber = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_REG_NUMBER));
                String email = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_EMAIL));
                String gender = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_GENDER));
                String programme = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_PROGRAMME));
                String studyMode = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STUDY_MODE));
                boolean notifications = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_NOTIFICATIONS)) == 1;

                Student student = new Student(id, name, regNumber, email, gender, programme, studyMode, notifications);
                studentList.add(student);
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return studentList;
    }
}
