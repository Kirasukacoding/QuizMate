package com.example.quizmate;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Displays the question bank filtered by subject and search keyword,
 * and navigates to Add/Edit forms.
 */
public class ManageQuestionsActivity extends AppCompatActivity {

    public static final String EXTRA_QUESTION_ID = "question_id";

    private DatabaseHelper db;
    private Spinner spinnerSubject;
    private TextInputEditText etSearch;
    private RecyclerView rvQuestions;
    private TextView tvEmptyState;
    private TextView tvManageCount;
    private QuestionAdapter adapter;
    private String currentSubject;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_questions);
        UiHelper.setupEdgeToEdgeWithHeader(this, R.id.main, R.id.manageHeader);

        db = new DatabaseHelper(this);
        spinnerSubject = findViewById(R.id.spinnerManageSubject);
        etSearch = findViewById(R.id.etSearchQuestions);
        rvQuestions = findViewById(R.id.rvQuestions);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        tvManageCount = findViewById(R.id.tvManageCount);
        MaterialButton btnBack = findViewById(R.id.btnBack);
        MaterialButton btnAddQuestion = findViewById(R.id.btnAddQuestion);

        refreshSubjectSpinner(getIntent().getStringExtra(HomeActivity.EXTRA_SUBJECT_ID));

        rvQuestions.setLayoutManager(new LinearLayoutManager(this));
        adapter = new QuestionAdapter(new ArrayList<>(), question -> {
            Intent intent = new Intent(this, EditQuestionActivity.class);
            intent.putExtra(EXTRA_QUESTION_ID, question.getId());
            startActivity(intent);
        });
        rvQuestions.setAdapter(adapter);

        spinnerSubject.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (!spinnerSubject.isEnabled()) {
                    return;
                }
                currentSubject = parent.getItemAtPosition(position).toString();
                loadQuestions();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                loadQuestions();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        btnBack.setOnClickListener(v -> finish());

        btnAddQuestion.setOnClickListener(v -> {
            if (currentSubject == null || currentSubject.isEmpty()) {
                Toast.makeText(this, "Please create a subject first!", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(this, ManageSubjectsActivity.class));
                return;
            }
            Intent intent = new Intent(this, AddQuestionActivity.class);
            intent.putExtra(HomeActivity.EXTRA_SUBJECT_ID, currentSubject);
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshSubjectSpinner(currentSubject);
        loadQuestions();
    }

    private void refreshSubjectSpinner(String preferredSubject) {
        List<String> subjects = db.getAllSubjectNames();
        if (subjects.isEmpty()) {
            ArrayAdapter<String> emptyAdapter = new ArrayAdapter<>(
                    this,
                    android.R.layout.simple_spinner_item,
                    Collections.singletonList("No subjects yet — add a subject first")
            );
            emptyAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spinnerSubject.setEnabled(false);
            spinnerSubject.setAdapter(emptyAdapter);
            currentSubject = "";
            return;
        }

        spinnerSubject.setEnabled(true);
        QuestionFormHelper.setupSubjectSpinner(this, spinnerSubject, preferredSubject);
        currentSubject = spinnerSubject.getSelectedItem() != null
                ? spinnerSubject.getSelectedItem().toString()
                : "";
    }

    private void loadQuestions() {
        if (currentSubject == null || currentSubject.isEmpty()) {
            adapter.updateList(new ArrayList<>());
            tvManageCount.setText("0 questions");
            tvEmptyState.setText("No subjects yet.\nTap '+ Add Question' or open Subjects to create your first subject.");
            tvEmptyState.setVisibility(View.VISIBLE);
            rvQuestions.setVisibility(View.GONE);
            return;
        }

        String query = etSearch.getText() != null ? etSearch.getText().toString() : "";
        List<Question> questions = db.searchQuestionsBySubject(currentSubject, query);
        adapter.updateList(questions);

        int count = questions.size();
        tvManageCount.setText(count + (count == 1 ? " question" : " questions"));

        if (questions.isEmpty()) {
            tvEmptyState.setText(query.trim().isEmpty()
                    ? getString(R.string.empty_questions)
                    : "No matching questions found for \"" + query.trim() + "\"");
            tvEmptyState.setVisibility(View.VISIBLE);
            rvQuestions.setVisibility(View.GONE);
        } else {
            tvEmptyState.setVisibility(View.GONE);
            rvQuestions.setVisibility(View.VISIBLE);
        }
    }
}
