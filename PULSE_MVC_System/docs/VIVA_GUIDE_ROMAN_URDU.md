# Viva guide (Roman Urdu): Ma'am ke har sawal ka jawab, file aur function ke naam ke saath

Is file ko viva se pehle 2-3 dafa parh lein. Har jawab mein **file ka naam** aur **function ka naam** diya gaya hai, taake aap code khol kar dikha sakein. Saare paths `src/main/java/pulse/` se shuru hote hain.

---

## 0. Pehli 30 second ki intro (yaad kar lein)

> "PULSE ek Java Swing desktop app hai jo MySQL se JDBC ke zariye connect hoti hai. Hum ne MVC use kiya hai. **View** sirf screen hai, **Controller** role aur validation check karta hai, aur **Model** domain classes hain: har domain class mein us ka data bhi hai aur us ke SQL functions bhi (jaise `DoctorProfile.update(...)`), jaisa Ma'am ne kaha tha. Har member ka apna folder hai, `huzaifa`, `mujeeb`, `rayan`, aur har folder mein `view`, `controller`, `model` hain. Jo cheezein sab use karte hain, jaise database connection, validation, theme, login, woh `common` folder mein hain."

---

## 1. App start kaise hoti hai? (sab se pehle yeh flow)

| Qadam | File | Function | Kya hota hai |
|---|---|---|---|
| 1 | `run.sh` | | Code compile karta hai, phir `pulse.Main` chalata hai |
| 2 | `Main.java` | `main()` | `MigrationRunner.applyPending()` naye DB changes lagata hai, `StarterData.insertWhenEmpty()` sirf khaali tables mein sample data daalta hai, `Theme.install()` blue theme lagata hai, `new MainFrame(...)` window kholta hai |
| 3 | `common/view/MainFrame.java` | constructor | Pehle Sign in screen (`AuthScreen`) dikhata hai |
| 4 | `common/auth/view/AuthScreen.java` | `onSignInClicked()` | Email aur password parh kar controller ko deta hai |
| 5 | `common/auth/controller/AuthController.java` | `signIn(email, password)` | `Validator.requireEmail`, phir `User.findByEmail` + `findPasswordHash`, password hash match, account ACTIVE hai ya nahi, phir `SessionContext.signIn(user)` |
| 6 | `common/view/MainFrame.java` | `showDashboard(user)` | User ka role dekh kar `AppScreens.forRole(role)` se sidebar menu banata hai |
| 7 | `AppScreens.java` | `forRole(role)` | **Yahi woh jagah hai jahan decide hota hai kis role ko kaun si screen dikhegi** |

**Ma'am ko kahein:** "Login sab ka ek hi hai. Role database mein `user_account.role` column mein save hai. Login ke baad `AppScreens.forRole()` us role ke hisaab se menu banata hai."

---

## 2. "Admin kahan hai? Lab Technician kahan hai?"

Dono **roles** hain, alag app nahi. Same login screen se sign in karte hain; menu role ke hisaab se badal jata hai.

- Role ki list: `common/session/Role.java` → `PATIENT, DOCTOR, LAB_TECHNICIAN, ADMIN`
- Menu: `AppScreens.java` → `case ADMIN -> {...}` aur `case LAB_TECHNICIAN -> {...}`

### Admin ka menu aur files

| Menu | View | Controller | Model (SQL) | Owner |
|---|---|---|---|---|
| Manage User Accounts | `mujeeb/view/ManageAccountsPanel` | `mujeeb/controller/ManageAccountsController` | `mujeeb/model/UserAccount`, `common/model/User` | Mujeeb |
| Laboratories | `mujeeb/view/LaboratoriesPanel` | `mujeeb/controller/LabCatalogueController` | `mujeeb/model/Laboratory` | Mujeeb |
| Lab Test Catalogue | `mujeeb/view/LabCataloguePanel` | `mujeeb/controller/LabCatalogueController` | `mujeeb/model/LabTest` | Mujeeb |
| Manage Diseases | `rayan/view/ManageDiseasePanel` | `rayan/controller/DiseaseController` | `rayan/model/Disease` | Rayan |
| Dropdown Lists | `common/lookup/view/LookupAdminPanel` | `common/lookup/controller/LookupAdminController` | `common/model/LookupItem` | Common |

**Pehla admin kahan se aata hai?** Jab database mein koi active admin na ho, Sign in screen par "First administrator setup" button aata hai → `AuthScreen.onCreateAdminClicked()` → `AuthController.createFirstAdmin()` → `User.insertAccount(..., Role.ADMIN, ...)`. Ek admin ban jaye to button chhup jata hai.

### Lab Technician ka menu aur files

| Menu | View | Controller | Model (SQL) |
|---|---|---|---|
| Upload Lab Results | `mujeeb/view/UploadLabResultPanel` | `mujeeb/controller/UploadLabResultController` | `mujeeb/model/LabTestRecord`, `LabResult` |

**Lab Technician khud register nahi kar sakta.** Admin "Manage User Accounts" se banata hai aur saath mein laboratory chunta hai. Woh lab `lab_technician_profile` table mein save hoti hai.

### Poora workflow: Admin → Lab Technician → Patient

1. **Admin** Laboratory banata hai (Laboratories screen).
2. **Admin** us lab ke tests banata hai (Lab Test Catalogue).
3. **Admin** Lab Technician ka account banata hai aur lab assign karta hai (Manage User Accounts).
4. **Patient** "Search Lab Tests" mein test dhoondh kar book karta hai → `lab_test_record` mein row, status `BOOKED`.
5. **Lab Technician** sign in karta hai, "Upload Lab Results" mein sirf **apni lab** ki bookings dekhta hai, PDF/JPG/PNG report upload karta hai → `lab_test_result` mein file, aur record `COMPLETED`.
6. **Patient** "My Lab Results" mein report dekhta hai. **Doctor** sirf apne patients ki reports dekh sakta hai.

---

## 3. MVC step by step: "User detail enter karta hai, pehle kis file mein jati hai, phir kahan?"

**Misaal: Admin naya Lab Technician account banata hai.** Ma'am ko yeh line by line dikhayein.

### Step 1: VIEW, `mujeeb/view/ManageAccountsPanel.java`
- Admin naam, email, role, laboratory aur password bharta hai aur **Create account** dabata hai.
- Button ka listener `onSaveClicked()` ko bulata hai.
- `onSaveClicked()` fields parhta hai (`name.getText()`, `password.getPassword()`, `lab.selectedId()`) aur yeh call karta hai:
  ```java
  UiTask.run(this, () -> controller.createAccount(nameText, emailText, pass, again, chosenRole, labId), result -> {
      form.showErrors(result.getFieldErrors());
      showResult(result);
  });
  ```
- **View mein koi SQL nahi, koi rule nahi.** Sirf data parhna aur jawab dikhana.

### Step 2: CONTROLLER, `mujeeb/controller/ManageAccountsController.java` → `createAccount(...)`
```java
if (!SessionContext.hasRole(Role.ADMIN)) return Result.fail(SessionContext.NOT_ALLOWED); // 1. role check
String name  = Validator.requireName(nameText, "name", "Full name", errors);           // 2. validation
String email = Validator.requireEmail(emailText, "email", errors);
Validator.requirePassword(password, confirm, "password", "confirm", errors);
if (role == Role.LAB_TECHNICIAN) Validator.requireChoice(labId, "lab", "a laboratory ...", errors); // 3. business rule
if (users.existsByEmail(email, 0)) errors.put("email", "This email is already registered.");
if (!errors.isEmpty()) return Result.invalid(errors);                                    // 4. errors wapis View ko
long id = accounts.create(name, email, PasswordHasher.hash(password), role, labId, SessionContext.userId()); // 5. Model ko bhejo
return Result.ok(id, "User account created successfully.");
```

### Step 3: MODEL / REPOSITORY, `mujeeb/model/UserAccount.java` → `create(...)`
- `User.insertAccount(...)` ko bulata hai, phir change log likhta hai (`account_change_log`).

### Step 4: MODEL / REPOSITORY, `common/model/User.java` → `insertAccount(...)`
```java
try (Connection connection = DatabaseConnection.open()) {
    connection.setAutoCommit(false);                       // transaction shuru
    INSERT INTO user_account (full_name, email, password_hash, role, account_status) VALUES (?, ?, ?, ?, 'ACTIVE')
    insertProfileRow(...)  // LAB_TECHNICIAN ke liye: INSERT INTO lab_technician_profile (user_id, lab_id) VALUES (?, ?)
    connection.commit();                                   // dono kamyab to save
} catch (SQLException e) { connection.rollback(); }        // koi ek fail to kuch save nahi
```

### Step 5: Jawab wapis
Model → Controller `Result.ok(...)` → View `showResult(result)`. Neeche status bar mein "User account created successfully." aata hai. Ghalti ho to `form.showErrors(...)` us field ke neeche laal message dikhata hai.

### Ek line mein yaad rakhein
> **View** (`...Panel.onXxxClicked`) → **Controller** (`...Controller.method`: role + Validator) → **Model** (`DomainClass.method`: SQL, jaise `User.insertAccount`) → **MySQL** → wapis `Result` → **View** message dikhata hai.

### Doosri misaal: Lab Technician report upload karta hai
1. **View** `mujeeb/view/UploadLabResultPanel.java` → `onFindClicked()` (patient ID se bookings), `onChooseFileClicked()` (file), `onUploadClicked()`.
2. **Controller** `mujeeb/controller/UploadLabResultController.java` → `uploadResult(...)`:
   - `SessionContext.hasRole(Role.LAB_TECHNICIAN)`
   - record sirf technician ki apni lab ka ho (`LabTestRecord.findLabOfTechnician`, `findUploadable`)
   - report date aaj ya pehle ki, test date se pehle nahi
   - file khaali nahi, 5 MB se kam, aur `detectType()` file ke pehle bytes se check karta hai ke asal mein PDF/PNG/JPG hai
3. **Model** `mujeeb/model/LabResult.java` → `insert(...)`: ek transaction mein `INSERT INTO lab_test_result ...` aur `UPDATE lab_test_record SET record_status = 'COMPLETED'`.

---

## 4. "SQL query wale functions kahan hain?"

**Saari SQL sirf `model` folders ki domain classes mein hai** (har class ke neeche "SQL functions of this domain class" wala hissa). View aur Controller mein ek bhi SQL nahi. Har query `PreparedStatement` se chalti hai (`?` placeholders), is liye SQL injection nahi hoti.

| File | Kaun si tables |
|---|---|
| `common/model/User.java` | `user_account`, profile rows (login, register) |
| `common/model/LookupItem.java` | `specialty`, `test_category`, `location` (dropdowns) |
| `common/model/Location.java` | `location` |
| `common/model/Dashboard.java` | Home page ke COUNT queries |
| `common/model/StarterData.java` | sirf khaali tables mein sample data |
| `huzaifa/model/DoctorProfile.java` | `doctor_profile` (search, update) |
| `huzaifa/model/PatientProfile.java` | `patient_profile` |
| `huzaifa/model/Consultation.java` | `consultation`, `consultation_disease`, `prescription` |
| `mujeeb/model/UserAccount.java` | `user_account`, `account_change_log` |
| `mujeeb/model/Laboratory.java` | `laboratory` |
| `mujeeb/model/LabTest.java` | `lab_test` |
| `mujeeb/model/LabTestRecord.java` | `lab_test_record` (booking) |
| `mujeeb/model/LabResult.java` | `lab_test_result` (report file) |
| `rayan/model/ScheduleSlot.java` | `doctor_schedule` |
| `rayan/model/Appointment.java` | `doctor_appointment` (book, cancel) |
| `rayan/model/Payment.java` | `payment` |
| `rayan/model/Disease.java` | `disease` |

Database ka poora design (saari tables, keys, constraints): `database/schema.sql`. Baad ke changes: `database/migrations/001_lookup_tables.sql` aur `002_payment_method.sql` (payment methods ki table).

---

## 5. "Database kaise connect aur configure kiya?"

**File:** `common/db/DatabaseConnection.java` → `open()`

1. `config/db.properties` file parhta hai. Is mein teen cheezein hain: `db.url`, `db.user`, `db.password`.
2. URL: `jdbc:mysql://localhost:3306/pulse_system` (MySQL apne computer par, port 3306, database `pulse_system`).
3. `Class.forName("com.mysql.cj.jdbc.Driver")` se MySQL ka JDBC driver load hota hai. Driver ki jar file `lib/mysql-connector-j-26.10.0.jar` mein hai.
4. `DriverManager.getConnection(url, user, password)` connection deta hai.
5. Har domain class ka SQL function `try (Connection connection = DatabaseConnection.open()) {...}` likhta hai, is liye kaam khatam hote hi connection khud band ho jata hai.

**Password code mein kyun nahi?** Security ke liye credentials sirf `config/db.properties` mein hain. Yeh file Git mein nahi jati (`.gitignore`). Naye computer par `config/db.properties.example` copy kar ke apna user/password likhte hain.

**Ma'am ko kya kahein:** "Connection ka code ek hi class `DatabaseConnection` mein hai. Har member ki domain classes (model) isi ko bulati hain. Username aur password config file se aate hain, code mein hard-coded nahi hain."

> Viva mein `config/db.properties` screen par mat kholiye, us mein asli password hai. `db.properties.example` dikhayein.

**Database error aaye to?** `common/db/DbErrors.java` → `friendly(exception)` asaan message deta hai (maslan "Record already exists…") aur detail `logs/pulse.log` mein likhta hai.

---

## 6. Main files: agar sirf 10 files dikhani hon

| # | File | Kyun important |
|---|---|---|
| 1 | `Main.java` | App yahan se shuru hoti hai |
| 2 | `AppScreens.java` | Kis role ko kaun si screen (Admin, Lab Technician yahin hain) |
| 3 | `common/view/MainFrame.java` | Main window: header, sidebar, screens badalna |
| 4 | `common/auth/controller/AuthController.java` | Login, register, first admin |
| 5 | `common/db/DatabaseConnection.java` | MySQL connection |
| 6 | `common/validation/Validator.java` | Saari validation ek jagah |
| 7 | `common/session/SessionContext.java` | Kaun login hai, `hasRole()` check |
| 8 | `common/result/Result.java` | Controller se View tak jawab (success, data, message, errors) |
| 9 | `common/view/BasePanel.java` | Har screen ka base (title, cards, status bar) |
| 10 | `database/schema.sql` | Database ki tables |

Phir har member apne folder ki files dikhaye (`docs/members/<naam>/README.md` mein list hai).

---

## 7. Har member kya bolega (ek line)

- **Huzaifa:** "Meri use cases Search Doctor, Doctor Profile, Patient Profile aur Online Diagnosis hain. Misaal: `DoctorProfilePanel.onSaveClicked()` → `DoctorProfileController.saveProfile()` → `DoctorProfile.update()`."
- **Mujeeb:** "Meri use cases Search Lab Test, Upload Lab Results, View Lab Results aur Manage User Accounts hain. Admin aur Lab Technician ki screens meri hain. Misaal: `UploadLabResultPanel.onUploadClicked()` → `UploadLabResultController.uploadResult()` → `LabResult.insert()`."
- **Rayan:** "Meri use cases Make Appointment, Define Schedule, Make Payment aur Disease Information hain. Misaal: `BookAppointmentPanel.onConfirmClicked()` → `AppointmentController.bookSlot()` → `Appointment.book()`."

---

## 8. Viva ke mumkin sawal aur chhote jawab (zor se bolne ke liye)

**Q: MVC kya hai aur tumhare code mein kahan hai?**
A: Model, View, Controller. View `view` folder mein hai (Swing screens), Controller `controller` folder mein (rules aur validation), aur Model `model` folder mein: domain classes jin ke andar data bhi hai aur un ke SQL functions bhi. Har member ke folder mein yeh chaaron hain.

**Q: SQL functions kahan hain? Domain class mein kyun?**
A: Ma'am ne kaha tha SQL functions domain class ke andar hon, is liye har domain class (jaise `DoctorProfile`) mein upar fields hain (naam, fee, specialty) aur neeche static SQL functions (`DoctorProfile.search(...)`, `DoctorProfile.update(...)`). Is pattern ko Active Record kehte hain. Controller sirf `DoctorProfile.update(profile)` bulata hai; View kabhi SQL ko nahi chhoota.

**Q: View seedha database se baat kyun nahi karta?**
A: Taake har hissa alag rahe. Screen badlein to SQL nahi tootti; database badlein to screen nahi badalni padti. Testing bhi asaan hai: humara `e2e-check.sh` screen ke baghair controllers ko test karta hai.

**Q: Validation kahan hoti hai?**
A: `common/validation/Validator.java` mein saari rules hain, aur har Controller unhein call karta hai. Database bhi UNIQUE, FOREIGN KEY aur CHECK constraints se double check karta hai.

**Q: Agar Patient admin ki screen khol le to?**
A: Pehli baat, menu mein dikhegi hi nahi (`AppScreens`). Doosri baat, har Controller khud `SessionContext.hasRole(...)` check karta hai, is liye kaam nahi hoga.

**Q: Password kaise save hota hai?**
A: Plain text mein nahi. `PasswordHasher` PBKDF2 hash aur salt ke saath save karta hai. Login par hash match hota hai.

**Q: Do patient ek hi slot ek waqt mein book karein to?**
A: `Appointment.book()` transaction mein `SELECT ... FOR UPDATE` se slot lock karta hai. Pehle wale ki booking hogi, doosre ko message milega ke slot ab available nahi.

**Q: Transaction kyun use kiya?**
A: Jab ek kaam mein do tables badalni hon, jaise account aur profile, to dono save hon ya koi bhi nahi. Fail hone par `rollback()`.

**Q: Dropdown mein data kahan se aata hai?**
A: Database se. Specialty `specialty` table se, test category `test_category` se, city `location` se, `LookupItem` ke zariye. Doctor naya specialty likhe to `findOrCreate()` use save kar deta hai, aur woh sab dropdowns mein aa jata hai.

**Q: Lab Technician har lab ki report upload kar sakta hai?**
A: Nahi. `UploadLabResultController` sirf us lab ki bookings dikhata hai jo admin ne us technician ko assign ki hai.

**Q: File upload safe kaise hai?**
A: 5 MB limit, aur `detectType()` file ke pehle bytes (magic bytes) check karta hai. Agar kisi ne .exe ka naam badal kar .pdf kar diya ho to bhi reject ho jata hai.

**Q: Payment asli hai?**
A: Nahi, DEMO hai aur screen par DEMO likha hai. EasyPaisa/JazzCash sirf dikhane ke liye hain. Wallet number `0000` par khatam ho to failure flow dikhata hai.

**Q: Domain model aur code ka kya taluq hai?**
A: Domain model ki har cheez ki ek domain class (model) aur ek table hai, maslan Lab Test → `LabTest.java` → `lab_test` table. Poori list `docs/DOMAIN_MODEL.md` mein hai.

**Q: Kya chalta hua dikha sakte ho ke sab kaam karta hai?**
A: Haan. `./test.sh` (54 validation checks), `./db-check.sh` (21 tables), `./e2e-check.sh` (har use case ke 90 checks). E2E apna test data khud saaf kar deta hai.

---

## 9. Viva ke din ki checklist

- [ ] MySQL chal raha ho, phir `./run.sh` se app khol kar rakhein.
- [ ] Har role ka ek account tayyar ho (Patient, Doctor, Lab Technician, Admin), taake login kar ke dikha sakein.
- [ ] Code editor mein yeh files pehle se khuli hon: `AppScreens.java`, `DatabaseConnection.java`, `ManageAccountsPanel.java`, `ManageAccountsController.java`, `User.java`.
- [ ] Section 3 ka flow ek dafa khud zor se bol kar practice karein.
