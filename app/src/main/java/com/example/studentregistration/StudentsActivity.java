package com.example.studentregistration;


import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class StudentsActivity extends AppCompatActivity {

    private ListView lvStudents;
    private TextView tvStatus;
    private Button btnRefresh;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_students);

        lvStudents = findViewById(R.id.lvStudents);
        tvStatus = findViewById(R.id.tvStatus);
        btnRefresh = findViewById(R.id.btnRefresh);

        btnRefresh.setOnClickListener(v -> loadStudents());
        loadStudents();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }

    // Fetches registered students from the local database (and optionally get_students.php API)
    private void loadStudents() {
        tvStatus.setText("Loading...");
        btnRefresh.setEnabled(false);

        executor.execute(() -> {
            List<String> rows = new ArrayList<>();
            String nl = System.lineSeparator();

            // 1. Fetch from local SQLite Database
            DatabaseHelper dbHelper = DatabaseHelper.getInstance(StudentsActivity.this);
            List<Student> localStudents = dbHelper.getAllStudents();

            for (Student s : localStudents) {
                rows.add(s.getName() + nl
                        + "Reg. No: " + s.getRegNumber() + "  |  " + s.getStudyMode() + nl
                        + "Programme: " + s.getProgramme() + nl
                        + "Email: " + s.getEmail()
                        + "  |  Notifications: " + (s.isNotificationsEnabled() ? "On" : "Off"));
            }

            // 2. Fetch from remote server API if available
            try {
                String response = ApiClient.get("get_students.php");
                JSONObject json = new JSONObject(response);

                if (json.optBoolean("success", false)) {
                    JSONArray students = json.getJSONArray("students");
                    for (int i = 0; i < students.length(); i++) {
                        JSONObject s = students.getJSONObject(i);
                        String regNo = s.optString("reg_number");

                        boolean existsInLocal = false;
                        for (Student localS : localStudents) {
                            if (localS.getRegNumber().equalsIgnoreCase(regNo)) {
                                existsInLocal = true;
                                break;
                            }
                        }

                        if (!existsInLocal) {
                            rows.add(s.optString("student_name") + " (Server)" + nl
                                    + "Reg. No: " + regNo + "  |  "
                                    + s.optString("study_mode") + nl
                                    + "Programme: " + s.optString("programme") + nl
                                    + "Email: " + s.optString("email"));
                        }
                    }
                }
            } catch (Exception ignored) {
                // Server unreachable; local database records are displayed
            }

            final String statusMsg = rows.size() + " student(s) registered";
            mainHandler.post(() -> {
                if (isDestroyed()) return;
                tvStatus.setText(statusMsg);
                lvStudents.setAdapter(new ArrayAdapter<>(
                        StudentsActivity.this, android.R.layout.simple_list_item_1, rows));
                btnRefresh.setEnabled(true);
            });
        });
    }
}