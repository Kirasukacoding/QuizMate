package com.example.quizmate;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;

import java.util.List;

/**
 * Dashboard screen where students select or manage subjects, inspect stats and recent scores,
 * change their local password, start a quiz, or manage the local question bank.
 */
public class HomeActivity extends AppCompatActivity {

    public static final String EXTRA_SUBJECT_ID = "subject_id";

    private Spinner spinnerSubject;
    private TextView tvQuestionCount;
    private TextView tvLastScore;
    private TextView tvBestScore;
    private TextView tvClearHistory;
    private TextView tvNoHistory;
    private LinearLayout containerRecentScores;
    private DatabaseHelper db;
    private String selectedSubject;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);
        UiHelper.setupEdgeToEdgeWithHeader(this, R.id.main, R.id.homeHeader);

        db = new DatabaseHelper(this);
        spinnerSubject = findViewById(R.id.spinnerSubject);
        tvQuestionCount = findViewById(R.id.tvQuestionCount);
        tvLastScore = findViewById(R.id.tvLastScore);
        tvBestScore = findViewById(R.id.tvBestScore);
        tvClearHistory = findViewById(R.id.tvClearHistory);
        tvNoHistory = findViewById(R.id.tvNoHistory);
        containerRecentScores = findViewById(R.id.containerRecentScores);

        MaterialButton btnStartQuiz = findViewById(R.id.btnStartQuiz);
        MaterialButton btnManageQuestions = findViewById(R.id.btnManageQuestions);
        MaterialButton btnManageSubjects = findViewById(R.id.btnManageSubjects);
        MaterialButton btnAddSubjectQuick = findViewById(R.id.btnAddSubjectQuick);
        MaterialButton btnChangePin = findViewById(R.id.btnChangePin);
        MaterialButton btnLogout = findViewById(R.id.btnLogout);
        TextView tvHomeGreeting = findViewById(R.id.tvHomeGreeting);
        TextView tvHomeSubtitle = findViewById(R.id.tvHomeSubtitle);

        SharedPreferences prefs = getSharedPreferences(LoginActivity.PREFS_NAME, MODE_PRIVATE);
        String fullName = prefs.getString(LoginActivity.KEY_CURRENT_FULL_NAME, null);
        if (fullName != null && !fullName.trim().isEmpty()) {
            tvHomeGreeting.setText("Hi, " + fullName);
        }
        String studyGoal = prefs.getString(LoginActivity.KEY_STUDY_GOAL, null);
        if (studyGoal != null && !studyGoal.trim().isEmpty()) {
            tvHomeSubtitle.setText("Goal: " + studyGoal + " • Choose a subject to practice");
        }

        loadSubjectsIntoSpinner(prefs.getString(LoginActivity.KEY_PREFERRED_SUBJECT, null));

        spinnerSubject.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (!spinnerSubject.isEnabled()) {
                    return;
                }
                selectedSubject = parent.getItemAtPosition(position).toString();
                refreshSubjectStats();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        btnStartQuiz.setOnClickListener(v -> {
            if (selectedSubject == null || selectedSubject.isEmpty()) {
                Toast.makeText(this, "Please add a subject first!", Toast.LENGTH_SHORT).show();
                return;
            }
            int count = db.getQuestionCountBySubject(selectedSubject);
            if (count == 0) {
                Toast.makeText(this,
                        "No questions in this subject yet. Add a question first!",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            Intent intent = new Intent(this, QuizActivity.class);
            intent.putExtra(EXTRA_SUBJECT_ID, selectedSubject);
            startActivity(intent);
        });

        btnManageQuestions.setOnClickListener(v -> {
            Intent intent = new Intent(this, ManageQuestionsActivity.class);
            intent.putExtra(EXTRA_SUBJECT_ID, selectedSubject);
            startActivity(intent);
        });

        btnManageSubjects.setOnClickListener(v ->
                startActivity(new Intent(this, ManageSubjectsActivity.class)));

        btnAddSubjectQuick.setOnClickListener(v -> showQuickAddSubjectDialog());

        btnChangePin.setOnClickListener(v -> showChangePinDialog());

        tvClearHistory.setOnClickListener(v -> confirmClearHistory());

        btnLogout.setOnClickListener(v -> {
            prefs.edit()
                    .putBoolean(LoginActivity.KEY_REMEMBER_ME, false)
                    .remove(LoginActivity.KEY_CURRENT_USERNAME)
                    .remove(LoginActivity.KEY_CURRENT_FULL_NAME)
                    .remove(LoginActivity.KEY_PREFERRED_SUBJECT)
                    .remove(LoginActivity.KEY_STUDY_GOAL)
                    .apply();
            Intent intent = new Intent(this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadSubjectsIntoSpinner(selectedSubject);
        refreshSubjectStats();
    }

    private void loadSubjectsIntoSpinner(String preferredSelection) {
        List<String> subjectNames = db.getAllSubjectNames();
        if (subjectNames.isEmpty()) {
            ArrayAdapter<String> emptyAdapter = new ArrayAdapter<>(
                    this,
                    android.R.layout.simple_spinner_item,
                    java.util.Collections.singletonList("No subjects yet — tap + Add Subject")
            );
            emptyAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spinnerSubject.setEnabled(false);
            spinnerSubject.setAdapter(emptyAdapter);
            selectedSubject = null;
            return;
        }

        spinnerSubject.setEnabled(true);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                subjectNames
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerSubject.setAdapter(adapter);

        if (preferredSelection != null) {
            int pos = adapter.getPosition(preferredSelection);
            if (pos >= 0) {
                spinnerSubject.setSelection(pos);
            }
        }
        selectedSubject = spinnerSubject.getSelectedItem() != null
                ? spinnerSubject.getSelectedItem().toString()
                : null;
    }

    private void showQuickAddSubjectDialog() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        layout.setPadding(pad, pad / 2, pad, 0);

        final EditText etSubjectName = new EditText(this);
        etSubjectName.setHint("e.g., Operating Systems");
        etSubjectName.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        layout.addView(etSubjectName);

        new AlertDialog.Builder(this)
                .setTitle("Add New Subject")
                .setMessage("Enter a new course subject name.")
                .setView(layout)
                .setPositiveButton("Add", (dialog, which) -> {
                    String name = etSubjectName.getText().toString().trim();
                    if (name.isEmpty()) {
                        Toast.makeText(this, "Subject name cannot be empty", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (db.isSubjectNameTaken(name, -1)) {
                        Toast.makeText(this, "Subject already exists", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    long rowId = db.addSubject(name);
                    if (rowId != -1) {
                        selectedSubject = name;
                        loadSubjectsIntoSpinner(name);
                        refreshSubjectStats();
                        Toast.makeText(this, "Subject added!", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNeutralButton("Manage All", (d, w) ->
                        startActivity(new Intent(this, ManageSubjectsActivity.class)))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void refreshSubjectStats() {
        if (selectedSubject == null) {
            tvQuestionCount.setText("0");
            tvLastScore.setText("—");
            tvBestScore.setText("—");
            containerRecentScores.removeAllViews();
            tvClearHistory.setVisibility(View.GONE);
            tvNoHistory.setVisibility(View.VISIBLE);
            tvNoHistory.setText("No subjects yet. Tap '+ Add Subject' above to create your first subject!");
            return;
        }
        tvNoHistory.setText("No quiz attempts recorded for this subject yet. Tap Start Quiz to test your knowledge!");
        int count = db.getQuestionCountBySubject(selectedSubject);
        tvQuestionCount.setText(String.valueOf(count));

        String currentUser = SessionManager.getCurrentUsername(this);
        SharedPreferences prefs = getSharedPreferences(LoginActivity.PREFS_NAME, MODE_PRIVATE);
        String prefScore = prefs.getString(scorePrefKeyForUser(currentUser, selectedSubject), null);
        String dbScore = db.getLastScoreBySubject(selectedSubject);
        String displayScore = dbScore != null ? dbScore : prefScore;
        tvLastScore.setText(displayScore != null ? displayScore : "—");

        String bestScore = db.getBestScoreBySubject(selectedSubject);
        tvBestScore.setText(bestScore != null ? bestScore : "—");

        renderRecentScores();
    }

    private void renderRecentScores() {
        containerRecentScores.removeAllViews();
        List<ScoreRecord> records = db.getRecentScoresBySubject(selectedSubject, 4);
        if (records.isEmpty()) {
            tvNoHistory.setVisibility(View.VISIBLE);
            tvClearHistory.setVisibility(View.GONE);
            return;
        }

        tvNoHistory.setVisibility(View.GONE);
        tvClearHistory.setVisibility(View.VISIBLE);

        for (int i = 0; i < records.size(); i++) {
            ScoreRecord record = records.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, 12, 0, 12);

            TextView tvDate = new TextView(this);
            tvDate.setLayoutParams(new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            tvDate.setText(record.getDate());
            tvDate.setTextSize(13f);
            tvDate.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));

            TextView tvScore = new TextView(this);
            tvScore.setText(record.getFormattedRatio() + " (" + record.getPercent() + "%)");
            tvScore.setTextSize(13f);
            tvScore.setTypeface(null, android.graphics.Typeface.BOLD);
            int colorRes = record.getPercent() >= 80 ? R.color.success
                    : (record.getPercent() >= 50 ? R.color.primary : R.color.error);
            tvScore.setTextColor(ContextCompat.getColor(this, colorRes));

            row.addView(tvDate);
            row.addView(tvScore);
            containerRecentScores.addView(row);

            if (i < records.size() - 1) {
                View divider = new View(this);
                divider.setLayoutParams(new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 1));
                divider.setBackgroundColor(ContextCompat.getColor(this, R.color.border_subtle));
                containerRecentScores.addView(divider);
            }
        }
    }

    private void confirmClearHistory() {
        new AlertDialog.Builder(this)
                .setTitle("Clear Quiz History")
                .setMessage("Remove all saved quiz attempts for " + selectedSubject + "?")
                .setPositiveButton("Clear", (dialog, which) -> {
                    db.clearScoresBySubject(selectedSubject);
                    String currentUser = SessionManager.getCurrentUsername(this);
                    getSharedPreferences(LoginActivity.PREFS_NAME, MODE_PRIVATE)
                            .edit()
                            .remove(scorePrefKeyForUser(currentUser, selectedSubject))
                            .apply();
                    refreshSubjectStats();
                    Toast.makeText(this, "History cleared", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showChangePinDialog() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        layout.setPadding(pad, pad / 2, pad, 0);

        final EditText etNewPin = new EditText(this);
        etNewPin.setHint("New password / PIN");
        etNewPin.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        layout.addView(etNewPin);

        new AlertDialog.Builder(this)
                .setTitle("Change Account Password")
                .setMessage("Update the password for your QuizMate account.")
                .setView(layout)
                .setPositiveButton("Save", (dialog, which) -> {
                    String newPin = etNewPin.getText().toString().trim();
                    if (newPin.length() < 4) {
                        Toast.makeText(this, "Password must be at least 4 characters", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String currentUsername = getSharedPreferences(LoginActivity.PREFS_NAME, MODE_PRIVATE)
                            .getString(LoginActivity.KEY_CURRENT_USERNAME, "student");
                    int updated = db.updateUserPassword(currentUsername, newPin);
                    Toast.makeText(this,
                            updated > 0 ? "Password updated!" : "Failed to update password",
                            Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    public static String scorePrefKey(String subject) {
        return "score_" + subject.toLowerCase().replaceAll("[^a-z0-9]+", "_");
    }

    public static String scorePrefKeyForUser(String username, String subject) {
        String safeUser = username == null ? SessionManager.DEMO_USERNAME
                : username.toLowerCase().replaceAll("[^a-z0-9]+", "_");
        return "score_" + safeUser + "_" + subject.toLowerCase().replaceAll("[^a-z0-9]+", "_");
    }
}
