# Mujeeb: lab tests, lab results and user accounts

Code: `src/main/java/pulse/mujeeb/`

```
view/        SearchLabTestPanel, UploadLabResultPanel, ViewLabResultsPanel, ManageAccountsPanel, LabCataloguePanel, LaboratoriesPanel
controller/  SearchLabTestController, UploadLabResultController, ViewLabResultsController, ManageAccountsController, LabCatalogueController
model/       LabTest, LabTestRecord, LabResult, Laboratory, UserAccount   (domain classes with their SQL functions)
```

## 1. Search Lab Test and book it (Patient)

- **View** `SearchLabTestPanel`: category, laboratory and city dropdowns from the DB; `onSearchClicked()`; select a test, choose date and time; `onBookClicked()`.
- **Controller** `SearchLabTestController.searchTests(...)` and `bookTest(...)`: role PATIENT; date today or later (`requireTodayOrFuture`); time inside lab hours 08:00–20:00; the same test cannot be booked twice on the same day (`LabTestRecord.existsBooking`).
- **Model (SQL)** `LabTest.search(...)`, `LabTestRecord.book(...)` inserts into `lab_test_record` with status BOOKED.

## 2. Upload Lab Results (Lab Technician)

- **View** `UploadLabResultPanel`: list of bookings waiting for my laboratory; `onChooseFileClicked()` (file chooser), `onUploadClicked()`.
- **Controller** `UploadLabResultController.uploadResult(...)`:
  - role LAB_TECHNICIAN; the booking must belong to the technician's laboratory (`LabTestRecord.findLabOfTechnician`)
  - file max 5 MB (`MAX_FILE_BYTES`); real type checked by magic bytes in `detectType()` (PDF `%PDF`, PNG, JPG); a renamed .exe is refused
- **Model (SQL)** `LabResult.insert(...)`: saves the file bytes in `lab_test_result` and marks the record COMPLETED in one transaction.

## 3. View Lab Results (Patient, Doctor)

- Patient menu "My Lab Results" = `new ViewLabResultsPanel(false)`; doctor menu "Patient Lab Results" = `new ViewLabResultsPanel(true)` with a patient dropdown (`loadMyPatients`).
- **Controller** `ViewLabResultsController.loadResults()` / `openReport()`: a doctor may only see patients who have a non-cancelled appointment with them (`LabResult.doctorMayView`).
- `onOpenClicked()` saves the report to a temp file and opens it with the system viewer.

## 4. Manage User Accounts (Admin)

- **View** `ManageAccountsPanel`: search by name/email and role; create or edit (name, email, role, laboratory, password); `onStatusClicked()` activates/deactivates. Recent changes are listed from `account_change_log`.
- **Controller** `ManageAccountsController.createAccount()`, `updateAccount()`, `setActive()`:
  - `requireName`, `requireEmail` (unique), `requirePassword` on create
  - LAB_TECHNICIAN must have a laboratory
  - the last active admin cannot be deactivated or changed to another role
- **Model (SQL)** `UserAccount`: insert/update in a transaction and write a row to `account_change_log`.

## 5. Laboratories and Lab Test Catalogue (Admin, support screens)

- `LaboratoriesPanel` → `LabCatalogueController.saveLaboratory()` → `Laboratory` (name unique per city).
- `LabCataloguePanel` → `LabCatalogueController.saveTest()` → `LabTest`. The category is an editable dropdown; a new category is saved and appears in Search Lab Test.
