# PULSE black-box testing guide

Black-box testing mein tester input deta hai aur user ko nazar aane wala result check karta hai. Tester ko pehle andar ka code dekhna zaroori nahi hota. Har test se pehle expected result likho, phir app chala kar actual result note karo. Agar dono match karein to **Pass**; warna **Fail** aur bug report banao.

## Sab fields blank hon to kya test karna hai?

Blank form ka matlab hamesha error nahi hota. Har screen ka rule alag hai:

- **Search filters** optional hon to sab blank chhor kar Search dabao. System tamam available results dikhaye.
- **Required fields** blank hon to form submit karne par field ke neeche validation aaye, database mein record na bane, aur app band ya freeze na ho.
- **List mein koi record na ho** to blank white table ke bajaye “No records yet” jaisa saaf message aur agla step dikhe.
- **Optional text** blank ho sakta hai; system usay empty value samjhe aur crash na kare.

Testing ke waqt blank fields par Submit/Save/Book dabao, har message aur red field check karo, phir list/history ya database se confirm karo ke invalid record save nahi hua.

## Manual test cases

| ID | Screen / Input | Expected result | Result |
|---|---|---|---|
| EMPTY-01 | Search Lab Test: name, category, laboratory aur city sab blank; Search | Tamam active tests dikhain; screen error na de | Apna Pass/Fail likho |
| EMPTY-02 | Search Lab Test: aisa naam search karo jo catalogue mein nahi | “No lab tests found…” message; empty results ki wajah clear ho | Apna Pass/Fail likho |
| EMPTY-03 | Book Appointment: doctor/slot select kiye baghair Confirm | Doctor/slot/type ki validation; appointment save na ho | Apna Pass/Fail likho |
| EMPTY-04 | Make Payment: item aur method select kiye baghair Pay | Item/method select karne ka message; payment save na ho | Apna Pass/Fail likho |
| EMPTY-05 | Kisi role ke account mein aisi history/list kholo jahan records nahi | Empty-state message aur next step; khali, be-maani table na ho | Apna Pass/Fail likho |
| LAB-BVA-01 | Kal ki date, 07:59 | Reject: lab abhi open nahi | Apna Pass/Fail likho |
| LAB-BVA-02 | Kal ki date, 08:00 | Accept: opening boundary included | Apna Pass/Fail likho |
| LAB-BVA-03 | Kal ki date, 19:59 | Accept: closing se pehle aakhri minute | Apna Pass/Fail likho |
| LAB-BVA-04 | Kal ki date, 20:00 | Reject: closing boundary excluded | Apna Pass/Fail likho |
| APPT-PAY-01 | Doctor ka slot book karo, phir **Pay now** dabao | Make Payment khule aur wohi appointment Pay for list mein preselected ho | Apna Pass/Fail likho |
| CASH-01 | Cash (demo) select karo, wallet number blank rehne do, confirm karo | Cash demo payment ka receipt bane; wallet required na ho; message kahe ke real paise collect nahi huay | Apna Pass/Fail likho |
| RACE-01 | Do alag patient accounts se ek hi free doctor slot ko lagbhag ek waqt par book karo | Sirf aik booking confirm ho; doosre ko slot unavailable ka paigham mile; DB mein active booking aik ho | Apna Pass/Fail likho |
| SLOT-01 | Doctor kal 09:00–11:00 ka schedule 30-minute slots ke saath banaye | 09:00, 09:30, 10:00, 10:30 ke chaar alag slots dikhain | Apna Pass/Fail likho |
| SLOT-02 | Patient A 09:00 book kare; Patient B wahi 09:00 slot select kare | Patient B ko unavailable message; same doctor aur exact slot par aik hi active appointment | Apna Pass/Fail likho |
| SLOT-03 | Patient B alag 10:00 slot book kare | Booking accept ho; same doctor ke mukhtalif time slots par mukhtalif patients aa sakte hain | Apna Pass/Fail likho |
| SCHED-BVA-01 | Doctor schedule start 07:45 ya end 20:15 kare | Reject: clinic schedule window 08:00–20:00 hai | Apna Pass/Fail likho |
| SCHED-BVA-02 | Doctor schedule start 08:00 ya end 20:00 kare | Boundary accept ho, baqi slot-duration/overlap rules bhi valid hon | Apna Pass/Fail likho |

Boundary tests (LAB-BVA) mein lower value, exact boundary aur upper value try hoti hai. Yahan lab 08:00 par khulti aur 20:00 par band hoti hai: 08:00 allowed hai, 20:00 allowed nahi.

## Har role ke use cases ko manually kaise cover karein

Har test ke liye pehle **Input**, **Expected**, aur **Actual** likho. Ek test mein ek hi main rule check karo. System ke demo records ko test data samjho; final evidence ke liye apne banaye hue test accounts/records use karo.

| Role / use case | Seedha test flow | Zaroori negative / edge test |
|---|---|---|
| Common: Register / Sign in | Patient aur doctor account banao; sign in karke role-specific dashboard dekho | Blank/invalid email, weak password, duplicate email, ghalat password; account create/sign-in na ho |
| Admin: User Accounts | Technician ko lab assign karke account banao; list mein account dekho; deactivate/reactivate karo | Lab select na karna, duplicate email, invalid role; technician apne assigned lab ke ilawa kaam na kare |
| Admin: Laboratory aur Lab Test Catalogue | Lab add karo; us lab mein test aur category add karo; patient Search Lab Test mein category/test check karo | Lab placeholder, blank/invalid price, duplicate test; inactive test patient ko na mile |
| Admin: Disease Information / dropdown lists | Disease aur related specialty/category add karo; search karo; dropdown mein naya option dekho | Required disease name blank, duplicate name, invalid search text |
| Doctor: Doctor Profile | Specialty, qualifications, numeric experience, location aur fee save karo; Patient Search Doctor mein profile dhoondo | Blank required fields, experience letters/negative number, invalid phone/fee |
| Doctor: Define / Update Schedule | Kal 09:00–11:00, 30-minute slots add karo; patient side par chaar slots verify karo | Past date, end-before-start, uneven duration (09:00–10:15 with 30), overlapping window; booked slot ko edit/delete karne ki koshish |
| Patient: Search Doctor | Specialty ya location filter se doctor dhoondo; blank filters se browse karo | Invalid fee/name; no-match search par empty-state message |
| Patient: Make Appointment / Manage Appointments | Ek available slot book karo; My Appointments mein dekho; appointment start se pehle cancel karo | Slot select kiye baghair confirm; same exact slot ko doosre patient se book karna; same doctor ka doosra time slot alag patient se book karna |
| Patient: Make Payment | Appointment ya lab booking select karke wallet demo aur Cash (demo) try karo | Item/method blank; invalid wallet; cash par wallet blank rehne dein; duplicate payment refuse ho |
| Patient: Search Lab Test / View Lab Results | CBC search karo, row select karke detail dekho, test book karo; uploaded report khol kar dekho | Blank filters, no-match, same test same din dobara, lab time 07:59/20:00, invalid date/time |
| Lab Technician: Upload Lab Results | Apne lab ki waiting booking select karo, valid PDF/report upload karo; patient aur permitted doctor result dekhain | Booking/file select kiye baghair upload, wrong file type/oversize file, doosre lab ki booking |
| Doctor: Online Diagnosis / Consultation History | Appointment ke liye symptoms, diagnosis/advice save karo; patient aur doctor history mein record dekho | Appointment select na karna, required diagnosis blank, doosre doctor/patient ki appointment access karna |
| Role/access checks | Patient, Doctor, Lab Technician, Admin se sign in karke sidebar aur allowed actions dekho | Ghalat role se restricted action kholne par access deny ho; data save na ho |

### Appointment timing ko sahi tarah test karna

Doctor schedule ka example kal **09:00–11:00**, slot duration **30 minutes** rakho. Time chooser ab sirf **08:00–20:00** ke clinic hours dikhata hai; start select karne par end chooser sirf us se baad ke waqt dikhata hai. Is example se 09:00–09:30, 09:30–10:00, 10:00–10:30, aur 10:30–11:00 milte hain. Har interval alag appointment slot hai. Ek slot ko sirf ek patient le sakta hai; ek hi waqt par do patients ki booking nahi honi chahiye. Mukhtalif slots par mukhtalif patients booking kar sakte hain. Do accounts se same 09:00 slot ko saath try karna concurrency test hai: expected result **one success, one rejection**.

## Automated checks

Project folder mein terminal khol kar:

```bash
./test.sh
```

Yeh pure Java validation rules aur lab-time boundaries check karta hai.

Database ke saath controllers aur poore use-case flow ko check karne ke liye:

```bash
./e2e-check.sh
```

Is command ko MySQL chal raha ho aur `config/db.properties` sahi ho tab run karo. Yeh pehle safe pending migration apply karta hai, phir `e2e-*` test accounts aur `Zz…` records banata hai aur end par unhein delete karta hai. Output mein har check ke saamne `ok` ya `FAIL` aata hai. End par zero failed hona chahiye.

Mam ko black-box test samjhate waqt yeh bolo: “Har test mein maine input ya boundary choose ki, expected output pehle likha, screen par actual result dekha, dono compare karke Pass/Fail record kiya. Blank required fields ko reject karna aur optional search ko all-results search samajhna alag rules hain. Bug milne par pehle fail test record kiya, code fix kiya, phir usi test ko dobara chalaya; isay regression testing kehte hain.”
