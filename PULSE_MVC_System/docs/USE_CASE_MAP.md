# Use case map

Every use case from the group documents, who owns it, which role uses it, and the exact View → Controller → Model (domain class SQL) path.

## Huzaifa

| Use case                                         | Role            | View                                   | Controller                                     | Model (SQL)                                           |
| ------------------------------------------------ | --------------- | -------------------------------------- | ---------------------------------------------- | ----------------------------------------------------- |
| Search Doctor                                    | Patient         | `SearchDoctorPanel.onSearchClicked()`  | `SearchDoctorController.searchDoctors()`       | `DoctorProfile.search()`                              |
| Manage Doctor Profile                            | Doctor          | `DoctorProfilePanel.onSaveClicked()`   | `DoctorProfileController.saveProfile()`        | `DoctorProfile.update()`, `LookupItem.findOrCreate()` |
| Manage Patient Profile                           | Patient         | `PatientProfilePanel.onSaveClicked()`  | `PatientProfileController.saveProfile()`       | `PatientProfile.update()`                             |
| Online Diagnosis                                 | Doctor          | `OnlineDiagnosisPanel.onSaveClicked()` | `OnlineDiagnosisController.saveConsultation()` | `Consultation.save()`                                 |
| Consultation History (supports Online Diagnosis) | Patient, Doctor | `ConsultationHistoryPanel`             | `OnlineDiagnosisController.loadHistory()`      | `Consultation.findHistoryOfPatient/Doctor()`          |

## Mujeeb

| Use case                                | Role            | View                                                       | Controller                                                                   | Model (SQL)                                    |
| --------------------------------------- | --------------- | ---------------------------------------------------------- | ---------------------------------------------------------------------------- | ---------------------------------------------- |
| Search Lab Test (and book)              | Patient         | `SearchLabTestPanel.onSearchClicked()`, `onBookClicked()`  | `SearchLabTestController.searchTests()`, `bookTest()`                        | `LabTest.search()`, `LabTestRecord.book()`     |
| Upload Lab Results                      | Lab Technician  | `UploadLabResultPanel.onUploadClicked()`                   | `UploadLabResultController.uploadResult()`                                   | `LabResult.insert()`                           |
| View Lab Results                        | Patient, Doctor | `ViewLabResultsPanel.onOpenClicked()`                      | `ViewLabResultsController.loadResults()`, `openReport()`                     | `LabResult.findByPatient()`, `doctorMayView()` |
| Manage User Accounts                    | Admin           | `ManageAccountsPanel.onSaveClicked()`, `onStatusClicked()` | `ManageAccountsController.createAccount()`, `updateAccount()`, `setActive()` | `UserAccount`                                  |
| Laboratories (supports lab tests)       | Admin           | `LaboratoriesPanel`                                        | `LabCatalogueController.saveLaboratory()`                                    | `Laboratory`                                   |
| Lab Test Catalogue (supports lab tests) | Admin           | `LabCataloguePanel`                                        | `LabCatalogueController.saveTest()`                                          | `LabTest`                                      |

## Rayan

| Use case                            | Role                                | View                                                                           | Controller                                                       | Model (SQL)                     |
| ----------------------------------- | ----------------------------------- | ------------------------------------------------------------------------------ | ---------------------------------------------------------------- | ------------------------------- |
| Make Appointment                    | Patient                             | `BookAppointmentPanel.onConfirmClicked()`                                      | `AppointmentController.bookSlot()`                               | `Appointment.book()` (row lock) |
| Manage Appointments (view / cancel) | Patient, Doctor                     | `MyAppointmentsPanel.onCancelClicked()`                                        | `AppointmentController.cancelAppointment()`                      | `Appointment.cancel()`          |
| Define / Update Schedule            | Doctor                              | `DefineSchedulePanel.onAddClicked()`, `onUpdateClicked()`, `onDeleteClicked()` | `ScheduleController.addWindow()`, `updateSlot()`, `deleteSlot()` | `ScheduleSlot`                  |
| Make Payment (demo)                 | Patient                             | `MakePaymentPanel.onPayClicked()`                                              | `PaymentController.payItem()`                                    | `Payment.insert()`              |
| Manage Disease Information          | Admin (edit), Patient/Doctor (read) | `ManageDiseasePanel`, `DiseaseInformationPanel`                                | `DiseaseController.saveDisease()`, `searchDiseases()`            | `Disease`                       |

## Common

| Use case                     | View                                | Controller                          | Model (SQL)                                   |
| ---------------------------- | ----------------------------------- | ----------------------------------- | --------------------------------------------- |
| Sign in                      | `AuthScreen.onSignInClicked()`      | `AuthController.signIn()`           | `User.findByEmail()`, `findPasswordHash()`    |
| Register (Patient / Doctor)  | `AuthScreen.onRegisterClicked()`    | `AuthController.register()`         | `User.insertAccount()`                        |
| First administrator          | `AuthScreen.onCreateAdminClicked()` | `AuthController.createFirstAdmin()` | `User.countActiveAdmins()`, `insertAccount()` |
| Home dashboard               | `HomePanel.onShow()`                | `HomeController.loadCards()`        | `Dashboard`                                   |
| Dropdown Lists               | `LookupAdminPanel`                  | `LookupAdminController`             | `LookupItem` (+ `LookupList`)                 |
| My Account (change password) | `MyAccountPanel`                    | `AccountController`                 | `User`                                        |

## Sidebar per role (from `AppScreens.forRole`)

- **Patient:** Home, Search Doctor, Book Appointment, My Appointments, Search Lab Tests, My Lab Results, Make Payment, Consultation History, Disease Information, My Profile
- **Doctor:** Home, My Doctor Profile, Define Schedule, My Appointments, Online Diagnosis, Patient Lab Results, Consultation History, Disease Information
- **Lab Technician:** Home, Upload Lab Results
- **Administrator:** Home, Manage User Accounts, Laboratories, Lab Test Catalogue, Manage Diseases, Dropdown Lists, My Account
