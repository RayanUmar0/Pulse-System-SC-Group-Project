# PULSE: `common` folder aur sab cheezein asal mein kaise connect hoti hain

Folder: `PULSE_MVC_System/src/main/java/pulse/common`
Yeh sab kuch asal code parh ke likha gaya hai (15 Dec 2026). Har method ka naam code mein jaisa hai waisa hi likha hai.

---

## 1. Pehle bara picture (ek line mein)

**`common` = woh cheezein jo sab members share karte hain.**
Huzaifa, Mujeeb, Rayan ke folders sirf apne use cases rakhte hain (har ek mein `view/`, `controller/`, `model/`). Login, window, database connection, validation, dropdowns, popup, theme — yeh sab `common` mein ek dafa likha hai aur sab use karte hain.

Ek important baat jo verify ki: **kisi member ka folder doosre member ka folder import nahi karta** (huzaifa, mujeeb, rayan mein cross-import zero hai). Woh sirf `common` ko import karte hain. Ek screen se doosre member ki screen kholni ho to `Navigator` use hota hai (neeche explain hai).

---

## 2. `common` ke har folder ka kaam (har file ek line)

### `common/auth/` — Sign in / Register / First Admin (MVC apne andar)
| File | Kaam |
|---|---|
| `auth/view/AuthScreen.java` | Sign in, Register (Patient/Doctor) aur First Administrator ka form. Role ka dropdown nahi hai, role database se aata hai. |
| `auth/controller/AuthController.java` | `signIn`, `register`, `isFirstAdminNeeded`, `createFirstAdmin`, `refreshSession`, `signOut`. Validate karta hai, `User` model ko call karta hai, `SessionContext` mein user rakhta hai. |

### `common/home/` — Har role ka Home dashboard
| File | Kaam |
|---|---|
| `home/view/HomePanel.java` | Greeting, summary cards (asli counts), "Up next" aur Quick actions. Card click → `Navigator.open(...)`. |
| `home/controller/HomeController.java` | `loadCards()` aur `loadAgenda()`: role dekh ke `Dashboard.count(...)` / `Dashboard.agenda(...)` call karta hai. |

### `common/account/` — My Account (har role)
| File | Kaam |
|---|---|
| `account/view/MyAccountPanel.java` | Apni account details aur Change password form. |
| `account/controller/AccountController.java` | `loadMe()` aur `changePassword(...)`: Validator + `PasswordHasher` → `User.updatePasswordHash`. |

### `common/lookup/` — Admin ki "Dropdown Lists" screen
| File | Kaam |
|---|---|
| `lookup/view/LookupAdminPanel.java` | Admin specialty / test category / payment method add, rename, deactivate karta hai. |
| `lookup/controller/LookupAdminController.java` | `loadList`, `addValue`, `rename`, `setActive` — sirf ADMIN ko allow, phir `LookupItem` ko call. |

### `common/model/` — Shared Models (data + us ki SQL ek hi class mein)
| File | Kaam |
|---|---|
| `model/User.java` | Table `user_account`. `findByEmail`, `findPasswordHash`, `findById`, `existsByEmail`, `countActiveAdmins`, `insertAccount` (account + profile row ek transaction mein), `updatePasswordHash`. |
| `model/LookupItem.java` | Har database-wala dropdown option (id + naam). `findActive`, `findOrCreate`, `findCities`, `findActiveLaboratories`, `findDiseases`, `findBookableDoctors` etc. |
| `model/LookupList.java` | enum: SPECIALTY, TEST_CATEGORY, PAYMENT_METHOD — har ek ka table aur column naam. Naya value = sirf nayi row, Java change nahi. |
| `model/Location.java` | Table `location` (address + city). `findOrCreate(address, city)`. |
| `model/Dashboard.java` | Home cards ke liye COUNT queries aur agenda queries. Sirf HomeController use karta hai. |
| `model/StarterData.java` | `insertWhenEmpty()`: naye khali database mein demo data dalta hai, sirf khali tables mein. |

### `common/db/` — Database se baat
| File | Kaam |
|---|---|
| `db/DatabaseConnection.java` | `open()`: `config/db.properties` parh ke MySQL ka JDBC `Connection` deta hai. Har Model yahi call karta hai. |
| `db/DbErrors.java` | `friendly(SQLException)`: technical error ko simple message banata hai (e.g. 1062 → "This record already exists") aur `logs/pulse.log` mein likhta hai. |
| `db/MigrationRunner.java` | `applyPending()`: `database/migrations` ki files ek dafa chalata hai, kabhi data drop nahi karta. |

### `common/result/`
| File | Kaam |
|---|---|
| `result/Result.java` | Har Controller method yahi return karta hai: `success`, `data`, `message`, `fieldErrors`. `Result.ok(...)`, `Result.fail(...)`, `Result.invalid(errors)`. View ko kabhi exception nahi milti. |

### `common/session/`
| File | Kaam |
|---|---|
| `session/SessionContext.java` | Kaun login hai yaad rakhta hai (static `currentUser`). `signIn`, `signOut`, `userId()`, `hasRole(...)`, `NOT_ALLOWED` message. |
| `session/Role.java` | enum: PATIENT, DOCTOR, LAB_TECHNICIAN, ADMIN. |
| `session/PasswordHasher.java` | `hash(...)` aur `verify(...)`: PBKDF2 salted hash. Password plain text kabhi save nahi hota. |

### `common/validation/`
| File | Kaam |
|---|---|
| `validation/Validator.java` | Saare input rules: `requireName`, `requireEmail`, `requirePassword`, `requirePhone`, `requireMoney`, `requireChoice`, `requireLookupName`, date/time checks… Galti ho to `errors` map mein `field → message` dalta hai. |

### `common/view/` — Shared screen building blocks
| File | Kaam |
|---|---|
| `view/MainFrame.java` | Asli window (JFrame). Sign in screen ya dashboard (sidebar + top bar + content) dikhata hai. Screens bana ke CardLayout mein rakhta hai. |
| `view/ScreenEntry.java` | Sidebar ka ek item: key, menu text, owner, description, aur screen banane ka tareeqa (`Supplier<BasePanel>`). |
| `view/Navigator.java` | Ek screen doosri screen ko key se khol sakti hai, class import kiye baghair: `Navigator.open("book-appointment", id)`. |
| `view/BasePanel.java` | Har screen ka parent: title, cards, neeche status line. `onShow()`, `receive(id)`, `showResult`, `showOutcome`. |
| `view/UiTask.java` | Controller call background (SwingWorker) mein chalata hai taake screen freeze na ho, phir Result wapas screen ko deta hai. |
| `view/FormGrid.java` | Form layout: label, input, hint; `showErrors(fieldErrors)` se field ke neeche red error. |
| `view/DataTable.java` | Table; khali ho to wajah wala message dikhata hai. `setRows`, `selectedId`. |
| `view/LookupComboBox.java` | Database se bhara dropdown, pehla item placeholder (id 0). `setItems`, `selectedId`, `selectById`. |
| `view/Popup.java` | `Popup.success`, `Popup.error`, `Popup.confirm` — blue/red themed dialog. |
| `view/DatePicker.java` | Date spinner (ghalat date type hi nahi ho sakti). |
| `view/TimePicker.java` | 15-minute steps wala time chooser. |

### `common/theme/`
| File | Kaam |
|---|---|
| `theme/Theme.java` | Saare colors, fonts, sizes ek jagah (navy #14425E, primary #127799 …). `Theme.install()`. |
| `theme/UiFactory.java` | Styled buttons, text fields, labels, cards banata hai: `primaryButton`, `textField`, `card` … |
| `theme/PulseLogo.java` | PULSE logo code se draw hota hai (koi image file nahi). |

> Note: `AppScreens.java` aur `Main.java` `common` mein nahi, seedha `pulse/` package mein hain. Inhi do files se sab jurta hai.

---

## 3. Wiring step by step (asli code se)

### Step 1 — App start: `Main.main`
`pulse/Main.java`:
```java
MigrationRunner.applyPending();      // DB tables update
StarterData.insertWhenEmpty();       // khali tables mein demo data
SwingUtilities.invokeLater(() -> {
    Theme.install();
    new MainFrame(AppScreens::forRole).setVisible(true);
});
```
Yani `Main` window banata hai aur usay **`AppScreens::forRole`** function de deta hai — "kis role ko kaunsi screens dikhani hain".

### Step 2 — Window: `MainFrame` constructor
`common/view/MainFrame.java`:
```java
authScreen = new AuthScreen(this::showDashboard);   // login kamyab ho to showDashboard chale
window.add(authScreen, "auth");
window.add(buildDashboard(), "dashboard");
Navigator.register(this);                            // Navigator ab MainFrame ko jaanta hai
showSignIn("");
```
MainFrame ke paas apna field bhi hai: `private final AuthController authController = new AuthController();` (session refresh aur Sign out ke liye).

### Step 3 — Login: `AuthScreen` → `AuthController` → `User` → DB
`AuthScreen` ka field: `private final AuthController controller = new AuthController();`
```java
// AuthScreen.onSignInClicked()
UiTask.run(null, () -> controller.signIn(email, password), result -> {
    if (result.isSuccess()) onSignedIn.accept(result.getData());   // = MainFrame.showDashboard(user)
    else { loginForm.showErrors(result.getFieldErrors()); showError(result.getMessage()); }
});
```
`AuthController.signIn(...)`:
1. `Validator.requireEmail(...)` — galti ho to `Result.invalid(errors)`
2. `User.findByEmail(email)` aur `User.findPasswordHash(email)` — SQL
3. `PasswordHasher.verify(password, hash)`
4. `user.isActive()` check
5. **`SessionContext.signIn(user)`** — ab sab ko pata hai kaun login hai
6. `return Result.ok(user, "Welcome, ...")`

### Step 4 — Dashboard banna: `MainFrame.showDashboard(user)` → `AppScreens.forRole(role)`
```java
for (ScreenEntry entry : menuForRole.apply(user.getRole())) { ... menu.add(new MenuItem(entry)); }
openScreen("home", 0);
```
`menuForRole` wahi `AppScreens::forRole` hai jo Main ne diya. `AppScreens.forRole(Role)` role ke hisaab se list banata hai, e.g. PATIENT ke liye:
```java
new ScreenEntry("search-doctor", "Search Doctor", "Huzaifa", "...", SearchDoctorPanel::new)
```
Har role ke aakhir mein `"account"` (MyAccountPanel) aur shuru mein `"home"` (HomePanel) add hota hai. ADMIN ko `"lookups"` (LookupAdminPanel) bhi milta hai.

### Step 5 — Screen khulna: `MainFrame.openScreen(key, id)`
```java
UiTask.run(null, authController::refreshSession, result -> {
    if (!result.isSuccess()) { showSignIn(result.getMessage()); return; }  // account deactivate ho gaya to bahar
    BasePanel screen = createdScreens.get(key);
    if (screen == null) { screen = entry.create(); ... }   // ScreenEntry ka Supplier → new SearchDoctorPanel()
    contentCards.show(content, key);
    screen.onShow();                 // screen apna data load kare
    if (id > 0) screen.receive(id);  // doosri screen se id aayi ho
});
```
Screen **pehli dafa click par** banti hai, phir reuse hoti hai. Har dafa kholne par `refreshSession` database se user dobara check karta hai.

### Step 6 — View ko Controller kaise milta hai?
**Field ke zariye, View khud `new` karta hai.** Har View mein yeh line hai (21 views mein verify kiya, koi exception nahi):
```java
public class SearchDoctorPanel extends BasePanel {
    private final SearchDoctorController controller = new SearchDoctorController();
```
Constructor mein pass nahi hota, koi framework nahi. View sirf apne Controller ko jaanta hai.

### Step 7 — View → Controller (UiTask ke through)
```java
// SearchDoctorPanel
UiTask.run(this, () -> controller.searchDoctors(specialtyId, cityText, nameText, feeText, available), result -> { ... });
```
`UiTask.run` → `panel.showLoading()` → SwingWorker background mein controller call → `done()` mein Result wapas Swing thread par → `whenDone.accept(result)`. Agar koi unexpected exception aaye to `DbErrors.log` + `Result.fail("Something went wrong...")`.

### Step 8 — Controller ke andar (har Controller ka same pattern)
`huzaifa/controller/SearchDoctorController.searchDoctors(...)`:
```java
if (!SessionContext.hasRole(Role.PATIENT, Role.ADMIN)) return Result.fail(SessionContext.NOT_ALLOWED); // 1. role check
Map<String, String> errors = new LinkedHashMap<>();
String name = Validator.optionalSearch(nameText, "name", "Doctor name", 60, errors);               // 2. validation
...
if (!errors.isEmpty()) return Result.invalid(errors);
try {
    List<DoctorProfile> found = DoctorProfile.search(specialtyId, city, name, maxFee, onlyAvailable); // 3. Model
    return Result.ok(found, message);                                                                // 4. Result
} catch (SQLException exception) {
    return Result.fail(DbErrors.friendly(exception));                                                 // 5. error
}
```
Yaad rakho: **Role check → Validator → Model → Result / DbErrors.**

### Step 9 — Controller → Model → `DatabaseConnection`
Models **static methods** hain (Active Record style: class ka data aur us ki SQL ek hi jagah). Controller seedha `ClassName.method(...)` call karta hai, object nahi banata. Model ke andar:
```java
// common/model/User.findByEmail
try (Connection connection = DatabaseConnection.open();
     PreparedStatement query = connection.prepareStatement(sql)) {
    query.setString(1, email);
    try (ResultSet rows = query.executeQuery()) { return rows.next() ? readUser(rows) : null; }
}
```
`DatabaseConnection.open()`: `config/db.properties` (ya env variables `PULSE_DB_URL/USER/PASSWORD`) parhta hai → `Class.forName("com.mysql.cj.jdbc.Driver")` → `DriverManager.getConnection(url, user, password)`. Har call nayi connection kholti hai aur try-with-resources usay band kar deta hai. SQL hamesha `PreparedStatement` `?` ke saath (SQL injection safe).

### Step 10 — Wapas: Result → View
Model data return karta hai (ya `SQLException` throw) → Controller usay `Result` mein lapet ta hai → UiTask View ko deta hai → View:
- list ho to `table.setRows(...)` / `combo.setItems(...)`
- validation galti ho to `form.showErrors(result.getFieldErrors())` (field ke neeche red)
- message ho to `showResult(result)` (status line) ya `showOutcome(result, "Saved")` (status line + Popup)

### Step 11 — `SessionContext` kahan kahan aata hai
- `AuthController.signIn` → `SessionContext.signIn(user)` likhta hai
- `MainFrame` ka Sign out button → `authController.signOut()` → `SessionContext.signOut()`
- `AuthController.refreshSession` (har screen khulne par) → user dobara DB se, deactivate ho to signOut
- Har Controller → `SessionContext.hasRole(...)` (permission) aur `SessionContext.userId()` (apna data, e.g. `HomeController` mein `long me = SessionContext.userId();`)

Is liye menu chupana akeli security nahi — Controller dobara role check karta hai.

---

## 4. Members `common` ko kaise reuse karte hain (imports gin ke dekha)

Teeno member folders yeh common cheezein import karte hain:

| Common cheez | Kaun use karta hai / kaise |
|---|---|
| `BasePanel` | Har member View `extends BasePanel` (title, status line, `onShow`, `receive`). |
| `UiTask` | Har View Controller ko isi se call karta hai. |
| `Result` | Har Controller method ka return type. |
| `Validator` | Controllers mein validation (huzaifa, mujeeb, rayan teeno). |
| `SessionContext` + `Role` | Har Controller mein role check aur logged-in user id. |
| `DbErrors` | Har Controller ke `catch (SQLException)` mein. |
| `DatabaseConnection` | Har member ka Model (`DoctorProfile`, `LabTest`, `Appointment`, `Disease` …) `DatabaseConnection.open()` se connection leta hai. |
| `LookupItem` + `LookupList` + `LookupComboBox` | Database se bhare dropdowns: specialty, city, lab, category, disease, doctor. |
| `FormGrid`, `DataTable`, `Popup`, `DatePicker`, `TimePicker`, `UiFactory`, `Theme` | Saari screens ka same look aur form/table. |
| `Navigator` | Ek member ki screen doosre ki screen kholti hai. |
| `User`, `PasswordHasher`, `Location` | Mujeeb ka Manage Accounts (`UserAccount.create` andar se `User.insertAccount` call karta hai, `PasswordHasher.hash`), profiles mein `Location.findOrCreate`. |

**MainFrame ko koi member import nahi karta.** Members sirf `BasePanel` banate hain; unhein window mein `AppScreens` (ScreenEntry ke zariye) lagata hai.

### Real examples
- **Huzaifa → Rayan (Navigator):** `SearchDoctorPanel` mein
  `book.addActionListener(event -> Navigator.open("book-appointment", results.selectedId()));`
  → `MainFrame.openScreen("book-appointment", doctorId)` → `BookAppointmentPanel.receive(doctorId)` jo doctor pehle se select kar deta hai. Huzaifa ne Rayan ki class import nahi ki.
- **Mujeeb:** `SearchLabTestPanel` → `Navigator.open("my-lab-results", 0)`.
- **Rayan:** `MyAppointmentsPanel` → `Navigator.open("book-appointment", 0)`.
- **Lookup (dynamic dropdown):** `SearchDoctorController.loadSpecialties()` → `LookupItem.findActive(LookupList.SPECIALTY)` → `SELECT ... FROM specialty WHERE active = TRUE`. Admin `LookupAdminController.addValue(...)` → `LookupItem.findOrCreate(...)` se nayi specialty dale to woh har specialty dropdown mein aa jaati hai (Java change nahi).

---

## 5. Poori chain ek nazar mein

```
run.sh
 └─ Main.main()
     ├─ MigrationRunner.applyPending()  ──► DatabaseConnection.open() ──► MySQL
     ├─ StarterData.insertWhenEmpty()
     └─ new MainFrame(AppScreens::forRole)
          ├─ new AuthScreen(this::showDashboard)
          └─ Navigator.register(this)

User "Sign in" dabata hai
 AuthScreen.onSignInClicked()
  └─ UiTask.run(→ AuthController.signIn(email, pwd))
       ├─ Validator.requireEmail
       ├─ User.findByEmail / User.findPasswordHash ──► DatabaseConnection.open() ──► user_account
       ├─ PasswordHasher.verify
       ├─ SessionContext.signIn(user)
       └─ Result.ok(user)
  └─ MainFrame.showDashboard(user)
       └─ AppScreens.forRole(role) → List<ScreenEntry> → sidebar
       └─ openScreen("home")

User sidebar par "Search Doctor" dabata hai
 MainFrame.openScreen("search-doctor", 0)
  ├─ UiTask.run(→ AuthController.refreshSession) (account abhi bhi active?)
  ├─ ScreenEntry.create() → new SearchDoctorPanel()
  │     (field: controller = new SearchDoctorController())
  └─ screen.onShow()
       └─ UiTask.run(→ controller.loadSpecialties()) → LookupItem.findActive(SPECIALTY) → specialty table
User "Search" dabata hai
 SearchDoctorPanel → UiTask.run(→ SearchDoctorController.searchDoctors(...))
   ├─ SessionContext.hasRole(PATIENT, ADMIN)
   ├─ Validator.optionalSearch / requireMoney
   ├─ DoctorProfile.search(...) ──► DatabaseConnection.open() ──► doctor_profile + user_account + specialty + location
   └─ Result.ok(list, "3 doctor(s) found") / Result.invalid(errors) / Result.fail(DbErrors.friendly(e))
 ◄─ View: table.setRows(...) / form.showErrors(...) / showResult(...)
User "Book this doctor" dabata hai
 Navigator.open("book-appointment", doctorId) → MainFrame.openScreen → BookAppointmentPanel.receive(doctorId)  (Rayan)
```

---

## 6. Mam ko ye bolna hai (short script)

> "Mam, hamara project MVC hai. Har member ka folder — Huzaifa, Mujeeb, Rayan — apne use cases ke liye view, controller aur model rakhta hai, aur jo cheez sab ko chahiye woh `common` mein ek dafa likhi hai.
>
> App `Main.main` se start hoti hai: pehle `MigrationRunner` database update karta hai, phir `MainFrame` window banti hai aur usay `AppScreens.forRole` diya jata hai, jo decide karta hai kis role ko kaunsi screens milein.
>
> Pehle `AuthScreen` aati hai. Sign in par View `AuthController.signIn` call karta hai, Controller `Validator` se email check karta hai, phir Model `User.findByEmail` database se account laata hai, `PasswordHasher.verify` password check karta hai, aur user `SessionContext` mein save ho jata hai. Role form se nahi, database se aata hai.
>
> Phir `MainFrame.showDashboard` role ki screens sidebar mein lagata hai. Har View apna Controller field mein khud banata hai, jaise `private final SearchDoctorController controller = new SearchDoctorController();`. View `UiTask.run` se Controller call karta hai taake screen freeze na ho.
>
> Har Controller ka same pattern hai: pehle `SessionContext.hasRole` se permission, phir `Validator`, phir Model ka static method jaise `DoctorProfile.search`, aur jawab hamesha `Result` mein wapas — success, data, message aur field errors. Model `DatabaseConnection.open()` se MySQL connection leta hai aur `PreparedStatement` se SQL chalata hai. Error aaye to `DbErrors.friendly` simple message bana deta hai.
>
> Dropdowns hard-coded nahi: `LookupItem` aur `LookupList` database se aate hain, admin nayi specialty add kare to har dropdown mein aa jaati hai. Aur ek member doosre member ki class import nahi karta; screen kholni ho to `Navigator.open("book-appointment", doctorId)` use hota hai, jaise Search Doctor se Book Appointment."

---

## 7. Dhyan rakhna (agar mam file khol ke dekhein)

Kuch purane comments abhi bhi code mein hain jo current code se match nahi karte. Code sahi chalta hai, sirf comment purana hai:
- `DatabaseConnection.java` ka comment kehta hai "Shared by every repository… XxxRepository method". Ab repository folder nahi hai; **Models** (e.g. `User`, `DoctorProfile`) `DatabaseConnection.open()` call karte hain.
- `Validator.java` ka comment kehta hai "only then calls the Repository". Asal mein Controller phir **Model** call karta hai.
- `AuthController.java` ka comment "LoginPanel / RegisterPanel / FirstAdminPanel" kehta hai. Asal mein teeno forms ek hi class **`AuthScreen`** mein hain.

Agar mam poochein: "Repository kahan hai?" → "Mam, hum ne Active Record style rakha hai: har domain class ke andar us ki SQL static methods mein hai, is liye alag repository layer nahi."
