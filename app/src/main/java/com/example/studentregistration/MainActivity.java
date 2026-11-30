package com.example.studentregistration;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Patterns;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private EditText etStudentName, etRegNumber, etEmail;
    private RadioGroup rgGender, rgStudyMode;
    private Spinner spProgramme;
    private SwitchCompat swNotifications;
    private Button btnSubmit, btnViewStudents;

    // Network work runs on this background thread; results come back on the main thread
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    // First item is a prompt, so "nothing chosen" can be detected (position 0)
    private final String[] programmes = {
            "Select study programme",
            "Diploma in Information Technology",
            "Diploma in Software Development",
            "Bachelor of Science in Software Engineering",
            "Bachelor of Science in Computer Science",
            "Bachelor of Business Information Technology"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        setupSpinner();

        btnSubmit.setOnClickListener(v -> submitForm());
        btnViewStudents.setOnClickListener(v ->
                startActivity(new Intent(this, StudentsActivity.class)));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }

    private void initViews() {
        etStudentName = findViewById(R.id.etStudentName);
        etRegNumber = findViewById(R.id.etRegNumber);
        etEmail = findViewById(R.id.etEmail);
        rgGender = findViewById(R.id.rgGender);
        rgStudyMode = findViewById(R.id.rgStudyMode);
        spProgramme = findViewById(R.id.spProgramme);
        swNotifications = findViewById(R.id.swNotifications);
        btnSubmit = findViewById(R.id.btnSubmit);
        btnViewStudents = findViewById(R.id.btnViewStudents);
    }

    private void setupSpinner() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, programmes);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spProgramme.setAdapter(adapter);
    }

    private void submitForm() {
        String name = etStudentName.getText().toString().trim();
        String regNumber = etRegNumber.getText().toString().trim();
        String email = etEmail.getText().toString().trim();

        // Reset field errors
        etStudentName.setError(null);
        etRegNumber.setError(null);
        etEmail.setError(null);

        boolean valid = true;
        EditText firstInvalid = null;

        // --- Validate text fields (error shows on the field itself) ---
        if (name.isEmpty()) {
            etStudentName.setError("Student name is required");
            firstInvalid = etStudentName;
            valid = false;
        } else if (name.length() < 3) {
            etStudentName.setError("Name must be at least 3 characters");
            firstInvalid = etStudentName;
            valid = false;
        }

        if (regNumber.isEmpty()) {
            etRegNumber.setError("Registration number is required");
            if (firstInvalid == null) firstInvalid = etRegNumber;
            valid = false;
        }

        if (email.isEmpty()) {
            etEmail.setError("Email address is required");
            if (firstInvalid == null) firstInvalid = etEmail;
            valid = false;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Enter a valid email address");
            if (firstInvalid == null) firstInvalid = etEmail;
            valid = false;
        }

        // --- Validate selection controls ---
        List<String> missing = new ArrayList<>();

        if (rgGender.getCheckedRadioButtonId() == -1) {
            missing.add("Gender");
            valid = false;
        }
        if (spProgramme.getSelectedItemPosition() == 0) {
            missing.add("Study programme");
            valid = false;
        }
        if (rgStudyMode.getCheckedRadioButtonId() == -1) {
            missing.add("Study mode");
            valid = false;
        }

        if (!valid) {
            if (firstInvalid != null) {
                firstInvalid.requestFocus();
            }
            if (!missing.isEmpty()) {
                Toast.makeText(this,
                        "Please select: " + TextUtils.join(", ", missing),
                        Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this,
                        "Please correct the errors in the form",
                        Toast.LENGTH_SHORT).show();
            }
            return;
        }

        // --- All valid: collect values ---
        RadioButton selectedGender = findViewById(rgGender.getCheckedRadioButtonId());
        RadioButton selectedMode = findViewById(rgStudyMode.getCheckedRadioButtonId());
        String gender = selectedGender.getText().toString();
        String studyMode = selectedMode.getText().toString();
        String programme = spProgramme.getSelectedItem().toString();
        boolean notificationsOn = swNotifications.isChecked();

        String nl = System.lineSeparator();
        String summary =
                "Name: " + name + nl +
                        "Reg. No: " + regNumber + nl +
                        "Email: " + email + nl +
                        "Gender: " + gender + nl +
                        "Programme: " + programme + nl +
                        "Study mode: " + studyMode + nl +
                        "Notifications: " + (notificationsOn ? "On" : "Off");

        // Confirmation step (error prevention) before saving to the database
        new AlertDialog.Builder(this)
                .setTitle("Confirm registration")
                .setMessage(summary)
                .setPositiveButton("Confirm", (dialog, which) ->
                        saveRegistration(name, regNumber, email, gender,
                                programme, studyMode, notificationsOn))
                .setNegativeButton("Edit", null)
                .show();
    }

    // Saves the registration to local SQLite database and optionally syncs to remote server API
    private void saveRegistration(String name, String regNumber, String email,
                                  String gender, String programme,
                                  String studyMode, boolean notificationsOn) {
        btnSubmit.setEnabled(false);

        Student student = new Student(name, regNumber, email, gender, programme, studyMode, notificationsOn);

        executor.execute(() -> {
            // Save to local SQLite database
            DatabaseHelper dbHelper = DatabaseHelper.getInstance(MainActivity.this);
            long id = dbHelper.insertStudent(student);
            boolean localSaved = (id != -1);

            // Attempt remote server API post if available
            boolean apiSaved = false;
            try {
                Map<String, String> params = new HashMap<>();
                params.put("student_name", name);
                params.put("reg_number", regNumber);
                params.put("email", email);
                params.put("gender", gender);
                params.put("programme", programme);
                params.put("study_mode", studyMode);
                params.put("notifications", notificationsOn ? "1" : "0");

                String response = ApiClient.post("register.php", params);
                JSONObject json = new JSONObject(response);
                apiSaved = json.optBoolean("success", false);
            } catch (Exception ignored) {
                // Ignore API failure; local database save is primary
            }

            final boolean success = localSaved;
            final String message;
            if (localSaved && apiSaved) {
                message = "Student registered successfully! (Saved locally & synced)";
            } else if (localSaved) {
                message = "Student registered successfully in local database!";
            } else {
                message = "Failed to save registration to database.";
            }

            mainHandler.post(() -> {
                if (isDestroyed()) return;
                btnSubmit.setEnabled(true);
                Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show();
                if (success) {
                    clearForm();
                }
            });
        });
    }

    private void clearForm() {
        etStudentName.setText("");
        etRegNumber.setText("");
        etEmail.setText("");
        etStudentName.setError(null);
        etRegNumber.setError(null);
        etEmail.setError(null);
        rgGender.clearCheck();
        rgStudyMode.clearCheck();
        spProgramme.setSelection(0);
        swNotifications.setChecked(false);
        etStudentName.requestFocus();
    }
}