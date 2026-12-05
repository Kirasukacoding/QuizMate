package com.example.quizmate;

import android.os.Bundle;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

/**
 * Form activity to create and save a new question into SQLite.
 */
public class AddQuestionActivity extends AppCompatActivity {

    private DatabaseHelper db;
    private Spinner spinnerSubject;
    private TextInputEditText etQuestionText;
    private TextInputEditText etOptionA;
    private TextInputEditText etOptionB;
    private TextInputEditText etOptionC;
    private TextInputEditText etOptionD;
    private RadioGroup rgCorrectAnswer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_question);
        UiHelper.setupEdgeToEdgeWithHeader(this, R.id.main, R.id.addHeader);

        db = new DatabaseHelper(this);
        spinnerSubject = findViewById(R.id.spinnerSubject);
        etQuestionText = findViewById(R.id.etQuestionText);
        etOptionA = findViewById(R.id.etOptionA);
        etOptionB = findViewById(R.id.etOptionB);
        etOptionC = findViewById(R.id.etOptionC);
        etOptionD = findViewById(R.id.etOptionD);
        rgCorrectAnswer = findViewById(R.id.rgCorrectAnswer);

        MaterialButton btnBack = findViewById(R.id.btnBack);
        MaterialButton btnSave = findViewById(R.id.btnSaveQuestion);

        String preselectedSubject = getIntent().getStringExtra(HomeActivity.EXTRA_SUBJECT_ID);
        QuestionFormHelper.setupSubjectSpinner(this, spinnerSubject, preselectedSubject);

        btnBack.setOnClickListener(v -> finish());

        btnSave.setOnClickListener(v -> {
            Question question = QuestionFormHelper.buildValidatedQuestion(
                    this,
                    0,
                    spinnerSubject,
                    etQuestionText,
                    etOptionA,
                    etOptionB,
                    etOptionC,
                    etOptionD,
                    rgCorrectAnswer
            );
            if (question == null) {
                return;
            }
            long rowId = db.addQuestion(question);
            if (rowId != -1) {
                Toast.makeText(this, "Question saved!", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, "Failed to save question", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
