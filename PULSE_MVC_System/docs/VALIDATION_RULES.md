# Validation rules

All rules live in `common/validation/Validator.java`. Controllers call them; views only show the messages. Every method takes the field key and an `errors` map, so the view can paint the right field red. The database adds a second safety net (UNIQUE, FOREIGN KEY, CHECK), and `DbErrors` turns those errors into friendly text.

## Field rules

| Rule (method) | Accepts | Example message |
|---|---|---|
| `requireName` | 2–100 characters, letters, space, `.` `'` `-` | "Full name can contain letters, spaces, dot, apostrophe and hyphen only." |
| `requireEmail` | valid format, max 150, stored lower case | "Enter a valid email, e.g. ali@example.com." |
| `requirePassword` | 8–64 characters, at least one letter and one digit, no spaces, confirmation matches | "Password needs at least one letter and one number." / "Passwords do not match." |
| `requirePhone` | `03XXXXXXXXX` (a dash after 4 digits is allowed) | "Enter a mobile number like 0300-1234567." |
| `requireMoney` | > 0, at most 2 decimals, max 1,000,000 | "Consultation fee must be greater than 0." |
| `requireWholeNumber` | whole number inside min..max (e.g. experience 0–60) | |
| `requireChoice` | a real dropdown item (id > 0) | "Please select doctor." |
| `requireLookupName` | 2–60 letters (2–20 for a payment method), space, `&` `/` `-`; saved in Title Case | "Specialty can contain letters, spaces, &, - and / only." |
| `requireText` / `optionalText` | length limits, trimmed | (length message from the label) |
| `optionalSearch` | blank or safe search characters | |
| `requireDateOfBirth` | in the past, not more than 120 years ago | |
| `requireTodayOrFuture` | today up to one year ahead | "Date cannot be in the past." |
| `requireTodayOrPast` | today or earlier | |
| `requireTimeRange` | end after start | "End time must be after the start time." |

## Business rules (in controllers)

| Use case | Rule |
|---|---|
| Register | Only Patient or Doctor can self-register; email must be unique |
| First admin | Only shown and allowed while no active admin exists |
| Manage accounts | A lab technician must have a laboratory; the last active admin cannot be deactivated or demoted |
| Define schedule | Time choices are limited to 08:00–20:00 in 15-minute increments (end choices must be later than start); slot duration is typed by the doctor: any whole number 10–240 minutes, and the window must divide evenly into it (a live preview shows the slots before saving); no overlap with existing slots; booked slots cannot be edited or deleted |
| Make appointment | Slot must still be AVAILABLE (locked with `SELECT … FOR UPDATE`), date not in the past; if full, other doctors with free slots are suggested |
| Cancel appointment | Only before the start time; slot becomes AVAILABLE again; a SUCCESS payment becomes REFUNDED |
| Search lab test | Lab hours 08:00–20:00; the same test cannot be booked twice for the same day |
| Upload result | File must really be PDF, JPG or PNG (checked by magic bytes), max 5 MB; technician may upload only for their own laboratory |
| View lab results | A doctor can only see results of patients who have a non-cancelled appointment with them |
| Online diagnosis | Only ONLINE appointments whose day has arrived; absent patient -> consultation INCOMPLETE |
| Make payment (demo) | Payment method must be an ACTIVE row of the `payment_method` table (admin adds methods in Dropdown Lists); wallet number must be valid; numbers ending in `0000` are declined to show the failure flow; the number is stored masked |
| My Account | Current password must be correct; the new password follows `requirePassword` and must differ from the current one |
| Disease | Name must be unique ("Record already exists…") |

## How errors are shown

- Red border and red text directly under the wrong field, focus moves to the first wrong field.
- Status bar at the bottom: green-blue for success, red for errors.
- Lists never show an empty box: `DataTable` shows a message such as "No doctor matches these filters. Try another specialty or city…"

## Input sizes

Every text box is as long as its database column needs and no longer, and the typing is limited to the column size
(`UiFactory.textField(maxChars)`): short values such as phone, fee, experience and slot duration get a short box,
names, emails and addresses a medium box. Multi-line boxes show a live `n / max` counter.
