# Architecture

## Runtime stack

Tempo is built with plain Jakarta Servlets, JSP and JDBC. It uses Java 25, Jakarta Servlet API 6.0.0, Jakarta Servlet JSP JSTL API 3.0.0 with implementation 3.0.1, H2 2.2.224, MySQL Connector/J 8.3.0, HikariCP 6.2.1 and jBCrypt 0.4. It is packaged as a Maven WAR for Tomcat 10.1 and tested with JUnit Jupiter 5.10.2 and JaCoCo Maven plugin 0.8.14.

## Layer diagram

```mermaid
flowchart LR
    Browser[Browser] --> AuthFilter[Auth Filter]
    Browser --> CsrfFilter[CSRF Filter]
    AuthFilter --> Servlet[Servlets]
    CsrfFilter --> Servlet
    Servlet --> Service[Progress Service]
    Servlet --> DAO[DAO Package]
    Service --> DAO
    DAO --> DB[(H2 / MySQL)]
    Listener[App Init Listener] --> Schema[Schema Init]
    Listener --> Thread[Reminder ScheduledExecutor]
    Thread --> DAO
    Schema --> DB
```

## Annotated project tree

```text
src/main/java/com/goaltracker/
├── model/       Entity classes and read-only summary/streak records
├── dao/         PreparedStatement CRUD and transactional database operations
├── service/     Progress and streak calculations using Java streams
├── servlet/     Auth, user, admin and password request handling
├── filter/      Authentication/role and CSRF request filters
├── listener/    Startup seeding, reminders and shutdown lifecycle
├── util/        DB/Hikari pool, schema, validation, password and CSV helpers
└── exception/   Application and validation exception types
src/main/resources/
├── schema.sql   Portable table and index definitions
└── db.properties Default H2 and MySQL configuration
src/main/webapp/
├── css/style.css       Mobile-first shared brand styling
├── favicon.svg         Tempo brand favicon
└── WEB-INF/views/      JSP/JSPF pages and shared fragments
src/test/java/          JUnit unit and H2 integration tests
scripts/                Tomcat launcher and Playwright browser flows/screenshots
docs/                   Architecture, database and UI documentation
```

## Request flow example: logging time

1. The browser submits a POST from `user/dashboard.jsp` to `/user/log/add`.
2. `CsrfFilter` creates or verifies the per-session token and rejects missing/wrong tokens with 403.
3. `AuthFilter` verifies a signed-in user owns the user area.
4. `UserServlet` validates the goal ID, start/end timestamps and duration.
5. `TimeLogDAO.create` obtains a pooled Hikari connection and begins a transaction.
6. The DAO inserts the log and updates goal status if the target is reached.
7. The transaction commits or rolls back on SQL failure.
8. `UserServlet` redirects back to `/user/dashboard`.
9. `ProgressService` recalculates summary and streak values from `GoalDAO` and `TimeLogDAO` results, and the JSP renders the new dashboard.
