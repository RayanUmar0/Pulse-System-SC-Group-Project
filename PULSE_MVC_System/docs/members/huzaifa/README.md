# Huzaifa: doctor, patient and consultation

Code: `src/main/java/pulse/huzaifa/`

```
view/        SearchDoctorPanel, DoctorProfilePanel, PatientProfilePanel, OnlineDiagnosisPanel, ConsultationHistoryPanel
controller/  SearchDoctorController, DoctorProfileController, PatientProfileController, OnlineDiagnosisController
model/       DoctorProfile, PatientProfile, Consultation   (domain classes with their SQL functions)
```

## 1. Search Doctor (Patient)

- **View** `SearchDoctorPanel`: specialty and city dropdowns (loaded from the DB in `onShow()`), name, maximum fee, "only doctors with free slots". `onSearchClicked()` → controller.
- **Controller** `SearchDoctorController.searchDoctors(...)`: role must be PATIENT; `Validator.optionalSearch` for the name, `requireMoney` for the fee if filled.
- **Model (SQL)** `DoctorProfile.search(...)`: one `SELECT` joining `user_account`, `doctor_profile`, `specialty`, `location`; free-slot filter uses `EXISTS (SELECT 1 FROM doctor_schedule …)`.
- **Next step**: selecting a doctor and pressing "Book this doctor" calls `Navigator.open("book-appointment", doctorId)` which opens Rayan's booking screen with that doctor already chosen.

## 2. Manage Doctor Profile (Doctor)

- **View** `DoctorProfilePanel.onSaveClicked()`: specialty (editable dropdown), qualifications, experience, clinic address, city, contact, fee.
- **Controller** `DoctorProfileController.saveProfile(...)`: role DOCTOR; `requireLookupName` (specialty), `requireText` (qualifications 2–200), `requireWholeNumber` (experience 0–60), `requirePhone`, `requireMoney`. A new specialty is saved with `LookupItem.findOrCreate(SPECIALTY, …)` so it appears in every dropdown.
- **Model (SQL)** `DoctorProfile.update(...)`: updates `user_account` and `doctor_profile` in one transaction.

## 3. Manage Patient Profile (Patient)

- **View** `PatientProfilePanel.onSaveClicked()`: name, contact, date of birth (DatePicker), address, city (editable dropdown). Email is shown read-only.
- **Controller** `PatientProfileController.saveProfile(...)`: `requireName`, `requireDateOfBirth`, `requirePhone`, city via `Location.findOrCreate`.
- **Model (SQL)** `PatientProfile.update(...)` in one transaction.

## 4. Online Diagnosis (Doctor)

- **View** `OnlineDiagnosisPanel`: list of my ONLINE appointments; `onAppointmentSelected()` loads the saved consultation if any; `onSaveClicked()` sends attendance, symptoms, diagnosis, diseases and prescription.
- **Controller** `OnlineDiagnosisController.saveConsultation(...)`:
  - role DOCTOR, appointment belongs to this doctor, is ONLINE, not cancelled, and its day has arrived
  - patient **present** → symptoms and diagnosis required; consultation COMPLETED; appointment COMPLETED
  - patient **absent** → consultation INCOMPLETE; appointment stays CONFIRMED
- **Model (SQL)** `Consultation.save(...)`: one transaction: insert/update `consultation`, replace `consultation_disease` links and `prescription`, update the appointment status.

## 5. Consultation History (Patient, Doctor)

- `ConsultationHistoryPanel` → `OnlineDiagnosisController.loadHistory()` → `Consultation.findHistoryOfPatient()` or `findHistoryOfDoctor()` depending on the signed-in role.

## How to explain it to Ma'am in one line

"The panel only reads the form and shows the answer; the controller checks role and every field with the Validator; the domain class (model) runs its own prepared SQL in a transaction and returns domain objects."
