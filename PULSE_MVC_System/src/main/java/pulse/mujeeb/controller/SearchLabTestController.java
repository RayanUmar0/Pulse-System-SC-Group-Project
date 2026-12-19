package pulse.mujeeb.controller;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import pulse.common.db.DbErrors;
import pulse.common.model.LookupItem;
import pulse.common.model.LookupList;
import pulse.common.result.Result;
import pulse.common.session.Role;
import pulse.common.session.SessionContext;
import pulse.common.validation.Validator;
import pulse.mujeeb.model.LabTest;
import pulse.mujeeb.model.LabTestRecord;

/**
 * Mujeeb - Use case: Search for Lab Test (Patient), including "Book" from the details view.
 * Call path: SearchLabTestPanel.onSearchClicked() -> searchTests(...) -> LabTest.search(...)
 *            SearchLabTestPanel.onBookClicked()   -> bookTest(...)    -> LabTestRecord.book(...)
 */
public class SearchLabTestController {
    /** Laboratory opening hours used for booking times. */
    public static final LocalTime LAB_OPENS = LocalTime.of(8, 0);
    public static final LocalTime LAB_CLOSES = LocalTime.of(20, 0);

    /** Booking is allowed at opening, but not at closing: 08:00..19:59. */
    public static boolean isLabBookingTimeAllowed(LocalTime time) {
        return time != null && !time.isBefore(LAB_OPENS) && time.isBefore(LAB_CLOSES);
    }

    public Result<List<LookupItem>> loadCategories() {
        try { return Result.ok(LookupItem.findActive(LookupList.TEST_CATEGORY), ""); }
        catch (SQLException exception) { return Result.fail(DbErrors.friendly(exception)); }
    }

    public Result<List<LookupItem>> loadLaboratories() {
        try { return Result.ok(LookupItem.findActiveLaboratories(), ""); }
        catch (SQLException exception) { return Result.fail(DbErrors.friendly(exception)); }
    }

    public Result<List<LookupItem>> loadCities() {
        try { return Result.ok(LookupItem.findCities(), ""); }
        catch (SQLException exception) { return Result.fail(DbErrors.friendly(exception)); }
    }

    /** Validates the test-name text (alternate flow 3) and searches; blank filters list all tests (alternate 2). */
    public Result<List<LabTest>> searchTests(String nameText, long categoryId, long labId, String city) {
        if (!SessionContext.hasRole(Role.PATIENT, Role.ADMIN)) return Result.fail(SessionContext.NOT_ALLOWED);
        Map<String, String> errors = new LinkedHashMap<>();
        String name = Validator.optionalSearch(nameText, "name", "Test name", 80, errors);
        if (!errors.isEmpty()) return Result.invalid(errors);
        try {
            List<LabTest> found = LabTest.search(name, categoryId, labId, Validator.clean(city));
            String message = found.isEmpty() ? "No lab tests found matching your criteria." : found.size() + " lab test(s) found.";
            return Result.ok(found, message);
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    /**
     * Books the selected test: test must exist and be available, date today..1 year, time 08:00..19:59 (lab closes 20:00)
     * and not already past, and the same test is not booked twice on the same day.
     */
    public Result<Long> bookTest(long testId, LocalDate dateInput, LocalTime timeInput) {
        if (!SessionContext.hasRole(Role.PATIENT)) return Result.fail(SessionContext.NOT_ALLOWED);
        Map<String, String> errors = new LinkedHashMap<>();
        if (testId <= 0) return Result.fail("Select a lab test in the results first.");
        LocalDate date = Validator.requireTodayOrFuture(dateInput, "date", "Test date", errors);
        if (timeInput == null) errors.put("time", "Test time is required.");
        else if (!isLabBookingTimeAllowed(timeInput)) {
            // Black box BVA fix: lab 20:00 par band hai, is liye last booking 19:59 (pehle 20:00 bhi accept hota tha)
            errors.put("time", "Laboratories are open from 08:00 to 20:00. Choose a time from 08:00 to 19:59.");
        } else if (date != null && LocalDateTime.of(date, timeInput).isBefore(LocalDateTime.now())) {
            errors.put("time", "This time has already passed today. Choose a later time.");
        }
        if (!errors.isEmpty()) return Result.invalid(errors);
        try {
            LabTest test = LabTest.findById(testId);
            if (test == null) return Result.fail("This lab test no longer exists.");
            if (!test.isAvailable()) return Result.fail("This test is currently unavailable at " + test.getLabName() + ".");
            if (LabTestRecord.existsBooking(SessionContext.userId(), testId, date)) {
                return Result.fail("You already booked " + test.getTestName() + " on " + date + ".");
            }
            long id = LabTestRecord.book(SessionContext.userId(), testId, date, timeInput);
            return Result.ok(id, test.getTestName() + " booked at " + test.getLabName() + " on " + date + " " + timeInput
                    + ". Pay the fee from Make Payment.");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    /** The patient's own lab bookings. */
    public Result<List<LabTestRecord>> loadMyBookings() {
        if (!SessionContext.hasRole(Role.PATIENT)) return Result.fail(SessionContext.NOT_ALLOWED);
        try { return Result.ok(LabTestRecord.findByPatient(SessionContext.userId()), ""); }
        catch (SQLException exception) { return Result.fail(DbErrors.friendly(exception)); }
    }
}
