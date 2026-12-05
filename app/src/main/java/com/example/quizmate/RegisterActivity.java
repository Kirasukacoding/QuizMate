package com.example.quizmate;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.Locale;

/**
 * Local student registration form implementing all 5 required form components:
 * Text Input, Password Input, Selection (Study Goal), CheckBox (Terms & Conditions), and Button.
 */
public class RegisterActivity extends AppCompatActivity {

    public static final String EXTRA_REGISTERED_USERNAME = "registered_username";

    private DatabaseHelper db;
    private TextInputEditText etFullName;
    private TextInputEditText etRegUsername;
    private Spinner spinnerStudyGoal;
    private TextInputEditText etRegPassword;
    private TextInputEditText etConfirmPassword;
    private CheckBox cbAgreeTerms;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        UiHelper.setupEdgeToEdgeWithHeader(this, R.id.main, R.id.registerHeader);

        db = new DatabaseHelper(this);
        etFullName = findViewById(R.id.etFullName);
        etRegUsername = findViewById(R.id.etRegUsername);
        spinnerStudyGoal = findViewById(R.id.spinnerStudyGoal);
        etRegPassword = findViewById(R.id.etRegPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        cbAgreeTerms = findViewById(R.id.cbAgreeTerms);

        TextView tvViewTerms = findViewById(R.id.tvViewTerms);
        MaterialButton btnRegister = findViewById(R.id.btnRegister);
        MaterialButton btnBackToLogin = findViewById(R.id.btnBackToLogin);
        MaterialButton btnLoginLink = findViewById(R.id.btnLoginLink);

        ArrayAdapter<CharSequence> goalAdapter = ArrayAdapter.createFromResource(
                this,
                R.array.study_goals_array,
                android.R.layout.simple_spinner_item
        );
        goalAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerStudyGoal.setAdapter(goalAdapter);

        tvViewTerms.setOnClickListener(v -> showTermsDialog());
        btnBackToLogin.setOnClickListener(v -> finish());
        btnLoginLink.setOnClickListener(v -> finish());
        btnRegister.setOnClickListener(v -> attemptRegister());
    }

    private void showTermsDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Terms & Conditions")
                .setMessage("1. Your QuizMate account, subjects, questions, and scores are stored locally on this device.\n\n"
                        + "2. You are responsible for remembering your local password.\n\n"
                        + "3. QuizMate is intended for personal study and honest exam preparation.")
                .setPositiveButton("I Agree", (d, w) -> cbAgreeTerms.setChecked(true))
                .setNegativeButton("Close", null)
                .show();
    }

    private void attemptRegister() {
        String fullName = textOf(etFullName);
        String username = textOf(etRegUsername).toLowerCase(Locale.ROOT);
        String studyGoal = spinnerStudyGoal.getSelectedItem() != null
                ? spinnerStudyGoal.getSelectedItem().toString()
                : "";
        String password = textOf(etRegPassword);
        String confirmPassword = textOf(etConfirmPassword);

        if (fullName.isEmpty()) {
            etFullName.setError("Full name is required");
            etFullName.requestFocus();
            return;
        }
        if (username.length() < 3 || username.contains(" ")) {
            etRegUsername.setError("Username must be at least 3 characters with no spaces");
            etRegUsername.requestFocus();
            return;
        }
        if (db.isUsernameTaken(username)) {
            etRegUsername.setError("Username is already registered");
            etRegUsername.requestFocus();
            return;
        }
        if (password.length() < 4) {
            etRegPassword.setError("Password must be at least 4 characters");
            etRegPassword.requestFocus();
            return;
        }
        if (!password.equals(confirmPassword)) {
            etConfirmPassword.setError("Passwords do not match");
            etConfirmPassword.requestFocus();
            return;
        }
        if (!cbAgreeTerms.isChecked()) {
            Toast.makeText(this, R.string.msg_agree_terms_required, Toast.LENGTH_SHORT).show();
            return;
        }

        long id = db.registerUser(fullName, username, password, studyGoal);
        if (id != -1) {
            Toast.makeText(this, "Account created! Please sign in.", Toast.LENGTH_SHORT).show();
            Intent data = new Intent();
            data.putExtra(EXTRA_REGISTERED_USERNAME, username);
            setResult(RESULT_OK, data);
            finish();
        } else {
            Toast.makeText(this, "Registration failed. Please try again.", Toast.LENGTH_SHORT).show();
        }
    }

    private static String textOf(TextInputEditText editText) {
        return editText.getText() != null ? editText.getText().toString().trim() : "";
    }
}
