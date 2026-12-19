package pulse.mujeeb.view;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTextField;
import pulse.common.theme.UiFactory;
import pulse.common.view.BasePanel;
import pulse.common.view.DataTable;
import pulse.common.view.DatePicker;
import pulse.common.view.FormGrid;
import pulse.common.view.LookupComboBox;
import pulse.common.view.Navigator;
import pulse.common.view.TimePicker;
import pulse.common.view.Popup;
import pulse.common.view.UiTask;
import pulse.mujeeb.controller.SearchLabTestController;
import pulse.mujeeb.model.LabTest;
import pulse.mujeeb.model.LabTestRecord;

/**
 * Mujeeb - Use case: Search for Lab Test (Patient).
 * Call path: Search -> onSearchClicked() -> SearchLabTestController.searchTests(...) -> LabTest.search(...)
 *            Book   -> onBookClicked()   -> SearchLabTestController.bookTest(...)    -> LabTestRecord.book(...)
 */
public class SearchLabTestPanel extends BasePanel {
    private final SearchLabTestController controller = new SearchLabTestController();
    private final FormGrid filters = new FormGrid(4, 240);
    private final JTextField testName = UiFactory.textField(80);
    private final LookupComboBox category = new LookupComboBox("Any category", false);
    private final LookupComboBox laboratory = new LookupComboBox("Any laboratory", false);
    private final LookupComboBox city = new LookupComboBox("Any city", false);
    private final DataTable results = new DataTable("ID", "Test", "Category", "Laboratory", "City", "Price (Rs.)", "Availability");
    private final JLabel details = UiFactory.label("<html><div style='width:250px'>Select a test in the list to see its details and book it.</div></html>");
    private final FormGrid bookForm = new FormGrid(1, 280);
    private final DatePicker date = new DatePicker(LocalDate.now().plusDays(1));
    private final TimePicker time = new TimePicker(LocalTime.of(9, 0), LocalTime.of(8, 0), LocalTime.of(19, 45));
    private final JButton book = UiFactory.primaryButton("Book this test");
    private final DataTable myBookings = new DataTable("ID", "Test", "Laboratory", "Date", "Time", "Status", "Report");
    private final Map<Long, LabTest> shown = new HashMap<>();

    public SearchLabTestPanel() {
        super("Search Lab Tests", "Find a test by name, category, laboratory or city, then book a date and time.");
        filters.addField("name", "Test name", false, testName, "e.g. CBC, Glucose");
        filters.addField("category", "Category", false, category, "Loaded from the database");
        filters.addField("lab", "Laboratory", false, laboratory, "Active laboratories");
        filters.addField("city", "Location (city)", false, city, "Laboratory city");
        JButton search = UiFactory.primaryButton("Search");
        search.addActionListener(event -> onSearchClicked());
        JButton clear = UiFactory.secondaryButton("Clear filters");
        clear.addActionListener(event -> onClearClicked());
        filters.addFull(UiFactory.buttonRow(search, clear));
        addCard("Find a lab test", "Leave a filter blank to include everything.", filters);

        results.onSelect(this::onTestSelected);

        bookForm.addFull(details);
        bookForm.addField("date", "Test date", true, date, "Today or later (YYYY-MM-DD)");
        bookForm.addField("time", "Test time", true, time, "Laboratory hours 08:00 to 20:00 (last booking 19:59)");
        book.setEnabled(false);
        book.addActionListener(event -> onBookClicked());
        JButton past = UiFactory.secondaryButton("View past records");
        past.addActionListener(event -> Navigator.open("my-lab-results", 0));
        bookForm.addFull(UiFactory.buttonRow(book, past));
        details.setVerticalAlignment(javax.swing.SwingConstants.TOP);
        addSideBySide(new javax.swing.JComponent[] {
                UiFactory.card("Matching lab tests", "Select a test to book it", results),
                UiFactory.card("Book the selected test", null, bookForm) }, 2, 1);

        addCard("My lab test bookings", "Your booked, completed and cancelled tests", myBookings);
    }

    @Override
    public void onShow() {
        UiTask.run(this, controller::loadCategories, categories -> {
            if (categories.isSuccess()) category.setItems(categories.getData());
            UiTask.run(this, controller::loadLaboratories, labs -> {
                if (labs.isSuccess()) laboratory.setItems(labs.getData());
                UiTask.run(this, controller::loadCities, cities -> {
                    if (cities.isSuccess()) city.setItems(cities.getData());
                    onSearchClicked();
                    loadMyBookings();
                });
            });
        });
    }

    private void onSearchClicked() {
        String name = testName.getText();
        long categoryId = category.selectedId();
        long labId = laboratory.selectedId();
        String cityText = city.selectedText();
        UiTask.run(this, () -> controller.searchTests(name, categoryId, labId, cityText), result -> {
            filters.showErrors(result.getFieldErrors());
            showResult(result);
            if (!result.isSuccess()) return;
            shown.clear();
            List<Object[]> rows = new ArrayList<>();
            for (LabTest t : result.getData()) {
                shown.put(t.getId(), t);
                rows.add(new Object[] { t.getId(), t.getTestName(), t.getCategoryName(), t.getLabName(), t.getCity(),
                        t.getPrice().toPlainString(), t.isAvailable() ? "Available" : "Currently unavailable" });
            }
            results.setRows(rows, "No lab tests found matching your criteria. Common tests: CBC, Blood Glucose, "
                    + "Urine Analysis. Click Clear filters to see all tests.");
            details.setText("<html><div style='width:250px'>Select a test in the list to see its details and book it.</div></html>");
            book.setEnabled(false);
        });
    }

    private void onClearClicked() {
        testName.setText("");
        category.setSelectedIndex(0);
        laboratory.setSelectedIndex(0);
        city.setSelectedIndex(0);
        filters.clearErrors();
        onSearchClicked();
    }

    /** Fills the details card; an unavailable test shows the badge and disables booking. */
    private void onTestSelected() {
        LabTest t = shown.get(results.selectedId());
        if (t == null) return;
        details.setText("<html><div style='width:250px'><b style='font-size:13px'>" + t.getTestName() + "</b><br>" + t.getCategoryName()
                + "<br>" + t.getLabName() + ", " + t.getCity()
                + "<br><br>Price: <b>Rs. " + t.getPrice().toPlainString() + "</b>"
                + "<br>Preparation: " + t.getPreparation()
                + (t.isAvailable() ? "" : "<br><font color='#B3261E'><b>Currently Unavailable</b></font>") + "</div></html>");
        book.setEnabled(t.isAvailable());
    }

    private void onBookClicked() {
        long testId = results.selectedId();
        LocalDate chosenDate = date.getDate();
        LocalTime chosenTime = time.getTime();
        if (testId > 0 && !Popup.confirm(this, "Book this lab test?", results.selectedValue(1) + " at "
                + results.selectedValue(3) + " on " + chosenDate + " at " + chosenTime + ".", "Yes, book it", false)) return;
        UiTask.run(this, () -> controller.bookTest(testId, chosenDate, chosenTime), result -> {
            bookForm.showErrors(result.getFieldErrors());
            showOutcome(result, "Lab test booked");
            if (result.isSuccess()) loadMyBookings();
        });
    }

    private void loadMyBookings() {
        UiTask.run(this, controller::loadMyBookings, result -> {
            if (!result.isSuccess()) return;
            List<Object[]> rows = new ArrayList<>();
            for (LabTestRecord r : result.getData()) {
                rows.add(new Object[] { r.getId(), r.getTestName(), r.getLabName(), r.getTestDate(), r.getTestTime(),
                        r.getStatus(), r.isResultUploaded() ? "Ready" : "Waiting" });
            }
            myBookings.setRows(rows, "You have not booked a lab test yet. Select a test above and click Book this test.");
        });
    }
}
