# PULSE: poora project, aasaan Roman Urdu mein

Yeh file viva / Ma'am ko samjhane ke liye hai. Har cheez yahan short mein hai; detail ke liye `docs/` ki baqi files dekhein.

## 1. Project kya hai?

PULSE ek Java Swing desktop app hai jo MySQL database se baat karti hai. Is mein 4 roles hain: **Patient, Doctor, Lab Technician, Administrator**. Sign in ke baad har role ko sirf apni screens sidebar mein nazar aati hain (role-based dashboard). Yeh faisla `AppScreens.forRole(role)` mein hota hai.

## 2. MVC kaise lagaya?

Har member ke folder mein 4 hisse hain:

| Folder | Kaam | Misaal |
|---|---|---|
| `view/` | Screen banana, user ka data parhna, jawab dikhana | `DoctorProfilePanel` |
| `controller/` | Role check, har field ki validation, use case ke rules | `DoctorProfileController` |
| `model/` | Domain class: data (fields, getter/setter) + us ke SQL functions (PreparedStatement, transactions) | `DoctorProfile` |

**Rule:** View mein kabhi SQL nahi. Model mein kabhi Swing nahi. Controller dono ke beech pul hai.

## 3. Data kahan se kahan jata hai? (misaal: Doctor profile save)

1. Doctor form bharta hai aur **Save** dabata hai → `DoctorProfilePanel.onSaveClicked()` fields parhta hai.
2. View controller ko bhejta hai → `DoctorProfileController.saveProfile(...)`.
3. Controller pehle `SessionContext.hasRole(Role.DOCTOR)` check karta hai.
4. Phir `Validator` se har field check: phone `03XXXXXXXXX`, fee > 0, experience 0–60 waghera. Ghalti ho to `Result.invalid(errors)` wapis, aur screen par us field ke neeche laal message aata hai.
5. Sab theek ho to naya specialty `LookupItem.findOrCreate(...)` se save hota hai aur `DoctorProfile.update(...)` transaction mein `user_account` aur `doctor_profile` update karta hai.
6. Controller `Result.ok(...)` lautata hai, screen neeche "Profile saved." dikhati hai.

Har use case isi pattern par chalta hai. Har screen ka path `docs/USE_CASE_MAP.md` mein table mein likha hai.

## 4. Kis member ka kya kaam?

- **Huzaifa** (`pulse/huzaifa`): Search Doctor, Manage Doctor Profile, Manage Patient Profile, Online Diagnosis (+ Consultation History).
- **Mujeeb** (`pulse/mujeeb`): Search Lab Test (booking ke saath), Upload Lab Results, View Lab Results, Manage User Accounts (+ Laboratories, Lab Test Catalogue).
- **Rayan** (`pulse/rayan`): Make Appointment (+ My Appointments / cancel), Define/Update Schedule, Make Payment (demo), Manage Disease Information.
- **Common** (`pulse/common`): Sign in, Register, First admin, Home dashboard, Dropdown Lists, aur sab ki shared cheezein (Validator, Theme, Result, database connection).

Har member ki detail: `docs/members/<naam>/README.md`.

## 5. Dynamic dropdowns (khaali dabbe nahi)

- Specialty, test category aur city ab database se aate hain (tables: `specialty`, `test_category`, `location`).
- Doctor apne profile mein naya specialty type kare (maslan "Sports Medicine") to woh save ho jata hai aur agli dafa Search Doctor, Book Appointment, Disease waghera ke dropdown mein khud aa jata hai.
- Admin "Dropdown Lists" screen se values rename / band / chalu kar sakta hai.
- Koi list khaali ho to table mein khaali dabba nahi, balke message aata hai (maslan "No doctor matches these filters…").

## 6. Validation

Saari rules ek jagah: `common/validation/Validator.java`. Naam, email, password (8–64, letter + number), phone, paise, dates, time range, dropdown selection. Controller yeh rules chalata hai; database bhi UNIQUE / FOREIGN KEY / CHECK se double hifazat karta hai. Detail: `docs/VALIDATION_RULES.md`.

## 7. Theme

Ek hi blue theme, sirf `common/theme/Theme.java` mein: Navy `#14425E` sidebar, Primary `#127799` header aur main buttons, light blue `#C2E1F7` selected cheez, laal `#B3261E` sirf errors aur delete/cancel ke liye. Font Arial. Detail: `docs/THEME.md`.

## 8. Database aur hifazat

- Purana data kabhi delete ya reset nahi hua. Kaam shuru karne se pehle backup bana: `/home/niko/SEM 5/SC/PULSE_MVC_System_backup_2026-12-13.zip` aur `/home/niko/SEM 5/SC/PULSE_db_backup_2026-12-13.sql`.
- Naye tables `database/migrations/001_lookup_tables.sql` aur `002_payment_method.sql` se aaye. `./migrate.sh` har migration sirf ek dafa chalata hai (record `schema_migration` table mein). Purane text columns bhi rakhe gaye.
- Password PBKDF2 hash mein save hota hai. Saari SQL PreparedStatement se, is liye SQL injection nahi.
- Purana code delete nahi kiya, `legacy/src-before-restructure` mein rakha hai.

## 9. Kaise chalayein aur test karein

```bash
./migrate.sh      # naye tables/columns (sirf pehli dafa kuch karta hai)
./run.sh          # app chalao
./test.sh         # 54 validation checks
./db-check.sh     # 20 tables parhne ka check
./e2e-check.sh    # 90 checks, har use case controller se chala kar; test data khud saaf
```

## 10. Viva mein aksar sawal

- **MVC kyun?** Screen, rules aur database alag hain; ek badlo to doosra nahi tootta, aur har member apna hissa samjha sakta hai.
- **Dropdown database se kyun?** Naya specialty/category code badle baghair aa jaye.
- **Do patient ek slot ek sath book karein to?** `Appointment.book()` transaction mein `SELECT … FOR UPDATE` lagata hai; doosre ko "slot ab available nahi" milta hai.
- **Lab report ki file safe kaise?** 5 MB limit aur file ke pehle bytes (magic bytes) se asal type check: sirf PDF / JPG / PNG.
- **Payment asli hai?** Nahi, DEMO hai. Wallet number `0000` par khatam ho to fail dikhata hai taake failure flow bhi demo ho sake.
- **Fesla jahan documents mein farq tha?** `docs/CONFLICTS_AND_DECISIONS.md` mein har decision aur wajah likhi hai.
