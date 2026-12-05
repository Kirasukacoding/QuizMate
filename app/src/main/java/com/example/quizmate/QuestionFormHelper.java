package com.example.quizmate;

import android.content.Context;
import android.widget.ArrayAdapter;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Toast;

import com.google.android.material.textfield.TextInputEditText;

import java.util.List;

/**
 * Shared form binding and validation helpers for AddQuestionActivity and EditQuestionActivity.
 */
final class QuestionFormHelper {

    private QuestionFormHelper() {
    }

    static ArrayAdapter<String> setupSubjectSpinner(Context context, Spinner spinner, String selectedSubject) {
        DatabaseHelper db = new DatabaseHelper(context);
        List<String> subjects = db.getAllSubjectNames();
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                context,
                android.R.layout.simple_spinner_item,
                subjects
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        if (selectedSubject != null) {
            int pos = adapter.getPosition(selectedSubject);
            if (pos >= 0) {
                spinner.setSelection(pos);
            }
        }
        return adapter;
    }

    static String getTextTrimmed(TextInputEditText editText) {
        return editText.getText() != null ? editText.getText().toString().trim() : "";
    }

    static String getSelectedCorrectAnswer(RadioGroup rgCorrect) {
        int checkedId = rgCorrect.getCheckedRadioButtonId();
        if (checkedId == R.id.rbCorrectA) return "A";
        if (checkedId == R.id.rbCorrectB) return "B";
        if (checkedId == R.id.rbCorrectC) return "C";
        if (checkedId == R.id.rbCorrectD) return "D";
        return null;
    }

    static void setSelectedCorrectAnswer(RadioGroup rgCorrect, String answer) {
        if ("A".equals(answer)) {
            rgCorrect.check(R.id.rbCorrectA);
        } else if ("B".equals(answer)) {
            rgCorrect.check(R.id.rbCorrectB);
        } else if ("C".equals(answer)) {
            rgCorrect.check(R.id.rbCorrectC);
        } else if ("D".equals(answer)) {
            rgCorrect.check(R.id.rbCorrectD);
        }
    }

    static Question buildValidatedQuestion(
            Context context,
            int id,
            Spinner spinnerSubject,
            TextInputEditText etQuestion,
            TextInputEditText etOptionA,
            TextInputEditText etOptionB,
            TextInputEditText etOptionC,
            TextInputEditText etOptionD,
            RadioGroup rgCorrect
    ) {
        if (spinnerSubject.getSelectedItem() == null) {
            Toast.makeText(context, "Please create a subject first", Toast.LENGTH_SHORT).show();
            return null;
        }
        String subject = spinnerSubject.getSelectedItem().toString();
        String questionText = getTextTrimmed(etQuestion);
        String optionA = getTextTrimmed(etOptionA);
        String optionB = getTextTrimmed(etOptionB);
        String optionC = getTextTrimmed(etOptionC);
        String optionD = getTextTrimmed(etOptionD);
        String correctAnswer = getSelectedCorrectAnswer(rgCorrect);

        if (questionText.isEmpty()) {
            etQuestion.setError("Question text is required");
            return null;
        }
        if (optionA.isEmpty()) {
            etOptionA.setError("Option A is required");
            return null;
        }
        if (optionB.isEmpty()) {
            etOptionB.setError("Option B is required");
            return null;
        }
        if (optionC.isEmpty()) {
            etOptionC.setError("Option C is required");
            return null;
        }
        if (optionD.isEmpty()) {
            etOptionD.setError("Option D is required");
            return null;
        }
        if (correctAnswer == null) {
            Toast.makeText(context, "Please select the correct answer (A-D)", Toast.LENGTH_SHORT).show();
            return null;
        }

        return new Question(id, subject, questionText, optionA, optionB, optionC, optionD, correctAnswer);
    }
}
