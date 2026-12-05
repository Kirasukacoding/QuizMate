package com.example.quizmate;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * SQLite helper managing user accounts (`users`) and per-user isolated subjects (`subjects`),
 * questions (`questions`), and quiz score history (`scores`).
 * Demo data is seeded exclusively under the demo account ("student").
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "quizmate.db";
    private static final int DATABASE_VERSION = 5;

    public static final String COL_OWNER_USERNAME = "owner_username";

    // Questions table
    public static final String TABLE_QUESTIONS = "questions";
    public static final String COL_ID = "id";
    public static final String COL_SUBJECT = "subject";
    public static final String COL_QUESTION_TEXT = "question_text";
    public static final String COL_OPTION_A = "option_a";
    public static final String COL_OPTION_B = "option_b";
    public static final String COL_OPTION_C = "option_c";
    public static final String COL_OPTION_D = "option_d";
    public static final String COL_CORRECT_ANSWER = "correct_answer";

    // Scores table
    public static final String TABLE_SCORES = "scores";
    public static final String COL_SCORE_ID = "id";
    public static final String COL_SCORE_SUBJECT = "subject";
    public static final String COL_SCORE = "score";
    public static final String COL_TOTAL = "total";
    public static final String COL_DATE = "date";

    // Users table
    public static final String TABLE_USERS = "users";
    public static final String COL_USER_ID = "id";
    public static final String COL_FULL_NAME = "full_name";
    public static final String COL_USERNAME = "username";
    public static final String COL_PASSWORD = "password";
    public static final String COL_PREFERRED_SUBJECT = "preferred_subject";
    public static final String COL_STUDY_GOAL = "study_goal";

    // Subjects table
    public static final String TABLE_SUBJECTS = "subjects";
    public static final String COL_SUBJECT_ID = "id";
    public static final String COL_SUBJECT_NAME = "name";

    private final Context appContext;

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
        this.appContext = context.getApplicationContext();
    }

    private String currentOwner() {
        return SessionManager.getCurrentUsername(appContext);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createQuestionsTable = "CREATE TABLE " + TABLE_QUESTIONS + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_OWNER_USERNAME + " TEXT NOT NULL DEFAULT '" + SessionManager.DEMO_USERNAME + "', "
                + COL_SUBJECT + " TEXT NOT NULL, "
                + COL_QUESTION_TEXT + " TEXT NOT NULL, "
                + COL_OPTION_A + " TEXT NOT NULL, "
                + COL_OPTION_B + " TEXT NOT NULL, "
                + COL_OPTION_C + " TEXT NOT NULL, "
                + COL_OPTION_D + " TEXT NOT NULL, "
                + COL_CORRECT_ANSWER + " TEXT NOT NULL)";

        String createScoresTable = "CREATE TABLE " + TABLE_SCORES + " ("
                + COL_SCORE_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_OWNER_USERNAME + " TEXT NOT NULL DEFAULT '" + SessionManager.DEMO_USERNAME + "', "
                + COL_SCORE_SUBJECT + " TEXT NOT NULL, "
                + COL_SCORE + " INTEGER NOT NULL, "
                + COL_TOTAL + " INTEGER NOT NULL, "
                + COL_DATE + " TEXT NOT NULL)";

        db.execSQL(createQuestionsTable);
        db.execSQL(createScoresTable);
        createUsersTableAndSeed(db);
        createSubjectsTableAndSeedDemo(db);
        seedInitialDemoQuestions(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            createUsersTableAndSeed(db);
        }
        if (oldVersion < 3) {
            createSubjectsTableAndSeedDemo(db);
        }
        if (oldVersion < 4) {
            migrateToPerUserIsolation(db, oldVersion >= 3);
        }
        if (oldVersion < 5) {
            if (!hasColumn(db, TABLE_USERS, COL_STUDY_GOAL)) {
                db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN " + COL_STUDY_GOAL + " TEXT");
            }
        }
    }

    private void migrateToPerUserIsolation(SQLiteDatabase db, boolean hadSubjectsTable) {
        if (!hasColumn(db, TABLE_QUESTIONS, COL_OWNER_USERNAME)) {
            db.execSQL("ALTER TABLE " + TABLE_QUESTIONS + " ADD COLUMN "
                    + COL_OWNER_USERNAME + " TEXT NOT NULL DEFAULT '" + SessionManager.DEMO_USERNAME + "'");
        }
        if (!hasColumn(db, TABLE_SCORES, COL_OWNER_USERNAME)) {
            db.execSQL("ALTER TABLE " + TABLE_SCORES + " ADD COLUMN "
                    + COL_OWNER_USERNAME + " TEXT NOT NULL DEFAULT '" + SessionManager.DEMO_USERNAME + "'");
        }
        if (hadSubjectsTable && !hasColumn(db, TABLE_SUBJECTS, COL_OWNER_USERNAME)) {
            db.execSQL("ALTER TABLE " + TABLE_SUBJECTS + " RENAME TO subjects_legacy");
            createSubjectsTableAndSeedDemo(db);
            db.execSQL("INSERT OR IGNORE INTO " + TABLE_SUBJECTS
                    + " (" + COL_OWNER_USERNAME + ", " + COL_SUBJECT_NAME + ") "
                    + "SELECT '" + SessionManager.DEMO_USERNAME + "', " + COL_SUBJECT_NAME
                    + " FROM subjects_legacy");
            db.execSQL("DROP TABLE IF EXISTS subjects_legacy");
        }
    }

    private boolean hasColumn(SQLiteDatabase db, String table, String columnName) {
        try (Cursor cursor = db.rawQuery("PRAGMA table_info(" + table + ")", null)) {
            int nameIdx = cursor.getColumnIndex("name");
            while (cursor.moveToNext()) {
                if (nameIdx >= 0 && columnName.equalsIgnoreCase(cursor.getString(nameIdx))) {
                    return true;
                }
            }
        }
        return false;
    }

    private void createSubjectsTableAndSeedDemo(SQLiteDatabase db) {
        String createSubjectsTable = "CREATE TABLE IF NOT EXISTS " + TABLE_SUBJECTS + " ("
                + COL_SUBJECT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_OWNER_USERNAME + " TEXT NOT NULL DEFAULT '" + SessionManager.DEMO_USERNAME + "', "
                + COL_SUBJECT_NAME + " TEXT NOT NULL, "
                + "UNIQUE(" + COL_OWNER_USERNAME + ", " + COL_SUBJECT_NAME + "))";
        db.execSQL(createSubjectsTable);

        String[] demoDefaults = {
                "Mobile Application Development",
                "Database Systems",
                "Data Structures & Algorithms",
                "Computer Networks"
        };
        for (String subject : demoDefaults) {
            ContentValues cv = new ContentValues();
            cv.put(COL_OWNER_USERNAME, SessionManager.DEMO_USERNAME);
            cv.put(COL_SUBJECT_NAME, subject);
            db.insertWithOnConflict(TABLE_SUBJECTS, null, cv, SQLiteDatabase.CONFLICT_IGNORE);
        }
    }

    private void createUsersTableAndSeed(SQLiteDatabase db) {
        String createUsersTable = "CREATE TABLE IF NOT EXISTS " + TABLE_USERS + " ("
                + COL_USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_FULL_NAME + " TEXT NOT NULL, "
                + COL_USERNAME + " TEXT UNIQUE NOT NULL, "
                + COL_PASSWORD + " TEXT NOT NULL, "
                + COL_PREFERRED_SUBJECT + " TEXT, "
                + COL_STUDY_GOAL + " TEXT)";
        db.execSQL(createUsersTable);

        ContentValues demo = new ContentValues();
        demo.put(COL_FULL_NAME, "Demo Student");
        demo.put(COL_USERNAME, SessionManager.DEMO_USERNAME);
        demo.put(COL_PASSWORD, "1234");
        demo.put(COL_PREFERRED_SUBJECT, "Mobile Application Development");
        demo.put(COL_STUDY_GOAL, "Exam Preparation");
        db.insertWithOnConflict(TABLE_USERS, null, demo, SQLiteDatabase.CONFLICT_IGNORE);
    }

    private void seedInitialDemoQuestions(SQLiteDatabase db) {
        // Mobile Application Development
        insertSeedQuestion(db, "Mobile Application Development",
                "Which component is used to navigate from one Activity to another in Android?",
                "Intent", "Adapter", "Manifest", "SharedPreferences", "A");
        insertSeedQuestion(db, "Mobile Application Development",
                "Which file declares all Activities and permissions in an Android project?",
                "build.gradle", "AndroidManifest.xml", "strings.xml", "activity_main.xml", "B");
        insertSeedQuestion(db, "Mobile Application Development",
                "Which layout widget ensures only one RadioButton can be selected at a time?",
                "LinearLayout", "CheckBox", "RadioGroup", "Spinner", "C");
        insertSeedQuestion(db, "Mobile Application Development",
                "Which class is subclassed to manage SQLite database creation and version upgrades?",
                "SQLiteCursor", "RecyclerView.Adapter", "ContentProvider", "SQLiteOpenHelper", "D");
        insertSeedQuestion(db, "Mobile Application Development",
                "Which method is called first when an Android Activity is created?",
                "onCreate()", "onResume()", "onStart()", "onDestroy()", "A");

        // Database Systems
        insertSeedQuestion(db, "Database Systems",
                "Which SQL command is used to retrieve data from a database table?",
                "INSERT", "SELECT", "UPDATE", "DELETE", "B");
        insertSeedQuestion(db, "Database Systems",
                "What constraint uniquely identifies each row in a relational database table?",
                "Foreign Key", "Check Constraint", "Primary Key", "Default Value", "C");
        insertSeedQuestion(db, "Database Systems",
                "Which SQL keyword removes duplicate rows from a SELECT result set?",
                "UNIQUE", "FILTER", "GROUP", "DISTINCT", "D");
        insertSeedQuestion(db, "Database Systems",
                "In SQLite, which attribute automatically generates sequential integer IDs?",
                "AUTOINCREMENT", "AUTO_ID", "SERIAL", "IDENTITY", "A");
        insertSeedQuestion(db, "Database Systems",
                "Which clause is used to filter rows returned by a SELECT query?",
                "ORDER BY", "WHERE", "VALUES", "INTO", "B");

        // Data Structures & Algorithms
        insertSeedQuestion(db, "Data Structures & Algorithms",
                "Which data structure follows the Last-In, First-Out (LIFO) principle?",
                "Queue", "Stack", "Linked List", "Hash Table", "B");
        insertSeedQuestion(db, "Data Structures & Algorithms",
                "What is the worst-case time complexity of Binary Search on a sorted array?",
                "O(1)", "O(n)", "O(log n)", "O(n^2)", "C");
        insertSeedQuestion(db, "Data Structures & Algorithms",
                "Which data structure follows the First-In, First-Out (FIFO) principle?",
                "Stack", "Binary Tree", "Graph", "Queue", "D");
        insertSeedQuestion(db, "Data Structures & Algorithms",
                "Which traversal visits the left subtree, root node, and then right subtree?",
                "Inorder", "Preorder", "Postorder", "Level-order", "A");
        insertSeedQuestion(db, "Data Structures & Algorithms",
                "Which sorting algorithm divides the array in half recursively and merges sorted halves?",
                "Bubble Sort", "Merge Sort", "Selection Sort", "Insertion Sort", "B");

        // Computer Networks
        insertSeedQuestion(db, "Computer Networks",
                "Which protocol translates human-readable domain names into IP addresses?",
                "HTTP", "FTP", "DNS", "SMTP", "C");
        insertSeedQuestion(db, "Computer Networks",
                "Which transport layer protocol provides reliable, connection-oriented delivery?",
                "UDP", "IP", "ICMP", "TCP", "D");
        insertSeedQuestion(db, "Computer Networks",
                "What is the default port number for HTTPS traffic?",
                "443", "80", "22", "53", "A");
        insertSeedQuestion(db, "Computer Networks",
                "Which OSI layer is responsible for logical addressing and routing packets?",
                "Physical Layer", "Network Layer", "Session Layer", "Application Layer", "B");
        insertSeedQuestion(db, "Computer Networks",
                "Which protocol is primarily used to assign IP addresses dynamically on a network?",
                "ARP", "SSH", "DHCP", "SNMP", "C");
    }

    private void insertSeedQuestion(SQLiteDatabase db, String subject, String text,
                                    String a, String b, String c, String d, String correct) {
        ContentValues values = buildQuestionValues(
                SessionManager.DEMO_USERNAME,
                new Question(subject, text, a, b, c, d, correct));
        db.insert(TABLE_QUESTIONS, null, values);
    }

    private ContentValues buildQuestionValues(String owner, Question question) {
        ContentValues values = new ContentValues();
        values.put(COL_OWNER_USERNAME, owner);
        values.put(COL_SUBJECT, question.getSubject());
        values.put(COL_QUESTION_TEXT, question.getQuestionText());
        values.put(COL_OPTION_A, question.getOptionA());
        values.put(COL_OPTION_B, question.getOptionB());
        values.put(COL_OPTION_C, question.getOptionC());
        values.put(COL_OPTION_D, question.getOptionD());
        values.put(COL_CORRECT_ANSWER, question.getCorrectAnswer());
        return values;
    }

    private Question cursorToQuestion(Cursor cursor) {
        return new Question(
                cursor.getInt(cursor.getColumnIndexOrThrow(COL_ID)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_SUBJECT)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_QUESTION_TEXT)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_OPTION_A)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_OPTION_B)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_OPTION_C)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_OPTION_D)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_CORRECT_ANSWER))
        );
    }

    public long addQuestion(Question question) {
        String owner = currentOwner();
        SQLiteDatabase db = this.getWritableDatabase();
        return db.insert(TABLE_QUESTIONS, null, buildQuestionValues(owner, question));
    }

    public List<Question> getQuestionsBySubject(String subject) {
        return getQuestionsBySubjectForUser(currentOwner(), subject);
    }

    public List<Question> getQuestionsBySubjectForUser(String owner, String subject) {
        List<Question> list = new ArrayList<>();
        if (subject == null || subject.isEmpty()) {
            return list;
        }
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.query(
                TABLE_QUESTIONS,
                null,
                COL_OWNER_USERNAME + " = ? AND " + COL_SUBJECT + " = ?",
                new String[]{owner, subject},
                null,
                null,
                COL_ID + " DESC"
        )) {
            while (cursor.moveToNext()) {
                list.add(cursorToQuestion(cursor));
            }
        }
        return list;
    }

    public Question getQuestionById(int id) {
        String owner = currentOwner();
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.query(
                TABLE_QUESTIONS,
                null,
                COL_ID + " = ? AND " + COL_OWNER_USERNAME + " = ?",
                new String[]{String.valueOf(id), owner},
                null,
                null,
                null
        )) {
            if (cursor.moveToFirst()) {
                return cursorToQuestion(cursor);
            }
        }
        return null;
    }

    public int getQuestionCountBySubject(String subject) {
        return getQuestionCountBySubjectForUser(currentOwner(), subject);
    }

    public int getQuestionCountBySubjectForUser(String owner, String subject) {
        if (subject == null || subject.isEmpty()) {
            return 0;
        }
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.rawQuery(
                "SELECT COUNT(*) FROM " + TABLE_QUESTIONS
                        + " WHERE " + COL_OWNER_USERNAME + " = ? AND " + COL_SUBJECT + " = ?",
                new String[]{owner, subject}
        )) {
            if (cursor.moveToFirst()) {
                return cursor.getInt(0);
            }
        }
        return 0;
    }

    public int updateQuestion(Question question) {
        String owner = currentOwner();
        SQLiteDatabase db = this.getWritableDatabase();
        return db.update(
                TABLE_QUESTIONS,
                buildQuestionValues(owner, question),
                COL_ID + " = ? AND " + COL_OWNER_USERNAME + " = ?",
                new String[]{String.valueOf(question.getId()), owner}
        );
    }

    public int deleteQuestion(int id) {
        String owner = currentOwner();
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete(
                TABLE_QUESTIONS,
                COL_ID + " = ? AND " + COL_OWNER_USERNAME + " = ?",
                new String[]{String.valueOf(id), owner}
        );
    }

    public long insertScore(String subject, int score, int total, String date) {
        String owner = currentOwner();
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_OWNER_USERNAME, owner);
        values.put(COL_SCORE_SUBJECT, subject);
        values.put(COL_SCORE, score);
        values.put(COL_TOTAL, total);
        values.put(COL_DATE, date);
        return db.insert(TABLE_SCORES, null, values);
    }

    public String getLastScoreBySubject(String subject) {
        if (subject == null || subject.isEmpty()) {
            return null;
        }
        String owner = currentOwner();
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.query(
                TABLE_SCORES,
                new String[]{COL_SCORE, COL_TOTAL, COL_DATE},
                COL_OWNER_USERNAME + " = ? AND " + COL_SCORE_SUBJECT + " = ?",
                new String[]{owner, subject},
                null,
                null,
                COL_SCORE_ID + " DESC",
                "1"
        )) {
            if (cursor.moveToFirst()) {
                int score = cursor.getInt(0);
                int total = cursor.getInt(1);
                return score + "/" + total;
            }
        }
        return null;
    }

    public String getBestScoreBySubject(String subject) {
        List<ScoreRecord> records = getRecentScoresBySubject(subject, 50);
        if (records.isEmpty()) {
            return null;
        }
        ScoreRecord best = records.get(0);
        for (ScoreRecord record : records) {
            if (record.getPercent() > best.getPercent()
                    || (record.getPercent() == best.getPercent() && record.getScore() > best.getScore())) {
                best = record;
            }
        }
        return best.getPercent() + "%";
    }

    public List<ScoreRecord> getRecentScoresBySubject(String subject, int limit) {
        List<ScoreRecord> records = new ArrayList<>();
        if (subject == null || subject.isEmpty()) {
            return records;
        }
        String owner = currentOwner();
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.query(
                TABLE_SCORES,
                null,
                COL_OWNER_USERNAME + " = ? AND " + COL_SCORE_SUBJECT + " = ?",
                new String[]{owner, subject},
                null,
                null,
                COL_SCORE_ID + " DESC",
                String.valueOf(limit)
        )) {
            while (cursor.moveToNext()) {
                records.add(new ScoreRecord(
                        cursor.getInt(cursor.getColumnIndexOrThrow(COL_SCORE_ID)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_SCORE_SUBJECT)),
                        cursor.getInt(cursor.getColumnIndexOrThrow(COL_SCORE)),
                        cursor.getInt(cursor.getColumnIndexOrThrow(COL_TOTAL)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_DATE))
                ));
            }
        }
        return records;
    }

    public int clearScoresBySubject(String subject) {
        if (subject == null || subject.isEmpty()) {
            return 0;
        }
        String owner = currentOwner();
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete(
                TABLE_SCORES,
                COL_OWNER_USERNAME + " = ? AND " + COL_SCORE_SUBJECT + " = ?",
                new String[]{owner, subject}
        );
    }

    public List<Question> searchQuestionsBySubject(String subject, String query) {
        if (subject == null || subject.isEmpty()) {
            return new ArrayList<>();
        }
        if (query == null || query.trim().isEmpty()) {
            return getQuestionsBySubject(subject);
        }
        String owner = currentOwner();
        List<Question> list = new ArrayList<>();
        String pattern = "%" + query.trim() + "%";
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.query(
                TABLE_QUESTIONS,
                null,
                COL_OWNER_USERNAME + " = ? AND " + COL_SUBJECT + " = ? AND ("
                        + COL_QUESTION_TEXT + " LIKE ? OR "
                        + COL_OPTION_A + " LIKE ? OR " + COL_OPTION_B + " LIKE ? OR "
                        + COL_OPTION_C + " LIKE ? OR " + COL_OPTION_D + " LIKE ?)",
                new String[]{owner, subject, pattern, pattern, pattern, pattern, pattern},
                null,
                null,
                COL_ID + " DESC"
        )) {
            while (cursor.moveToNext()) {
                list.add(cursorToQuestion(cursor));
            }
        }
        return list;
    }

    public boolean isUsernameTaken(String username) {
        if (username == null) return false;
        String normalized = username.trim().toLowerCase(Locale.ROOT);
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.query(
                TABLE_USERS,
                new String[]{COL_USER_ID},
                "LOWER(" + COL_USERNAME + ") = ?",
                new String[]{normalized},
                null,
                null,
                null
        )) {
            return cursor.moveToFirst();
        }
    }

    public long registerUser(String fullName, String username, String password, String studyGoal) {
        if (isUsernameTaken(username)) {
            return -1;
        }
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_FULL_NAME, fullName.trim());
        values.put(COL_USERNAME, username.trim().toLowerCase(Locale.ROOT));
        values.put(COL_PASSWORD, password);
        values.put(COL_STUDY_GOAL, studyGoal);
        return db.insert(TABLE_USERS, null, values);
    }

    public User authenticateUser(String username, String password) {
        if (username == null || password == null) return null;
        String normalized = username.trim().toLowerCase(Locale.ROOT);
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.query(
                TABLE_USERS,
                null,
                "LOWER(" + COL_USERNAME + ") = ? AND " + COL_PASSWORD + " = ?",
                new String[]{normalized, password},
                null,
                null,
                null
        )) {
            if (cursor.moveToFirst()) {
                int goalIdx = cursor.getColumnIndex(COL_STUDY_GOAL);
                String studyGoal = goalIdx >= 0 ? cursor.getString(goalIdx) : null;
                return new User(
                        cursor.getInt(cursor.getColumnIndexOrThrow(COL_USER_ID)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_FULL_NAME)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_USERNAME)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_PASSWORD)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_PREFERRED_SUBJECT)),
                        studyGoal
                );
            }
        }
        return null;
    }

    public int updateUserPassword(String username, String newPassword) {
        if (username == null) return 0;
        String normalized = username.trim().toLowerCase(Locale.ROOT);
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_PASSWORD, newPassword);
        return db.update(
                TABLE_USERS,
                values,
                "LOWER(" + COL_USERNAME + ") = ?",
                new String[]{normalized}
        );
    }

    public List<Subject> getAllSubjects() {
        return getAllSubjectsForUser(currentOwner());
    }

    public List<Subject> getAllSubjectsForUser(String owner) {
        List<Subject> subjects = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.query(
                TABLE_SUBJECTS,
                new String[]{COL_SUBJECT_ID, COL_SUBJECT_NAME},
                COL_OWNER_USERNAME + " = ?",
                new String[]{owner},
                null,
                null,
                COL_SUBJECT_ID + " ASC"
        )) {
            while (cursor.moveToNext()) {
                int id = cursor.getInt(0);
                String name = cursor.getString(1);
                int count = getQuestionCountBySubjectForUser(owner, name);
                subjects.add(new Subject(id, name, count));
            }
        }
        return subjects;
    }

    public List<String> getAllSubjectNames() {
        return getAllSubjectNamesForUser(currentOwner());
    }

    public List<String> getAllSubjectNamesForUser(String owner) {
        List<String> names = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.query(
                TABLE_SUBJECTS,
                new String[]{COL_SUBJECT_NAME},
                COL_OWNER_USERNAME + " = ?",
                new String[]{owner},
                null,
                null,
                COL_SUBJECT_ID + " ASC"
        )) {
            while (cursor.moveToNext()) {
                names.add(cursor.getString(0));
            }
        }
        return names;
    }

    public boolean isSubjectNameTaken(String name, int excludeId) {
        if (name == null) return false;
        String owner = currentOwner();
        String trimmed = name.trim().toLowerCase(Locale.ROOT);
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.query(
                TABLE_SUBJECTS,
                new String[]{COL_SUBJECT_ID},
                COL_OWNER_USERNAME + " = ? AND LOWER(" + COL_SUBJECT_NAME + ") = ? AND " + COL_SUBJECT_ID + " != ?",
                new String[]{owner, trimmed, String.valueOf(excludeId)},
                null,
                null,
                null
        )) {
            return cursor.moveToFirst();
        }
    }

    public long addSubject(String name) {
        if (name == null || name.trim().isEmpty() || isSubjectNameTaken(name, -1)) {
            return -1;
        }
        String owner = currentOwner();
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_OWNER_USERNAME, owner);
        values.put(COL_SUBJECT_NAME, name.trim());
        return db.insert(TABLE_SUBJECTS, null, values);
    }

    public int updateSubject(int id, String oldName, String newName) {
        if (newName == null || newName.trim().isEmpty() || isSubjectNameTaken(newName, id)) {
            return 0;
        }
        String owner = currentOwner();
        String trimmedNew = newName.trim();
        SQLiteDatabase db = this.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues subjectValues = new ContentValues();
            subjectValues.put(COL_SUBJECT_NAME, trimmedNew);
            int rows = db.update(TABLE_SUBJECTS, subjectValues,
                    COL_SUBJECT_ID + " = ? AND " + COL_OWNER_USERNAME + " = ?",
                    new String[]{String.valueOf(id), owner});

            ContentValues questionValues = new ContentValues();
            questionValues.put(COL_SUBJECT, trimmedNew);
            db.update(TABLE_QUESTIONS, questionValues,
                    COL_OWNER_USERNAME + " = ? AND " + COL_SUBJECT + " = ?",
                    new String[]{owner, oldName});

            ContentValues scoreValues = new ContentValues();
            scoreValues.put(COL_SCORE_SUBJECT, trimmedNew);
            db.update(TABLE_SCORES, scoreValues,
                    COL_OWNER_USERNAME + " = ? AND " + COL_SCORE_SUBJECT + " = ?",
                    new String[]{owner, oldName});

            db.setTransactionSuccessful();
            return rows;
        } finally {
            db.endTransaction();
        }
    }

    public int deleteSubject(int id, String subjectName) {
        String owner = currentOwner();
        SQLiteDatabase db = this.getWritableDatabase();
        db.beginTransaction();
        try {
            int rows = db.delete(TABLE_SUBJECTS,
                    COL_SUBJECT_ID + " = ? AND " + COL_OWNER_USERNAME + " = ?",
                    new String[]{String.valueOf(id), owner});
            db.delete(TABLE_QUESTIONS,
                    COL_OWNER_USERNAME + " = ? AND " + COL_SUBJECT + " = ?",
                    new String[]{owner, subjectName});
            db.delete(TABLE_SCORES,
                    COL_OWNER_USERNAME + " = ? AND " + COL_SCORE_SUBJECT + " = ?",
                    new String[]{owner, subjectName});
            db.setTransactionSuccessful();
            return rows;
        } finally {
            db.endTransaction();
        }
    }
}
