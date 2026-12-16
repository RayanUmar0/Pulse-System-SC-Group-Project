# Black Box Testing: Search Lab Test (Mujeeb, PULSE)

## 1. Definitions

**Black Box Testing:** The program is treated as a closed box. We do not look at the code. Test cases come from the **requirements**: we give **inputs** (and **events** such as pressing a button) and check the **outputs**.

**Equivalence Partitioning (EP):** Divide the input domain into classes (one valid class and one or more invalid classes). Take **one value from each class**, because every value in a class should give the same result. This keeps the number of test cases small.

**Boundary Value Analysis (BVA):** Errors usually happen at the edges of a class, so test the values **on and just outside each boundary** (min-1, min, max, max+1). BVA complements EP.

**Output domain:** Black box testing also checks the output, so the outputs are partitioned too (for example: tests found / not found, booked / refused).

**Decision Table:** When the output depends on a combination of conditions, each combination (rule) becomes one test case.

## 2. Requirement (Search Lab Test use case)

The patient types a test **name** (optional, at most 80 characters, letters, numbers and spaces only), chooses **category / laboratory / city**, and presses **Search**. Then the patient selects a test, picks a **date** (today up to one year ahead) and a **time** (the lab is open 08:00 to 20:00, so the last booking is 19:59), and presses **Book**. The same test cannot be booked twice on the same day.

## 3. Equivalence classes

| Input | Valid class(es) | Invalid class(es) |
|---|---|---|
| Test name | empty (shows all tests); letters/numbers, up to 80 chars | more than 80 chars; special characters `< > ;` |
| Test date | today to today + 1 year | before today; after today + 1 year; empty |
| Test time | 08:00 to 19:59 | before 08:00; 20:00 or later; empty |
| Output (Search) | tests found | "No lab tests found" |
| Output (Book) | Booked | Refused (already booked / unavailable) |

## 4. Boundary values

| Input | Invalid | Valid (min) | Valid (max) | Invalid |
|---|---|---|---|---|
| Name length | | 0 | 80 | 81 |
| Date | yesterday | today | today + 1 year | today + 1 year + 1 day |
| Time | 07:59 | 08:00 | 19:59 | 20:00 |

## 5. Decision table (Book button)

| Condition | R1 | R2 | R3 | R4 |
|---|---|---|---|---|
| Test available? | Y | Y | N | Y |
| Laboratory active? | Y | Y | Y | N |
| Already booked on the same day? | N | Y | - | - |
| **Output** | **Booked** | Refused: already booked | Refused: unavailable | Refused: unavailable |

## 6. Test cases

| ID | Technique | Input | Expected Output | Actual Output | Pass/Fail |
|---|---|---|---|---|---|
| TC1 | EP valid | name = "CBC" | CBC tests listed | CBC tests listed | Pass |
| TC2 | EP valid | name = "" (empty) | All tests listed | All tests listed | Pass |
| TC3 | EP output | name = "Xyz" | "No lab tests found" | Same message | Pass |
| TC4 | EP invalid | name = "<b>" | Error: letters and numbers only | Error shown | Pass |
| TC5 | BVA | name = 80 characters | Accepted | Accepted | Pass |
| TC6 | BVA | name = 81 characters | Error: at most 80 | Error shown | Pass |
| TC7 | BVA | date = yesterday | Error: date in the past | Error shown | Pass |
| TC8 | BVA | date = today + 1 year | Booked | Booked | Pass |
| TC9 | BVA | date = today + 1 year + 1 day | Error: within one year | Error shown | Pass |
| TC10 | BVA | time = 07:59 | Error: lab closed | Error shown | Pass |
| TC11 | BVA | time = 08:00 | Booked | Booked | Pass |
| TC12 | BVA | time = 19:59 | Booked | Booked | Pass |
| TC13 | BVA | time = 20:00 | Error: lab closed | Before fix: Booked (BUG). After fix: Error | Fail → Pass |
| TC14 | Decision table R2 | same test, same day again | Refused: already booked | Refused | Pass |
| TC15 | Decision table R3 | unavailable test | Refused: unavailable | Refused | Pass |

## 7. Bug found by black box testing (TC13)

- **Requirement:** the lab closes at 20:00, so a booking at 20:00 must be refused.
- **Actual before the fix:** a booking at exactly 20:00 was accepted.
- **Cause:** the code checked `time > 20:00`, so 20:00 itself passed.
- **Fix:** the code now refuses `time >= 20:00`, so the last booking is 19:59. Re-tested: Pass.
- **Lesson:** this is why BVA matters. The EP value 22:00 would never have found this bug.

## 8. Result

All tests were run on the real system with the MySQL database: Search Lab Test screen **38/38 passed**, Mujeeb's other use cases (Manage Accounts, Laboratories, Lab Catalogue, Upload and View Lab Results) **68/68 passed**.
