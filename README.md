<div align="center">

# 🩺 PULSE

### Health Information & Appointment System

**Find a doctor · Book an appointment · Book a lab test · Pay · Read your reports — in one desktop app**

![Java](https://img.shields.io/badge/Java-21-127799?style=for-the-badge&logo=openjdk&logoColor=white)
![Swing](https://img.shields.io/badge/UI-Java%20Swing-14425E?style=for-the-badge)
![MySQL](https://img.shields.io/badge/Database-MySQL%208-127799?style=for-the-badge&logo=mysql&logoColor=white)
![Architecture](https://img.shields.io/badge/Architecture-MVC-14425E?style=for-the-badge)
![Tests](https://img.shields.io/badge/checks-54%20unit%20%2B%2090%20end--to--end-127799?style=for-the-badge)

Software Construction · Fall 2026 · **Group 10**

[Quick start](#-quick-start) ·
[Screens](#-a-tour-of-the-screens) ·
[Architecture](#-architecture-mvc) ·
[Use cases](#-use-cases-by-member) ·
[Database](#-database) ·
[Testing](#-testing) ·
[Docs](#-documentation)

<img src="PULSE_MVC_System/docs/screenshots/patient_00_home.png" alt="PULSE patient home dashboard" width="860">

</div>

---

## 📌 What is PULSE?

PULSE is a **Java Swing desktop application connected to MySQL**. Four kinds of users sign in through **one sign-in screen** and each
gets a **dashboard made for their role**:

| Role | What they can do |
|---|---|
| 🧑 **Patient** | Search doctors, book / cancel appointments, search and book lab tests, pay fees (demo), read lab reports and consultation history, read disease information, keep a profile |
| 🩺 **Doctor** | Keep a professional profile, define a schedule of free slots, see appointments, record online consultations with diagnosis and prescription, view patients' lab results |
| 🧪 **Lab Technician** | Upload lab reports (PDF / PNG / JPG) for tests booked at their own laboratory |
| 🛡️ **Administrator** | Manage user accounts and roles, laboratories, the lab test catalogue, disease information and every dropdown list |

### ✨ Highlights

- **Clean MVC**: every screen is *View → Controller → Model → MySQL*. Views never contain SQL.
- **SQL inside the domain classes**: `DoctorProfile.search(...)`, `Appointment.book(...)`, `Payment.insert(...)`, as the course asked.
- **Nothing hard-coded**: specialties, cities, test categories and payment methods live in database tables. A new value is added from the app, not in code.
- **Full validation**: every input is checked in one `Validator` class; wrong fields turn red with the reason underneath.
- **Safe by design**: prepared statements everywhere (no SQL injection), PBKDF2 password hashing, row locking so two patients can never book the same slot.
- **Friendly UI**: role dashboard, clickable summary cards, "Up next" list, table filters, character counters, and a confirm / success / error **popup** for every important action.

---

## 🚀 Quick start

> **You need:** Java 21 (JDK) and MySQL 8. Commands below are for Linux / macOS / Git Bash.

```bash
git clone https://github.com/mujeebarshad007/Group-10--SC_ProjectFall26.git
cd Group-10--SC_ProjectFall26/PULSE_MVC_System
```

**1. Create the database (first time only)**

```bash
mysql -u YOUR_MYSQL_USERNAME -p < database/schema.sql
```

**2. Tell PULSE how to connect**

```bash
cp config/db.properties.example config/db.properties
```

Open `config/db.properties` and put your own MySQL username and password in it.
This file is ignored by Git, so your password never goes to GitHub.

**3. Run**

```bash
./run.sh
```

**4. First sign-in**

On a fresh database there is no administrator yet, so the sign-in screen shows **"First administrator setup"**.
Create the admin there, then sign in. Patients and doctors can register themselves with
**"Create a patient or doctor account"**. Lab technicians are created by the admin.

<details>
<summary><b>🛠️ Already have an older PULSE database?</b></summary>

Run:

```bash
./migrate.sh
```

It applies the files in `database/migrations/` **once each** and remembers them in the `schema_migration` table.
Migrations only add tables and columns; they never drop, truncate or overwrite data. The app also runs them on start.

</details>

<details>
<summary><b>❓ Something does not work?</b></summary>

| Problem | Fix |
|---|---|
| "Could not connect to the database" | Is MySQL running? Are the username and password in `config/db.properties` correct? |
| A table is missing | Run `./migrate.sh` |
| `./run.sh: Permission denied` | Run `chmod +x *.sh` once |
| Want to see what is stored | Run `./db-view.sh` (read only, see [Database](#-database)) |

</details>

---

## 🖼️ A tour of the screens

<details open>
<summary><b>🔐 Sign in</b></summary>
<br>
<img src="PULSE_MVC_System/docs/screenshots/00_signin.png" alt="Sign in screen" width="820">
</details>

<details>
<summary><b>🧑 Patient screens</b> (click to open)</summary>
<br>

| Search Doctor | Book Appointment |
|---|---|
| <img src="PULSE_MVC_System/docs/screenshots/patient_01_search-doctor.png" width="420"> | <img src="PULSE_MVC_System/docs/screenshots/patient_02_book-appointment.png" width="420"> |
| **Search Lab Tests** | **Make Payment (demo)** |
| <img src="PULSE_MVC_System/docs/screenshots/patient_04_search-lab-test.png" width="420"> | <img src="PULSE_MVC_System/docs/screenshots/patient_06_make-payment.png" width="420"> |
| **My Appointments** | **My Profile** |
| <img src="PULSE_MVC_System/docs/screenshots/patient_03_my-appointments.png" width="420"> | <img src="PULSE_MVC_System/docs/screenshots/patient_09_patient-profile.png" width="420"> |

</details>

<details>
<summary><b>🩺 Doctor screens</b></summary>
<br>

| Home | My Doctor Profile |
|---|---|
| <img src="PULSE_MVC_System/docs/screenshots/doctor_00_home.png" width="420"> | <img src="PULSE_MVC_System/docs/screenshots/doctor_01_doctor-profile.png" width="420"> |
| **Define Schedule** | **Online Diagnosis** |
| <img src="PULSE_MVC_System/docs/screenshots/doctor_02_schedule.png" width="420"> | <img src="PULSE_MVC_System/docs/screenshots/doctor_04_online-diagnosis.png" width="420"> |

</details>

<details>
<summary><b>🧪 Lab Technician screens</b></summary>
<br>

| Home | Upload Lab Results |
|---|---|
| <img src="PULSE_MVC_System/docs/screenshots/tech_00_home.png" width="420"> | <img src="PULSE_MVC_System/docs/screenshots/tech_01_upload-results.png" width="420"> |

</details>

<details>
<summary><b>🛡️ Administrator screens</b></summary>
<br>

| Home | Manage User Accounts |
|---|---|
| <img src="PULSE_MVC_System/docs/screenshots/admin_00_home.png" width="420"> | <img src="PULSE_MVC_System/docs/screenshots/admin_01_accounts.png" width="420"> |
| **Laboratories** | **Dropdown Lists** |
| <img src="PULSE_MVC_System/docs/screenshots/admin_02_laboratories.png" width="420"> | <img src="PULSE_MVC_System/docs/screenshots/admin_05_lookups.png" width="420"> |

</details>

<details>
<summary><b>💬 Popups for important actions</b></summary>
<br>

| Confirm | Success | Error |
|---|---|---|
| <img src="PULSE_MVC_System/docs/screenshots/popup_confirm.png" width="270"> | <img src="PULSE_MVC_System/docs/screenshots/popup_success.png" width="270"> | <img src="PULSE_MVC_System/docs/screenshots/popup_error.png" width="270"> |

</details>

All 34 screenshots are in [`PULSE_MVC_System/docs/screenshots`](PULSE_MVC_System/docs/screenshots).

---

## 🏗️ Architecture (MVC)

```mermaid
flowchart LR
    U([👤 User]) --> V["<b>View</b><br/>Swing panel<br/><i>reads the form, shows the answer</i>"]
    V --> C["<b>Controller</b><br/>role check + Validator<br/><i>use case rules</i>"]
    C --> M["<b>Model</b><br/>domain class + its SQL functions<br/><i>PreparedStatement, transactions</i>"]
    M --> DB[(MySQL<br/>pulse_system)]
    DB --> M
    M -- domain objects --> C
    C -- "Result&lt;T&gt;<br/>ok / fail / invalid fields" --> V
```

| Layer | Folder | Does | Never does |
|---|---|---|---|
| **View** | `*/view/` | Builds the screen, reads what the user typed, shows messages, red fields and popups | SQL, business rules |
| **Controller** | `*/controller/` | Checks the user's role, validates every input, applies the use case rules, returns a `Result<T>` | Swing code, SQL |
| **Model** | `*/model/` | Domain class: its fields **and** its static SQL functions | Swing code |

### 🔄 One request, step by step — *a patient books an appointment*

```mermaid
sequenceDiagram
    actor P as Patient
    participant V as BookAppointmentPanel (View)
    participant C as AppointmentController
    participant M as Appointment (Model)
    participant DB as MySQL
    P->>V: picks a free slot, clicks "Confirm appointment"
    V->>P: popup "Book this appointment?"
    P->>V: Yes, book it
    V->>C: bookSlot(slotId, type, symptoms)
    C->>C: role = PATIENT? symptoms ≤ 200 chars?
    C->>M: Appointment.book(...)
    M->>DB: SELECT slot ... FOR UPDATE (lock)
    M->>DB: INSERT doctor_appointment, UPDATE slot = BOOKED
    DB-->>M: commit
    M-->>C: appointment id
    C-->>V: Result.ok("Appointment #12 confirmed")
    V->>P: ✅ popup "Appointment booked"
```

<details>
<summary><b>📂 Folder structure</b></summary>

```text
PULSE_MVC_System/
├── run.sh  compile.sh  test.sh  db-check.sh  db-view.sh  e2e-check.sh  migrate.sh
├── config/db.properties.example      copy to db.properties (ignored by Git)
├── database/
│   ├── schema.sql                    full schema for a fresh install
│   └── migrations/                   001_lookup_tables.sql, 002_payment_method.sql
├── lib/                              MySQL Connector/J
├── docs/                             architecture, use cases, validation, theme, viva guides, screenshots
└── src/main/java/pulse/
    ├── Main.java                     start: migrations → starter data → theme → main window
    ├── AppScreens.java               which screens each role sees
    ├── common/                       shared by everyone
    │   ├── db/                       DatabaseConnection, MigrationRunner, DbErrors
    │   ├── session/                  Role, SessionContext, PasswordHasher (PBKDF2)
    │   ├── validation/               Validator (every input rule)
    │   ├── result/                   Result<T>
    │   ├── theme/                    Theme, UiFactory, PulseLogo
    │   ├── view/                     MainFrame, BasePanel, FormGrid, DataTable, Popup, ...
    │   ├── model/                    User, LookupItem, LookupList, Location, Dashboard, StarterData
    │   └── auth/ home/ lookup/ account/
    ├── huzaifa/   view/ controller/ model/
    ├── mujeeb/    view/ controller/ model/
    └── rayan/     view/ controller/ model/
```

</details>

<details>
<summary><b>🧩 Why is the SQL inside the domain classes?</b></summary>

Our instructor asked for the SQL functions to be in the domain classes. So each class in a `model/` folder has two parts:

```java
public class DoctorProfile {
    // 1. Data: the fields of the domain concept
    private String fullName;
    private BigDecimal consultationFee;
    ...

    // 2. SQL functions of this domain class (Model). Controllers call them as DoctorProfile.method(...)
    public static List<DoctorProfile> search(long specialtyId, String city, ...) throws SQLException { ... }
    public static void update(DoctorProfile profile) throws SQLException { ... }
}
```

This is the **Active Record** style. MVC stays clean: the View has no SQL, the Controller only calls
`DoctorProfile.update(profile)`, and the Model has no Swing code.

</details>

---

## 👥 Use cases by member

<details open>
<summary><b>Huzaifa</b> — doctors, profiles and online diagnosis</summary>

| Use case | Role | Model (SQL) |
|---|---|---|
| Search Doctor (any single filter works; all doctors by default) | Patient | `DoctorProfile.search` |
| Manage Doctor Profile (with live "how patients see you" preview) | Doctor | `DoctorProfile.update` |
| Manage Patient Profile | Patient | `PatientProfile.update` |
| Online Diagnosis (attendance, diagnosis, prescription) | Doctor | `Consultation.save` |
| Consultation History | Patient, Doctor | `Consultation.findHistoryOfPatient / OfDoctor` |

</details>

<details>
<summary><b>Mujeeb</b> — lab tests, reports and accounts</summary>

| Use case | Role | Model (SQL) |
|---|---|---|
| Search & Book Lab Test | Patient | `LabTest.search`, `LabTestRecord.book` |
| Upload Lab Test Result (PDF / PNG / JPG, max 5 MB) | Lab Technician | `LabResult.insert` |
| View Lab Results | Patient, Doctor | `LabResult.findByPatient` |
| Manage User Accounts (with change log) | Admin | `UserAccount.create / update / setStatus` |
| Laboratories, Lab Test Catalogue | Admin | `Laboratory`, `LabTest` |

</details>

<details>
<summary><b>Rayan</b> — schedules, appointments, payments and diseases</summary>

| Use case | Role | Model (SQL) |
|---|---|---|
| Define / Update Schedule (live slot preview) | Doctor | `ScheduleSlot.insertSlots` |
| Book Appointment (row lock, no double booking) | Patient | `Appointment.book` |
| My Appointments / Cancel | Patient, Doctor | `Appointment.cancel` |
| Make Payment (demo, receipt) | Patient | `Payment.insert` |
| Manage Disease Information / Disease Information | Admin / everyone | `Disease` |

</details>

<details>
<summary><b>Common</b> — shared by the whole group</summary>

Sign in, Register (Patient / Doctor), First administrator setup, role-based Home dashboard, Dropdown Lists (admin),
My Account (change password), theme, popups, validation, database connection and migrations.

</details>

---

## 🗄️ Database

MySQL database **`pulse_system`** with 21 tables. Every dropdown is a table, so new values are added from the app:

```mermaid
erDiagram
    USER_ACCOUNT ||--o| PATIENT_PROFILE : "is a"
    USER_ACCOUNT ||--o| DOCTOR_PROFILE : "is a"
    USER_ACCOUNT ||--o| LAB_TECHNICIAN_PROFILE : "is a"
    SPECIALTY ||--o{ DOCTOR_PROFILE : has
    LOCATION ||--o{ DOCTOR_PROFILE : "clinic in"
    DOCTOR_PROFILE ||--o{ DOCTOR_SCHEDULE : offers
    DOCTOR_SCHEDULE ||--o| DOCTOR_APPOINTMENT : "booked as"
    PATIENT_PROFILE ||--o{ DOCTOR_APPOINTMENT : books
    DOCTOR_APPOINTMENT ||--o| CONSULTATION : "recorded in"
    CONSULTATION ||--o{ PRESCRIPTION : includes
    LABORATORY ||--o{ LAB_TEST : offers
    TEST_CATEGORY ||--o{ LAB_TEST : groups
    LAB_TEST ||--o{ LAB_TEST_RECORD : "booked as"
    LAB_TEST_RECORD ||--o| LAB_TEST_RESULT : "report"
    PATIENT_PROFILE ||--o{ PAYMENT : pays
    PAYMENT_METHOD ||--o{ PAYMENT : "paid with"
```

### 👀 Look inside the database (read only)

```bash
./db-view.sh                       # every table with its row count
./db-view.sh users                 # all users: name, email, role, status (passwords hidden)
./db-view.sh doctor_appointment    # newest 50 rows of any table
```

`db-view.sh` only runs `SELECT`, uses the same `config/db.properties` as the app, and never shows password hashes.

| Dynamic list | Added from | Table |
|---|---|---|
| Specialty | Doctor profile (type a new one) or Admin › Dropdown Lists | `specialty` |
| Test category | Lab Test Catalogue or Admin › Dropdown Lists | `test_category` |
| Payment method | Admin › Dropdown Lists | `payment_method` |
| City | Any address form | `location` |
| Laboratory / Lab test / Disease | Admin screens | `laboratory`, `lab_test`, `disease` |

---

## ✅ Validation & security

<details>
<summary><b>Input rules (all in <code>Validator.java</code>)</b></summary>

| Field | Rule |
|---|---|
| Name | 2–100 letters, spaces, `.` `'` `-` |
| Email | valid format, max 150, unique |
| Password | 8–64 characters, at least one letter and one digit |
| Phone | `03XX-XXXXXXX` |
| Money (fee, price) | greater than 0, at most 2 decimals |
| Slot duration | whole number, 10–240 minutes, window must divide evenly |
| Dates | appointments and lab tests: today up to one year ahead; date of birth in the past |
| Report file | real PDF / PNG / JPG (checked by file signature), max 5 MB |

Text boxes are as long as their database column and stop typing at its limit. Full list: [VALIDATION_RULES.md](PULSE_MVC_System/docs/VALIDATION_RULES.md).

</details>

<details>
<summary><b>Security</b></summary>

- `PreparedStatement` with `?` placeholders for every query → no SQL injection.
- Passwords stored as **PBKDF2** hashes, never as plain text.
- Database credentials only in `config/db.properties`, which Git ignores.
- Every controller checks the signed-in user's role before doing anything.
- `SELECT ... FOR UPDATE` row lock: two patients can never book the same slot.
- The last active administrator cannot be deactivated or demoted.
- Payment is clearly marked **DEMO**: no real money moves, wallet numbers are stored masked.

</details>

---

## 🧪 Testing

| Command | What it proves |
|---|---|
| `./test.sh` | 54 validation checks (bad email, phone, password, money, dates ...) |
| `./db-check.sh` | The JDBC connection works and all 21 tables can be read |
| `./e2e-check.sh` | Every use case through the controllers on the real database (90 checks). It only creates rows named `Zz…` and deletes them afterwards |

---

## 📚 Documentation

| Document | What it explains |
|---|---|
| [ARCHITECTURE.md](PULSE_MVC_System/docs/ARCHITECTURE.md) | MVC layers, folders, one request step by step |
| [USE_CASE_MAP.md](PULSE_MVC_System/docs/USE_CASE_MAP.md) | Every use case → view → controller → model |
| [DOMAIN_MODEL.md](PULSE_MVC_System/docs/DOMAIN_MODEL.md) | Domain concepts, classes, tables, statuses |
| [VALIDATION_RULES.md](PULSE_MVC_System/docs/VALIDATION_RULES.md) | Every input and business rule |
| [THEME.md](PULSE_MVC_System/docs/THEME.md) | Colours, fonts, sizes and screen layout |
| [Member guides](PULSE_MVC_System/docs/members) | Huzaifa, Mujeeb, Rayan: each use case in detail |
| [SRS](PULSE_MVC_System/docs/SRS%20-%20Clean.docx) | Software Requirements Specification |
| 🇵🇰 [PROJECT_WALKTHROUGH_ROMAN_URDU.md](PULSE_MVC_System/docs/PROJECT_WALKTHROUGH_ROMAN_URDU.md) | Whole project in simple Roman Urdu |
| 🇵🇰 [REDESIGN_ROMAN_URDU.md](PULSE_MVC_System/docs/REDESIGN_ROMAN_URDU.md) | What the redesign changed and why |
| 🇵🇰 [VIVA_GUIDE_ROMAN_URDU.md](PULSE_MVC_System/docs/VIVA_GUIDE_ROMAN_URDU.md) | Where everything is, for the viva |
| 🇵🇰 [DATABASE_AND_VIVA_A_TO_Z_ROMAN_URDU.md](PULSE_MVC_System/docs/DATABASE_AND_VIVA_A_TO_Z_ROMAN_URDU.md) | Seeing the database, and the A-to-Z viva explanation |

---

<div align="center">

**Group 10 · Software Construction · Fall 2026**

Huzaifa · Mujeeb · Rayan

</div>
