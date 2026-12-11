# CSS153 Group 6 • BookLatan Part B
The application baseline is TomTaruc/Booklatan at fb840e01acceb9eaa88d6f5294693aaf4a407033. The application repository and its credentials are excluded from this package. Use synthetic accounts only.

## Isolated checks
JDK 21, the production source and the two dependency JARs in BookLatan/dist/lib suffice. From this directory run `bash isolated.sh ../Booklatan`. The script creates an isolated working directory and test configuration, compiles the original application source, and runs the same BC-01, BC-02 and GD-02 case bodies used by JUnit. It returns failure on an unmet assertion. The JDBC test double supplies controlled account rows. It does not check the MySQL engine. The overdue test isolates the write operation and runs the actual LoanDAO logic.

## Full suite
Use JDK 21, Maven, a graphical desktop and a disposable local MySQL 8 instance initialized with lower_case_table_names=1. Use an English Swing locale. Place the Booklatan checkout next to this directory or set -Dbooklatan.src to the absolute BookLatan/src path. Copy the checkout’s BookLatan/src/Images directory into this project's src/Images for the desktop runs.

1. Execute fixture/schema.sql in a new local instance as its setup account. It creates booklatan_sqa from table definitions at fb840e0, adds a loan status column, supplies a default library ID, six views and the seven procedures exercised by these tests. These additions are test infrastructure. Treat behavior provided solely by a fixture procedure as fixture-specific. Keep this schema distinct from an untouched dump used for installation checks.
2. Grant a local test user SELECT, INSERT, UPDATE, DELETE and EXECUTE on booklatan_sqa. Place DB_URL=jdbc:mysql://localhost:3306/booklatan_sqa, DB_USER and DB_PASSWORD in a local .env in this directory. Keep this file private. The suite verifies the fixture marker and reseeds the disposable tables before every integration or screen test. Run tests sequentially.
3. For the three isolated JUnit methods, run `DB_URL=jdbc:sqa:accounts mvn -Dtest=IsolatedTest test` in a POSIX shell. On other systems set DB_URL for that process. Archive the Surefire results before the next command. The bundled standalone runner needs no Maven.
4. With the fixture URL restored, run `mvn -Dtest=DatabaseTest,ScreenTest test`. The nine database/controller tests and three AssertJ Swing screen tests share the same seed script. Some controller tests open dialogs. Retain the Surefire XML, failures and environment version. Treat a missing XML report, process exit during a DAO error, uninitialized database or graphical setup failure as blocked. Three UI scripts exercise the normal LoginController. BC-06 separately covers the Main startup entry point.
5. For the six manual procedures use the Part B document. Reset the disposable data before each independent scenario. For testing the baseline database import, use a distinct schema from the compatibility fixture and record which schema was used.

## Evidence
isolated-run.txt records the available Java runner. The Java build and the raw evidence tables are under evidence/. Review outcome totals separately from test design coverage. The team reviews and acceptance signatures require the actual participants.
