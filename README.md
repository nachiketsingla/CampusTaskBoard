# Thapar Task Board

A campus-only desktop app where Thapar students post small tasks (video editing, coding, design, Arduino…) and other students apply to do them.

Built with **Core Java 17 + JavaFX + JDBC (SQLite) + Maven**.

## How to run

You need **JDK 17 or newer** and **Maven**. Nothing else: JavaFX and the SQLite driver are downloaded by Maven, and the database file is created on first run.

```bash
cd campus-tasks
mvn javafx:run
```

**IntelliJ:** File → Open → choose the `campus-tasks` folder (it opens as a Maven project), then open the Maven panel and run **Plugins → javafx → javafx:run**.
**VS Code:** install "Extension Pack for Java", open the folder, then run `mvn javafx:run` in the terminal.

### Demo logins (password `demo123` for all)
| Email | Skills |
|---|---|
| ksingh@thapar.edu | java, python, arduino |
| njain@thapar.edu | video editing, premiere pro, photography |
| nsingla@thapar.edu | design, figma, canva |

To start with a fresh database, close the app and delete `campus_tasks.db`.

## Features
- Register and log in (only `@thapar.edu` emails), with an optional **Remember me**
- **Browse** open tasks: search, filter by category, sort, hide expired tasks, show "matches my skills"
- **Post** a task (title, description, category, pay or free, deadline)
- **Apply** with a message and your availability; withdraw while pending
- **My tasks**: see applicants, accept one (the others are rejected automatically), mark completed, delete, export to CSV
- **My applications**: track your status; the poster's email is shown once you're accepted
- Recently viewed tasks in the sidebar

## Task flow
```
OPEN ──(poster accepts an applicant)──► ASSIGNED ──(poster marks done)──► COMPLETED
Application: PENDING ──► ACCEPTED / REJECTED      (withdraw allowed while PENDING)
```

## Project structure
```
src/main/java/com/thapar/tasks/
├── Launcher.java, MainApp.java      JavaFX entry point + lifecycle (init/start/stop)
├── model/       User, Task, Application              plain Java classes (OOP)
├── dao/         Dao<T>, BaseDAO<T>, UserDAO, TaskDAO, ApplicationDAO   (DAO pattern + JDBC)
├── exception/   ValidationException, DataAccessException               (custom exceptions)
├── util/        Config, DBUtil, AppLogger, Session, SessionStore,
│                Validator, CsvExporter, PasswordUtil, DemoData
└── ui/          LoginView, RegisterView, MainView, BrowsePane, PostTaskPane,
                 MyTasksPane, MyApplicationsPane, TaskDetailDialog, Alerts, UiUtil
src/main/resources/   app.properties, schema.sql, style.css
```

## Where each syllabus topic is used

| Unit | Topic | Where |
|---|---|---|
| 1 | Packages, Maven project structure | `com.thapar.tasks.*`, `pom.xml` |
| 1 | Classes/objects, encapsulation | `model/*` (private fields + getters/setters) |
| 1 | Interface | `dao/Dao<T>` |
| 1 | Abstract class | `dao/BaseDAO<T>` (abstract `mapRow`) |
| 1 | Static vs instance | `Config`, `Session` (static, one per app) vs DAO objects |
| 1 | Access modifiers | private fields, `protected` helpers in `BaseDAO`, private constructors in utility classes |
| 2 | Custom exceptions (checked + unchecked) | `ValidationException`, `DataAccessException` |
| 2 | ArrayList | DAO results, table data |
| 2 | LinkedList | `Session` recently-viewed list (`addFirst`, `removeLast`) |
| 2 | HashSet | `User.getSkillSet()` |
| 2 | HashMap | `BrowsePane.updateStats()` counts tasks per category |
| 2 | Iterator | `BrowsePane.applyFilters()`, `Session.removeRecent()` (`it.remove()`) |
| 2 | Comparator | `BrowsePane.chosenComparator()`: sort by newest, deadline or title |
| 2 | Generics | `Dao<T>`, `BaseDAO<T>`, `UiUtil.column<S,V>()` |
| 2 | Optional | `findById`, `login`, `findMine`, `SessionStore.load()` |
| 2 | Objects / Math | `Objects.requireNonNull`, `Objects.hash`; `Math.max` in `Task.getDaysLeftText()` |
| 2 | LocalDate / LocalDateTime | deadlines, "time left", applied-at time |
| 3 | Byte streams | `Config` (`FileInputStream`), `SessionStore` (`ObjectOutputStream`) |
| 3 | Character streams | `DBUtil.readSchema()` (`BufferedReader`), `CsvExporter` (`BufferedWriter`) |
| 3 | Serialization / deserialization | `User implements Serializable`, `SessionStore` ("Remember me") |
| 3 | Logging | `AppLogger` (java.util.logging → `logs/app.log`) |
| 3 | Properties file | `app.properties` read by `Config` |
| 4 | JDBC connection | `DBUtil.getConnection()` |
| 4 | INSERT / SELECT / UPDATE / DELETE | `register`, `findOpen`, `markCompleted`, `withdraw`/`delete` |
| 4 | PreparedStatement, ResultSet | every DAO method |
| 4 | Transactions (commit/rollback) | `ApplicationDAO.accept()`, `TaskDAO.delete()` |
| 4 | DAO pattern | `dao/` package; the UI never writes SQL |
| 5 | Application lifecycle | `MainApp.init()`, `start()`, `stop()` |
| 5 | Stage / Scene / scene graph | `MainApp` (primary stage), `TaskDetailDialog` (second modal Stage) |
| 5 | Layouts | `BorderPane` (MainView), `VBox`/`HBox`, `GridPane` (forms), `StackPane` (login) |
| 5 | Controls | Label, TextField, PasswordField, TextArea, Button, CheckBox, ComboBox, DatePicker, Hyperlink |
| 5 | TableView / ListView | all tables; "Recently viewed" ListView |
| 5 | Events and listeners | `setOnAction`, `textProperty().addListener` (live search, character counter), `selectedProperty()` listener (Free checkbox) |
| 5 | Validation and feedback | `Validator` + `Alerts` (info/warning/error/confirm dialogs) |
