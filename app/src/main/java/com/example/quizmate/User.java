package com.example.quizmate;

/**
 * Model representing a registered student account stored in SQLite.
 */
public class User {
    private final int id;
    private final String fullName;
    private final String username;
    private final String password;
    private final String preferredSubject;
    private final String studyGoal;

    public User(int id, String fullName, String username, String password, String preferredSubject) {
        this(id, fullName, username, password, preferredSubject, null);
    }

    public User(int id, String fullName, String username, String password, String preferredSubject, String studyGoal) {
        this.id = id;
        this.fullName = fullName;
        this.username = username;
        this.password = password;
        this.preferredSubject = preferredSubject;
        this.studyGoal = studyGoal;
    }

    public int getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public String getPreferredSubject() {
        return preferredSubject;
    }

    public String getStudyGoal() {
        return studyGoal;
    }
}
