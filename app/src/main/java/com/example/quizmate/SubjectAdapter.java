package com.example.quizmate;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.List;

/**
 * RecyclerView adapter displaying subjects with Edit and Delete actions.
 */
public class SubjectAdapter extends RecyclerView.Adapter<SubjectAdapter.SubjectViewHolder> {

    public interface SubjectActionListener {
        void onEditSubject(Subject subject);

        void onDeleteSubject(Subject subject);
    }

    private List<Subject> subjects;
    private final SubjectActionListener listener;

    public SubjectAdapter(List<Subject> subjects, SubjectActionListener listener) {
        this.subjects = subjects;
        this.listener = listener;
    }

    public void updateList(List<Subject> updated) {
        this.subjects = updated;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public SubjectViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_subject, parent, false);
        return new SubjectViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SubjectViewHolder holder, int position) {
        Subject subject = subjects.get(position);
        holder.tvName.setText(subject.getName());
        int count = subject.getQuestionCount();
        holder.tvCount.setText(count + (count == 1 ? " question" : " questions"));

        holder.btnEdit.setOnClickListener(v -> listener.onEditSubject(subject));
        holder.btnDelete.setOnClickListener(v -> listener.onDeleteSubject(subject));
    }

    @Override
    public int getItemCount() {
        return subjects == null ? 0 : subjects.size();
    }

    static class SubjectViewHolder extends RecyclerView.ViewHolder {
        final TextView tvName;
        final TextView tvCount;
        final MaterialButton btnEdit;
        final MaterialButton btnDelete;

        SubjectViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvSubjectName);
            tvCount = itemView.findViewById(R.id.tvSubjectQuestionCount);
            btnEdit = itemView.findViewById(R.id.btnEditSubject);
            btnDelete = itemView.findViewById(R.id.btnDeleteSubject);
        }
    }
}
