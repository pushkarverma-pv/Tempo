# Tempo - Time Management and Goal Setting Tool

[![Build](https://github.com/pushkarverma-pv/Tempo/actions/workflows/build.yml/badge.svg)](https://github.com/pushkarverma-pv/Tempo/actions/workflows/build.yml)

Live demo: `<RENDER_URL>`

Java Servlets + JSP + JDBC web application (Maven WAR, Tomcat 10.1, Java 25 LTS+).
Database: embedded **H2** by default (zero setup) or **MySQL 8** (one line to switch).

**Team:** [Team name] - [Member 1 (leader)], [Member 2], [Member 3], [Member 4]
**Course:** Java Programming, Galgotias University x GUVI-HCL, B.Tech CSE (2029 batch) - Topic 66

## What it does
- **User:** register / sign in, set goals (name, type, target hours, deadline), log time (start, end, goal), see progress bars and a summary, get deadline reminders, export time logs as CSV, and track current and longest activity streaks. Change password at any time. Passwords use BCrypt, with automatic upgrade for existing SHA-256 hashes, and all POST forms are protected by CSRF tokens.
- **Admin:** configure goal types / tracking metric / target cap, add - deactivate - delete accounts, view usage totals and charts.

## Project structure
Tempo follows a layered Java Servlet/JSP architecture: JSP views and filters -> servlets -> progress service -> DAO classes -> JDBC/HikariCP -> H2/MySQL. Startup lifecycle and reminder scheduling are isolated in the listener package. See [docs/architecture.md](docs/architecture.md).

## Database design
The normalized four-table schema separates users, goal types, goals and time logs, with cascading goal/user deletion and indexes for ownership, deadlines and log lookups. See [docs/database.md](docs/database.md).

## UI & responsiveness
The mobile-first interface adapts from 360px through tablet and desktop widths, with wrapped navigation, auto-fit grids, contained table scrolling and responsive charts. See [docs/ui-design.md](docs/ui-design.md).

Default admin (created on first start): `admin@tempo.app` / `Admin@123`
(set the environment variable `ADMIN_PASSWORD` before the first start to use a different password).

## Run it locally

Needs: JDK 25+, Maven, Tomcat 10.1 (Tomcat 9 or older will not work - the code uses `jakarta.*`).

```
mvn clean verify             # runs tests, creates target/tempo.war and the JaCoCo report
```
Copy `target/tempo.war` into Tomcat's `webapps/` folder, start Tomcat, open http://localhost:8080/tempo

The database needs no setup: on first start the app creates its tables (`src/main/resources/schema.sql`),
the starter goal types and the admin account. The H2 data file lives in `~/tempo-data/`.

### Using MySQL instead
1. Create an empty database once: `CREATE DATABASE goal_tracker;`
2. In `src/main/resources/db.properties` comment out the three H2 lines and un-comment the MySQL block (set your password).
3. Rebuild and redeploy. The app creates the tables itself.

Never commit a real password. For hosting use the environment variables `DB_URL`, `DB_USER`, `DB_PASSWORD`, which override the file.

## Host it online (Render, Docker)
The included `Dockerfile` builds the WAR and runs it on Tomcat, so nothing needs installing on your computer.

1. Push this repo to GitHub.
2. On render.com: **New -> Blueprint** (or **New -> Web Service**), pick the repo, runtime **Docker**, plan **Free**.
   Set environment variables `PORT=8080` and `ADMIN_PASSWORD=<your own password>`.
3. Wait for the build (about 5-10 minutes). Render gives you a public `https://....onrender.com` link.

Free-plan notes (check Render's current terms): the service sleeps when idle and takes up to a minute to wake;
with the built-in H2 database the data **resets whenever the service restarts or redeploys** - fine for a demo.
To keep data permanently, create a free hosted MySQL (for example Aiven or TiDB Cloud) and add the env vars
`DB_URL` (format `jdbc:mysql://HOST:PORT/DBNAME?sslMode=REQUIRED`), `DB_USER`, `DB_PASSWORD`.

## Tests
Run `mvn clean test` to execute the JUnit 5 test suite. It covers:
- Unit tests: `GoalTest`, `ProgressServiceTest`, `JsonUtilTest`, `PasswordUtilTest`, `ValidatorTest`, `CsrfUtilTest`, and `CsvUtilTest`.
- H2 DAO integration tests: `UserDAOTest`, `GoalDAOTest`, `GoalTypeDAOTest`, and `TimeLogDAOTest`.

The test database is an in-memory H2 instance and is cleaned between tests. `mvn clean verify` writes the coverage report to `target/site/jacoco/index.html`.
Coverage: **45.21% line coverage** in the latest `mvn clean verify` run.

## Screenshots
![Tempo user dashboard](docs/screenshots/user-dashboard-desktop.png)
![Tempo admin dashboard](docs/screenshots/admin-dashboard-desktop.png)
![Tempo user dashboard on mobile](docs/screenshots/user-dashboard-mobile.png)

Additional page screenshots are stored in `docs/screenshots/`. Generate or refresh them with `node scripts/screenshots.cjs` while Tempo is running locally.

## Rubric B mapping
| Rubric item | Where in the code |
|---|---|
| Problem understanding and solution design | Topic 66 requirements; layered packages (model / dao / service / servlet); `schema.sql` |
| Core Java: OOP | `BaseEntity` (abstract) -> `User`, `Goal`, `GoalType`, `TimeLog`; `CrudDao<T>` interface; polymorphic `describe()` |
| Core Java: Collections | `ProgressService` (streams, `groupingBy` into `TreeMap`), `LinkedHashMap` chart data, `ConcurrentHashMap` reminders |
| Core Java: Exceptions | `AppException` -> `ValidationException`; `Validator` |
| Core Java: Threads and logging | `AppInitListener` - cleanly shut down `ScheduledExecutorService`; `java.util.logging` for lifecycle, reminders, authentication and database errors |
| Database design and connectivity | Four-table normalized `schema.sql`; HikariCP pooling in `DBUtil`; H2/MySQL switch and environment overrides; indexes and transactional DAO operations |
| JDBC and transactions | `dao/*` - create/find/update/delete with pooled `PreparedStatement`; transactional `UserDAO.delete` and `TimeLogDAO.create/update/delete`; H2 DAO integration tests |
| Authentication and security | BCrypt with legacy SHA-256 migration in `PasswordUtil`; per-session CSRF tokens in `CsrfFilter`; `AuthFilter` role checks; password changes for users and admins |
| User features | `UserServlet` - CSV export and streak summaries through `ProgressService` |
| Servlets and web integration | `AuthServlet`, `UserServlet`, `AdminServlet`, `PasswordServlet`, `HttpSession`, JSP + JSTL |
| UI design and responsiveness | Mobile-first CSS variables, 360/768/1280 layouts, accessible forms, contained tables, responsive Chart.js charts and labelled navigation |
| Code quality and testing | JUnit 5 unit and DAO integration tests; JaCoCo report at `target/site/jacoco/index.html`; GitHub Actions `mvn -B clean verify` |
