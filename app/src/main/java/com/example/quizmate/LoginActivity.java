package com.example.quizmate;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.CheckBox;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

/**
 * Local authentication screen backed by SQLite (`users`) and SharedPreferences session state.
 */
public class LoginActivity extends AppCompatActivity {

    public static final String PREFS_NAME = "app";
    public static final String KEY_REMEMBER_ME = "remember_me";
    public static final String KEY_CURRENT_USERNAME = "current_username";
    public static final String KEY_CURRENT_FULL_NAME = "current_full_name";
    public static final String KEY_PREFERRED_SUBJECT = "preferred_subject";
    public static final String KEY_STUDY_GOAL = "study_goal";

    private DatabaseHelper db;
    private TextInputEditText etUsername;
    private TextInputEditText etPassword;
    private CheckBox cbRememberMe;

    private final ActivityResultLauncher<Intent> registerLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    String registeredUsername = result.getData().getStringExtra(RegisterActivity.EXTRA_REGISTERED_USERNAME);
                    if (registeredUsername != null) {
                        etUsername.setText(registeredUsername);
                        etPassword.setText("");
                        etPassword.requestFocus();
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        if (prefs.getBoolean(KEY_REMEMBER_ME, false)
                && prefs.getString(KEY_CURRENT_USERNAME, null) != null) {
            navigateToHome();
            return;
        }

        setContentView(R.layout.activity_login);
        UiHelper.setupEdgeToEdgeWithHeader(this, R.id.main, R.id.loginHeader);

        db = new DatabaseHelper(this);
        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        cbRememberMe = findViewById(R.id.cbRememberMe);
        MaterialButton btnLogin = findViewById(R.id.btnLogin);
        MaterialButton btnGoToRegister = findViewById(R.id.btnGoToRegister);

        btnLogin.setOnClickListener(v -> attemptLogin(prefs));
        btnGoToRegister.setOnClickListener(v -> {
            Intent intent = new Intent(this, RegisterActivity.class);
            registerLauncher.launch(intent);
        });
    }

    private void attemptLogin(SharedPreferences prefs) {
        String username = etUsername.getText() != null
                ? etUsername.getText().toString().trim()
                : "";
        String password = etPassword.getText() != null
                ? etPassword.getText().toString().trim()
                : "";

        if (username.isEmpty()) {
            etUsername.setError(getString(R.string.msg_empty_username));
            etUsername.requestFocus();
            return;
        }
        if (password.isEmpty()) {
            etPassword.setError(getString(R.string.msg_empty_password));
            etPassword.requestFocus();
            return;
        }

        User user = db.authenticateUser(username, password);
        if (user != null) {
            prefs.edit()
                    .putBoolean(KEY_REMEMBER_ME, cbRememberMe.isChecked())
                    .putString(KEY_CURRENT_USERNAME, user.getUsername())
                    .putString(KEY_CURRENT_FULL_NAME, user.getFullName())
                    .putString(KEY_PREFERRED_SUBJECT, user.getPreferredSubject())
                    .putString(KEY_STUDY_GOAL, user.getStudyGoal())
                    .apply();
            navigateToHome();
        } else {
            Toast.makeText(this, R.string.msg_wrong_credentials, Toast.LENGTH_SHORT).show();
        }
    }

    private void navigateToHome() {
        startActivity(new Intent(this, HomeActivity.class));
        finish();
    }
}
