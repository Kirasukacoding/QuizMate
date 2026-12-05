package com.example.quizmate;

import android.content.Context;

import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.Espresso;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isChecked;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.isNotChecked;
import static androidx.test.espresso.matcher.ViewMatchers.withContentDescription;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Instrumented database and UI flow verification tests for QuizMate.
 */
@RunWith(AndroidJUnit4.class)
public class QuizMateFlowTest {

    private Context context;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.getSharedPreferences(LoginActivity.PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .commit();
    }

    @Test
    public void databaseCrudWorksCorrectly() {
        DatabaseHelper db = new DatabaseHelper(context);
        String testSubject = "Database Systems";
        int initialCount = db.getQuestionCountBySubject(testSubject);
        assertTrue(initialCount >= 5);

        Question newQ = new Question(
                testSubject,
                "Test CRUD Question?",
                "Opt A",
                "Opt B",
                "Opt C",
                "Opt D",
                "C"
        );
        long id = db.addQuestion(newQ);
        assertTrue(id > 0);
        assertEquals(initialCount + 1, db.getQuestionCountBySubject(testSubject));

        Question fetched = db.getQuestionById((int) id);
        assertNotNull(fetched);
        assertEquals("Test CRUD Question?", fetched.getQuestionText());
        assertEquals("C", fetched.getCorrectAnswer());

        fetched.setQuestionText("Updated CRUD Question?");
        fetched.setCorrectAnswer("A");
        assertEquals(1, db.updateQuestion(fetched));

        Question updated = db.getQuestionById((int) id);
        assertNotNull(updated);
        assertEquals("Updated CRUD Question?", updated.getQuestionText());
        assertEquals("A", updated.getCorrectAnswer());

        assertEquals(1, db.deleteQuestion((int) id));
        assertNull(db.getQuestionById((int) id));
    }

    @Test
    public void newUserStartsEmptyWhileDemoStudentKeepsSeededData() {
        DatabaseHelper db = new DatabaseHelper(context);
        String newUsername = "fresh_" + System.currentTimeMillis();
        long userId = db.registerUser("Fresh User", newUsername, "abcd", null);
        assertTrue(userId > 0);

        // Switch active session to newly registered user
        context.getSharedPreferences(LoginActivity.PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(LoginActivity.KEY_CURRENT_USERNAME, newUsername)
                .commit();

        assertEquals(0, db.getAllSubjectNames().size());
        assertEquals(0, db.getAllSubjects().size());
        assertEquals(0, db.getQuestionCountBySubject("Mobile Application Development"));

        // Add a custom subject & question for the new user
        long subId = db.addSubject("Calculus");
        assertTrue(subId > 0);
        db.addQuestion(new Question("Calculus", "Derivative of x^2?", "2x", "x", "2", "0", "A"));
        assertEquals(1, db.getAllSubjectNames().size());
        assertEquals(1, db.getQuestionCountBySubject("Calculus"));

        // Demo account ("student") still keeps its 4 seeded subjects and >=5 questions, without "Calculus"
        assertTrue(db.getAllSubjectNamesForUser("student").size() >= 4);
        assertTrue(!db.getAllSubjectNamesForUser("student").contains("Calculus"));
        assertTrue(db.getQuestionCountBySubjectForUser("student", "Mobile Application Development") >= 5);
    }

    @Test
    public void loginWrongAndValidPasswordNavigation() {
        try (ActivityScenario<LoginActivity> scenario = ActivityScenario.launch(LoginActivity.class)) {
            // Wrong password stays on LoginActivity
            onView(withId(R.id.etUsername)).perform(replaceText("student"), closeSoftKeyboard());
            onView(withId(R.id.etPassword)).perform(replaceText("9999"), closeSoftKeyboard());
            onView(withId(R.id.btnLogin)).perform(click());
            onView(withId(R.id.btnLogin)).check(matches(isDisplayed()));

            // Correct demo credentials ("student" / "1234") open HomeActivity
            onView(withId(R.id.etPassword)).perform(replaceText("1234"), closeSoftKeyboard());
            onView(withId(R.id.btnLogin)).perform(click());
            onView(withId(R.id.btnStartQuiz)).check(matches(isDisplayed()));
            onView(withId(R.id.tvHomeGreeting)).check(matches(withText("Hi, Demo Student")));
        }
    }

    @Test
    public void registerNewUserAndSignIn() {
        String uniqueUsername = "user_" + System.currentTimeMillis();
        try (ActivityScenario<LoginActivity> scenario = ActivityScenario.launch(LoginActivity.class)) {
            onView(withId(R.id.btnGoToRegister)).perform(scrollTo(), click());
            onView(withId(R.id.etFullName)).perform(replaceText("Test Student"), closeSoftKeyboard());
            onView(withId(R.id.etRegUsername)).perform(replaceText(uniqueUsername), closeSoftKeyboard());
            onView(withId(R.id.spinnerStudyGoal)).perform(scrollTo()).check(matches(isDisplayed()));
            onView(withId(R.id.etRegPassword)).perform(scrollTo(), replaceText("pass123"), closeSoftKeyboard());
            onView(withId(R.id.etConfirmPassword)).perform(scrollTo(), replaceText("pass123"), closeSoftKeyboard());

            // Must agree to Terms & Conditions CheckBox before registering
            onView(withId(R.id.btnRegister)).perform(scrollTo(), click());
            onView(withId(R.id.cbAgreeTerms)).perform(scrollTo(), click());
            onView(withId(R.id.btnRegister)).perform(scrollTo(), click());

            // Back on LoginActivity with registered username pre-filled
            onView(withId(R.id.etUsername)).check(matches(withText(uniqueUsername)));
            onView(withId(R.id.etPassword)).perform(replaceText("pass123"), closeSoftKeyboard());
            onView(withId(R.id.btnLogin)).perform(scrollTo(), click());
            onView(withId(R.id.tvHomeGreeting)).check(matches(withText("Hi, Test Student")));
            onView(withId(R.id.tvQuestionCount)).check(matches(withText("0")));

            DatabaseHelper db = new DatabaseHelper(context);
            // Newly registered user starts completely empty (0 subjects, 0 questions)
            assertEquals(0, db.getAllSubjectNamesForUser(uniqueUsername).size());
            // Demo "student" account still keeps all seeded subjects and questions
            assertTrue(db.getAllSubjectNamesForUser("student").size() >= 4);
            assertTrue(db.getQuestionCountBySubjectForUser("student", "Mobile Application Development") >= 5);

            // ManageSubjectsActivity also shows 0 subjects for the new user
            onView(withId(R.id.btnManageSubjects)).perform(scrollTo(), click());
            onView(withId(R.id.tvSubjectsCount)).check(matches(withText("0 subjects")));
            onView(withId(R.id.tvEmptySubjects)).check(matches(isDisplayed()));
        }
    }

    @Test
    public void fullQuizRunReachesResultScreen() {
        // Ensure logged-in flow starting from HomeActivity
        try (ActivityScenario<HomeActivity> scenario = ActivityScenario.launch(HomeActivity.class)) {
            onView(withId(R.id.btnStartQuiz)).perform(click());
            onView(withId(R.id.rgOptions)).check(matches(isDisplayed()));

            DatabaseHelper db = new DatabaseHelper(context);
            List<Question> questions = db.getQuestionsBySubject("Mobile Application Development");
            for (int i = 0; i < questions.size(); i++) {
                onView(withId(R.id.rbOptionA)).perform(scrollTo(), click());
                onView(withId(R.id.btnNext)).perform(scrollTo(), click());
            }

            onView(withId(R.id.tvScoreRatio)).check(matches(isDisplayed()));
            onView(withId(R.id.tvTimeTaken)).check(matches(isDisplayed()));
            onView(withId(R.id.btnRetry)).check(matches(isDisplayed()));
            onView(withId(R.id.tvReviewHeading)).perform(scrollTo()).check(matches(isDisplayed()));
        }
    }

    @Test
    public void manageQuestionsSearchFiltersList() {
        try (ActivityScenario<ManageQuestionsActivity> scenario = ActivityScenario.launch(ManageQuestionsActivity.class)) {
            onView(withId(R.id.etSearchQuestions)).perform(replaceText("SQLiteOpenHelper"), closeSoftKeyboard());
            onView(withId(R.id.tvManageCount)).check(matches(withText("1 question")));
        }
    }

    @Test
    public void canJumpBetweenQuestionNumbersAndPreserveAnswers() {
        try (ActivityScenario<QuizActivity> scenario = ActivityScenario.launch(QuizActivity.class)) {
            // Jump straight to question #3 and select option B
            onView(withContentDescription("Question number 3")).perform(scrollTo(), click());
            onView(withId(R.id.tvQuestionBadge)).check(matches(withText("Question 3 of 5")));
            onView(withId(R.id.rbOptionB)).perform(scrollTo(), click());

            // Jump back to question #1 and confirm no option is pre-selected
            onView(withContentDescription("Question number 1")).perform(scrollTo(), click());
            onView(withId(R.id.tvQuestionBadge)).check(matches(withText("Question 1 of 5")));
            onView(withId(R.id.rbOptionB)).check(matches(isNotChecked()));

            // Jump back to question #3 and confirm option B is still checked
            onView(withContentDescription("Question number 3")).perform(scrollTo(), click());
            onView(withId(R.id.rbOptionB)).check(matches(isChecked()));
        }
    }

    @Test
    public void nextButtonAdvancesWithoutAnsweringFirst() {
        try (ActivityScenario<QuizActivity> scenario = ActivityScenario.launch(QuizActivity.class)) {
            onView(withId(R.id.tvQuestionBadge)).check(matches(withText("Question 1 of 5")));
            onView(withId(R.id.btnNext)).perform(scrollTo(), click());
            onView(withId(R.id.tvQuestionBadge)).check(matches(withText("Question 2 of 5")));
        }
    }

    @Test
    public void subjectCrudAndManageSubjectsScreenWork() {
        DatabaseHelper db = new DatabaseHelper(context);
        String addedName = "Test Subject " + System.currentTimeMillis();
        long id = db.addSubject(addedName);
        assertTrue(id > 0);
        assertTrue(db.getAllSubjectNames().contains(addedName));

        String renamed = addedName + " Renamed";
        assertEquals(1, db.updateSubject((int) id, addedName, renamed));
        assertTrue(db.getAllSubjectNames().contains(renamed));

        assertEquals(1, db.deleteSubject((int) id, renamed));
        assertTrue(!db.getAllSubjectNames().contains(renamed));

        try (ActivityScenario<ManageSubjectsActivity> scenario = ActivityScenario.launch(ManageSubjectsActivity.class)) {
            onView(withId(R.id.btnAddSubject)).check(matches(isDisplayed()));
            onView(withId(R.id.rvSubjects)).check(matches(isDisplayed()));
        }
    }
}
