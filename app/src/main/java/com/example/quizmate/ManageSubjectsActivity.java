package com.example.quizmate;

import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

/**
 * Subject management menu allowing users to add, rename (edit), and delete course subjects.
 */
public class ManageSubjectsActivity extends AppCompatActivity {

    private DatabaseHelper db;
    private SubjectAdapter adapter;
    private RecyclerView rvSubjects;
    private TextView tvEmptySubjects;
    private TextView tvSubjectsCount;
    private List<Subject> currentSubjects = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_subjects);
        UiHelper.setupEdgeToEdgeWithHeader(this, R.id.main, R.id.subjectsHeader);

        db = new DatabaseHelper(this);
        tvSubjectsCount = findViewById(R.id.tvSubjectsCount);
        rvSubjects = findViewById(R.id.rvSubjects);
        tvEmptySubjects = findViewById(R.id.tvEmptySubjects);
        MaterialButton btnBack = findViewById(R.id.btnBack);
        MaterialButton btnAddSubject = findViewById(R.id.btnAddSubject);

        rvSubjects.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SubjectAdapter(new ArrayList<>(), new SubjectAdapter.SubjectActionListener() {
            @Override
            public void onEditSubject(Subject subject) {
                showSubjectDialog(subject);
            }

            @Override
            public void onDeleteSubject(Subject subject) {
                confirmDeleteSubject(subject);
            }
        });
        rvSubjects.setAdapter(adapter);

        btnBack.setOnClickListener(v -> finish());
        btnAddSubject.setOnClickListener(v -> showSubjectDialog(null));

        loadSubjects();
    }

    private void loadSubjects() {
        currentSubjects = db.getAllSubjects();
        adapter.updateList(currentSubjects);
        int count = currentSubjects.size();
        tvSubjectsCount.setText(count + (count == 1 ? " subject" : " subjects"));

        if (currentSubjects.isEmpty()) {
            tvEmptySubjects.setVisibility(View.VISIBLE);
            rvSubjects.setVisibility(View.GONE);
        } else {
            tvEmptySubjects.setVisibility(View.GONE);
            rvSubjects.setVisibility(View.VISIBLE);
        }
    }

    private void showSubjectDialog(Subject existing) {
        boolean isEdit = existing != null;
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        layout.setPadding(pad, pad / 2, pad, 0);

        final EditText etName = new EditText(this);
        etName.setHint("e.g., Operating Systems");
        etName.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        if (isEdit) {
            etName.setText(existing.getName());
            etName.setSelection(existing.getName().length());
        }
        layout.addView(etName);

        new AlertDialog.Builder(this)
                .setTitle(isEdit ? "Edit Subject" : "Add New Subject")
                .setMessage(isEdit
                        ? "Rename this subject (existing questions & scores stay linked)."
                        : "Enter the name of the new course subject.")
                .setView(layout)
                .setPositiveButton(isEdit ? "Update" : "Add", (dialog, which) -> {
                    String name = etName.getText().toString().trim();
                    if (name.isEmpty()) {
                        Toast.makeText(this, "Subject name cannot be empty", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (db.isSubjectNameTaken(name, isEdit ? existing.getId() : -1)) {
                        Toast.makeText(this, "Subject already exists", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (isEdit) {
                        int rows = db.updateSubject(existing.getId(), existing.getName(), name);
                        Toast.makeText(this,
                                rows > 0 ? "Subject updated!" : "Failed to update subject",
                                Toast.LENGTH_SHORT).show();
                    } else {
                        long rowId = db.addSubject(name);
                        Toast.makeText(this,
                                rowId != -1 ? "Subject added!" : "Failed to add subject",
                                Toast.LENGTH_SHORT).show();
                    }
                    loadSubjects();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void confirmDeleteSubject(Subject subject) {
        String message = subject.getQuestionCount() > 0
                ? "Delete \"" + subject.getName() + "\" and its " + subject.getQuestionCount() + " question(s)?"
                : "Delete \"" + subject.getName() + "\"?";

        new AlertDialog.Builder(this)
                .setTitle("Delete Subject")
                .setMessage(message)
                .setPositiveButton("Delete", (dialog, which) -> {
                    db.deleteSubject(subject.getId(), subject.getName());
                    Toast.makeText(this, "Subject deleted", Toast.LENGTH_SHORT).show();
                    loadSubjects();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
