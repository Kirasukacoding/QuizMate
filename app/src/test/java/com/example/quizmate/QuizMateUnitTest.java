package com.example.quizmate;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * Unit tests for QuizMate models and formatting helpers.
 */
public class QuizMateUnitTest {

    @Test
    public void questionModelStoresAllFields() {
        Question q = new Question(
                7,
                "Database Systems",
                "Which SQL keyword retrieves rows?",
                "INSERT",
                "SELECT",
                "UPDATE",
                "DELETE",
                "B"
        );

        assertEquals(7, q.getId());
        assertEquals("Database Systems", q.getSubject());
        assertEquals("Which SQL keyword retrieves rows?", q.getQuestionText());
        assertEquals("INSERT", q.getOptionA());
        assertEquals("SELECT", q.getOptionB());
        assertEquals("UPDATE", q.getOptionC());
        assertEquals("DELETE", q.getOptionD());
        assertEquals("B", q.getCorrectAnswer());
    }

    @Test
    public void scorePrefKeyNormalizesSubjectName() {
        assertEquals(
                "score_mobile_application_development",
                HomeActivity.scorePrefKey("Mobile Application Development")
        );
        assertEquals(
                "score_data_structures_algorithms",
                HomeActivity.scorePrefKey("Data Structures & Algorithms")
        );
    }

    @Test
    public void scoreRecordComputesPercentAndRatio() {
        ScoreRecord record = new ScoreRecord(1, "Computer Networks", 4, 5, "2026-12-04 04:55");
        assertEquals(80, record.getPercent());
        assertEquals("4/5", record.getFormattedRatio());
    }

    @Test
    public void formatDurationFormatsMinutesAndSeconds() {
        assertEquals("00:05", QuizActivity.formatDuration(5));
        assertEquals("01:05", QuizActivity.formatDuration(65));
    }

    @Test
    public void userModelStoresAllFields() {
        User user = new User(1, "Demo Student", "student", "1234", "Database Systems");
        assertEquals(1, user.getId());
        assertEquals("Demo Student", user.getFullName());
        assertEquals("student", user.getUsername());
        assertEquals("1234", user.getPassword());
        assertEquals("Database Systems", user.getPreferredSubject());
    }

    @Test
    public void subjectModelStoresAllFields() {
        Subject subject = new Subject(3, "Operating Systems", 5);
        assertEquals(3, subject.getId());
        assertEquals("Operating Systems", subject.getName());
        assertEquals(5, subject.getQuestionCount());
    }
}
