# Black Box Testing on Paper: Search Lab Test (Mujeeb)

(Ma'am ke notes wala tareeqa: pehle har input ke **boxes** (classes) banao, phir har box se **ek value** (EP), phir **boundary values** (BVA), phir **output domain** bhi partition karo. Aakhir mein test case table.)

---

## 1. Definitions (seedha paper par likhne ke liye)

**Black Box Testing:** Program ko ek band box samjho. Hum andar ka code nahi dekhte. Sirf **requirements** ke mutabiq **input** dete hain aur **output** check karte hain. **Events** (jaise button press) bhi input hain.

```
 Input data ──►  [   BOX   ]  ──► Output
                  ▲       ▲
           requirements  events (Search / Book button)
```

**Equivalence Partitioning (EP):** Input domain ko **classes** mein divide karo (valid class + invalid classes). Har class se **sirf ek value** lo, kyunki class ki har value ka result same hoga. Is se test cases kam ho jate hain (3 se kaam chale to 10 kyun?).

**Boundary Value Analysis (BVA):** Errors aksar classes ki **boundaries** par hote hain, is liye har class ki boundary wali values lo (min-1, min, max, max+1). BVA, EP ko complete karta hai.

**Output domain:** BBT sirf input check nahi karta, **output** bhi partition karta hai (jaise key ka "found / not found").

**Decision Table:** Jab output kai conditions ke combination par depend kare, to har combination (rule) ka ek test case.

---

## 2. Requirement (Search Lab Test use case)

Patient test **name** likhta hai (optional, max 80 characters, sirf letters/numbers/spaces), **category / lab / city** chunta hai aur Search dabata hai. Phir test chun kar **date** (aaj se 1 saal tak) aur **time** (lab 08:00 se 20:00, yaani last booking 19:59) de kar **Book** dabata hai. Same test same din dobara book nahi ho sakta.

---

## 3. Equivalence classes (boxes)

**Input 1: Test name**
```
        VALID                         INVALID
 [ khaali ]  [ letters/numbers ≤80 ]   [ > 80 chars ]   [ special chars < > ; ]
   "" → sab     "CBC"                   81 a's            "<b>"
```

**Input 2: Test date**
```
        VALID                    INVALID
 [ aaj ... aaj+1 saal ]   [ < aaj (past) ]   [ > aaj+1 saal ]   [ khaali ]
     aaj+10 din               kal                aaj+2 saal
```

**Input 3: Test time**
```
        VALID                 INVALID
 [ 08:00 ... 19:59 ]    [ < 08:00 ]    [ ≥ 20:00 ]    [ khaali ]
       09:00               06:00          22:00
```

**Output domain partition**
```
 Search output:  [ tests found ]   [ not found: "No lab tests found" ]
 Book output:    [ Booked ]        [ Refused: already booked / unavailable ]
```

---

## 4. Boundary values (BVA)

| Input | Invalid boundary | Valid boundary | Valid boundary | Invalid boundary |
|---|---|---|---|---|
| Name length | | 0 (khaali) | 80 | 81 |
| Date | kal | aaj | aaj + 1 saal | aaj + 1 saal + 1 din |
| Time | 07:59 | 08:00 | 19:59 | 20:00 |

---

## 5. Decision table (Book button)

| Condition / Rule | R1 | R2 | R3 | R4 |
|---|---|---|---|---|
| Test available? | Y | Y | N | Y |
| Lab active? | Y | Y | Y | N |
| Same din pehle se booked? | N | Y | - | - |
| **Output** | **Booked** | Refused "already booked" | Refused "unavailable" | Refused "unavailable" |

---

## 6. Test cases (paper par yeh table copy karein)

| ID | Technique | Input | Expected Output | Actual | P/F |
|---|---|---|---|---|---|
| TC1 | EP valid | name = "CBC" | CBC tests list | CBC list aayi | P |
| TC2 | EP valid / output | name = "" | Saare tests list | Saare aaye | P |
| TC3 | EP output | name = "Xyz" | "No lab tests found" | Same msg | P |
| TC4 | EP invalid | name = "<b>" | Error: letters, numbers only | Error aaya | P |
| TC5 | BVA | name = 80 chars | Accept | Accept | P |
| TC6 | BVA | name = 81 chars | Error: max 80 | Error aaya | P |
| TC7 | BVA | date = kal | Error: past date | Error aaya | P |
| TC8 | BVA | date = aaj + 1 saal | Booked | Booked | P |
| TC9 | BVA | date = aaj + 1 saal + 1 din | Error: within 1 year | Error aaya | P |
| TC10 | BVA | time = 07:59 | Error: lab closed | Error aaya | P |
| TC11 | BVA | time = 08:00 | Booked | Booked | P |
| TC12 | BVA | time = 19:59 | Booked | Booked | P |
| TC13 | BVA | time = 20:00 | Error: lab closed | **Pehle Booked ho gaya (BUG)**, fix ke baad Error | F → P |
| TC14 | DT R2 | same test, same din dobara | Refused: already booked | Refused | P |
| TC15 | DT R3 | unavailable test | Refused: unavailable | Refused | P |

---

## 7. Bug jo black box testing ne pakra (TC13)

- **Requirement:** lab 20:00 par band hoti hai, to 20:00 par booking nahi honi chahiye.
- **Actual (pehle):** time = 20:00 par booking **accept** ho gayi. Boundary par error tha.
- **Wajah:** code `time > 20:00` check karta tha, is liye 20:00 khud pass ho jata tha.
- **Fix:** ab `time >= 20:00` reject hota hai, yaani last booking 19:59. Dobara test kiya: **Pass**.
- **Sabaq:** isi liye BVA zaroori hai. EP ki "22:00" value yeh bug kabhi na pakarti.

---

## 8. Result

Computer par yeh sab tests asal database ke saath chalaye: Search Lab Test screen ke **38/38 pass**, aur baqi use cases (Manage Accounts, Laboratories, Lab Catalogue, Upload / View Lab Results) ke **68/68 pass**.
