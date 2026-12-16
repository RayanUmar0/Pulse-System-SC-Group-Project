# Black Box Testing: Mujeeb ke Use Cases (PULSE)

**Task (Ma'am):** apni screen ke black box tests banao, system ki black box testing karo, aur system ko MVC + DB ke andar complete karo.
**Lecture:** Lecture 29 (White Box / Black Box testing): Equivalence Partitioning, Boundary Value Analysis.

---

## 1. Black box testing kya hai? (viva ke liye 3 lines)

- Hum code ke **andar nahi** dekhte. Sirf **input** dete hain aur **output** check karte hain (lecture slide 11: requirements, input, output).
- Test cases **requirements** (SRS / validation rules) se bante hain, code se nahi.
- White box mein paths, loops aur cyclomatic complexity dekhte hain. Black box mein sirf "kya diya, kya mila".

## 2. Techniques jo use ki

| Technique | Matlab | Hamari misaal |
|---|---|---|
| **Equivalence Partitioning (EP)** | Input ko classes mein baanto: valid aur invalid. Har class se ek value kaafi hai. | Test name: khaali (valid), sahi naam (valid), `<b>` (invalid), 81 characters (invalid) |
| **Boundary Value Analysis (BVA)** | Galtiyan aksar limit par hoti hain, is liye min-1, min, min+1, max-1, max, max+1 test karo. | Time: 07:59, 08:00, 08:01, 19:59, 20:00, 20:01 |
| **Decision Table (DT)** | Jab kai conditions mil kar result tay karein (jaise lecture ka shipping example). | Test available? Lab active? Same din booked? Role patient? |

## 3. Screen jis ka black box test kiya: **Search Lab Tests** (Patient)

**Kyun yeh screen:** Mujeeb ka main use case (SSD bhi isi ka bana tha), aur is mein sab se zyada inputs hain.

**Inputs:** Test name, Category, Laboratory, City, Test date, Test time, "Book" button.

### 3a. Equivalence classes

| Input | Valid classes | Invalid classes |
|---|---|---|
| Test name | khaali (sab tests), poora naam, adha naam, chhote huroof, sirf spaces (= khaali) | HTML `<b>`, `;` jaise characters, 80 se lamba |
| Category / Lab / City | koi bhi chuni hui value, ya "All" | (dropdown hai, ghalat value type hi nahi ho sakti) |
| Test date | aaj se 1 saal tak | kal (past), 1 saal se aage, khaali |
| Test time | 08:00 se 19:59 | 08:00 se pehle, 20:00 ya baad, khaali |

### 3b. Boundary values

| Input | min-1 | min | min+1 | max-1 | max | max+1 |
|---|---|---|---|---|---|---|
| Name length (max 80) | | | | 79 ✔ | 80 ✔ | 81 ✘ |
| Test date | kal ✘ | aaj ✔ | | | aaj + 1 saal ✔ | + 1 din ✘ |
| Test time | 07:59 ✘ | 08:00 ✔ | 08:01 ✔ | 19:59 ✔ | 20:00 ✘ (lab band) | 20:01 ✘ |

### 3c. Decision table (Book button)

| Rule | C1 Test chuna? | C2 Available? | C3 Lab active? | C4 Same din pehle se booked? | C5 Role patient? | Result | Test ID |
|---|---|---|---|---|---|---|---|
| 1 | Y | Y | Y | N | Y | **Booked** | SLT-30 |
| 2 | Y | Y | Y | Y | Y | Refused "already booked" | SLT-31 |
| 3 | Y | Y | Y | N (doosra din) | Y | **Booked** | SLT-32 |
| 4 | Y | N | Y | - | Y | Refused "currently unavailable" | SLT-33 |
| 5 | Y | Y | N | - | Y | Refused "currently unavailable" | SLT-34 |
| 6 | N | - | - | - | Y | Refused "Select a lab test" | SLT-35 |
| 7 | test delete ho chuka | - | - | - | Y | Refused "no longer exists" | SLT-36 |
| 8 | Y | Y | Y | N | N (admin) | Refused (not allowed) | SLT-37 |

**Poori table (ID, Input, Expected, Actual, Pass/Fail):** `RESULTS_SEARCH_LAB_TEST.md` (38 test cases).

## 4. System ki black box testing (Mujeeb ke baqi use cases)

Ek chain mein, asal database ke saath: **Lab banao → us mein test daalo → technician account banao → patient test book kare → technician report upload kare → patient / doctor report dekhein.** Ek use case ka output agle ka input hai, is liye yeh poore system ka test hai.

| Use case | IDs | Kya check kiya (EP / BVA / DT) |
|---|---|---|
| Laboratories | LAB-01 … 09 | naam 1/2/81 characters, phone 10/11/12 digits aur `04…`, same city mein duplicate naam, address 2 characters |
| Lab Test Catalogue | CAT-01 … 11 | price 0 / 0.01 / 1,000,000 / 1,000,000.01 / 10.555 / "abc", naam 81, lab na chuni, nayi category dropdown mein aati hai, duplicate test |
| Manage User Accounts | ACC-01 … 24 | naam 1/2/100/101, email ghalat / duplicate, password 7/8/64/65, technician baghair lab, deactivate → sign in band → reactivate, search 100/101 |
| Upload Lab Results | UPL-01 … 16 | Patient ID khaali / "abc" / 0, report date kal / test se pehle, file 0 bytes / nakli PDF / .exe / exactly 5 MB / 5 MB + 1 byte, dobara upload |
| View Lab Results | VLR-01 … 08 | patient apna report kholta hai, doosra patient nahi khol sakta, appointment ke baghair doctor nahi dekh sakta, technician ko ijazat nahi |

**Poori table:** `RESULTS_SYSTEM.md` (68 test cases).

## 5. Results (16 Dec 2026, aap ke computer par, asal MySQL ke saath)

| Test | Pass | Fail |
|---|---|---|
| Search Lab Tests screen (black box) | 38 | 0 |
| Mujeeb ke sab use cases (system black box) | 68 | 0 |
| Purane Validator tests (`test.sh`) | 54 | 0 |
| Purane end-to-end checks (`e2e-check.sh`) | 90 | 0 |

## 6. Black box testing ne kya pakra aur kya fix kiya

1. **BVA bug (time 20:00):** lab 20:00 par band hoti hai, lekin 20:00 bilkul exact time par booking accept ho rahi thi (code `isAfter(20:00)` check karta tha, jo 20:00 ko pass kar deta hai). Boundary test SLT-26 ne yeh pakra.
   **Fix:** `SearchLabTestController.bookTest()` mein ab `!time.isBefore(20:00)` hai, yaani last booking 19:59. Screen ka hint bhi "last booking 19:59" kar diya (`SearchLabTestPanel`). Architecture wohi hai: View → Controller → Model → DB.
2. Baqi sab use cases (Manage Accounts, Laboratories, Lab Catalogue, Search / Book, Upload, View) pehle se MVC + DB ke saath chal rahe thay. Tests ne yeh asal DB ke saath sabit kiya.

## 7. Kaise chalayein

```bash
cd "PULSE_MVC_System"
bash blackbox-tests/mujeeb/run-blackbox-mujeeb.sh
```
- MySQL chalu hona chahiye (`config/db.properties`).
- Test apna data "Zz Bb …" aur `bb-…@pulse.test` naam se banata hai aur aakhir mein **delete** kar deta hai. Asal data nahi chhuta.
- Har run ke baad `RESULTS_SEARCH_LAB_TEST.md` aur `RESULTS_SYSTEM.md` nayi bann jati hain (Actual aur Pass/Fail khud bharti hain).

## 8. Files is folder mein

| File | Kaam |
|---|---|
| `SearchLabTestBlackBoxTest.java` | Ek screen (Search Lab Tests) ke 38 black box test cases |
| `SystemBlackBoxTest.java` | Mujeeb ke baqi 5 use cases ke 68 test cases |
| `BlackBox.java` | Helper: har case ki row yaad rakhta hai, Markdown table likhta hai, test data saaf karta hai |
| `run-blackbox-mujeeb.sh` | Ek command se compile + dono tests |
| `RESULTS_*.md` | Run ka result (Ma'am ko dikhane ke liye) |

## 9. Viva mein ho sakne wale sawal

- **EP aur BVA mein farq?** EP classes chunta hai (har class se ek value). BVA har class ki limit par values chunta hai. BVA, EP ko complete karta hai (lecture slide 12).
- **Yeh black box kyun hai jab Java code likha?** Code sirf input dalta hai aur output (Result: success / error message) parhta hai, Controller ke andar ki logic ko nahi dekhta. Wohi kaam jo hum screen par haath se karte.
- **Decision table kyun?** Book ka result akeli kisi input se nahi, balkay kai conditions ke combination se tay hota hai (available, lab active, already booked, role).
- **Test ne asli data kharab to nahi kiya?** Nahi, sab test rows ek khaas naam se banti hain aur aakhir mein delete ho jati hain.
