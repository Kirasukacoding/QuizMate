# QuizMate

**QuizMate** is a local, offline-first Android practice quiz and question-bank application organized by university subject, built with Java and Material 3 in Android Studio.

## Problem & Proposed Solution

- **Problem:** Students preparing for exams across multiple courses often rely on scattered notes or static PDFs, making self-testing tedious and making it difficult to track which subjects need more practice.
- **Target User Needs:** A lightweight, offline mobile tool where a student can register or log in locally, organize their own subjects and practice questions, take randomized multiple-choice quizzes with flexible navigation, and immediately review their results.
- **Solution:** QuizMate provides a 9-screen workflow with local user authentication & registration, per-user SQLite storage (`users`, `subjects`, `questions`, `scores`), dynamic subject and question CRUD, randomized multiple-choice quizzes with free question-number navigation, and score summaries with answer review.

## Why SQLite?

QuizMate uses **SQLite** (`SQLiteOpenHelper`, `quizmate.db` v5) for persistent storage because:
1. **Offline-first reliability:** Students can study anywhere without internet connectivity.
2. **Structured relational data:** Accounts (`users`), subjects (`subjects`), questions (`questions`), and quiz attempts (`scores`) map cleanly to SQL tables with per-user isolation (`owner_username`).
3. **Lightweight & zero setup:** Built directly into Android without external cloud dependencies, API keys, or multi-user server overhead.
4. **Demo-ready & isolated accounts:** Includes a pre-seeded demo account (`student` / `1234`) with sample subjects and questions, while newly registered accounts start clean and empty.

## Application Flow

```text
LoginActivity ↔ RegisterActivity
      ↓
HomeActivity (select/add subject, stats, history)
      ├→ QuizActivity (Question Number Selector / Pick # / ← Prev / Next) → ResultActivity (Score Ring & Answer Review)
      ├→ ManageSubjectsActivity (Add / Edit / Delete Subjects)
      └→ ManageQuestionsActivity → AddQuestionActivity / EditQuestionActivity
```

## Activities Overview (9 Activities)

| Activity | Purpose |
|---|---|
| `LoginActivity` | Local username & password login backed by SQLite (`users`) and `SharedPreferences` |
| `RegisterActivity` | Student registration form with all 5 form components: Text Input (`Full Name`, `Username`), Password Input (`Password`, `Confirm Password`), Selection (`Study Goal` Spinner), CheckBox (`Terms & Conditions`), and Button (`Create Account`) |
| `HomeActivity` | Dynamic Subject `Spinner`, quick `+ Add Subject`, 3-column stats (`Questions`, `Last Score`, `Best Score`), `Recent Quiz History`, PIN/password change, and navigation |
| `ManageSubjectsActivity` | Subject management menu to add, rename (edit), or delete course subjects |
| `ManageQuestionsActivity` | Subject-filtered `RecyclerView` list of questions with live keyword search |
| `AddQuestionActivity` | Form (`Spinner`, `TextInputEditText`, `RadioGroup`) to add a new question |
| `EditQuestionActivity` | Form to update or delete (`AlertDialog` confirmation) an existing question |
| `QuizActivity` | Shuffled quiz runner with live timer, single-choice `RadioGroup`, free `Next` / `← Prev`, and Question Number Selector / `Pick #` grid |
| `ResultActivity` | Circular score ring (`CircularProgressIndicator`), Correct/Wrong/Time breakdown, Answer Review, *Retry Quiz*, and *Back to Home* |

## Tech Stack

- **Language:** Java 11
- **UI:** XML Layouts + Material Components 3 (`MaterialCardView`, `TextInputLayout`, `MaterialButton`, `CircularProgressIndicator`, `RecyclerView`)
- **Storage:** SQLite (`DatabaseHelper`, `quizmate.db` v5) + `SharedPreferences`
- **Min SDK / Target SDK:** 24 / 37
