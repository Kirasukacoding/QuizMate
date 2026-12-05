package com.example.quizmate;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.GridLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Interactive multiple-choice quiz runner supporting free question-number selection,
 * out-of-order answering, live timer, and answer review capture.
 */
public class QuizActivity extends AppCompatActivity {

    public static final String EXTRA_SCORE = "score";
    public static final String EXTRA_TOTAL = "total";
    public static final String EXTRA_ELAPSED_SECONDS = "elapsed_seconds";
    public static final String EXTRA_REVIEW_QUESTIONS = "review_questions";
    public static final String EXTRA_REVIEW_USER_ANSWERS = "review_user_answers";
    public static final String EXTRA_REVIEW_CORRECT_ANSWERS = "review_correct_answers";

    private List<Question> questionList;
    private String[] selectedAnswers;
    private final List<TextView> numberPills = new ArrayList<>();

    private int index = 0;
    private boolean suppressRadioChange = false;
    private String subject;
    private long startTimeMillis;

    private final Handler timerHandler = new Handler(Looper.getMainLooper());
    private Runnable timerRunnable;

    private TextView tvQuizTimer;
    private TextView tvQuizProgress;
    private TextView tvQuestionBadge;
    private TextView tvQuestionText;
    private ProgressBar progressQuiz;
    private HorizontalScrollView scrollQuestionNumbers;
    private LinearLayout containerQuestionNumbers;
    private RadioGroup rgOptions;
    private RadioButton rbOptionA;
    private RadioButton rbOptionB;
    private RadioButton rbOptionC;
    private RadioButton rbOptionD;
    private MaterialButton btnPrev;
    private MaterialButton btnNext;

    private DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quiz);
        UiHelper.setupEdgeToEdgeWithHeader(this, R.id.main, R.id.quizHeader);

        db = new DatabaseHelper(this);
        subject = getIntent().getStringExtra(HomeActivity.EXTRA_SUBJECT_ID);
        if (subject == null) {
            List<String> subjects = db.getAllSubjectNames();
            subject = subjects.isEmpty() ? "" : subjects.get(0);
        }

        questionList = db.getQuestionsBySubject(subject);
        if (questionList.isEmpty()) {
            Toast.makeText(this, "No questions available for " + subject, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        Collections.shuffle(questionList);
        selectedAnswers = new String[questionList.size()];

        TextView tvQuizSubject = findViewById(R.id.tvQuizSubject);
        tvQuizTimer = findViewById(R.id.tvQuizTimer);
        tvQuizProgress = findViewById(R.id.tvQuizProgress);
        tvQuestionBadge = findViewById(R.id.tvQuestionBadge);
        tvQuestionText = findViewById(R.id.tvQuestionText);
        progressQuiz = findViewById(R.id.progressQuiz);
        scrollQuestionNumbers = findViewById(R.id.scrollQuestionNumbers);
        containerQuestionNumbers = findViewById(R.id.containerQuestionNumbers);
        rgOptions = findViewById(R.id.rgOptions);
        rbOptionA = findViewById(R.id.rbOptionA);
        rbOptionB = findViewById(R.id.rbOptionB);
        rbOptionC = findViewById(R.id.rbOptionC);
        rbOptionD = findViewById(R.id.rbOptionD);
        btnPrev = findViewById(R.id.btnPrev);
        btnNext = findViewById(R.id.btnNext);
        MaterialButton btnChooseNumber = findViewById(R.id.btnChooseNumber);
        MaterialButton btnQuitQuiz = findViewById(R.id.btnQuitQuiz);

        tvQuizSubject.setText(subject);
        progressQuiz.setMax(questionList.size());

        buildQuestionNumberBar();

        rgOptions.setOnCheckedChangeListener((group, checkedId) -> {
            if (suppressRadioChange || checkedId == -1) {
                return;
            }
            selectedAnswers[index] = letterForRadioId(checkedId);
            refreshProgressAndNumberPills();
        });

        startTimeMillis = System.currentTimeMillis();
        startTimer();

        jumpToQuestion(0);

        btnQuitQuiz.setOnClickListener(v -> confirmQuit());
        btnChooseNumber.setOnClickListener(v -> showQuestionPickerDialog());
        btnPrev.setOnClickListener(v -> {
            if (index > 0) {
                jumpToQuestion(index - 1);
            }
        });
        btnNext.setOnClickListener(v -> handleNextOrSubmit());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                confirmQuit();
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (timerRunnable != null) {
            timerHandler.removeCallbacks(timerRunnable);
        }
    }

    private void startTimer() {
        timerRunnable = new Runnable() {
            @Override
            public void run() {
                long elapsedSeconds = (System.currentTimeMillis() - startTimeMillis) / 1000L;
                tvQuizTimer.setText(formatDuration(elapsedSeconds));
                timerHandler.postDelayed(this, 1000L);
            }
        };
        timerHandler.post(timerRunnable);
    }

    public static String formatDuration(long totalSeconds) {
        long minutes = totalSeconds / 60L;
        long seconds = totalSeconds % 60L;
        return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds);
    }

    private void buildQuestionNumberBar() {
        containerQuestionNumbers.removeAllViews();
        numberPills.clear();

        float density = getResources().getDisplayMetrics().density;
        int size = Math.round(38 * density);
        int marginEnd = Math.round(8 * density);

        for (int i = 0; i < questionList.size(); i++) {
            final int targetIndex = i;
            TextView pill = createNumberButton(i + 1, size);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(size, size);
            params.setMarginEnd(marginEnd);
            pill.setLayoutParams(params);
            pill.setContentDescription("Question number " + (i + 1));
            pill.setOnClickListener(v -> jumpToQuestion(targetIndex));
            containerQuestionNumbers.addView(pill);
            numberPills.add(pill);
        }
    }

    private TextView createNumberButton(int number, int sizePx) {
        TextView tv = new TextView(this);
        tv.setText(String.valueOf(number));
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(14f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setWidth(sizePx);
        tv.setHeight(sizePx);
        return tv;
    }

    private void styleNumberButton(TextView tv, int position) {
        float density = getResources().getDisplayMetrics().density;
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);

        if (position == index) {
            bg.setColor(ContextCompat.getColor(this, R.color.primary));
            tv.setTextColor(ContextCompat.getColor(this, R.color.white));
        } else if (selectedAnswers[position] != null) {
            bg.setColor(ContextCompat.getColor(this, R.color.success_light));
            bg.setStroke(Math.round(1.5f * density), ContextCompat.getColor(this, R.color.success));
            tv.setTextColor(ContextCompat.getColor(this, R.color.success));
        } else {
            bg.setColor(ContextCompat.getColor(this, R.color.surface_card));
            bg.setStroke(Math.round(1.2f * density), ContextCompat.getColor(this, R.color.border_subtle));
            tv.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        }
        tv.setBackground(bg);
    }

    private void jumpToQuestion(int targetIndex) {
        if (targetIndex < 0 || targetIndex >= questionList.size()) {
            return;
        }
        index = targetIndex;
        Question question = questionList.get(index);
        int currentNumber = index + 1;
        int total = questionList.size();

        tvQuestionBadge.setText("Question " + currentNumber + " of " + total);
        tvQuestionText.setText(question.getQuestionText());
        rbOptionA.setText("A. " + question.getOptionA());
        rbOptionB.setText("B. " + question.getOptionB());
        rbOptionC.setText("C. " + question.getOptionC());
        rbOptionD.setText("D. " + question.getOptionD());

        suppressRadioChange = true;
        String savedAnswer = selectedAnswers[index];
        if (savedAnswer == null) {
            rgOptions.clearCheck();
        } else {
            rgOptions.check(radioIdForLetter(savedAnswer));
        }
        suppressRadioChange = false;

        btnPrev.setEnabled(index > 0);
        btnPrev.setAlpha(index > 0 ? 1f : 0.45f);

        if (currentNumber == total) {
            btnNext.setText(R.string.btn_submit);
        } else {
            btnNext.setText(R.string.btn_next);
        }

        refreshProgressAndNumberPills();
        scrollCurrentPillIntoView();
    }

    private void scrollCurrentPillIntoView() {
        if (index < 0 || index >= numberPills.size()) {
            return;
        }
        View pill = numberPills.get(index);
        scrollQuestionNumbers.post(() -> {
            int targetX = Math.max(0, pill.getLeft() - scrollQuestionNumbers.getWidth() / 3);
            scrollQuestionNumbers.smoothScrollTo(targetX, 0);
        });
    }

    private void refreshProgressAndNumberPills() {
        int answeredCount = 0;
        for (int i = 0; i < selectedAnswers.length; i++) {
            if (selectedAnswers[i] != null) {
                answeredCount++;
            }
            if (i < numberPills.size()) {
                styleNumberButton(numberPills.get(i), i);
            }
        }
        tvQuizProgress.setText((index + 1) + " / " + questionList.size());
        progressQuiz.setProgress(answeredCount);
    }

    private void showQuestionPickerDialog() {
        float density = getResources().getDisplayMetrics().density;
        int pad = Math.round(16 * density);
        int cellSize = Math.round(46 * density);
        int cellMargin = Math.round(6 * density);

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(pad, pad / 2, pad, pad / 2);

        TextView legend = new TextView(this);
        legend.setText("Blue = Current  •  Green = Answered  •  Gray = Unanswered");
        legend.setTextSize(12f);
        legend.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        legend.setPadding(0, 0, 0, Math.round(12 * density));
        container.addView(legend);

        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(5);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Choose Question Number")
                .setView(container)
                .setNegativeButton("Close", null)
                .create();

        for (int i = 0; i < questionList.size(); i++) {
            final int targetIndex = i;
            TextView cell = createNumberButton(i + 1, cellSize);
            styleNumberButton(cell, i);
            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = cellSize;
            params.height = cellSize;
            params.setMargins(cellMargin, cellMargin, cellMargin, cellMargin);
            cell.setLayoutParams(params);
            cell.setOnClickListener(v -> {
                dialog.dismiss();
                jumpToQuestion(targetIndex);
            });
            grid.addView(cell);
        }

        container.addView(grid);
        dialog.show();
    }

    private void handleNextOrSubmit() {
        if (index < questionList.size() - 1) {
            jumpToQuestion(index + 1);
            return;
        }

        int firstUnanswered = findFirstUnansweredIndex();
        if (firstUnanswered != -1) {
            int unansweredCount = countUnanswered();
            new AlertDialog.Builder(this)
                    .setTitle("Unanswered Questions")
                    .setMessage("You still have " + unansweredCount + " unanswered question(s). Jump to #"
                            + (firstUnanswered + 1) + " or submit now?")
                    .setPositiveButton("Go to #" + (firstUnanswered + 1),
                            (d, w) -> jumpToQuestion(firstUnanswered))
                    .setNegativeButton("Submit Anyway", (d, w) -> finishQuiz())
                    .show();
            return;
        }

        finishQuiz();
    }

    private int findFirstUnansweredIndex() {
        for (int i = 0; i < selectedAnswers.length; i++) {
            if (selectedAnswers[i] == null) {
                return i;
            }
        }
        return -1;
    }

    private int countUnanswered() {
        int count = 0;
        for (String ans : selectedAnswers) {
            if (ans == null) count++;
        }
        return count;
    }

    private void finishQuiz() {
        int finalScore = 0;
        ArrayList<String> reviewQuestions = new ArrayList<>();
        ArrayList<String> reviewUserAnswers = new ArrayList<>();
        ArrayList<String> reviewCorrectAnswers = new ArrayList<>();

        for (int i = 0; i < questionList.size(); i++) {
            Question q = questionList.get(i);
            String userLetter = selectedAnswers[i];
            if (userLetter != null && userLetter.equals(q.getCorrectAnswer())) {
                finalScore++;
            }

            reviewQuestions.add(q.getQuestionText());
            reviewUserAnswers.add(userLetter == null
                    ? "Unanswered"
                    : userLetter + ". " + optionTextForLetter(q, userLetter));
            reviewCorrectAnswers.add(q.getCorrectAnswer() + ". "
                    + optionTextForLetter(q, q.getCorrectAnswer()));
        }

        long elapsedSeconds = Math.max(1L, (System.currentTimeMillis() - startTimeMillis) / 1000L);
        saveAttemptScore(finalScore, questionList.size());

        Intent resultIntent = new Intent(this, ResultActivity.class);
        resultIntent.putExtra(EXTRA_SCORE, finalScore);
        resultIntent.putExtra(EXTRA_TOTAL, questionList.size());
        resultIntent.putExtra(EXTRA_ELAPSED_SECONDS, elapsedSeconds);
        resultIntent.putExtra(HomeActivity.EXTRA_SUBJECT_ID, subject);
        resultIntent.putStringArrayListExtra(EXTRA_REVIEW_QUESTIONS, reviewQuestions);
        resultIntent.putStringArrayListExtra(EXTRA_REVIEW_USER_ANSWERS, reviewUserAnswers);
        resultIntent.putStringArrayListExtra(EXTRA_REVIEW_CORRECT_ANSWERS, reviewCorrectAnswers);
        startActivity(resultIntent);
        finish();
    }

    private String letterForRadioId(int radioId) {
        if (radioId == R.id.rbOptionA) return "A";
        if (radioId == R.id.rbOptionB) return "B";
        if (radioId == R.id.rbOptionC) return "C";
        return "D";
    }

    private int radioIdForLetter(String letter) {
        if ("A".equals(letter)) return R.id.rbOptionA;
        if ("B".equals(letter)) return R.id.rbOptionB;
        if ("C".equals(letter)) return R.id.rbOptionC;
        return R.id.rbOptionD;
    }

    private String optionTextForLetter(Question q, String letter) {
        if ("A".equals(letter)) return q.getOptionA();
        if ("B".equals(letter)) return q.getOptionB();
        if ("C".equals(letter)) return q.getOptionC();
        return q.getOptionD();
    }

    private void saveAttemptScore(int finalScore, int total) {
        String date = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
        db.insertScore(subject, finalScore, total, date);

        SharedPreferences prefs = getSharedPreferences(LoginActivity.PREFS_NAME, MODE_PRIVATE);
        String currentUser = SessionManager.getCurrentUsername(this);
        prefs.edit()
                .putString(HomeActivity.scorePrefKeyForUser(currentUser, subject), finalScore + "/" + total)
                .apply();
    }

    private void confirmQuit() {
        new AlertDialog.Builder(this)
                .setTitle("Quit Quiz?")
                .setMessage("Your current progress will not be saved.")
                .setPositiveButton("Quit", (dialog, which) -> finish())
                .setNegativeButton("Continue", null)
                .show();
    }
}
