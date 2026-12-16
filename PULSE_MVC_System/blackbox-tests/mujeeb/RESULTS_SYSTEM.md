# Black Box Test: Mujeeb's use cases, whole system (Mujeeb)

Run: 2026-12-16T13:06:52  
Total: 68, Pass: 68, Fail: 0

| ID | Technique | Input | Expected Output | Actual Output | Pass/Fail |
|---|---|---|---|---|---|
| LAB-01 | BVA (name min-1 = 1) | name = "Z" | Error under name | Error {name=Laboratory name must be at least 2 characters.} | PASS |
| LAB-02 | BVA (name min = 2) | name = "Zz" | Laboratory added | Success: Laboratory added. | PASS |
| LAB-03 | BVA (name max+1 = 81) | name = 81 characters | Error under name | Error {name=Laboratory name must be at most 80 characters.} | PASS |
| LAB-04 | EP valid (phone with dash) | phone = 0300-1112222 | Laboratory added | Success: Laboratory added. | PASS |
| LAB-05 | EP invalid (phone 04..) | phone = 04001234567 | Error under contact | Error {contact=Enter a mobile number like 0300-1234567.} | PASS |
| LAB-06 | BVA (phone 10 digits) | phone = 0300123456 | Error under contact | Error {contact=Enter a mobile number like 0300-1234567.} | PASS |
| LAB-07 | BVA (phone 12 digits) | phone = 030012345678 | Error under contact | Error {contact=Enter a mobile number like 0300-1234567.} | PASS |
| LAB-08 | EP invalid (duplicate) | same lab name in same city | Error 'already exists in Zzbbcity' | Error {name=A laboratory with this name already exists in Zzbbcity.} | PASS |
| LAB-09 | BVA (address 2 chars) | address = "St" | Error under address | Error {address=Address must be at least 3 characters.} | PASS |
| CAT-01 | EP invalid (no lab) | lab = "Select..." (0) | Error under lab | Error {lab=Please select a laboratory.} | PASS |
| CAT-02 | BVA (price 0) | price = 0 | Error 'greater than 0' | Error {price=Price must be greater than 0.} | PASS |
| CAT-03 | BVA (price 0.01) | price = 0.01 | Lab test added | Success: Lab test added. | PASS |
| CAT-04 | BVA (price 1,000,000) | price = 1000000 | Lab test added | Success: Lab test added. | PASS |
| CAT-05 | BVA (price 1,000,000.01) | price = 1000000.01 | Error 'cannot be more than' | Error {price=Price cannot be more than Rs. 1,000,000.} | PASS |
| CAT-06 | EP invalid (3 decimals) | price = 10.555 | Error 'at most 2 decimal places' | Error {price=Price can have at most 2 decimal places.} | PASS |
| CAT-07 | EP invalid (text) | price = abc | Error 'must be a number' | Error {price=Price must be a number, e.g. 1500.00.} | PASS |
| CAT-08 | BVA (name 81) | test name = 81 characters | Error under name | Error {name=Test name must be at most 80 characters.} | PASS |
| CAT-09 | EP valid (new category) | category typed = "zz bb new category" | Lab test added, category saved | Success: Lab test added. | PASS |
| CAT-10 | Output check | Search Lab Test category dropdown | "Zz Bb New Category" is listed | listed | PASS |
| CAT-11 | EP invalid (duplicate) | same test name, same lab | Refused 'already offers a test' | Refused: This laboratory already offers a test with this name. | PASS |
| ACC-01 | BVA (name 1 char) | name = "A" | Error under name | Error {name=Full name must be at least 2 characters.} | PASS |
| ACC-02 | BVA (name 2 chars) | name = "Al" | Account created | Success: User account created successfully. | PASS |
| ACC-03 | BVA (name 100 chars) | name = 100 letters | Account created | Success: User account created successfully. | PASS |
| ACC-04 | BVA (name 101 chars) | name = 101 letters | Error under name | Error {name=Full name must be at most 100 characters.} | PASS |
| ACC-05 | EP invalid (digits in name) | name = "Ali2" | Error under name | Error {name=Full name can contain letters, spaces, dot, apostrophe and hyphen only.} | PASS |
| ACC-06 | EP invalid (email) | email = "ali.example.com" | Error under email | Error {email=Enter a valid email, e.g. ali@example.com.} | PASS |
| ACC-07 | EP invalid (duplicate email) | email already registered | Error 'already registered' | Error {email=This email is already registered.} | PASS |
| ACC-08 | BVA (password 7) | password = 7 chars | Error 'must be 8 to 64' | Error {password=Password must be 8 to 64 characters.} | PASS |
| ACC-09 | BVA (password 8) | password = 8 chars | Account created | Success: User account created successfully. | PASS |
| ACC-10 | BVA (password 64) | password = 64 chars | Account created | Success: User account created successfully. | PASS |
| ACC-11 | BVA (password 65) | password = 65 chars | Error 'must be 8 to 64' | Error {password=Password must be 8 to 64 characters.} | PASS |
| ACC-12 | EP invalid (no digit) | password = "abcdefgh" | Error 'letter and one number' | Error {password=Password needs at least one letter and one number.} | PASS |
| ACC-13 | EP invalid (confirm differs) | confirm = other password | Error under confirm | Error {confirm=Passwords do not match.} | PASS |
| ACC-14 | EP invalid (no role) | role = not chosen | Error under role | Error {role=Please select a role.} | PASS |
| ACC-15 | DT (technician, no lab) | role = Lab Technician, lab = none | Error under lab | Error {lab=Please select a laboratory for the lab technician.} | PASS |
| ACC-16 | DT (technician + lab) | role = Lab Technician, lab = Zz Bb Lab | Account created | Success: User account created successfully. | PASS |
| ACC-17 | EP valid (update) | change name to "Zz Tech Updated" | Account updated | Success: User account updated successfully. | PASS |
| ACC-18 | State (active -> inactive) | Deactivate technician | Account deactivated | Success: Account deactivated. It can no longer sign in. | PASS |
| ACC-19 | State (inactive -> inactive) | Deactivate again | Refused 'already inactive' | Refused: The account is already inactive. | PASS |
| ACC-20 | Output check | Deactivated technician signs in | Sign in refused | Refused: This account is deactivated. Please contact the administrator. | PASS |
| ACC-21 | State (inactive -> active) | Reactivate technician | Account reactivated | Success: Account reactivated. | PASS |
| ACC-22 | BVA (search 100 chars) | search text = 100 chars | Accepted | Success: 0 account(s). (0 rows) | PASS |
| ACC-23 | BVA (search 101 chars) | search text = 101 chars | Error under search | Error {search=Search text must be at most 100 characters.} | PASS |
| ACC-24 | EP invalid (no selection) | Save with no account selected (id 0) | Refused 'Select an account' | Refused: Select an account in the list first. | PASS |
| UPL-01 | EP invalid (empty) | patient ID = "" | Error under Patient ID | Error {patientId=Patient ID is required.} | PASS |
| UPL-02 | EP invalid (text) | patient ID = "abc" | Error 'whole number' | Error {patientId=Patient ID must be a whole number.} | PASS |
| UPL-03 | BVA (min-1 = 0) | patient ID = 0 | Error 'between 1 and ...' | Error {patientId=Patient ID must be between 1 and 2147483647.} | PASS |
| UPL-04 | EP valid but unknown | patient ID = 999999999 | Refused 'not found for your laboratory' | Refused: Patient or test record not found for your laboratory. | PASS |
| UPL-05 | EP valid | patient ID = new patient | 1 booked record found | Success: Select the test record, then choose the report file. (1 rows) | PASS |
| UPL-06 | BVA (report date tomorrow) | report date = today + 1 | Error 'cannot be in the future' | Error {reportDate=Report date cannot be in the future.} | PASS |
| UPL-07 | DT (report before test date) | report today, test tomorrow | Error 'cannot be before the test date' | Error {reportDate=Report date cannot be before the test date (2026-12-17).} | PASS |
| UPL-08 | EP invalid (no file) | file = not chosen | Error under file | Error {file=Choose the report file (PDF, PNG or JPG).} | PASS |
| UPL-09 | BVA (0 bytes) | file = empty.pdf (0 bytes) | Error 'file is empty' | Error {file=The file is empty.} | PASS |
| UPL-10 | EP invalid (fake PDF) | fake.pdf (really an .exe) | Error 'Only real PDF, PNG or JPG' | Error {file=Only real PDF, PNG or JPG files are accepted.} | PASS |
| UPL-11 | EP invalid (.exe name) | report.exe | Error 'Only real PDF, PNG or JPG' | Error {file=Only real PDF, PNG or JPG files are accepted.} | PASS |
| UPL-12 | EP invalid (no record) | record = not selected | Error under record | Error {record=Please select a test record from the list.} | PASS |
| UPL-13 | BVA (5 MB + 1 byte) | bigger.pdf = 5,242,881 bytes | Error 'larger than 5 MB' | Error {file=The file is larger than 5 MB.} | PASS |
| UPL-14 | EP valid (PNG) | scan.png with PNG signature | Accepted as image/png | image/png | PASS |
| UPL-15 | BVA (exactly 5 MB) | big.pdf = 5,242,880 bytes, report date today | Uploaded successfully | Success: Lab test result uploaded successfully. | PASS |
| UPL-16 | State (already completed) | upload again for same record | Refused (record no longer waiting) | Refused: Patient or test record not found for your laboratory. | PASS |
| VLR-01 | EP valid (owner) | patient opens My Lab Results | 1 result listed | Success: 1 result(s). (1 rows) | PASS |
| VLR-02 | Output check | patient opens the report | 5,242,880 bytes, same file as uploaded | Success: Opening big.pdf ... | PASS |
| VLR-03 | EP invalid (no selection) | open with no result selected (id 0) | Refused 'Select a result' | Refused: Select a result in the list first. | PASS |
| VLR-04 | EP (patient with no results) | other patient opens My Lab Results | 0 rows, 'No lab test results available.' | Success: No lab test results available. (0 rows) | PASS |
| VLR-05 | EP invalid (not owner) | other patient opens first patient's report | Refused 'Access denied' | Refused: Access denied: you cannot open this report. | PASS |
| VLR-06 | DT (doctor, no appointment) | doctor opens patient's results | Refused 'no appointment with you' | Refused: Access denied: this patient has no appointment with you. | PASS |
| VLR-07 | DT (doctor, no patient chosen) | doctor, patient = none | Refused 'Please select a patient' | Refused: Please select a patient. | PASS |
| VLR-08 | DT (role = technician) | technician opens View Lab Results | Refused (not allowed) | Refused: Your account is not allowed to do this. Please sign in with the correct role. | PASS |
