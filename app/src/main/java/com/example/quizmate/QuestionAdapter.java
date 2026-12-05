package com.example.quizmate;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/**
 * RecyclerView adapter displaying saved questions in ManageQuestionsActivity.
 */
public class QuestionAdapter extends RecyclerView.Adapter<QuestionAdapter.QuestionViewHolder> {

    public interface OnQuestionClickListener {
        void onQuestionClick(Question question);
    }

    private List<Question> questionList;
    private final OnQuestionClickListener listener;

    public QuestionAdapter(List<Question> questionList, OnQuestionClickListener listener) {
        this.questionList = questionList;
        this.listener = listener;
    }

    public void updateList(List<Question> newList) {
        this.questionList = newList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public QuestionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_question, parent, false);
        return new QuestionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull QuestionViewHolder holder, int position) {
        Question q = questionList.get(position);
        holder.tvSubject.setText(q.getSubject());
        holder.tvCorrectBadge.setText("Ans: " + q.getCorrectAnswer());
        holder.tvQuestionText.setText(q.getQuestionText());
        String preview = "A. " + q.getOptionA() + "   B. " + q.getOptionB()
                + "\nC. " + q.getOptionC() + "   D. " + q.getOptionD();
        holder.tvOptionsPreview.setText(preview);

        holder.itemView.setOnClickListener(v -> listener.onQuestionClick(q));
    }

    @Override
    public int getItemCount() {
        return questionList == null ? 0 : questionList.size();
    }

    static class QuestionViewHolder extends RecyclerView.ViewHolder {
        final TextView tvSubject;
        final TextView tvCorrectBadge;
        final TextView tvQuestionText;
        final TextView tvOptionsPreview;

        QuestionViewHolder(@NonNull View itemView) {
            super(itemView);
            tvSubject = itemView.findViewById(R.id.tvQuestionSubject);
            tvCorrectBadge = itemView.findViewById(R.id.tvCorrectAnswerBadge);
            tvQuestionText = itemView.findViewById(R.id.tvQuestionText);
            tvOptionsPreview = itemView.findViewById(R.id.tvQuestionOptionsPreview);
        }
    }
}
