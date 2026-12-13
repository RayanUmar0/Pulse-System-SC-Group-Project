package pulse.common.home.controller;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import pulse.common.db.DbErrors;
import pulse.common.model.Dashboard;
import pulse.common.result.Result;
import pulse.common.session.Role;
import pulse.common.session.SessionContext;

/**
 * Home dashboard (common). Returns the summary cards for the logged-in role, each with a REAL count
 * from the database: {title, number, explanation, screen key}.
 * Call path: HomePanel.onShow() -> HomeController.loadCards() -> Dashboard.count(...)
 */
public class HomeController {

    public Result<List<String[]>> loadCards() {
        if (SessionContext.currentUser() == null) return Result.fail(SessionContext.NOT_ALLOWED);
        long me = SessionContext.userId();
        Role role = SessionContext.currentUser().getRole();
        List<String[]> cards = new ArrayList<>();
        try {
            switch (role) {
                case PATIENT -> {
                    cards.add(card("Upcoming appointments", Dashboard.count(Dashboard.PATIENT_UPCOMING, me), "Booked and not yet held", "my-appointments"));
                    cards.add(card("Lab tests booked", Dashboard.count(Dashboard.PATIENT_LAB_BOOKED, me), "Waiting for the laboratory", "search-lab-test"));
                    cards.add(card("Lab reports ready", Dashboard.count(Dashboard.PATIENT_RESULTS, me), "Open them in My Lab Results", "my-lab-results"));
                    cards.add(card("Fees to pay", Dashboard.count(Dashboard.PATIENT_UNPAID, me, me), "Appointments and lab tests", "make-payment"));
                }
                case DOCTOR -> {
                    cards.add(card("Upcoming appointments", Dashboard.count(Dashboard.DOCTOR_UPCOMING, me), "Patients booked with you", "my-appointments"));
                    cards.add(card("Free slots", Dashboard.count(Dashboard.DOCTOR_FREE_SLOTS, me), "Open for booking", "schedule"));
                    cards.add(card("Consultations done", Dashboard.count(Dashboard.DOCTOR_CONSULTATIONS, me), "Saved and completed", "consultations"));
                    cards.add(card("My patients", Dashboard.count(Dashboard.DOCTOR_PATIENTS, me), "Different patients booked", "patient-lab-results"));
                }
                case LAB_TECHNICIAN -> {
                    cards.add(card("Waiting for upload", Dashboard.count(Dashboard.TECH_WAITING, me), "Booked tests of your laboratory", "upload-results"));
                    cards.add(card("Reports uploaded", Dashboard.count(Dashboard.TECH_UPLOADED, me), "Uploaded by you", "upload-results"));
                }
                case ADMIN -> {
                    cards.add(card("Active accounts", Dashboard.count(Dashboard.ADMIN_ACTIVE_USERS), "All roles", "accounts"));
                    cards.add(card("Active doctors", Dashboard.count(Dashboard.ADMIN_DOCTORS), "Can be booked", "accounts"));
                    cards.add(card("Laboratories", Dashboard.count(Dashboard.ADMIN_LABS), "Active", "laboratories"));
                    cards.add(card("Lab tests offered", Dashboard.count(Dashboard.ADMIN_TESTS), "Available tests", "lab-catalogue"));
                    cards.add(card("Diseases", Dashboard.count(Dashboard.ADMIN_DISEASES), "Information pages", "diseases"));
                    cards.add(card("Specialties", Dashboard.count(Dashboard.ADMIN_SPECIALTIES), "Active choices", "lookups"));
                }
            }
            return Result.ok(cards, "Dashboard updated.");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    /** {title, number, explanation, key of the screen that opens when the card is clicked}. */
    private String[] card(String title, long number, String explanation, String screenKey) {
        return new String[] { title, String.valueOf(number), explanation, screenKey };
    }

    /**
     * "Up next" list on Home: rows {when, title, detail, status}, at most 6.
     * Patient: next appointments and lab tests. Doctor: next appointments. Lab technician: tests waiting
     * for a report. Admin: latest account changes.
     */
    public Result<List<String[]>> loadAgenda() {
        if (SessionContext.currentUser() == null) return Result.fail(SessionContext.NOT_ALLOWED);
        long me = SessionContext.userId();
        try {
            List<String[]> rows = switch (SessionContext.currentUser().getRole()) {
                case PATIENT -> Dashboard.agenda(Dashboard.PATIENT_AGENDA, me, me);
                case DOCTOR -> Dashboard.agenda(Dashboard.DOCTOR_AGENDA, me);
                case LAB_TECHNICIAN -> Dashboard.agenda(Dashboard.TECH_AGENDA, me);
                case ADMIN -> Dashboard.agenda(Dashboard.ADMIN_AGENDA);
            };
            return Result.ok(rows, "");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }
}
