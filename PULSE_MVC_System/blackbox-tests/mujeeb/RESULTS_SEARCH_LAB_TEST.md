# Black Box Test: Search Lab Tests screen (Mujeeb)

Run: 2026-12-16T13:06:47  
Total: 38, Pass: 38, Fail: 0

| ID | Technique | Input | Expected Output | Actual Output | Pass/Fail |
|---|---|---|---|---|---|
| SLT-01 | EP valid (blank) | name = "" , lab = Open Lab | All tests of the lab listed (2) | Success: 2 lab test(s) found. (2 rows) | PASS |
| SLT-02 | EP valid (exact name) | name = "Zz Bb Cbc" | 1 test found | Success: 1 lab test(s) found. (1 rows) | PASS |
| SLT-03 | EP valid (lower case) | name = "zz bb cbc" | 1 test found (search ignores case) | Success: 1 lab test(s) found. (1 rows) | PASS |
| SLT-04 | EP valid (part of name) | name = "Bb Cb" | 1 test found (partial match) | Success: 1 lab test(s) found. (1 rows) | PASS |
| SLT-05 | EP valid (no match) | name = "Zz Nothing Like This" | Success, 0 rows, message 'No lab tests found...' | Success: No lab tests found matching your criteria. (0 rows) | PASS |
| SLT-06 | EP invalid (HTML) | name = "<b>" | Red error under Test name | Error {name=Test name can contain letters, numbers and spaces only.} | PASS |
| SLT-07 | EP invalid (special chars) | name = "cbc; DROP TABLE" | Red error under Test name | Error {name=Test name can contain letters, numbers and spaces only.} | PASS |
| SLT-08 | EP valid (only spaces) | name = "    " , lab = Open Lab | Treated as blank, 2 tests | Success: 2 lab test(s) found. (2 rows) | PASS |
| SLT-09 | BVA (max-1 = 79) | name = 79 letters | Accepted (0 rows) | Success: No lab tests found matching your criteria. (0 rows) | PASS |
| SLT-10 | BVA (max = 80) | name = 80 letters | Accepted (0 rows) | Success: No lab tests found matching your criteria. (0 rows) | PASS |
| SLT-11 | BVA (max+1 = 81) | name = 81 letters | Error 'at most 80 characters' | Error {name=Test name must be at most 80 characters.} | PASS |
| SLT-12 | EP valid (category) | category = Zz Bb Category | 2 tests (closed lab test hidden) | Success: 2 lab test(s) found. (2 rows) | PASS |
| SLT-13 | EP valid (city) | city = Zzbbcity | 2 tests of the active lab only | Success: 2 lab test(s) found. (2 rows) | PASS |
| SLT-14 | EP (city with no labs) | city = unknown city | Success, 0 rows | Success: No lab tests found matching your criteria. (0 rows) | PASS |
| SLT-15 | EP (deactivated lab) | name = "Zz Bb Xray" (lab deactivated) | 0 rows (hidden from patients) | Success: No lab tests found matching your criteria. (0 rows) | PASS |
| SLT-16 | EP (all filters together) | name + category + lab + city | 1 test | Success: 1 lab test(s) found. (1 rows) | PASS |
| SLT-17 | BVA (min-1) | date = yesterday | Error 'cannot be in the past' | Error {date=Test date cannot be in the past.} | PASS |
| SLT-18 | BVA (min = today) | date = today, time 19:59 | Booked | Success: Zz Bb Cbc 1061 booked at Zz Bb Open Lab 1061 on 2026-12-16 19:59. Pay the fee from Make Payment. | PASS |
| SLT-19 | BVA (max = today+1 year) | date = today + 1 year | Booked | Success: Zz Bb Cbc 1061 booked at Zz Bb Open Lab 1061 on 2027-12-16 09:00. Pay the fee from Make Payment. | PASS |
| SLT-20 | BVA (max+1) | date = today + 1 year + 1 day | Error 'must be within one year' | Error {date=Test date must be within one year.} | PASS |
| SLT-21 | EP invalid (empty) | date = not chosen | Error 'Test date is required' | Error {date=Test date is required.} | PASS |
| SLT-22 | BVA (min-1) | time = 07:59 | Error 'open from 08:00 to 20:00' | Error {time=Laboratories are open from 08:00 to 20:00. Choose a time from 08:00 to 19:59.} | PASS |
| SLT-23 | BVA (min) | time = 08:00 | Booked | Success: Zz Bb Cbc 1061 booked at Zz Bb Open Lab 1061 on 2026-12-18 08:00. Pay the fee from Make Payment. | PASS |
| SLT-24 | BVA (min+1) | time = 08:01 | Booked | Success: Zz Bb Cbc 1061 booked at Zz Bb Open Lab 1061 on 2026-12-19 08:01. Pay the fee from Make Payment. | PASS |
| SLT-25 | BVA (max-1) | time = 19:59 | Booked | Success: Zz Bb Cbc 1061 booked at Zz Bb Open Lab 1061 on 2026-12-20 19:59. Pay the fee from Make Payment. | PASS |
| SLT-26 | BVA (max = closing) | time = 20:00 | Error (lab is closed at 20:00) | Error {time=Laboratories are open from 08:00 to 20:00. Choose a time from 08:00 to 19:59.} | PASS |
| SLT-27 | BVA (max+1) | time = 20:01 | Error 'open from 08:00 to 20:00' | Error {time=Laboratories are open from 08:00 to 20:00. Choose a time from 08:00 to 19:59.} | PASS |
| SLT-28 | EP invalid (empty) | time = not chosen | Error 'Test time is required' | Error {time=Test time is required.} | PASS |
| SLT-29 | EP (two invalid inputs) | date = yesterday, time = 22:00 | Both date and time errors shown | Error {date=Test date cannot be in the past., time=Laboratories are open from 08:00 to 20:00. Choose a time from 08:00 to 19:59.} | PASS |
| SLT-30 | DT rule 1 (Y,Y,Y,N,Y) | CBC, day+10 09:00 | Booked | Success: Zz Bb Cbc 1061 booked at Zz Bb Open Lab 1061 on 2026-12-26 09:00. Pay the fee from Make Payment. | PASS |
| SLT-31 | DT rule 2 (Y,Y,Y,Y,Y) | CBC again, day+10 11:00 | Refused 'You already booked' | Refused: You already booked Zz Bb Cbc 1061 on 2026-12-26. | PASS |
| SLT-32 | DT rule 3 (same test, other day) | CBC, day+11 09:00 | Booked | Success: Zz Bb Cbc 1061 booked at Zz Bb Open Lab 1061 on 2026-12-27 09:00. Pay the fee from Make Payment. | PASS |
| SLT-33 | DT rule 4 (Y,N,Y,-,Y) | Sugar (unavailable) | Refused 'currently unavailable' | Refused: This test is currently unavailable at Zz Bb Open Lab 1061. | PASS |
| SLT-34 | DT rule 5 (Y,Y,N,-,Y) | X-ray (lab deactivated) | Refused 'currently unavailable' | Refused: This test is currently unavailable at Zz Bb Closed Lab 1061. | PASS |
| SLT-35 | DT rule 6 (N,-,-,-,Y) | no test selected (id 0) | Refused 'Select a lab test' | Refused: Select a lab test in the results first. | PASS |
| SLT-36 | DT rule 7 (test deleted) | test id 999999999 | Refused 'no longer exists' | Refused: This lab test no longer exists. | PASS |
| SLT-37 | DT rule 8 (role = admin) | admin clicks Book | Refused (not allowed) | Refused: Your account is not allowed to do this. Please sign in with the correct role. | PASS |
| SLT-38 | Output check | My bookings list | 7 bookings saved in DB | 7 bookings | PASS |
