# Domain model

Based on `PULSE Domain Model.png` and the logical design document in `/home/niko/SEM 5/SC`. The table shows each domain concept, the Java domain class (model) that represents it and holds its SQL, and the MySQL table that stores it.

| Domain concept | Java domain class (model) | Table(s) | Owner |
|---|---|---|---|
| User Account | `common/model/User` | `user_account` | Common |
| Patient | `huzaifa/model/PatientProfile` | `patient_profile` | Huzaifa |
| Doctor | `huzaifa/model/DoctorProfile` | `doctor_profile` | Huzaifa |
| Specialization | `common/model/LookupItem` (SPECIALTY) | `specialty` | Common |
| Location / City | `common/model/Location` | `location` | Common |
| Lab Technician | `mujeeb/model/UserAccount` (role + lab) | `lab_technician_profile` | Mujeeb |
| Administrator | `common/model/User` with role ADMIN | `user_account` | Common |
| Laboratory | `mujeeb/model/Laboratory` | `laboratory` | Mujeeb |
| Lab Test | `mujeeb/model/LabTest` | `lab_test` | Mujeeb |
| Test Category | `common/model/LookupItem` (TEST_CATEGORY) | `test_category` | Common |
| Lab Test Record (booking) | `mujeeb/model/LabTestRecord` | `lab_test_record` | Mujeeb |
| Lab Test Result | `mujeeb/model/LabResult` | `lab_test_result` | Mujeeb |
| Schedule (slot) | `rayan/model/ScheduleSlot` | `doctor_schedule` | Rayan |
| Appointment | `rayan/model/Appointment` | `doctor_appointment` | Rayan |
| Payment | `rayan/model/Payment`, `BillItem` | `payment` | Rayan |
| Disease Information | `rayan/model/Disease` | `disease` | Rayan |
| Consultation | `huzaifa/model/Consultation` | `consultation`, `consultation_disease` | Huzaifa |
| Prescription | part of `Consultation` | `prescription` | Huzaifa |
| Account change history | `Object[]` rows | `account_change_log` | Mujeeb |

## Relationships

- A **User Account** has exactly one role: Patient, Doctor, Lab Technician or Administrator. Each role (except admin) has one profile row.
- A **Doctor** has one **Specialty** and one clinic **Location**; a **Patient** has one Location.
- A **Doctor** defines many **Schedule slots**; a **Patient** books one slot as an **Appointment** (one appointment per slot).
- An **Appointment** can have one **Payment** and, if ONLINE, one **Consultation**.
- A **Consultation** links to zero or more **Diseases** and has an optional **Prescription**.
- A **Laboratory** (in a Location) offers many **Lab Tests**; each Lab Test has one **Test Category**.
- A **Patient** books a **Lab Test Record**; a **Lab Technician** of that laboratory uploads one **Lab Test Result** for it.
- A **Lab Test Record** can also have a **Payment**.
- A **Disease** has a related **Specialty**.

## Status values

| Object | Values |
|---|---|
| Schedule slot | AVAILABLE, BOOKED (UNAVAILABLE allowed by the schema) |
| Lab test record | BOOKED, COMPLETED, CANCELLED |
| Appointment type | ONLINE, PHYSICAL |
| Appointment | CONFIRMED (booked), COMPLETED, CANCELLED |
| Consultation | COMPLETED (patient PRESENT), INCOMPLETE (patient ABSENT) |
| Payment | PENDING, SUCCESS, FAILED, REFUNDED |
| Account | ACTIVE, INACTIVE |
