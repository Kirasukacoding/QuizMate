package com.example.quizmate;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.progressindicator.CircularProgressIndicator;

import java.util.ArrayList;

/**
 * Displays final quiz score ring, breakdown stats, answer review, and Retry / Home actions.
 */
public class ResultActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_result);
        UiHelper.setupEdgeToEdge(this, R.id.main, true, false);

        int score = getIntent().getIntExtra(QuizActivity.EXTRA_SCORE, 0);
        int total = getIntent().getIntExtra(QuizActivity.EXTRA_TOTAL, 0);
        long elapsedSeconds = getIntent().getLongExtra(QuizActivity.EXTRA_ELAPSED_SECONDS, 0L);
        String subject = getIntent().getStringExtra(HomeActivity.EXTRA_SUBJECT_ID);
        if (subject == null) {
            java.util.List<String> subjects = new DatabaseHelper(this).getAllSubjectNames();
            subject = subjects.isEmpty() ? "" : subjects.get(0);
        }

        int wrong = Math.max(0, total - score);
        int percent = total > 0 ? Math.round((score * 100f) / total) : 0;

        TextView tvSubject = findViewById(R.id.tvResultSubject);
        TextView tvScoreRatio = findViewById(R.id.tvScoreRatio);
        TextView tvScorePercent = findViewById(R.id.tvScorePercent);
        TextView tvCorrectCount = findViewById(R.id.tvCorrectCount);
        TextView tvWrongCount = findViewById(R.id.tvWrongCount);
        TextView tvTimeTaken = findViewById(R.id.tvTimeTaken);
        TextView tvFeedback = findViewById(R.id.tvResultFeedback);
        CircularProgressIndicator progressRing = findViewById(R.id.progressScoreRing);
        MaterialButton btnRetry = findViewById(R.id.btnRetry);
        MaterialButton btnBackHome = findViewById(R.id.btnBackHome);

        tvSubject.setText(subject);
        tvScoreRatio.setText(score + " / " + total);
        tvScorePercent.setText(percent + "%");
        tvCorrectCount.setText(String.valueOf(score));
        tvWrongCount.setText(String.valueOf(wrong));
        tvTimeTaken.setText(QuizActivity.formatDuration(elapsedSeconds));

        int ringColorRes;
        if (percent >= 80) {
            ringColorRes = R.color.success;
            tvFeedback.setText("Excellent work! You have a strong grasp of this subject.");
        } else if (percent >= 50) {
            ringColorRes = R.color.warning;
            tvFeedback.setText("Good effort! Review a few more questions and try again.");
        } else {
            ringColorRes = R.color.error;
            tvFeedback.setText("Keep practicing! Every attempt helps strengthen your memory.");
        }
        progressRing.setIndicatorColor(ContextCompat.getColor(this, ringColorRes));
        progressRing.setProgress(percent);

        renderAnswerReview();

        final String selectedSubject = subject;
        btnRetry.setOnClickListener(v -> {
            Intent retryIntent = new Intent(this, QuizActivity.class);
            retryIntent.putExtra(HomeActivity.EXTRA_SUBJECT_ID, selectedSubject);
            startActivity(retryIntent);
            finish();
        });

        btnBackHome.setOnClickListener(v -> {
            Intent homeIntent = new Intent(this, HomeActivity.class);
            homeIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(homeIntent);
            finish();
        });
    }

    private void renderAnswerReview() {
        ArrayList<String> questions = getIntent().getStringArrayListExtra(QuizActivity.EXTRA_REVIEW_QUESTIONS);
        ArrayList<String> userAnswers = getIntent().getStringArrayListExtra(QuizActivity.EXTRA_REVIEW_USER_ANSWERS);
        ArrayList<String> correctAnswers = getIntent().getStringArrayListExtra(QuizActivity.EXTRA_REVIEW_CORRECT_ANSWERS);

        if (questions == null || userAnswers == null || correctAnswers == null || questions.isEmpty()) {
            return;
        }

        TextView tvReviewHeading = findViewById(R.id.tvReviewHeading);
        LinearLayout container = findViewById(R.id.containerAnswerReview);
        tvReviewHeading.setVisibility(View.VISIBLE);

        float density = getResources().getDisplayMetrics().density;
        int pad = Math.round(14 * density);
        int marginBottom = Math.round(10 * density);

        for (int i = 0; i < questions.size(); i++) {
            String qText = questions.get(i);
            String uAns = i < userAnswers.size() ? userAnswers.get(i) : "";
            String cAns = i < correctAnswers.size() ? correctAnswers.get(i) : "";
            boolean isCorrect = uAns.equals(cAns);

            MaterialCardView card = new MaterialCardView(this);
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            cardParams.bottomMargin = marginBottom;
            card.setLayoutParams(cardParams);
            card.setRadius(14 * density);
            card.setCardElevation(1 * density);
            card.setStrokeWidth(Math.round(1 * density));
            card.setStrokeColor(ContextCompat.getColor(this,
                    isCorrect ? R.color.success : R.color.border_subtle));
            card.setCardBackgroundColor(ContextCompat.getColor(this, R.color.surface_card));

            LinearLayout inner = new LinearLayout(this);
            inner.setOrientation(LinearLayout.VERTICAL);
            inner.setPadding(pad, pad, pad, pad);

            TextView tvTitle = new TextView(this);
            tvTitle.setText("Q" + (i + 1) + ". " + qText);
            tvTitle.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            tvTitle.setTextSize(14f);
            tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);

            TextView tvYour = new TextView(this);
            tvYour.setPadding(0, Math.round(6 * density), 0, 0);
            tvYour.setText((isCorrect ? "✓ Your answer: " : "✗ Your answer: ") + uAns);
            tvYour.setTextSize(13f);
            tvYour.setTextColor(ContextCompat.getColor(this,
                    isCorrect ? R.color.success : R.color.error));

            inner.addView(tvTitle);
            inner.addView(tvYour);

            if (!isCorrect) {
                TextView tvCorrect = new TextView(this);
                tvCorrect.setPadding(0, Math.round(3 * density), 0, 0);
                tvCorrect.setText("✓ Correct answer: " + cAns);
                tvCorrect.setTextSize(13f);
                tvCorrect.setTextColor(ContextCompat.getColor(this, R.color.success));
                inner.addView(tvCorrect);
            }

            card.addView(inner);
            container.addView(card);
        }
    }
}
