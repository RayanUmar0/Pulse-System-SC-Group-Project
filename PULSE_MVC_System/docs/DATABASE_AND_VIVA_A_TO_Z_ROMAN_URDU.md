# Database kaise dekhein + Ma'am ko A se Z kaise samjhayein (Roman Urdu)

Is file ke do hisse hain:
- **Hissa 1:** backend mein database kaise dekhein aur test karein.
- **Hissa 2:** viva mein poora hal shuru se aakhir tak kaise samjhayein.

---

## Hissa 1: Database dekhna aur test karna

Teen tareeqe hain. Viva ke liye pehla (`db-view.sh`) sab se asaan hai, kyun ke us mein password type nahi karna parta.

### Tareeqa 1: `./db-view.sh` (sab se asaan, sirf parhta hai)

Project folder mein terminal kholein aur chalayein:

```bash
./db-view.sh
```

Har table aur us ki rows ki ginti aa jati hai, jaise `user_account 13`, `doctor_appointment 2`.

Saare users dekhne ke liye:

```bash
./db-view.sh users
```

Yeh id, naam, email, role (PATIENT / DOCTOR / LAB_TECHNICIAN / ADMIN), status (ACTIVE / INACTIVE) aur banne ka waqt dikhata hai.
Password ka hash kabhi nahi dikhta.

Kisi bhi table ki 50 nayi rows dekhne ke liye:

```bash
./db-view.sh doctor_appointment
```

Kuch aur misalen: `./db-view.sh doctor_profile`, `./db-view.sh payment`, `./db-view.sh lab_test_record`,
`./db-view.sh account_change_log`, `./db-view.sh payment_method`.

Yeh script **sirf SELECT** chalati hai, is liye data kabhi badal ya delete nahi hota. Connection wohi
`config/db.properties` istemal karta hai jo app karti hai. Ghalat table ka naam likhein to woh SQL nahi banta,
script bas sahi naamon ki list dikha deti hai.

### Tareeqa 2: `./db-check.sh` (connection ka saboot)

```bash
./db-check.sh
```

Asli JDBC connection kholta hai aur sab 21 tables ki rows ginta hai. Aakhir mein likha aata hai
"Database connection verified; all 21 PULSE tables are readable."

### Tareeqa 3: MySQL client khud (SQL apne haath se)

Aap ke computer par `mysql` client install hai. Username aur password wohi hain jo aap ne `config/db.properties` mein rakhe hain.
`-p` ke baad password poochha jayega; woh screen par nazar nahi aata.

```bash
mysql -u YOUR_MYSQL_USERNAME -p pulse_system
```

Andar ja kar yeh queries kaam ki hain:

```sql
SHOW TABLES;
DESCRIBE user_account;
SELECT user_id, full_name, email, role, account_status FROM user_account;
SELECT * FROM doctor_profile;
SELECT * FROM doctor_appointment ORDER BY appointment_id DESC LIMIT 10;
SELECT * FROM payment ORDER BY payment_id DESC LIMIT 10;
SELECT * FROM account_change_log ORDER BY log_id DESC LIMIT 10;
SELECT * FROM schema_migration;
EXIT;
```

Yahan sirf `SELECT`, `SHOW` aur `DESCRIBE` chalayein. `DELETE`, `DROP` ya `UPDATE` na chalayein, warna asli data badal jayega.
Agar aap ke paas MySQL Workbench ho to wahan bhi yahi username aur database `pulse_system` choose kar ke tables dekh sakte hain.

### Live saboot: app ka kaam database mein dikhana (viva ka best demo)

1. Terminal mein `./db-view.sh users` chalayein aur users ki ginti yaad rakhein.
2. App mein sign in screen par "Create a patient or doctor account" se naya patient banayein.
3. Dobara `./db-view.sh users` chalayein. Naya user sab se neeche, role PATIENT ke saath nazar aata hai.
4. Isi tarah appointment book karein, phir `./db-view.sh doctor_appointment` chalayein. Nayi row CONFIRMED status ke saath aati hai.
   Phir `./db-view.sh doctor_schedule`: woh slot ab BOOKED hai.
5. Payment karein, phir `./db-view.sh payment`: receipt number aur SUCCESS status nazar aata hai.

Is se Ma'am ko saaf dikh jata hai ke screen par jo hota hai woh asli MySQL table mein save hota hai.

### Automatic tests

| Command | Kya check karta hai |
|---|---|
| `./test.sh` | 54 validation rules (ghalat email, phone, password waghera) |
| `./db-check.sh` | Database connection aur 21 tables |
| `./e2e-check.sh` | Har use case asli database par, controller ke zariye (90 checks). Sirf "Zz..." naam wala test data banata hai aur aakhir mein khud delete kar deta hai. Raat 11 baje ke baad aaj ke slot wale kuch checks khud skip hote hain. |

---

## Hissa 2: Ma'am ko A se Z kaise samjhayein

Isi tarteeb se bolein. Har step ke saath jo file kholni hai woh bhi likhi hai.

### A. Masla kya tha (30 second)

> "Ma'am, purane code mein teen masle the. Pehla, screens ka design saaf nahi tha: boxes bohat lambe the aur khaali jagah thi.
> Doosra, kuch lists code mein likhi thin, jaise payment methods aur slot ke minutes, to nayi value ke liye code badalna parta tha.
> Teesra, SQL alag repository classes mein thi, jabke aap ne kaha tha ke SQL functions domain classes mein hon."

### B. Hal ka khulasa (30 second)

> "Hum ne teen kaam kiye. SQL ko domain classes mein le aaye aur MVC rakha. Saari lists database mein daal deen,
> taake admin ya doctor app se hi nayi value add kar sake. Aur poora design naya banaya:
> har box data ke size ka hai, list aur form saath saath hain, aur har important kaam par popup aata hai."

### C. Project kaise chalta hai

`./run.sh` se app khulti hai. `Main.java` pehle migrations chalata hai (nayi tables, data delete kiye baghair), phir theme lagata hai,
phir sign in screen kholta hai.

### D. Database connection (Ma'am ka sawal: "DB kaise connect hai?")

File: `common/db/DatabaseConnection.java`.

> "Username, password aur URL `config/db.properties` se parhe jate hain, code mein likhe nahi.
> `DatabaseConnection.open()` JDBC ka connection deta hai. Har SQL function `try (Connection c = DatabaseConnection.open())` likhta hai,
> is liye kaam khatam hote hi connection band ho jata hai."

Viva mein `config/db.properties.example` dikhayein, asli `db.properties` nahi.

### E. MVC aur folders

Teen members ke folder: `huzaifa`, `mujeeb`, `rayan`. Har ek mein `view/`, `controller/`, `model/`. Shared cheezein `common/` mein.

> "View sirf screen hai. Controller role aur validation check karta hai. Model domain class hai, jis mein data bhi hai aur SQL bhi."

### F. SQL domain classes mein (Ma'am ki khaas baat)

File kholein: `huzaifa/model/DoctorProfile.java`.

> "Upar fields hain: naam, specialty, fee. Neeche comment hai 'SQL functions of this domain class (Model)', aur us ke neeche
> static functions hain: `DoctorProfile.search(...)` aur `DoctorProfile.update(...)`. Is tareeqe ko Active Record kehte hain.
> Controller sirf `DoctorProfile.update(profile)` bulata hai. View mein ek bhi SQL nahi."

Har query `PreparedStatement` aur `?` se chalti hai, is liye SQL injection nahi ho sakti.

### G. Ek request shuru se aakhir tak (misal: doctor profile save)

1. **View** `DoctorProfilePanel.onSaveClicked()` fields ka text parhta hai.
2. **Controller** `DoctorProfileController.saveProfile(...)` role check karta hai, phir `Validator` se har field (fee > 0, phone 03XX..., tajurba 0-60).
3. Ghalti ho to `Result.invalid(...)` wapis jata hai, field laal ho jati hai aur popup batata hai kitni fields theek karni hain.
4. Sab theek ho to **Model** `DoctorProfile.update(...)` ek transaction mein `user_account` aur `doctor_profile` update karta hai.
5. `Result.ok(...)` wapis aata hai, aur neela "Profile saved" popup dikhta hai.

### H. Dynamic lists (Ma'am ki doosri baat: "doctor field add kare to code mein na ho")

> "Specialty, test category, payment method, city sab database tables mein hain. Doctor apne profile mein nayi specialty type kare
> to woh `specialty` table mein add ho jati hai aur har dropdown mein aa jati hai. Admin 'Dropdown Lists' screen se add, rename ya band kar sakta hai.
> Code mein koi list nahi."

Demo: Admin > Dropdown Lists > list "Payment method" > "Bank Transfer" add karein > patient ki Make Payment screen kholein: naya method nazar aata hai.
Phir `./db-view.sh payment_method` se table mein dikha dein.

### I. Validation

File: `common/validation/Validator.java`. Ek hi jagah saare rules. Poori list `docs/VALIDATION_RULES.md` mein.
Demo: doctor se sign in karein, My Doctor Profile mein fee "abc" likh kar Save dabayein. Field laal hoti hai, neeche wajah likhi aati hai, aur popup aata hai.

### J. Roles aur dashboard

`AppScreens.java` batata hai kis role ko kaun si screens dikhein. Patient, Doctor, Lab Technician, Admin, sab ka alag menu.
Home par number cards (click karne se woh screen khulti hai) aur "Up next" list.

### K. Har member ka hissa (har member apna khud bataye)

- **Huzaifa:** Search Doctor, Doctor Profile, Patient Profile, Online Diagnosis, Consultation History.
- **Mujeeb:** Search Lab Test, Upload Lab Result, View Lab Results, Manage User Accounts, Laboratories, Lab Test Catalogue.
- **Rayan:** Define Schedule, Book Appointment, My Appointments, Make Payment, Manage Diseases, Disease Information.
- **Common:** Sign in, Register, Home, Dropdown Lists, My Account, Popup, Theme.

Har member ki detail `docs/members/<naam>/README.md` mein hai.

### L. Testing ka saboot

Ma'am ke saamne chalayein: `./test.sh` aur `./db-check.sh` (dono jaldi chalti hain). Waqt ho to `./e2e-check.sh`.

### Demo ki tarteeb (5 minute)

1. `./db-view.sh users` (users ki ginti).
2. `./run.sh`. Naya patient register karein (success popup), phir sign in.
3. Search Doctor: sirf "Islamabad" chunein, saare Islamabad doctors aa jate hain.
4. Book Appointment: confirm popup, phir "Appointment booked" popup.
5. Make Payment: demo payment, receipt.
6. Terminal: `./db-view.sh users`, `./db-view.sh doctor_appointment`, `./db-view.sh payment`. Nayi rows dikhayein.
7. Sign out, admin se sign in, Dropdown Lists mein nayi value add karein.
8. `huzaifa/model/DoctorProfile.java` khol kar SQL functions dikhayein.

### Mushkil sawalon ke jawab

**Q: Repository kyun hata di?**
A: Aap ne kaha tha SQL domain class mein ho. Ab har domain class apni SQL khud rakhti hai. MVC phir bhi wohi hai, kyun ke View aur Controller mein SQL nahi.

**Q: Password kahan aur kaise save hota hai?**
A: `user_account.password_hash` mein, PBKDF2 hash (`common/session/PasswordHasher.java`). Asli password kahin save nahi hota,
is liye `db-view.sh` bhi isay "(hidden)" dikhata hai.

**Q: Do patient ek hi slot book karein to?**
A: `Appointment.book(...)` transaction mein `SELECT ... FOR UPDATE` se slot lock karta hai. Doosre ko "slot no longer available" ka popup milta hai.

**Q: Purane database ka data mita to nahi?**
A: Nahi. `database/migrations/` ki files sirf nayi table ya column add karti hain, aur `schema_migration` table yaad rakhti hai ke kaun si chal chuki hai.

**Q: Payment asli hai?**
A: Nahi, DEMO hai. Screen par DEMO badge hai. 0000 par khatam hone wala number decline hota hai, taake failure ka raasta bhi dikh sake.
