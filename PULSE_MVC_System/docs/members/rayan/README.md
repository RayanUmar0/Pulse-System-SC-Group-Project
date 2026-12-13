# Rayan: schedule, appointments, payment and disease information

Code: `src/main/java/pulse/rayan/`

```
view/        DefineSchedulePanel, BookAppointmentPanel, MyAppointmentsPanel, MakePaymentPanel, ManageDiseasePanel, DiseaseInformationPanel
controller/  ScheduleController, AppointmentController, PaymentController, DiseaseController
model/       ScheduleSlot, Appointment, BillItem, Payment, Disease   (domain classes with their SQL functions)
```

## 1. Define / Update Schedule (Doctor)

- **View** `DefineSchedulePanel`: date, start time, end time (15-minute steps), slot length (15/20/30/45/60), status (Available / Unavailable; unavailable slots are hidden from patients). `onAddClicked()` asks for confirmation; `onUpdateClicked()` / `onDeleteClicked()` work on the selected slot.
- **Controller** `ScheduleController.addWindow(...)`: role DOCTOR; `requireTodayOrFuture`, `requireTimeRange`; `splitIntoSlots(start, end, minutes)` cuts the window into equal slots (09:00–11:00 with 30 min = 4 slots); refuses if any slot overlaps (`ScheduleSlot.hasOverlap`).
- **Model (SQL)** `ScheduleSlot.insertSlots(...)`: batch insert in one transaction. `updateSlot` / `deleteSlot` refuse BOOKED slots.

## 2. Make Appointment (Patient)

- **View** `BookAppointmentPanel`: specialty filter, doctor dropdown, free slots table, appointment type (Online / Physical), `onConfirmClicked()`. If opened from Search Doctor, `receive(doctorId)` selects that doctor.
- **Controller** `AppointmentController.bookSlot(...)`: role PATIENT; slot chosen; type must be ONLINE or PHYSICAL; date not in the past. If no slot is free, it suggests other doctors of the same specialty (`findOtherDoctorsWithFreeSlots`).
- **Model (SQL)** `Appointment.book(...)`: transaction with `SELECT … FOR UPDATE` on the slot, so two patients cannot book the same slot; inserts `doctor_appointment` (CONFIRMED) and sets the slot BOOKED.

## 3. My Appointments and cancel (Patient, Doctor)

- `MyAppointmentsPanel.onCancelClicked()` → `AppointmentController.cancelAppointment()`: only the patient or doctor of that appointment, only before it starts.
- `Appointment.cancel(...)`: appointment CANCELLED, slot back to AVAILABLE, a SUCCESS payment becomes REFUNDED, all in one transaction.

## 4. Make Payment (Patient, demo)

- **View** `MakePaymentPanel` (DEMO badge): unpaid appointments and lab bookings (`loadBillItems`), method (EasyPaisa / JazzCash demo), wallet number; `onPayClicked()`.
- **Controller** `PaymentController.payItem(...)`: item belongs to the patient and is unpaid; `requirePhone` for the wallet; demo rule: number ending in `0000` → FAILED, otherwise SUCCESS. The wallet number is stored masked.
- **Model (SQL)** `Payment.insert(...)`, history with `findByPatient`.

## 5. Manage Disease Information (Admin edits, Patient/Doctor read)

- `ManageDiseasePanel.onSaveClicked()` → `DiseaseController.saveDisease()`: role ADMIN; name (unique, 2–80), symptoms, description, optional causes and treatment, related specialty (editable dropdown); duplicate name → "Record already exists…".
- `DiseaseInformationPanel.onSearchClicked()` → `DiseaseController.searchDiseases()` → `Disease.search()` (read-only for patients and doctors).
