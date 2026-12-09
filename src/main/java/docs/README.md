# Health and Fitness Club Management System

COMP 3005 Final Project | Fall 2026

A console-based database application for managing a fitness club. The system uses Java, Hibernate ORM and PostgreSQL to support member, trainer and administrative operations, with persistent records, role-specific menus and scheduling validation.

**Team:** Prisha Jecintho Vijayakumar (Person A), Harnoor Kamboj (Person B), Siffat Rattan (Person C)

## Demo video
- Playlist Link: https://www.youtube.com/playlist?list=PLGLYcznx3iB0
- Part 1: [https://youtu.be/6zjsC-VcVq4](https://youtu.be/6zjsC-VcVq4)
- Part 2: https://youtu.be/kfnrNW57b-4
- Part 3: https://youtu.be/A58ouyANUTU

All parts are unlisted on YouTube and viewable without signing in.

## Features

| Role | Operations |
| --- | --- |
| Member | Registration, profile management, fitness goal management, time-stamped health history, personal dashboard, PT booking/rescheduling/cancellation, group class browsing and registration |
| Trainer | View/add/update availability, view PT and class schedules, case-insensitive lookup of assigned members and their goals/latest metrics |
| Admin | Room availability and reservations, equipment maintenance tracking, group class management, invoice generation and simulated payments |

Member login uses email only; trainer and admin identities are selected in the CLI. Role separation is implemented through menus and service logic, not production authentication. Payments are simulated; no real payment information or gateway is involved.

## Technology and requirements

- Java JDK 17 or newer (the Maven project targets Java 17)
- Apache Maven 3.9.x, or IntelliJ IDEA with Maven support
- PostgreSQL (tested with PostgreSQL 17), running locally or on an accessible server
- Hibernate ORM 6.4.4.Final and PostgreSQL JDBC driver 42.7.3 (downloaded by Maven)
- pgAdmin 4 is optional for inspecting the database and verifying results

## Setup and execution

### 1. Obtain the project

Clone the repository if you have access, or extract the submitted source archive. Open a terminal in the project root (the folder containing `pom.xml`).

```sh
git clone https://github.com/NovaJeci/COMP3005_Fitness_Club.git
cd COMP3005_Fitness_Club
git switch master
```

### 2. Create an empty PostgreSQL database

In pgAdmin, connect to your PostgreSQL server, open the Query Tool on the `postgres` database, and run:

```sql
CREATE DATABASE fitness_club;
```

Alternatively, use pgAdmin's Create Database dialog. If a `fitness_club` database already exists from an older version of the schema, drop it first or create a new empty database under a different name (and use that name in `db.url` in step 3). The account used below must have permission to create tables, views, indexes, functions and triggers in the chosen database.

### 3. Configure the connection

Copy `db.properties.example` to `db.properties` in the project root.

Windows PowerShell:

```powershell
Copy-Item db.properties.example db.properties
```

macOS/Linux:

```sh
cp db.properties.example db.properties
```

Edit `db.properties` with your own connection information:

```properties
db.url=jdbc:postgresql://localhost:5432/fitness_club
db.user=postgres
db.password=CHANGE_ME
```

Replace `CHANGE_ME` with your PostgreSQL password. Change the hostname, port, database or username if necessary. Do not commit `db.properties`; it is excluded by `.gitignore`.

### 4. Build and run

From the project root:

```sh
mvn compile exec:java
```

If your Maven installation selects an older compiler plugin that does not recognize the Java release setting, use:

```sh
mvn org.apache.maven.plugins:maven-compiler-plugin:3.13.0:compile exec:java
```

Alternatively, open `pom.xml` as a Maven project in IntelliJ IDEA, select a JDK of at least version 17, load the Maven dependencies and run `src/main/java/app/Main.java`. Set the run configuration's working directory to the project root so that `db.properties` can be found.

### 5. Database initialization

On startup, `HibernateUtil` creates the session factory. Hibernate uses the annotated entity classes and `hibernate.hbm2ddl.auto=update` to generate the schema. `DbSetup.run()` then installs the dashboard view, the room overlap trigger and additional indexes. `Main` runs the member, facilities, trainer, class and demonstration seeders to populate representative data through ORM operations.

No manual table DDL or sample-data DML scripts are needed. A fresh database is required for the first run, because Hibernate's update setting is not a full schema migration tool (for example, it cannot add `NOT NULL` columns to tables that already contain rows). Seeders use existing-record checks; restarting does not reset demonstration data or move existing bookings to new dates.

## Using the application

Select an option from the main menu:

```text
=== Health and Fitness Club ===
1. Member
2. Trainer
3. Admin
0. Exit
```

Sample identities (from the seeders):

| Role | Example |
| --- | --- |
| Member | `aisha.khan@example.com` (select Member, then Log in) |
| Member | `daniel.chen@example.com` |
| Trainer | Jamie Lee (`jamie@fitnessclub.example`); select the displayed trainer ID |
| Admin | Alex Morgan (`admin@fitnessclub.example`); select the displayed admin ID |

A fresh database includes Main Gym (30), Studio (15), Training Room (8), equipment, example health data, invoices/payments and maintenance records. The class seeder creates Morning Yoga, HIIT Blast, Spin Class (capacity 2, initially full) and Pilates (capacity 12, initially open). Jamie's initial recurring availability is 08:00 to 20:00 daily. The PT seeder attempts to create sample sessions for the next day; it skips bookings that fail validation. Use the displayed IDs and future dates rather than assuming they are always identical to the demo.

## Project structure

```text
COMP3005_Fitness_Club/
|-- pom.xml
|-- db.properties.example
|-- docs/
|   |-- ERD.pdf                 # ER diagram, relational mapping, 3NF normalization
|   `-- ER Diagram.png         # ER diagram as png
     -- README.md
`-- src/main/
    |-- java/
    |   |-- app/                # Main, role menus, input, data seeders
    |   |-- models/             # 16 table entities, read-only dashboard mapping, enums
    |   |-- services/           # Business logic, persistence and HQL queries
    |   `-- util/               # HibernateUtil, Tx, DbSetup, BusinessRuleException
    `-- resources/
        `-- hibernate.cfg.xml   # Hibernate configuration and entity mappings
```

## Database design and ORM

The relational design has 16 base tables and 18 direct relationships. Member-to-class registrations use an associative table, while group classes and PT sessions reference `room_booking` to centralize room and time information. The ER diagram, relational mapping and normalization analysis are documented in `docs/ERD.pdf`.

Hibernate annotations (`@Entity`, `@Id`, `@ManyToOne`, `@OneToOne`, `@JoinColumn`, `@Check`, `@Index`) define the entity mappings and constraints. Services use Hibernate sessions, `persist`, `find`, HQL and managed-entity updates for application data operations. The shared `Tx` helper commits successful transactions and rolls back failures. Pessimistic locks (`PESSIMISTIC_WRITE`) help coordinate conflicting registrations, room reservations and payments. PostgreSQL-specific view, trigger and expression-index definitions are installed through native SQL in `DbSetup.java`.

### Advanced SQL features

- **View:** `member_dashboard_view` combines the latest health metric and the active goal for each member and metric type. `MemberDashboardRow` maps it using `@Immutable` and `@Subselect`. The class count, upcoming classes and upcoming PT sessions on the dashboard come from separate HQL queries.
- **Trigger:** `room_overlap_guard` runs before INSERT or UPDATE of `room_booking`. Its function checks overlapping scheduled bookings for the same room, locks the room row and rejects conflicts.
- **Indexes:** Hibernate `@Index` annotations create `idx_member_email`, `idx_member_last_name` and `idx_metric_member_type_time`. `DbSetup` adds `idx_member_lower_first_name` and `idx_member_lower_last_name` (B-tree expression indexes for case-insensitive name lookups) and `idx_room_booking_lookup`, a composite index on `(room_id, status, start_time, end_time)` for scheduling queries.

## Validation and testing

Representative manual tests performed using the Java CLI and PostgreSQL during development and integration include:

| Scenario | Observed result |
| --- | --- |
| Member registration with a duplicate or malformed email | Rejected; no row inserted |
| Fitness goal with a past or current target date | Rejected |
| Replacing an active goal for the same metric | Old goal marked ABANDONED, new goal ACTIVE |
| Health metric that is non-numeric or out of range | Rejected; valid entries are inserted as new time-stamped rows |
| Group class creation, update and rescheduling | Accepted valid requests; updated class and booking records |
| Excessive class capacity or trainer schedule conflict | Rejected; failed capacity test left no room booking |
| Duplicate registration or full class | Rejected |
| PT scheduling outside trainer availability or during an existing class | Rejected |
| PT cancellation | Session and room booking both cancelled; repeated cancellation rejected |
| Trainer search | Uppercase and lowercase searches returned the matching assigned member; unassigned sample search returned no matches |
| Room overlap trigger | Direct conflicting INSERT rejected by PostgreSQL; subsequent overlap query returned zero rows |
| Billing | $130 invoice, $50 and $80 completed payments, $20 failed payment excluded; overpayment rejected |
| Index verification | Individual name queries used index scans; room lookup used an index-only scan in the tested plan |

The trainer full-name substring lookup used a sequential member scan in the tested plan; the separate name indexes do not directly support that concatenated substring expression. These are observed manual tests, not a claim of exhaustive automated or concurrent testing.

## Submission

The final source, this README, the ERD report (`docs/ERD.pdf`) and the video links above are the submission materials.
