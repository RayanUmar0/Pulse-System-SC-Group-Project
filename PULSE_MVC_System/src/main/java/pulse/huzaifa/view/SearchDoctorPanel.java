package pulse.huzaifa.view;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import pulse.common.theme.Theme;
import pulse.common.theme.UiFactory;
import pulse.common.view.BasePanel;
import pulse.common.view.DataTable;
import pulse.common.view.FormGrid;
import pulse.common.view.LookupComboBox;
import pulse.common.view.Navigator;
import pulse.common.view.UiTask;
import pulse.huzaifa.controller.SearchDoctorController;
import pulse.huzaifa.model.DoctorProfile;

/**
 * Huzaifa - Use case: Search for Doctor (Patient).
 * Call path: Search -> onSearchClicked() -> SearchDoctorController.searchDoctors(...) -> DoctorProfile.search(...)
 * Selecting a row fills the details card; "Book this doctor" opens Rayan's Book Appointment screen through Navigator.
 */
public class SearchDoctorPanel extends BasePanel {
    private final SearchDoctorController controller = new SearchDoctorController();
    private final FormGrid filters = new FormGrid(3, 300);
    private final LookupComboBox specialty = new LookupComboBox("Any specialty", false);
    private final LookupComboBox city = new LookupComboBox("Any city", false);
    private final JTextField name = UiFactory.textField(60);
    private final JTextField maxFee = UiFactory.textField(10);
    private final JCheckBox onlyAvailable = UiFactory.checkBox("Only doctors with free slots", false);
    private boolean loading = false;   // true while the dropdowns are being filled, so they do not trigger a search
    private final DataTable results = new DataTable("ID", "Doctor", "Specialty", "City", "Experience", "Fee (Rs.)", "Free slots");
    private final JLabel details = UiFactory.label(PICK_TEXT);
    private static final String PICK_TEXT = "<html><div style='width:250px'>Select a doctor in the list to see the full profile here.</div></html>";
    private final JButton book = UiFactory.primaryButton("Book this doctor");
    private final Map<Long, DoctorProfile> shown = new HashMap<>();

    public SearchDoctorPanel() {
        super("Search Doctor", "Find a doctor by specialty, city, name and fee, then book a free slot.");
        filters.addField("specialty", "Specialty", false, specialty, "Loaded from the database");
        filters.addField("city", "City", false, city, "Doctor's clinic city");
        filters.addField("name", "Doctor name", false, name, "Part of the name, e.g. Ahmed");
        filters.addField("fee", "Maximum fee (Rs.)", false, maxFee, "e.g. 2000");
        filters.addField("available", "Availability", false, onlyAvailable, "Tick to hide doctors with no free slot");
        JButton search = UiFactory.primaryButton("Search");
        search.addActionListener(event -> onSearchClicked());
        JButton clear = UiFactory.secondaryButton("Clear filters");
        clear.addActionListener(event -> onClearClicked());
        filters.addFull(UiFactory.buttonRow(search, clear));
        // Every filter works on its own: choosing Islamabad alone lists all Islamabad doctors at once.
        specialty.addActionListener(event -> { if (!loading) onSearchClicked(); });
        city.addActionListener(event -> { if (!loading) onSearchClicked(); });
        onlyAvailable.addActionListener(event -> onSearchClicked());
        name.addActionListener(event -> onSearchClicked());       // Enter in the name box
        maxFee.addActionListener(event -> onSearchClicked());     // Enter in the fee box
        addCard("Find a doctor", "Leave a filter blank to include everything.", filters);

        results.showMessage("Click Search to list doctors.");
        results.onSelect(this::onDoctorSelected);

        book.setEnabled(false);
        book.addActionListener(event -> Navigator.open("book-appointment", results.selectedId()));
        JPanel detailBody = new JPanel(new java.awt.BorderLayout(0, Theme.SPACE_S));
        detailBody.add(details, java.awt.BorderLayout.CENTER);
        detailBody.add(UiFactory.buttonRow(book), java.awt.BorderLayout.SOUTH);
        details.setVerticalAlignment(javax.swing.SwingConstants.TOP);
        addSideBySide(new javax.swing.JComponent[] {
                UiFactory.card("Matching doctors", "Select a row to see the full profile", results),
                UiFactory.card("Doctor details", null, detailBody) }, 2, 1);
    }

    @Override
    public void onShow() {
        UiTask.run(this, controller::loadSpecialties, specialties -> {
            loading = true;
            if (specialties.isSuccess()) specialty.setItems(specialties.getData());
            loading = false;
            UiTask.run(this, controller::loadCities, cities -> {
                loading = true;
                if (cities.isSuccess()) city.setItems(cities.getData());
                loading = false;
                onSearchClicked();                                 // by default every doctor is listed
            });
        });
    }

    private void onSearchClicked() {
        long specialtyId = specialty.selectedId();
        String cityText = city.selectedText();
        String nameText = name.getText();
        String feeText = maxFee.getText();
        boolean available = onlyAvailable.isSelected();
        UiTask.run(this, () -> controller.searchDoctors(specialtyId, cityText, nameText, feeText, available), result -> {
            filters.showErrors(result.getFieldErrors());
            showResult(result);
            if (!result.isSuccess()) return;
            shown.clear();
            List<Object[]> rows = new ArrayList<>();
            for (DoctorProfile d : result.getData()) {
                shown.put(d.getUserId(), d);
                rows.add(new Object[] { d.getUserId(), "Dr. " + d.getFullName(), d.getSpecialtyName(), d.getCity(),
                        d.getExperienceYears() == null ? "-" : d.getExperienceYears() + " years",
                        d.getConsultationFee().toPlainString(), d.getFreeSlots() });
            }
            results.setRows(rows, "No doctor matches these filters. Try another specialty or city, or click Clear filters.");
            details.setText(PICK_TEXT);
            book.setEnabled(false);
        });
    }

    private void onClearClicked() {
        loading = true;
        specialty.setSelectedIndex(0);
        city.setSelectedIndex(0);
        loading = false;
        name.setText("");
        maxFee.setText("");
        onlyAvailable.setSelected(false);
        filters.clearErrors();
        onSearchClicked();
    }

    /** Fills the details card from the selected row (no extra database call needed). */
    private void onDoctorSelected() {
        DoctorProfile d = shown.get(results.selectedId());
        if (d == null) return;
        details.setText("<html><div style='width:250px'><b style='font-size:13px'>Dr. " + d.getFullName() + "</b><br>" + d.getSpecialtyName()
                + "<br><br>Qualifications: " + d.getQualifications()
                + "<br>Experience: " + (d.getExperienceYears() == null ? "-" : d.getExperienceYears() + " years")
                + "<br>Clinic: " + d.getAddressLine() + ", " + d.getCity()
                + "<br>Contact: " + d.getContactNumber() + "<br>Fee: <b>Rs. " + d.getConsultationFee().toPlainString() + "</b>"
                + "<br>Next free slot: " + (d.getNextFreeSlot() == null ? "No free slot right now" : d.getNextFreeSlot())
                + "</div></html>");
        book.setEnabled(d.getFreeSlots() > 0);
        if (d.getFreeSlots() == 0) showError("This doctor has no free slots right now. Choose another doctor.");
    }
}
