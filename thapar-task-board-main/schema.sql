-- Same file as src/main/resources/schema.sql (the app runs it automatically on start).
-- Kept here only so it is easy to read / show in the presentation.

CREATE TABLE IF NOT EXISTS users (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    name          TEXT NOT NULL,
    email         TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    skills        TEXT
);

CREATE TABLE IF NOT EXISTS tasks (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    poster_id   INTEGER NOT NULL REFERENCES users(id),
    title       TEXT NOT NULL,
    description TEXT NOT NULL,
    category    TEXT NOT NULL,
    pay         TEXT NOT NULL,
    deadline    TEXT NOT NULL,                  -- yyyy-MM-dd
    status      TEXT NOT NULL DEFAULT 'OPEN',   -- OPEN, ASSIGNED, COMPLETED
    assigned_to INTEGER REFERENCES users(id),
    created_at  TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS applications (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    task_id      INTEGER NOT NULL REFERENCES tasks(id),
    applicant_id INTEGER NOT NULL REFERENCES users(id),
    message      TEXT NOT NULL,
    availability TEXT NOT NULL,
    status       TEXT NOT NULL DEFAULT 'PENDING', -- PENDING, ACCEPTED, REJECTED
    applied_at   TEXT NOT NULL,
    UNIQUE (task_id, applicant_id)
);

CREATE TABLE IF NOT EXISTS task_messages (id INTEGER PRIMARY KEY AUTOINCREMENT, task_id INTEGER NOT NULL REFERENCES tasks(id), sender_id INTEGER NOT NULL REFERENCES users(id), body TEXT NOT NULL, sent_at TEXT NOT NULL);
CREATE TABLE IF NOT EXISTS progress_updates (id INTEGER PRIMARY KEY AUTOINCREMENT, task_id INTEGER NOT NULL REFERENCES tasks(id), author_id INTEGER NOT NULL REFERENCES users(id), note TEXT NOT NULL, progress INTEGER NOT NULL, created_at TEXT NOT NULL);
CREATE TABLE IF NOT EXISTS reviews (id INTEGER PRIMARY KEY AUTOINCREMENT, task_id INTEGER NOT NULL REFERENCES tasks(id), reviewer_id INTEGER NOT NULL REFERENCES users(id), rating INTEGER NOT NULL CHECK(rating BETWEEN 1 AND 5), comment TEXT NOT NULL, created_at TEXT NOT NULL, UNIQUE(task_id, reviewer_id));
CREATE TABLE IF NOT EXISTS notifications (id INTEGER PRIMARY KEY AUTOINCREMENT, user_id INTEGER NOT NULL REFERENCES users(id), body TEXT NOT NULL, read_at TEXT, created_at TEXT NOT NULL);
