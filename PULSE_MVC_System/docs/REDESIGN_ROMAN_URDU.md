# PULSE redesign: kya badla aur kyun (Roman Urdu)

Yeh file batati hai ke naye design mein kya kya badla, taake viva mein aap har cheez asaani se samjha sakein.

## 1. SQL functions ab domain classes ke andar hain

Ma'am ne kaha tha ke SQL functions domain classes mein hone chahiye. Is liye ab har member ke folder mein sirf teen folder hain:

```
huzaifa/  view/  controller/  model/
mujeeb/   view/  controller/  model/
rayan/    view/  controller/  model/
common/   ... aur common/model/
```

`model/` mein domain classes hain. Har domain class ke do hisse hain, ek ke neeche doosra:

1. **Data**: fields aur getter/setter. Misal: `DoctorProfile` mein naam, fee, specialty.
2. **SQL functions**: `public static` methods, ek comment ke neeche jis par likha hai
   "SQL functions of this domain class (Model)". Misal: `DoctorProfile.search(...)`, `DoctorProfile.update(...)`.

Is tareeqe ko **Active Record** kehte hain. MVC bilkul waisa hi hai:

```
View (screen)  ->  Controller (role + validation)  ->  Model (domain class + us ki SQL)  ->  MySQL
```

- View mein SQL nahi hai.
- Controller khud SQL nahi likhta, sirf `DoctorProfile.update(profile)` bulata hai.
- Model mein Swing nahi hai.

Purane naam aur naye naam:

| Pehle | Ab |
|---|---|
| `UserRepository.insertAccount(...)` | `User.insertAccount(...)` |
| `AccountRepository.create(...)` | `UserAccount.create(...)` |
| `DoctorRepository.update(...)` | `DoctorProfile.update(...)` |
| `LabResultRepository.insert(...)` | `LabResult.insert(...)` |
| `AppointmentRepository.book(...)` | `Appointment.book(...)` |
| `PaymentRepository.insert(...)` | `Payment.insert(...)` |

Baqi sab bhi isi tarah: `XyzRepository` ab `model/` ki domain class hai.

## 2. Naya design

- **Sidebar**: PULSE ka logo (dil ki dhadkan wali line), "MENU" mein role ki screens, "ACCOUNT" mein My Account.
- **Top bar**: Role / Screen ka rasta, aaj ki tareekh, naam ke initials wala gol avatar, Sign out.
- **Cards**: gol konon wale safed cards, har card ka title aur ek line ki wazahat.
- **List aur form saath saath**: list baayen taraf, form ya details daayen taraf. Is se khaali jagah nahi bachti.
- **Field ki lambai data ke mutabiq**: phone, fee, tajurba, minutes ke chhote box. Naam, email, address ke darmiyane box.
  Har box mein utne hi characters type ho sakte hain jitne database column mein aate hain.
  Lambe text box ke neeche "23 / 200" counter chalta hai.
- **Tables**: upar records ki ginti aur "Filter rows" box. Status rang wali pill mein: neela = theek
  (CONFIRMED, PAID), laal = ghalat (CANCELLED, FAILED), grey = intezar (BOOKED, PENDING).
- Green rang kahin nahi. Neela = acha, laal = ghalti, grey = intezar.

## 3. Sab inputs dynamic (code mein koi list nahi)

Har dropdown database se aata hai. Nayi value app ke andar se add hoti hai, code badalne ki zaroorat nahi:

| List | Kahan se add hoti hai | Table |
|---|---|---|
| Specialty | Doctor profile mein type karein, ya Admin > Dropdown Lists | `specialty` |
| Test category | Lab Test Catalogue mein type karein, ya Admin > Dropdown Lists | `test_category` |
| Payment method (naya) | Admin > Dropdown Lists | `payment_method` |
| City | Kisi bhi form mein naya shehar type karein | `location` |
| Laboratory | Admin > Laboratories | `laboratory` |
| Lab test | Admin > Lab Test Catalogue | `lab_test` |
| Disease | Admin > Manage Diseases | `disease` |
| Doctor ke slots | Doctor > Define Schedule (minutes ab khud type karein, 10 se 240) | `doctor_schedule` |

Payment methods pehle Java code mein likhe the (`METHODS` array). Ab woh `payment_method` table mein hain
(`database/migrations/002_payment_method.sql`). Admin "Dropdown Lists" mein "Payment method" chun kar nayi value
add kare to woh foran Make Payment screen par aa jati hai. Purani payments apna method naam rakhti hain, kyun ke receipt
baad mein nahi badalni chahiye.

## 4. Naye features

1. **My Account** (har role): apni details dekhein aur password badlein. Purana password sahi hona chahiye, naya
   password rules poore kare, aur purane se mukhtalif ho.
2. **Home**: salaam wala banner, number cards jin par click karne se woh screen khulti hai, "Up next" list
   (aane wali appointments, lab tests, report ka intezar, ya admin ke liye account changes), aur quick action tiles.
3. **Filter rows**: har table ke upar type karein, rows foran chhant jati hain.
4. **Character counter** lambe text box ke neeche.
5. **Show password** sign in par.
6. **Slot preview**: Define Schedule mein minutes type karte hi neeche dikhta hai ke kitne slots banenge aur kab kab.
7. **Doctor profile preview**: "How patients see you" card dikhata hai ke patient ko aap ka profile kaisa nazar aayega.
8. **Upload report** mein waiting list ki row par click se patient ID aur record dono khud bhar jate hain.

## 5. Popups (har important kaam par)

`common/view/Popup.java` PULSE ka apna popup hai (purana grey JOptionPane hata diya):

- **Confirm** (neela "?" ya laal "!"): kaam se pehle poochta hai. Misal: "Book this appointment?", "Pay Rs. 2500?",
  "Cancel appointment 12?". Hatane / band karne wale kaam par button laal hota hai.
- **Success** (neela tick): kaam ho gaya. Misal: "Appointment booked", "Payment successful", "Report uploaded".
- **Error** (laal "!"): kaam nahi hua, wajah ke saath. Agar form ki ghalti ho to popup batata hai kitni fields laal hain.

Screen sirf `showOutcome(result, "Appointment booked")` likhti hai; `BasePanel` khud status line aur popup dono dikhata hai.
Yeh popups in kaamon par hain: account banana / badalna / band karna, profile save, schedule add / update / delete,
appointment book / cancel, lab test book, report upload, payment, consultation save, lab / test / disease save,
dropdown list badalna, password badalna.

## 6. Search Doctor ki wazahat

- Screen khulte hi **saare doctors** list ho jate hain.
- **Koi bhi ek filter kaafi hai**: sirf "Islamabad" chunein to foran Islamabad ke saare doctors aa jate hain (Search
  dabane ki zaroorat bhi nahi). Specialty, naam (Enter), fee (Enter) bhi akele kaam karte hain.
- "Only doctors with free slots" ab shuru mein **off** hai. Pehle yeh on tha, aur jin doctors ka koi free slot nahi tha
  woh chhup jate the. Isi wajah se lagta tha ke search kaam nahi kar raha.
- Status line batati hai: "Showing all 6 doctor(s)" ya "3 doctor(s) found in Islamabad".

## 7. Validation

Har input ka rule `common/validation/Validator.java` mein hai aur controller usay bulata hai (poori list
`docs/VALIDATION_RULES.md` mein). Is redesign mein naye rules:

- Slot duration: sirf poora number, 10 se 240 minutes ("abc" ya "5" par laal error).
- Payment method: database ki ACTIVE value honi chahiye; band ki hui value par error.
- Dropdown value ki lambai us list ke column ke mutabiq (payment method 20, baqi 60).
- Password badalte waqt purana password sahi aur naya mukhtalif.

Checks: `./test.sh` (54 pass), `./e2e-check.sh` (90 pass; raat 11 baje ke baad aaj ke slot wale kuch checks khud skip hote hain), `./db-check.sh` (21 tables readable).
