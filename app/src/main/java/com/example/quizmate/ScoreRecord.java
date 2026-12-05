package com.example.quizmate;

/**
 * Model representing a recorded quiz attempt stored in the SQLite `scores` table.
 */
public class ScoreRecord {
    private final int id;
    private final String subject;
    private final int score;
    private final int total;
    private final String date;

    public ScoreRecord(int id, String subject, int score, int total, String date) {
        this.id = id;
        this.subject = subject;
        this.score = score;
        this.total = total;
        this.date = date;
    }

    public int getId() {
        return id;
    }

    public String getSubject() {
        return subject;
    }

    public int getScore() {
        return score;
    }

    public int getTotal() {
        return total;
    }

    public String getDate() {
        return date;
    }

    public int getPercent() {
        return total > 0 ? Math.round((score * 100f) / total) : 0;
    }

    public String getFormattedRatio() {
        return score + "/" + total;
    }
}
