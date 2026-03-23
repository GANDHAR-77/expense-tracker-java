# Expense Tracker (Core Java + MySQL CLI, no Maven, no JDBC driver)

This is a medium-level desktop expense tracker built with plain Java Swing. Backend and frontend live in separate folders, and MySQL is accessed **without mysql-connector-j** by shelling out to the `mysql` command-line client.

## Why no mysql-connector-j?
JDBC requires a driver jar. To honor the requirement of ?no mysql-connector-j-8.x.x.jar?, the DAO executes SQL through the `mysql` CLI (`mysql -e "SQL" ...`) and parses the tab-separated output. That means:
- You must have the MySQL client installed and on your PATH.
- Credentials are passed as CLI args; avoid special characters or adjust the code to read from env vars if you prefer.

## Project layout
- `backend/src/Expense.java` ? simple model.
- `backend/src/DatabaseConnection.java` ? wraps `mysql` CLI execution.
- `backend/src/ExpenseDAO.java` ? CRUD + summaries on top of the CLI wrapper.
- `frontend/src/ExpenseTrackerGUI.java` ? Swing UI with gradient look, stats, search, CSV export.
- `build/` ? compiled class files (created after you run `javac`).

## Database prep
1) Ensure MySQL server is running and the `mysql` client is on PATH (`mysql --version`).
2) Create the database (table will be auto-created):
```
mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS expense_tracker;"
```
3) If needed, create a dedicated user and grant rights:
```
mysql -u root -p -e "CREATE USER 'tracker'@'localhost' IDENTIFIED BY 'tracker123';\nGRANT ALL ON expense_tracker.* TO 'tracker'@'localhost';"
```
4) Update credentials in `frontend/src/ExpenseTrackerGUI.java` (line near constructor) if you changed user/password/host.

## Build & run (no Maven)
```
cd expense-tracker
javac -d build backend/src/*.java frontend/src/*.java
java -cp build ExpenseTrackerGUI
```

## Features
- Gradient ?Aura? UI, rounded buttons, compact form panel.
- Add, update, delete expenses; table selection fills the form.
- Keyword search across category/description/tag; refresh to reset.
- Live stats: total spent, top category.
- CSV export of the current table view.
- Automatic table creation on first run.

## Limitations & notes
- Because it uses the MySQL CLI instead of JDBC, inputs are escaped but still less safe than prepared statements; avoid untrusted multi-line text.
- The MySQL client must be available on PATH for every operation; failures will print to stderr.
- If you prefer JDBC later, swap `DatabaseConnection` for a standard driver-based implementation and keep the DAO methods unchanged.
