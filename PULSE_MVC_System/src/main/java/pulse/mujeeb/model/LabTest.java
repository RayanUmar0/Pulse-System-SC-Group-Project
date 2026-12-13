package pulse.mujeeb.model;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import pulse.common.db.DatabaseConnection;

/** Domain class Lab Test (table lab_test, offered by one laboratory). Use cases: Search for Lab Test, Lab Test Catalogue (Mujeeb). */
public class LabTest {

    private long id;
    private long labId;
    private String labName;
    private String city;
    private String testName;
    private long categoryId;
    private String categoryName;
    private BigDecimal price;
    private String preparation;
    private boolean available;

    public LabTest(long id, String testName) {
        this.id = id;
        this.testName = testName;
    }

    public long getId() { return id; }
    public long getLabId() { return labId; }
    public void setLabId(long labId) { this.labId = labId; }
    public String getLabName() { return labName; }
    public void setLabName(String labName) { this.labName = labName; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getTestName() { return testName; }
    public long getCategoryId() { return categoryId; }
    public void setCategoryId(long categoryId) { this.categoryId = categoryId; }
    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public String getPreparation() { return preparation; }
    public void setPreparation(String preparation) { this.preparation = preparation; }
    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }

    // ======================================================================================
    // SQL functions of this domain class (Model). Controllers call them as LabTest.method(...)
    // Mujeeb - SQL for Search for Lab Test and the admin Lab Test Catalogue.
    // Tables: lab_test, laboratory, location, test_category.
    // ======================================================================================

    private static final String SELECT =
            "SELECT t.test_id, t.lab_id, l.lab_name, loc.city, t.test_name, t.category_id, c.category_name, "
            + "t.price, t.preparation, t.available, l.active AS lab_active "
            + "FROM lab_test t JOIN laboratory l ON l.lab_id = t.lab_id JOIN location loc ON loc.location_id = l.location_id "
            + "LEFT JOIN test_category c ON c.category_id = t.category_id ";

    /**
     * Search for Lab Test: filters are ignored when empty / 0, so blank filters list every test
     * of every active laboratory (alternate flow 2).
     */
    public static List<LabTest> search(String testName, long categoryId, long labId, String city) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT).append("WHERE l.active = TRUE ");
        List<Object> values = new ArrayList<>();
        if (!testName.isEmpty()) { sql.append("AND t.test_name LIKE ? "); values.add("%" + testName + "%"); }
        if (categoryId > 0) { sql.append("AND t.category_id = ? "); values.add(categoryId); }
        if (labId > 0) { sql.append("AND t.lab_id = ? "); values.add(labId); }
        if (!city.isEmpty()) { sql.append("AND loc.city = ? "); values.add(city); }
        sql.append("ORDER BY t.test_name, l.lab_name");
        return list(sql.toString(), values);
    }

    /** Admin catalogue: every test of every laboratory. */
    public static List<LabTest> findAll() throws SQLException {
        return list(SELECT + "ORDER BY l.lab_name, t.test_name", new ArrayList<>());
    }

    /** One test, or null. */
    public static LabTest findById(long testId) throws SQLException {
        List<Object> values = new ArrayList<>();
        values.add(testId);
        List<LabTest> found = list(SELECT + "WHERE t.test_id = ?", values);
        return found.isEmpty() ? null : found.get(0);
    }

    /** INSERT a new test offered by a laboratory. UNIQUE (lab_id, test_name) blocks duplicates. */
    public static void insert(LabTest test) throws SQLException {
        String sql = "INSERT INTO lab_test (lab_id, test_name, category_id, price, preparation, available) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement insert = connection.prepareStatement(sql)) {
            fill(insert, test);
            insert.executeUpdate();
        }
    }

    /** UPDATE an existing test. */
    public static void update(LabTest test) throws SQLException {
        String sql = "UPDATE lab_test SET lab_id = ?, test_name = ?, category_id = ?, price = ?, preparation = ?, available = ? "
                + "WHERE test_id = ?";
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement update = connection.prepareStatement(sql)) {
            fill(update, test);
            update.setLong(7, test.getId());
            update.executeUpdate();
        }
    }

    private static void fill(PreparedStatement statement, LabTest test) throws SQLException {
        statement.setLong(1, test.getLabId());
        statement.setString(2, test.getTestName());
        statement.setLong(3, test.getCategoryId());
        statement.setBigDecimal(4, test.getPrice());
        statement.setString(5, test.getPreparation());
        statement.setBoolean(6, test.isAvailable());
    }

    private static List<LabTest> list(String sql, List<Object> values) throws SQLException {
        List<LabTest> tests = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(sql)) {
            for (int i = 0; i < values.size(); i++) query.setObject(i + 1, values.get(i));
            try (ResultSet rows = query.executeQuery()) {
                while (rows.next()) {
                    LabTest test = new LabTest(rows.getLong("test_id"), rows.getString("test_name"));
                    test.setLabId(rows.getLong("lab_id"));
                    test.setLabName(rows.getString("lab_name"));
                    test.setCity(rows.getString("city"));
                    test.setCategoryId(rows.getLong("category_id"));
                    test.setCategoryName(rows.getString("category_name") == null ? "-" : rows.getString("category_name"));
                    test.setPrice(rows.getBigDecimal("price"));
                    test.setPreparation(rows.getString("preparation"));
                    test.setAvailable(rows.getBoolean("available") && rows.getBoolean("lab_active"));
                    tests.add(test);
                }
            }
        }
        return tests;
    }
}
