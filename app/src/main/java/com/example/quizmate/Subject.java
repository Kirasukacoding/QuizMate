package com.example.quizmate;

/**
 * Model representing a course/subject stored in SQLite (`subjects` table).
 */
public class Subject {
    private final int id;
    private final String name;
    private final int questionCount;

    public Subject(int id, String name, int questionCount) {
        this.id = id;
        this.name = name;
        this.questionCount = questionCount;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getQuestionCount() {
        return questionCount;
    }
}
