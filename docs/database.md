# Database design

## Entity relationship diagram

```mermaid
erDiagram
    USERS ||--o{ GOALS : owns
    GOAL_TYPES o|--o{ GOALS : categorizes
    GOALS ||--o{ TIME_LOGS : contains

    USERS {
        INT id PK
        VARCHAR_100 name
        VARCHAR_150 email UK
        VARCHAR_200 password_hash
        VARCHAR_10 role
        BOOLEAN active
        TIMESTAMP created_at
    }
    GOAL_TYPES {
        INT id PK
        VARCHAR_60 name UK
        VARCHAR_100 metric
        INT max_target_hours
    }
    GOALS {
        INT id PK
        INT user_id FK
        INT goal_type_id FK
        VARCHAR_100 name
        DECIMAL_7_2 target_hours
        DATE deadline
        VARCHAR_10 status
        TIMESTAMP created_at
    }
    TIME_LOGS {
        INT id PK
        INT goal_id FK
        DATETIME start_time
        DATETIME end_time
        INT duration_minutes
    }
```

## Data dictionary

### users
| Column | Type | Constraints | Meaning |
|---|---|---|---|
| id | INT | PRIMARY KEY, auto increment | Unique account identifier |
| name | VARCHAR(100) | NOT NULL | Display name |
| email | VARCHAR(150) | NOT NULL, UNIQUE | Login address and account key |
| password_hash | VARCHAR(200) | NOT NULL | BCrypt hash or legacy SHA-256 migration hash |
| role | VARCHAR(10) | NOT NULL, CHECK ADMIN/USER | Controls dashboard permissions |
| active | BOOLEAN | NOT NULL, default TRUE | Whether login is allowed |
| created_at | TIMESTAMP | default CURRENT_TIMESTAMP | Account creation time |

### goal_types
| Column | Type | Constraints | Meaning |
|---|---|---|---|
| id | INT | PRIMARY KEY, auto increment | Unique goal category |
| name | VARCHAR(60) | NOT NULL, UNIQUE | Category name |
| metric | VARCHAR(100) | NOT NULL | Human-readable tracking metric |
| max_target_hours | INT | NOT NULL, default 500 | Maximum hours allowed for a goal |

### goals
| Column | Type | Constraints | Meaning |
|---|---|---|---|
| id | INT | PRIMARY KEY, auto increment | Unique goal |
| user_id | INT | NOT NULL, FK to users(id), CASCADE | Goal owner |
| goal_type_id | INT | NULL, FK to goal_types(id), SET NULL | Optional configured category |
| name | VARCHAR(100) | NOT NULL | Goal title |
| target_hours | DECIMAL(7,2) | NOT NULL | Target duration |
| deadline | DATE | NOT NULL | Completion deadline |
| status | VARCHAR(10) | NOT NULL, CHECK ACTIVE/COMPLETED | Automatic completion state |
| created_at | TIMESTAMP | default CURRENT_TIMESTAMP | Creation time |

### time_logs
| Column | Type | Constraints | Meaning |
|---|---|---|---|
| id | INT | PRIMARY KEY, auto increment | Unique time entry |
| goal_id | INT | NOT NULL, FK to goals(id), CASCADE | Goal receiving the time |
| start_time | DATETIME | NOT NULL | Start timestamp |
| end_time | DATETIME | NOT NULL | End timestamp |
| duration_minutes | INT | NOT NULL, checked by end > start | Stored duration for reporting |

## Relationships and deletion

One user may own many goals. Deleting a user cascades through their goals and all their time logs; `UserDAO.delete` performs these deletions in one transaction. Goal types may classify many goals, but deleting a type sets `goal_type_id` to `NULL` rather than deleting goals. Deleting a goal cascades to its time logs, and deleting a time log re-evaluates whether the goal remains completed.

## Third normal form

The schema is in 3NF: entities are separated by meaning, no repeating groups are stored, and non-key attributes depend on the primary key of their table. The derived goal progress and streak values are calculated from `goals` and `time_logs`, rather than stored redundantly.

## Indexes

- `idx_goals_user_id`: speeds `findByUser` and user-delete lookup by owner.
- `idx_goals_deadline`: speeds deadline/reminder date filtering.
- `idx_time_logs_goal_id`: speeds log lookup, sums and deletion cascades.
- `idx_time_logs_start_time`: speeds 7-day charts and streak-oriented date queries.

`schema.sql` creates each plain index. `SchemaInit` checks database metadata before executing index statements, making startup idempotent for H2 in MySQL mode and MySQL 8.

## Connectivity

`DBUtil` loads `db.properties`, applies the `tempo.*` test properties, then environment overrides `DB_URL`, `DB_USER`, and `DB_PASSWORD`. It creates a HikariCP pool sized by `db.pool.maximum`, `db.pool.minimum`, `db.pool.connectionTimeout`, `db.pool.idleTimeout`, and `db.pool.maxLifetime`. DAOs obtain pooled connections, use `PreparedStatement` parameters, and perform transaction control where required. H2 is the default; changing to a MySQL URL switches the JDBC driver and pool target. `AppInitListener.contextDestroyed` closes the pool and then cleanly shuts down the H2 file database.
