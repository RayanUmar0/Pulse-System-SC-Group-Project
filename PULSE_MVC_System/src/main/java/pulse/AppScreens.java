package pulse;

import java.util.ArrayList;
import java.util.List;
import pulse.common.account.view.MyAccountPanel;
import pulse.common.home.view.HomePanel;
import pulse.common.lookup.view.LookupAdminPanel;
import pulse.common.session.Role;
import pulse.common.view.ScreenEntry;
import pulse.huzaifa.view.ConsultationHistoryPanel;
import pulse.huzaifa.view.DoctorProfilePanel;
import pulse.huzaifa.view.OnlineDiagnosisPanel;
import pulse.huzaifa.view.PatientProfilePanel;
import pulse.huzaifa.view.SearchDoctorPanel;
import pulse.mujeeb.view.LabCataloguePanel;
import pulse.mujeeb.view.LaboratoriesPanel;
import pulse.mujeeb.view.ManageAccountsPanel;
import pulse.mujeeb.view.SearchLabTestPanel;
import pulse.mujeeb.view.UploadLabResultPanel;
import pulse.mujeeb.view.ViewLabResultsPanel;
import pulse.rayan.view.BookAppointmentPanel;
import pulse.rayan.view.DefineSchedulePanel;
import pulse.rayan.view.DiseaseInformationPanel;
import pulse.rayan.view.MakePaymentPanel;
import pulse.rayan.view.ManageDiseasePanel;
import pulse.rayan.view.MyAppointmentsPanel;

/**
 * THE one place that decides which screens each role sees in the sidebar (role-based dashboard).
 * Each entry: key (used by Navigator), menu text, owner of the use case, how to build the screen.
 * The Controllers check the role again, so hiding a menu item is never the only protection.
 */
public final class AppScreens {
    private AppScreens() { }

    public static List<ScreenEntry> forRole(Role role) {
        List<ScreenEntry> menu = new ArrayList<>();
        switch (role) {
            case PATIENT -> {
                menu.add(new ScreenEntry("search-doctor", "Search Doctor", "Huzaifa", "Find doctors by specialty, city and fee", SearchDoctorPanel::new));
                menu.add(new ScreenEntry("book-appointment", "Book Appointment", "Rayan", "Pick a doctor and a free slot", BookAppointmentPanel::new));
                menu.add(new ScreenEntry("my-appointments", "My Appointments", "Rayan", "See, and cancel, your bookings", MyAppointmentsPanel::new));
                menu.add(new ScreenEntry("search-lab-test", "Search Lab Tests", "Mujeeb", "Find a test and book a time", SearchLabTestPanel::new));
                menu.add(new ScreenEntry("my-lab-results", "My Lab Results", "Mujeeb", "Open your lab reports", () -> new ViewLabResultsPanel(false)));
                menu.add(new ScreenEntry("make-payment", "Make Payment", "Rayan", "Pay fees (demo) and get a receipt", MakePaymentPanel::new));
                menu.add(new ScreenEntry("consultations", "Consultation History", "Huzaifa", "Diagnoses and prescriptions", ConsultationHistoryPanel::new));
                menu.add(new ScreenEntry("disease-info", "Disease Information", "Rayan", "Symptoms, causes and treatment", DiseaseInformationPanel::new));
                menu.add(new ScreenEntry("patient-profile", "My Profile", "Huzaifa", "Your contact and personal details", PatientProfilePanel::new));
            }
            case DOCTOR -> {
                menu.add(new ScreenEntry("doctor-profile", "My Doctor Profile", "Huzaifa", "What patients see when they search", DoctorProfilePanel::new));
                menu.add(new ScreenEntry("schedule", "Define Schedule", "Rayan", "Open time slots for booking", DefineSchedulePanel::new));
                menu.add(new ScreenEntry("my-appointments", "My Appointments", "Rayan", "See, and cancel, your bookings", MyAppointmentsPanel::new));
                menu.add(new ScreenEntry("online-diagnosis", "Online Diagnosis", "Huzaifa", "Record an online consultation", OnlineDiagnosisPanel::new));
                menu.add(new ScreenEntry("patient-lab-results", "Patient Lab Results", "Mujeeb", "Reports of your own patients", () -> new ViewLabResultsPanel(true)));
                menu.add(new ScreenEntry("consultations", "Consultation History", "Huzaifa", "Diagnoses and prescriptions", ConsultationHistoryPanel::new));
                menu.add(new ScreenEntry("disease-info", "Disease Information", "Rayan", "Symptoms, causes and treatment", DiseaseInformationPanel::new));
            }
            case LAB_TECHNICIAN -> {
                menu.add(new ScreenEntry("upload-results", "Upload Lab Results", "Mujeeb", "Upload reports for your laboratory", UploadLabResultPanel::new));
            }
            case ADMIN -> {
                menu.add(new ScreenEntry("accounts", "Manage User Accounts", "Mujeeb", "Create, edit, activate accounts", ManageAccountsPanel::new));
                menu.add(new ScreenEntry("laboratories", "Laboratories", "Mujeeb", "Labs and their cities", LaboratoriesPanel::new));
                menu.add(new ScreenEntry("lab-catalogue", "Lab Test Catalogue", "Mujeeb", "Tests, prices and categories", LabCataloguePanel::new));
                menu.add(new ScreenEntry("diseases", "Manage Diseases", "Rayan", "Add and update disease pages", ManageDiseasePanel::new));
                menu.add(new ScreenEntry("lookups", "Dropdown Lists", "Common", "Specialties, categories, payment methods", LookupAdminPanel::new));
            }
        }
        menu.add(new ScreenEntry("account", "My Account", "Common", "Your sign-in details and password", MyAccountPanel::new));
        List<ScreenEntry> withHome = new ArrayList<>();
        withHome.add(new ScreenEntry("home", "Home", "Common", "Your summary", () -> new HomePanel(menu)));
        withHome.addAll(menu);
        return withHome;
    }
}
