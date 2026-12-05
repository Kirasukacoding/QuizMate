package com.example.quizmate;

import android.os.Bundle;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

/**
 * Form activity to update or delete an existing question identified by question_id.
 */
public class EditQuestionActivity extends AppCompatActivity {

    private DatabaseHelper db;
    private int questionId;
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
        setContentView(R.layout.activity_edit_question);
        UiHelper.setupEdgeToEdgeWithHeader(this, R.id.main, R.id.editHeader);

        db = new DatabaseHelper(this);
        questionId = getIntent().getIntExtra(ManageQuestionsActivity.EXTRA_QUESTION_ID, -1);
        Question existing = db.getQuestionById(questionId);
        if (existing == null) {
            Toast.makeText(this, "Question not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        spinnerSubject = findViewById(R.id.spinnerSubject);
        etQuestionText = findViewById(R.id.etQuestionText);
        etOptionA = findViewById(R.id.etOptionA);
        etOptionB = findViewById(R.id.etOptionB);
        etOptionC = findViewById(R.id.etOptionC);
        etOptionD = findViewById(R.id.etOptionD);
        rgCorrectAnswer = findViewById(R.id.rgCorrectAnswer);

        MaterialButton btnBack = findViewById(R.id.btnBack);
        MaterialButton btnUpdate = findViewById(R.id.btnUpdateQuestion);
        MaterialButton btnDelete = findViewById(R.id.btnDeleteQuestion);

        QuestionFormHelper.setupSubjectSpinner(this, spinnerSubject, existing.getSubject());
        etQuestionText.setText(existing.getQuestionText());
        etOptionA.setText(existing.getOptionA());
        etOptionB.setText(existing.getOptionB());
        etOptionC.setText(existing.getOptionC());
        etOptionD.setText(existing.getOptionD());
        QuestionFormHelper.setSelectedCorrectAnswer(rgCorrectAnswer, existing.getCorrectAnswer());

        btnBack.setOnClickListener(v -> finish());

        btnUpdate.setOnClickListener(v -> {
            Question updated = QuestionFormHelper.buildValidatedQuestion(
                    this,
                    questionId,
                    spinnerSubject,
                    etQuestionText,
                    etOptionA,
                    etOptionB,
                    etOptionC,
                    etOptionD,
                    rgCorrectAnswer
            );
            if (updated == null) {
                return;
            }
            int rows = db.updateQuestion(updated);
            if (rows > 0) {
                Toast.makeText(this, "Question updated!", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, "Failed to update question", Toast.LENGTH_SHORT).show();
            }
        });

        btnDelete.setOnClickListener(v -> confirmDelete());
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle("Delete Question")
                .setMessage("Are you sure you want to delete this question?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    int rows = db.deleteQuestion(questionId);
                    if (rows > 0) {
                        Toast.makeText(this, "Question deleted", Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        Toast.makeText(this, "Failed to delete question", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
