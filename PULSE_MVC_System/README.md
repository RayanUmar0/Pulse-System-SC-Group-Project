# PULSE MVC System

Java Swing desktop application for PULSE, a health information and appointment system. One role-based dashboard for Patients, Doctors, Lab Technicians and Administrators, built with MVC and split into one folder per group member.

## Project structure

```text
src/main/java/pulse/
  Main.java        starts the app (migrations, starter data, theme, main window)
  AppScreens.java  which screens each role sees
  common/          shared code: db, session, validation, result, theme, view, model, auth, home, lookup, account
  huzaifa/         view/ controller/ model/  Search Doctor, Doctor Profile, Patient Profile, Online Diagnosis
  mujeeb/          view/ controller/ model/  Search Lab Test, Upload/View Lab Results, Manage User Accounts
  rayan/           view/ controller/ model/  Make Appointment, Schedule, Make Payment, Disease Information
src/test/java/     ValidatorTest, DatabaseCheck, EndToEndCheck
database/schema.sql          full schema for a fresh install
database/migrations/         numbered changes for an existing database (never drop data)
config/                      db.properties (local, ignored by Git) and db.properties.example
lib/                         MySQL Connector/J
docs/                        architecture, use cases, validation, theme, decisions, member guides, Roman Urdu walkthrough
legacy/src-before-restructure  the previous code, kept for reference
```

## Setup

1. Start MySQL.
2. **New database only:** `mysql -u YOUR_MYSQL_USERNAME -p < database/schema.sql`
3. Copy `config/db.properties.example` to `config/db.properties` and fill in your MySQL user and password.
4. **Existing database:** run `./migrate.sh`. It applies each file in `database/migrations/` once and records it in `schema_migration`. The app also does this on start. It never drops, truncates or re-seeds data.
5. On first start with no administrator, use **First administrator setup** on the sign-in screen.

## Run and check

```bash
./run.sh          # compile and start the app (Java 21)
./compile.sh      # compile only
./test.sh         # validation unit checks
./db-check.sh     # confirms all 21 tables are readable
./db-view.sh      # read-only look inside: table counts, `./db-view.sh users`, `./db-view.sh <table>`
./e2e-check.sh    # runs every use case through the controllers; its test rows (named "Zz…") are removed afterwards
```

`./test.sh` includes the lab booking time boundaries (07:59, 08:00, 19:59, 20:00). `./e2e-check.sh` applies any pending safe migrations, then exercises blank inputs, no-result searches, cash demo payment and two simultaneous attempts to book the same doctor slot. It creates temporary `e2e-*` users and `Zz…` data and removes them at the end.

## Dashboard per role

- **Patient:** Search Doctor, Book Appointment, My Appointments, Search Lab Tests, My Lab Results, Make Payment (demo), Consultation History, Disease Information, My Profile
- **Doctor:** My Doctor Profile, Define Schedule, My Appointments, Online Diagnosis, Patient Lab Results, Consultation History, Disease Information
- **Lab Technician:** Upload Lab Results
- **Administrator:** Manage User Accounts, Laboratories, Lab Test Catalogue, Manage Diseases, Lookup Lists

Every role also has a Home page with live counts from the database.

## Documentation

| File                                     | What it explains                                                                                      |
| ---------------------------------------- | ----------------------------------------------------------------------------------------------------- |
| `docs/ARCHITECTURE.md`                   | MVC layers, folders, one request step by step                                                         |
| `docs/USE_CASE_MAP.md`                   | every use case → view → controller → model (SQL)                                                      |
| `docs/DOMAIN_MODEL.md`                   | domain concepts, entities, tables, statuses                                                           |
| `docs/VALIDATION_RULES.md`               | every input and business rule                                                                         |
| `docs/THEME.md`                          | colours, fonts, sizes and the layout of every screen                                                  |
| `docs/REDESIGN_ROMAN_URDU.md`            | what the redesign changed and why (SQL in domain classes, dynamic lists, new features), in Roman Urdu |
| `docs/GAP_MAP.md`                        | what changed from the old code                                                                        |
| `docs/CONFLICTS_AND_DECISIONS.md`        | where the documents differed and what was chosen                                                      |
| `docs/members/*/README.md`               | each member's use cases in detail                                                                     |
| `docs/PROJECT_WALKTHROUGH_ROMAN_URDU.md` | the whole project in simple Roman Urdu                                                                |
| `docs/VIVA_GUIDE_ROMAN_URDU.md`          | viva preparation: workflow, MVC path, SQL files, DB connection, questions                             |
| `docs/BLACK_BOX_TESTING_GUIDE_ROMAN_URDU.md` | manual black-box testing steps, blank-input cases, boundaries, concurrency and pass/fail recording |

Payments are a **demo**: nothing is sent to a real bank or wallet.
