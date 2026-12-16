# PULSE: Poora MVC workflow aur `common` ka har folder, detail mein

Folder: `PULSE_MVC_System/src/main/java/pulse/common`
Sab kuch asal code parh ke likha hai (16 Dec 2026). Method ke naam code mein jaise hain waise hi likhe hain.
(Is se pehle wali chhoti file: `COMMON_FOLDER_CONNECTIONS_ROMAN_URDU.md`. Yeh us ka detail wala version hai.)

---

## Hissa 0: MVC hamare project mein kya matlab hai

| Layer                                               | Kaam                                                                        | Kya NAHI karti                        |
| --------------------------------------------------- | --------------------------------------------------------------------------- | ------------------------------------- |
| **View** (`...Panel`, `AuthScreen`)                 | Screen banana, user ka input lena, Controller ko call karna, Result dikhana | SQL nahi, validation rules nahi       |
| **Controller** (`...Controller`)                    | Role check karna, Validator chalana, Model ko call karna, `Result` banana   | Swing ka koi component nahi, SQL nahi |
| **Model** (`User`, `LookupItem`, `DoctorProfile` …) | Data rakhna aur us table ki SQL (static methods)                            | Screen ya message ka pata nahi        |

Teen helper hamesha beech mein hote hain:

- **`UiTask`**: View se Controller tak jaane ka raasta (background thread)
- **`Result`**: Controller se View tak wapas aane wala dabba
- **`DatabaseConnection`**: Model se MySQL tak ka raasta

```
View ──UiTask.run──► Controller ──static call──► Model ──DatabaseConnection.open()──► MySQL
View ◄──Result────── Controller ◄──data / SQLException── Model ◄──────ResultSet──────── MySQL
```

### `common` ke 11 folders kis layer mein hain

| Folder        | MVC layer                  | Ek line                                                               |
| ------------- | -------------------------- | --------------------------------------------------------------------- |
| `auth/`       | View + Controller          | Sign in, Register, First admin                                        |
| `home/`       | View + Controller          | Har role ka Home dashboard                                            |
| `account/`    | View + Controller          | My Account, password change                                           |
| `lookup/`     | View + Controller          | Admin ki Dropdown Lists screen                                        |
| `model/`      | **Model**                  | Shared tables: user, lookup, location, dashboard counts, starter data |
| `db/`         | Model ka helper            | DB connection, error messages, migrations                             |
| `result/`     | Controller → View ka dabba | `Result`                                                              |
| `session/`    | Controller ka helper       | Kaun login hai, role, password hash                                   |
| `validation/` | Controller ka helper       | Saare input rules                                                     |
| `view/`       | View ka helper             | Window, base screen, form, table, dropdown, popup, navigator          |
| `theme/`      | View ka helper             | Colors, fonts, styled components                                      |

Pehle 4 folders (`auth`, `home`, `account`, `lookup`) **khud chhote use cases** hain, is liye un ke andar bhi `view/` aur `controller/` hain (bilkul member folders ki tarah). Un ka Model `common/model` mein hai. Baqi 7 folders **shared parts** hain jo har use case use karta hai.

---

## Hissa 1: Shared helper folders (pehle yeh samjho, kyun ke sab inhi par chalte hain)

### 1.1 `common/db/` — Database tak ka raasta

**Kya hai:** Yeh folder MySQL se baat karne ki teen cheezein rakhta hai. Koi screen ya controller isay seedha connection ke liye use nahi karta, sirf Models use karte hain (DbErrors ko Controllers use karte hain).

**`DatabaseConnection.java`** — method: `public static Connection open() throws SQLException`

1. `config/db.properties` file parhta hai (path `System.getProperty("pulse.config", "config/db.properties")`)
2. Settings ka order: pehle environment variable (`PULSE_DB_URL`, `PULSE_DB_USER`, `PULSE_DB_PASSWORD`), phir properties file (`db.url`, `db.user`, `db.password`), phir default URL `jdbc:mysql://localhost:3306/pulse_system...`
3. Username khali ho to error: "MySQL username is not configured…"
4. `Class.forName("com.mysql.cj.jdbc.Driver")` — MySQL driver load (lib/ mein jar na ho to "MySQL Connector/J is missing")
5. `return DriverManager.getConnection(url, user, password);`

Har call **nayi connection** kholti hai. Model usay `try (Connection connection = DatabaseConnection.open(); ...)` mein kholta hai, is liye kaam khatam hote hi khud band ho jaati hai. Password code mein kahin nahi likha.

**`DbErrors.java`** — do methods:

- `friendly(SQLException e)`: MySQL error code dekh ke simple message deta hai, aur log bhi karta hai:
  - 1062 → "This record already exists…" (duplicate)
  - 1451 → "This record is used by other records… Deactivate it instead." (foreign key)
  - 1452 → "A selected item no longer exists…"
  - 3819 → "A value is outside the allowed range…" (CHECK constraint)
  - 1406 → "One of the values is too long…"
  - 0 / 1045 / 1049 / 08S01 → "Cannot reach the database. Check that MySQL is running…"
  - baqi → "The action could not be saved. Please try again."
- `log(Exception e)`: `logs/pulse.log` mein time ke saath stack trace likhta hai. Logging fail ho to bhi screen nahi tootti.

Har Controller ke `catch` mein yahi line hoti hai: `return Result.fail(DbErrors.friendly(exception));`

**`MigrationRunner.java`** — method: `applyPending()`

- `database/migrations/` folder ki `.sql` files naam ke order mein parhta hai
- `schema_migration` table banata hai (agar nahi hai) jis mein har chalai hui file ka naam save hota hai
- Jo file pehle chal chuki hai usay skip karta hai, nayi file ke statements chalata hai, phir us ka naam insert karta hai
- Kabhi DROP / TRUNCATE nahi karta. `Main.main` app start par isay call karta hai, aur `./migrate.sh` bhi (`main` method).

**Mam poochein "database se connect kahan hota hai?"** → "Sirf ek jagah, `DatabaseConnection.open()`. Har Model wahin se connection leta hai."

---

### 1.2 `common/result/` — Controller ka jawab

**`Result.java`** (generic `Result<T>`) — 4 fields:
| Field | Matlab |
|---|---|
| `success` | kaam hua ya nahi |
| `data` | View ko jo chahiye (list, naya id, User …), fail par `null` |
| `message` | status line ki ek line |
| `fieldErrors` | `field key → error text` (form mein us field ke neeche red) |

Teen factory methods (constructor private hai):

- `Result.ok(data, message)` — kamyab
- `Result.fail(message)` — aam failure (e.g. "Email or password is incorrect.")
- `Result.invalid(fieldErrors)` — validation failure, message hamesha "Please correct the highlighted fields."

**Kyun zaroori:** View ko kabhi exception ya SQL error nahi milta. Har Controller method ka return type `Result<...>` hai, is liye har screen ek hi tareeqe se jawab handle karti hai.

---

### 1.3 `common/session/` — Kaun login hai aur kya kar sakta hai

**`SessionContext.java`** — ek `private static User currentUser;` field, yani poori app mein ek hi logged-in user.

- `signIn(User)` — `AuthController.signIn` aur `refreshSession` call karte hain
- `signOut()` — Sign out button aur deactivated account par
- `currentUser()`, `userId()` (koi login nahi to 0)
- `hasRole(Role... roles)` — true sirf jab user login ho, **active** ho, aur us ka role list mein ho
- `NOT_ALLOWED` — har Controller yahi message deta hai jab role check fail ho

Har member Controller ki pehli line jaisi: `if (!SessionContext.hasRole(Role.PATIENT, Role.ADMIN)) return Result.fail(SessionContext.NOT_ALLOWED);`

**`Role.java`** — enum: `PATIENT("Patient")`, `DOCTOR("Doctor")`, `LAB_TECHNICIAN("Lab Technician")`, `ADMIN("Administrator")`. `label()` screen par dikhne wala text. DB mein `user_account.role` mein `role.name()` save hota hai.

**`PasswordHasher.java`** — PBKDF2WithHmacSHA256, 120,000 iterations, 16-byte random salt.

- `hash(char[] password)` → `"pbkdf2$120000$<salt>$<hash>"` (Base64)
- `verify(char[] password, String stored)` → stored text se salt aur iterations nikaal ke dobara hash banata hai aur `MessageDigest.isEqual` se compare karta hai
- Plain password kabhi DB mein nahi jaata.

**Mam poochein "security kahan hai?"** → "Teen jagah: password hash (`PasswordHasher`), har Controller mein `SessionContext.hasRole`, aur har screen khulne par `AuthController.refreshSession` jo deactivated account ko foran bahar nikaal deta hai. Menu chhupana akeli security nahi."

---

### 1.4 `common/validation/` — Saare input rules

**`Validator.java`** — sirf static methods. Har rule ka same pattern (file ke upar comment mein bhi likha hai):

1. View se raw value lo
2. `clean()` se trim karo (double spaces bhi hatao)
3. Rule toota to `errors.put(field, message)` aur `null` return
4. Theek hai to saaf value return

Controller aakhir mein `if (!errors.isEmpty()) return Result.invalid(errors);` karta hai, aur sirf tab Model call hota hai.

Kuch rules (code se):
| Method | Rule |
|---|---|
| `requireText(value, field, label, min, max, errors)` | required + length range |
| `requireName` | 2–100 chars, sirf letters, space, `. ' -` |
| `requireEmail` | format, max 150, lower case mein return |
| `requirePassword(pwd, confirm, …)` | 8–64 chars, space nahi, kam az kam ek letter aur ek number, confirm match |
| `requirePhone` | `03XXXXXXXXX` (dash hata ke 11 digits) |
| `requireMoney` | > 0, max 2 decimal, max Rs 1,000,000 |
| `requireWholeNumber`, `requireChoice` | number range, dropdown mein kuch chuna ho (id > 0) |
| `requireLookupName`, `toTitleCase` | dropdown ki nayi value (e.g. nayi specialty) |
| `optionalText`, `optionalSearch` | khali chal sakta hai, lamba nahi |
| `requireDateOfBirth`, `requireTodayOrFuture`, `requireTodayOrPast`, `requireTimeRange` | date / time checks |

**Example (AuthController.register):**

```java
Map<String, String> errors = new LinkedHashMap<>();
String name = Validator.requireName(nameInput, "name", "Full name", errors);
String email = Validator.requireEmail(emailInput, "email", errors);
Validator.requirePassword(password, confirm, "password", "confirm", errors);
...
if (!errors.isEmpty()) return Result.invalid(errors);
```

`"name"`, `"email"` wahi keys hain jo View ne `FormGrid.addField("name", ...)` mein di thin, is liye error sahi field ke neeche aata hai.

---

### 1.5 `common/model/` — Shared Models (Active Record)

**Active Record ka matlab:** class mein data ke fields bhi hain aur us table ki SQL bhi `public static` methods mein. Is liye alag Repository/DAO layer nahi. Controller seedha `User.findByEmail(email)` likhta hai.

**`User.java`** — table `user_account`. Fields: `id, fullName, email, role, active`.
| Method | SQL / kaam | Kaun call karta hai |
|---|---|---|
| `findByEmail(email)` | `SELECT … WHERE email = ?` | AuthController.signIn |
| `findPasswordHash(email)` | sirf `password_hash` | signIn, AccountController.changePassword |
| `findById(id)` | ek account | refreshSession, AccountController.loadMe |
| `existsByEmail(email, ignoreId)` | `COUNT(*)` duplicate check | register, createFirstAdmin, Mujeeb ka ManageAccountsController |
| `countActiveAdmins()` | active admins ginta hai | isFirstAdminNeeded, createFirstAdmin, ManageAccounts |
| `insertAccount(name, email, hash, role, labId)` | **ek transaction** mein `user_account` + role ki profile row (`patient_profile` / `doctor_profile` / `lab_technician_profile`) | register, createFirstAdmin, Mujeeb ka `UserAccount.create` |
| `insertProfileRow(conn, …)`, `readUser(rows)` | helpers | Mujeeb ka `UserAccount.update` bhi `insertProfileRow` use karta hai |
| `updatePasswordHash(id, hash)` | password update | AccountController.changePassword |

**`LookupItem.java`** — har database-wala dropdown option: `id` + `name`. `id == 0` = placeholder ("Any specialty").
| Method | Kaam |
|---|---|
| `findActive(LookupList list)` | `SELECT id, name FROM <table> WHERE active = TRUE ORDER BY name` |
| `findOrCreate(list, name)` | hai to id do, warna `INSERT` kar ke naya id do |
| `findIdByName`, `findActiveName` | naam se id / id se naam |
| `findAllForAdmin(list)`, `rename`, `setActive` | Admin Dropdown Lists screen ke liye |
| `findCities()` | `location` table ki har city |
| `findActiveLaboratories()` | "Lab name (City)" |
| `findDiseases()` | disease names |
| `findBookableDoctors(specialtyId)` | active doctors jinka profile aur fee set hai |

Members kaise use karte hain (grep se verify kiya):

- Huzaifa: `DoctorProfileController` → `LookupItem.findOrCreate(LookupList.SPECIALTY, specialty)` (doctor nayi specialty type kare to DB mein add); `SearchDoctorController` → `findActive(SPECIALTY)`, `findCities()`; `OnlineDiagnosisController` → `findDiseases()`
- Mujeeb: `LabCatalogueController` → `findOrCreate(TEST_CATEGORY, …)`, `findActiveLaboratories()`; `SearchLabTestController`, `ManageAccountsController`
- Rayan: `AppointmentController` → `findBookableDoctors(specialtyId)`; `PaymentController` → `findActive(PAYMENT_METHOD)`; `DiseaseController` → `findOrCreate(SPECIALTY, …)`

**`LookupList.java`** — enum, teen lists: `SPECIALTY` (table `specialty`), `TEST_CATEGORY` (`test_category`), `PAYMENT_METHOD` (`payment_method`). Har ek mein table naam, id column, name column, label, max length, aur "kitne records use kar rahe hain" wali SQL. Table/column naam sirf in constants se aate hain, user input se kabhi nahi, is liye SQL safe hai. **Nayi specialty = sirf nayi row, Java change nahi.**

**`Location.java`** — table `location` (address_line, city). `findOrCreate(address, city)`: same address+city pehle se ho to us ka id, warna insert. Huzaifa (Doctor/Patient profile) aur Mujeeb (Laboratory) use karte hain.

**`Dashboard.java`** — Home ke numbers. `count(sql, ids...)` ek `SELECT COUNT(*)` chalata hai; `agenda(sql, ids...)` "Up next" ki max 6 rows. Queries constants hain: `PATIENT_UPCOMING`, `DOCTOR_FREE_SLOTS`, `TECH_WAITING`, `ADMIN_ACTIVE_USERS` … Sirf `HomeController` use karta hai.

**`StarterData.java`** — `insertWhenEmpty()`: sirf khali table mein demo data (8 specialties, 3 test categories "Blood/Urine/Imaging", ek lab "PULSE Diagnostics" Islamabad, …). Bhari table ko kabhi nahi chhoota. `Main.main` mein migrations ke baad chalta hai.

**Mam poochein "Repository kahan hai?"** → "Mam, Active Record pattern hai. Domain class ke andar hi us ki SQL hai, jaise `User.findByEmail`. Model `DatabaseConnection.open()` se connection le kar `PreparedStatement` chalata hai."

---

### 1.6 `common/view/` — Screens ke shared parts

**`MainFrame.java`** — asli `JFrame`. Andar `CardLayout` se do "cards": `"auth"` (AuthScreen) aur `"dashboard"` (sidebar + top bar + content).

- Constructor: `new AuthScreen(this::showDashboard)`, `Navigator.register(this)`, `showSignIn("")`
- Apna field: `private final AuthController authController = new AuthController();`
- `showSignIn(message)` — login screen dikhao
- `showDashboard(User user)` — top bar mein naam/role/initials, phir `menuForRole.apply(user.getRole())` (= `AppScreens.forRole`) se sidebar items, phir `openScreen("home", 0)`
- `openScreen(key, id)` — `UiTask.run(null, authController::refreshSession, …)`; account theek ho to screen pehli dafa `entry.create()` se banti hai (`createdScreens` map mein cache), `contentCards.show(...)`, `screen.onShow()`, aur `id > 0` ho to `screen.receive(id)`
- Sign out button: `authController.signOut(); showSignIn("You have signed out.");`

**`ScreenEntry.java`** — sidebar ka ek item: `key`, `menuText`, `owner`, `description`, aur `Supplier<BasePanel> factory`. `create()` = `factory.get()`. `AppScreens` mein: `new ScreenEntry("search-doctor", "Search Doctor", "Huzaifa", "...", SearchDoctorPanel::new)`.

**`Navigator.java`** — interface `Target { void openScreen(String key, long id); }`. `MainFrame` us ko implement karta hai aur `register` hota hai. Koi bhi screen `Navigator.open("book-appointment", doctorId)` likhe to `MainFrame.openScreen` chalta hai. Faida: Huzaifa ki screen Rayan ki class import kiye baghair us ki screen khol leti hai.

**`BasePanel.java`** — har screen ka parent (`extends BasePanel`).

- Constructor `BasePanel(title, subtitle)`: upar title, beech mein scroll hone wale white cards, neeche status line
- Layout helpers: `addCard`, `addRow`, `addSideBySide(parts, weights)`
- Lifecycle: `onShow()` (har dafa screen khulne par, yahan dropdowns dobara load hote hain), `receive(long id)` (doosri screen se id)
- Messages: `showSuccess` (blue), `showError` (red), `showInfo`, `showResult(result)`, `showOutcome(result, successTitle)` (status line + Popup)
- `showLoading()` / `finishLoading()` — UiTask call karta hai

**`UiTask.java`** — `run(BasePanel panel, Supplier<Result<T>> work, Consumer<Result<T>> whenDone)`

1. `panel.showLoading()` ("Loading...")
2. `SwingWorker.doInBackground()` mein `work.get()` (= Controller call) — background thread, screen freeze nahi
3. `done()` mein Swing thread par Result milta hai; koi unexpected exception ho to `DbErrors.log` aur `Result.fail("Something went wrong. Please try again.")`
4. `panel.finishLoading()`, phir `whenDone.accept(result)`

**`FormGrid.java`** — form: label (red `*` required), input, neeche hint. `addField(key, label, required, input, hint)`, `addWideField`, `addFull`. `showErrors(Map)` har error ko us key wale field ke neeche red karta hai, border red, pehle galat field par focus. `clearErrors()`, `showHint(key, hint)`.

**`DataTable.java`** — table; `setRows(rows, whenEmpty)` (khali ho to wajah wala message), `selectedId()` (pehla column hamesha ID), `selectedValue(col)`, `onSelect(...)`, filter box, status pills.

**`LookupComboBox.java`** — DB se bhara dropdown. `new LookupComboBox("Any specialty", editable)`. `setItems(List<LookupItem>)` placeholder ko pehle rakhta hai. `selectedId()` (0 = placeholder ya naya typed text), `selectedText()`, `selectById(id)`, `selectByName(name)`. `editable = true` ho to user nayi value type kar sakta hai, aur Controller usay `LookupItem.findOrCreate` se save karta hai.

**`Popup.java`** — `Popup.success(...)`, `Popup.error(...)`, `Popup.confirm(parent, title, message, confirmText, danger)` (true/false). Modal, Enter/Escape support.

**`DatePicker.java`** (spinner yyyy-MM-dd) aur **`TimePicker.java`** (15-minute steps) — ghalat date/time type hi nahi ho sakta.

---

### 1.7 `common/theme/` — Ek jaisa look

- **`Theme.java`** — saare colors/fonts/sizes constants: `NAVY #14425E`, `PRIMARY #127799`, `SELECTED #C2E1F7`, `BACKGROUND #EFF7FB`, `ERROR #B3261E` … `Theme.install()` `Main` mein chalta hai (look-and-feel + default fonts).
- **`UiFactory.java`** — styled components banata hai: `primaryButton`, `secondaryButton`, `dangerButton`, `textField(maxChars)`, `passwordField`, `textArea`, `label`, `pageTitle`, `card`, `buttonRow`, `limit(input, max)` (zyada type hi nahi hota), `circleBadge`, `initials`.
- **`PulseLogo.java`** — logo code se draw.

Screens khud color set nahi karti, `UiFactory`/`Theme` use karti hain.

---

## Hissa 2: `common` ke chaar chhote use cases (View + Controller)

Har ek mein same MVC pattern hai. Har View apna Controller **field** mein khud banata hai.

### 2.1 `common/auth/` — Sign in / Register / First Admin

**View: `auth/view/AuthScreen.java`** (`extends JPanel`, BasePanel nahi, kyun ke yeh dashboard ke bahar hai)

- Field: `private final AuthController controller = new AuthController();`
- Constructor `AuthScreen(Consumer<User> onSignedIn)` — MainFrame `this::showDashboard` deta hai
- Ek card mein teen forms switch hote hain: Sign in, Register, First administrator
- Shuru mein `UiTask.run(null, controller::isFirstAdminNeeded, …)` — koi active admin na ho to "First administrator" button dikhta hai

**Controller: `auth/controller/AuthController.java`**
| Method | Kya karta hai |
|---|---|
| `signIn(email, password)` | Validator → `User.findByEmail` + `findPasswordHash` → `PasswordHasher.verify` → active check → `SessionContext.signIn(user)` → `Result.ok(user, "Welcome, …")` |
| `register(name, email, pwd, confirm, role)` | sirf PATIENT/DOCTOR; validate; `User.existsByEmail`; `User.insertAccount(…, PasswordHasher.hash(password), role, 0)` |
| `isFirstAdminNeeded()` | `User.countActiveAdmins() == 0` |
| `createFirstAdmin(...)` | admin pehle se ho to refuse; warna `insertAccount(..., Role.ADMIN, 0)` |
| `refreshSession()` | har screen khulne par DB se user dobara; deactivate ho to `SessionContext.signOut()` |
| `signOut()` | `SessionContext.signOut()` |

**Flow:** `onSignInClicked()` → `UiTask.run(null, () -> controller.signIn(email, password), result -> …)` → success par `onSignedIn.accept(result.getData())` = `MainFrame.showDashboard(user)`; fail par `loginForm.showErrors(...)` + `showError(...)`.

Role form se nahi aata, DB row se aata hai.

### 2.2 `common/home/` — Home dashboard

**View: `home/view/HomePanel.java`** — `new HomePanel(menu)` (AppScreens role ki screens list deta hai taake Quick actions tiles ban sakein).

- `onShow()`: greeting ("Good morning, Ali"), phir `UiTask.run(this, controller::loadCards, …)` aur `UiTask.run(this, controller::loadAgenda, …)`
- Card ya tile click → `Navigator.open(key, 0)`

**Controller: `home/controller/HomeController.java`**

- `loadCards()`: `SessionContext.userId()` aur role lo; role ke hisaab se `Dashboard.count(Dashboard.PATIENT_UPCOMING, me)` waghera; har card = `{title, number, explanation, screen key}`
- `loadAgenda()`: role ke hisaab se `Dashboard.agenda(...)`

**Model:** `common/model/Dashboard`.

### 2.3 `common/account/` — My Account

**View: `account/view/MyAccountPanel.java`** — left card account details, right card change password (`FormGrid` keys `"current"`, `"password"`, `"confirm"`).

- `onShow()` → `controller.loadMe()` → labels bharo
- `onChangeClicked()` → `UiTask.run(this, () -> controller.changePassword(old, new, again), result -> { form.showErrors(...); showOutcome(result, "Password changed"); ... })`

**Controller: `account/controller/AccountController.java`**

- `loadMe()` → `User.findById(SessionContext.userId())`
- `changePassword(current, fresh, confirm)`: login check → current khali na ho → `Validator.requirePassword` → naya purane jaisa na ho → `User.findPasswordHash` + `PasswordHasher.verify(current, …)` → `User.updatePasswordHash(userId, PasswordHasher.hash(fresh))` → `Result.ok(null, "Password changed…")`

### 2.4 `common/lookup/` — Admin "Dropdown Lists"

**View: `lookup/view/LookupAdminPanel.java`** — upar `JComboBox<LookupList>` (kaunsi list), `DataTable` (ID, Name, Status, Used by records), form, buttons Add / Rename / Reactivate / Deactivate.

- `onShow()` → `reload()` → `controller.loadList(list)` → `table.setRows(...)`
- Deactivate se pehle `Popup.confirm(...)`
- Har change ke baad `afterChange(result)`: `form.showErrors`, `showOutcome(result, "Dropdown list updated")`, success par `reload()`

**Controller: `lookup/controller/LookupAdminController.java`** — har method pehle `SessionContext.hasRole(Role.ADMIN)`.

- `loadList(list)` → `LookupItem.findAllForAdmin(list)`
- `addValue(list, name)` → `Validator.requireLookupName(...)` → pehle se hai? → `LookupItem.findOrCreate(list, name)` → "…It now appears in every … dropdown."
- `rename(list, id, name)` → duplicate check → `LookupItem.rename(...)`
- `setActive(list, id, active)` → `LookupItem.setActive(...)` (deactivated value naye forms mein nahi aati, purane records par rehti hai)

---

## Hissa 3: Poora workflow ek example se (sab kuch common ke andar): "Change password"

1. **Start:** `Main.main` → `MigrationRunner.applyPending()` → `StarterData.insertWhenEmpty()` → `Theme.install()` → `new MainFrame(AppScreens::forRole)`
2. **Login:** `AuthScreen.onSignInClicked` → `UiTask` → `AuthController.signIn` → `Validator.requireEmail` → `User.findByEmail` → `DatabaseConnection.open()` → MySQL → `PasswordHasher.verify` → `SessionContext.signIn(user)` → `Result.ok(user)` → `MainFrame.showDashboard(user)`
3. **Menu:** `AppScreens.forRole(role)` har role ko `"account"` → `MyAccountPanel::new` deta hai
4. **Click "My Account":** `MainFrame.openScreen("account", 0)` → `AuthController.refreshSession` (abhi bhi active?) → `entry.create()` = `new MyAccountPanel()` (andar `new AccountController()`) → `screen.onShow()`
5. **onShow:** `UiTask.run(this, controller::loadMe, …)` → `User.findById(SessionContext.userId())` → labels bhar gaye
6. **User "Change password" dabata hai:** `onChangeClicked()` → `UiTask.run(this, () -> controller.changePassword(...))`
7. **Controller:** `SessionContext` check → `Validator.requirePassword` (galti → `Result.invalid(errors)`) → `User.findPasswordHash` → `PasswordHasher.verify` (ghalat → `errors.put("current", ...)`) → `User.updatePasswordHash(..., PasswordHasher.hash(fresh))`; SQL error ho to `Result.fail(DbErrors.friendly(e))`
8. **Wapas View:** `form.showErrors(result.getFieldErrors())` (red fields) aur `showOutcome(result, "Password changed")` (status line + blue/red Popup)

Har member ka use case bilkul isi raaste par chalta hai, bas View/Controller/Model un ke apne folder mein hote hain.

---

## Hissa 4: Members `common` ko kaise jorte hain

```
huzaifa/view/SearchDoctorPanel   extends common.view.BasePanel
        field: new huzaifa.controller.SearchDoctorController()
        uses: LookupComboBox, DataTable, FormGrid, UiTask, Navigator
              │
huzaifa/controller/SearchDoctorController
        uses: SessionContext.hasRole, Validator, LookupItem, DbErrors, Result
              │
huzaifa/model/DoctorProfile.search(...)
        uses: DatabaseConnection.open()
```

- Teeno members ke folders mein **doosre member ka koi import nahi** (grep se check kiya). Sirf `pulse.common.*` imports.
- Member screens ko window mein `AppScreens` lagata hai (`ScreenEntry`). Koi member `MainFrame` import nahi karta.
- Cross-member screen kholna: Huzaifa `SearchDoctorPanel` → `Navigator.open("book-appointment", results.selectedId())` → Rayan ka `BookAppointmentPanel.receive(doctorId)` doctor pehle se select kar deta hai.

---

## Hissa 5: Mam ko ye bolna hai (folder by folder script)

> "Mam, hamara system MVC hai. View screen dikhata hai aur input leta hai, Controller rules aur permission check karta hai, Model data aur us ki SQL rakhta hai. Jo cheez sab members ko chahiye woh `common` mein ek dafa likhi hai. `common` mein 11 folders hain.
>
> **`db`**: database ka raasta. `DatabaseConnection.open()` hi akeli jagah hai jahan MySQL connection banta hai, `config/db.properties` se. `DbErrors` MySQL error codes ko simple message bana deta hai aur log karta hai. `MigrationRunner` start par nayi SQL migrations chalata hai bina data delete kiye.
>
> **`model`**: shared Models, Active Record style. `User` `user_account` table ki SQL rakhta hai: login, register, password update. `LookupItem` aur `LookupList` saare dropdowns database se laate hain, is liye admin ya doctor nayi specialty add kare to woh har jagah aa jaati hai. `Location`, `Dashboard` aur `StarterData` bhi yahin hain.
>
> **`result`**: `Result` class. Har Controller yahi return karta hai: success, data, message aur field errors. View ko kabhi exception nahi milta.
>
> **`session`**: `SessionContext` yaad rakhta hai kaun login hai, aur har Controller `hasRole` se permission check karta hai. `Role` chaar roles ka enum hai. `PasswordHasher` passwords ko salted PBKDF2 hash mein save karta hai.
>
> **`validation`**: `Validator` mein saare input rules hain: name, email, password, phone, money, dates. Rule toote to error us field ki key ke saath map mein jaata hai, aur Controller `Result.invalid` return karta hai.
>
> **`view`**: shared screen parts. `MainFrame` asli window hai, `AppScreens` se role ka menu banata hai aur `openScreen` se screen kholta hai. Har screen `BasePanel` extend karti hai. `UiTask` Controller ko background mein call karta hai taake screen freeze na ho. `FormGrid`, `DataTable`, `LookupComboBox`, `Popup` sab screens ek jaisi banate hain, aur `Navigator` ek member ki screen se doosre member ki screen bina import ke kholta hai.
>
> **`theme`**: colors, fonts aur styled buttons ek jagah.
>
> Aur chaar chhote use cases jo sab roles ke hain: **`auth`** (Sign in, Register, First admin), **`home`** (dashboard ke asli counts), **`account`** (password change), **`lookup`** (admin dropdown lists). In mein bhi view aur controller hain, aur model `common/model` mein hai.
>
> Flow hamesha ek hi hai: View `UiTask.run` se Controller call karta hai, Controller `SessionContext.hasRole` aur `Validator` chalata hai, phir Model ka static method, Model `DatabaseConnection.open()` se SQL chalata hai, aur jawab `Result` ban kar View tak wapas aata hai."

---

## Dhyan rakhna (agar mam file khol ke dekhein)

Teen purane comments abhi bhi code mein hain jo current code se match nahi karte. Code sahi chalta hai, sirf comment purana hai:

- `DatabaseConnection.java` ka comment "XxxRepository" kehta hai. Asal mein Models call karte hain.
- `Validator.java` ka comment "only then calls the Repository" kehta hai. Asal mein Model call hota hai.
- `AuthController.java` ka comment "LoginPanel / RegisterPanel / FirstAdminPanel" kehta hai. Asal mein teeno forms ek class `AuthScreen` mein hain.
