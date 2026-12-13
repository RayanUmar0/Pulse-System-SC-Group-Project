# PULSE architecture

PULSE is a Java 21 Swing desktop app that talks to MySQL through JDBC. It follows **MVC** with three logical layers and two physical processes (the Java app and the MySQL server).

```
 View (Swing panel)  ->  Controller  ->  Model (domain class with its SQL functions)  ->  MySQL
        ^                    |                 |
        |                    v                 v
        +---- Result<T> <----+---- domain objects (DoctorProfile, Appointment ...)
```

| Layer | Folder | Job | Never does |
|---|---|---|---|
| View | `*/view/` | Builds the form, reads what the user typed, shows `Result` messages and red field errors | SQL, business rules |
| Controller | `*/controller/` | Checks the role, validates every input with `Validator`, applies the use case rules, calls the domain class SQL functions, returns `Result<T>` | Swing code, SQL |
| Model (domain class) | `*/model/` | The fields of one domain concept plus its static SQL functions (`PreparedStatement`, transactions) | Validation messages, UI |

## Why the SQL is inside the domain classes

The instructor asked for the SQL functions to live in the domain classes. So each class in a `model/` folder has
two parts, one under the other:

1. **Data**: the fields of the domain concept with getters and setters (for example `DoctorProfile`: name, fee, specialty).
2. **SQL functions**: `public static` methods under the banner comment
   `SQL functions of this domain class (Model)`, for example `DoctorProfile.search(...)` and `DoctorProfile.update(...)`.

This is the *Active Record* style. MVC stays clean: the View never sees SQL, the Controller calls
`DoctorProfile.update(profile)` and never writes SQL itself, and the Model never touches Swing.

## Folders

```
src/main/java/pulse/
  Main.java          start: migrations -> starter data -> theme -> MainFrame
  AppScreens.java    which screens each role sees (role-based dashboard)
  common/            shared by all three members
    db/              DatabaseConnection, DbErrors (friendly SQL errors), MigrationRunner
    session/         Role, SessionContext (who is signed in), PasswordHasher (PBKDF2)
    result/          Result<T> (success, data, message, fieldErrors)
    validation/      Validator (every input rule in one place)
    theme/           Theme (colours, fonts, sizes), UiFactory (styled buttons, fields)
    view/            MainFrame, BasePanel, FormGrid, DataTable, Popup, LookupComboBox, DatePicker, TimePicker, UiTask, Navigator
    model/           User, LookupItem, LookupList, Location, Dashboard, StarterData
    auth/            Sign in, Register, First admin (view + controller)
    home/            Home dashboard with live counts
    lookup/          Dropdown Lists admin screen (specialties, test categories, payment methods)
    account/         My Account: see your details and change your password
  huzaifa/  view/ controller/ model/
  mujeeb/   view/ controller/ model/
  rayan/    view/ controller/ model/
```

Member folders never import each other. When one screen must open another (Search Doctor -> Book Appointment), it calls `Navigator.open("book-appointment", doctorId)` with a screen key.

## One request, step by step (example: doctor saves profile)

1. **View** `huzaifa/view/DoctorProfilePanel.onSaveClicked()` reads the fields and calls the controller inside `UiTask.run(...)` so the window does not freeze.
2. **Controller** `DoctorProfileController.saveProfile(...)`:
   - `SessionContext.hasRole(Role.DOCTOR)` or return "not allowed"
   - `Validator.requireLookupName`, `requireText`, `requireWholeNumber`, `requirePhone`, `requireMoney` fill an `errors` map
   - errors present -> `Result.invalid(errors)` (back to the view, red text under each field)
   - `LookupItem.findOrCreate(SPECIALTY, name)` and `Location.findOrCreate(city)` get ids
   - `DoctorProfile.update(profile)` saves
3. **Model** (`DoctorProfile.update(...)`) runs `UPDATE user_account …` and `UPDATE doctor_profile …` in one transaction.
4. The controller returns `Result.ok(profile, "Profile saved.")`; the view shows the green status line.
5. Any `SQLException` is turned into a friendly message by `DbErrors.friendly(...)` and written to `logs/pulse.log`.

## Shared building blocks

- **Result<T>**: every controller method returns one. Views check `isSuccess()`, then `getData()` or `getMessage()` / `getFieldErrors()`.
- **BasePanel**: every screen extends it. Gives title, subtitle, cards, a status line, `onShow()` (reload lists each time the screen opens) and `receive(id)` (data sent by Navigator).
- **FormGrid**: label + field + hint rows; `showErrors(map)` paints red borders and text and focuses the first error.
- **DataTable**: table with a friendly empty message instead of an empty box.
- **LookupComboBox**: editable dropdown loaded from the database; typing a new value saves it through `findOrCreate`, so a new specialty appears everywhere next time.
- **UiTask**: SwingWorker wrapper; shows "Loading…" and restores the screen when done.
- **MigrationRunner**: applies `database/migrations/NNN_*.sql` once each, recorded in `schema_migration`. It only adds; it never drops or resets data.

## Security

- Passwords: PBKDF2 hash with salt (`PasswordHasher`). Never stored in plain text.
- All SQL uses `PreparedStatement` parameters.
- Every controller checks the role again; hiding a menu item is not the only protection.
- Each time a screen opens, `AuthController.refreshSession()` re-reads the account; a deactivated user is signed out.
- Credentials live only in `config/db.properties` (ignored by Git).
