# Conflicts and decisions

Places where the documents disagreed or left something open, and what the code does.

| # | Topic | What the documents say | Decision in the code | Why |
|---|---|---|---|---|
| 1 | Use case ownership | Use case files name each member; "USE CASES ALL" calls the appointment owner "Team member 2" | Huzaifa: Search Doctor, Doctor Profile, Patient Profile, Online Diagnosis. Mujeeb: Search Lab Test, Upload Lab Results, View Lab Results, Manage User Accounts. Rayan: Make Appointment, Define/Update Schedule, Make Payment, Manage Disease Information | Follows the individual use case documents |
| 2 | Doctor specialization | Logical design has Doctor_Specialization (many-to-many) | One specialty per doctor (`doctor_profile.specialty_id`) | All use cases and screens show a single specialty; simpler to explain |
| 3 | Fixed dropdown values | Old code had hard-coded lists | Specialty and test category are lookup tables; cities come from `location` | A new value (e.g. a new specialty) appears in every dropdown automatically |
| 4 | Old text columns | `doctor_profile.specialization`, `disease.related_specialty`, `lab_test.category` | Kept, no longer read; new `*_id` columns are used | Rule: never drop or reset data |
| 5 | Appointment status | Use case says "booked" | Stored as `CONFIRMED`, shown as booked | Keeps existing rows valid |
| 6 | Online Diagnosis timing | Consultation happens at appointment time | Allowed once the appointment day has arrived (time of day not checked) | Lets a doctor record a consultation that ran late |
| 7 | Payment gateway | EasyPaisa / JazzCash | Demo only, marked DEMO; wallet numbers ending in `0000` are declined | Shows the failure flow without a real gateway |
| 8 | Upload size | Older README said 10 MB | 5 MB | Matches the Upload Lab Results use case |
| 9 | Lab technician | Domain model shows Lab Technician linked to Laboratory | A technician must have a laboratory and can upload only for it | Enforced in `ManageAccountsController` and `UploadLabResultController` |
| 10 | Last admin | Not covered | The last active admin cannot be deactivated or changed to another role | Avoids locking everyone out |
| 11 | Laboratories and Lab Test Catalogue | Needed for Search Lab Test, no separate use case | Admin screens in Mujeeb's folder | They feed Mujeeb's use cases |
| 12 | Consultation History | Part of Online Diagnosis outcome | Separate read-only screen in Huzaifa's folder | Patients and doctors need to see saved consultations |
| 13 | Test database | Test should not touch real data | `e2e-check.sh` uses the real database but only rows named "Zz…" / `e2e-*@pulse.test`, and deletes them after | The DB user has rights on `pulse_system` only |
| 14 | Old source code | | Moved to `legacy/src-before-restructure`, not deleted | Nothing is lost |
