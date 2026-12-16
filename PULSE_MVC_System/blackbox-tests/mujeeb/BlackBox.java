package pulse.blackbox.mujeeb;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import pulse.common.db.DatabaseConnection;
import pulse.common.result.Result;

/**
 * Black box test helper (Mujeeb).
 * Har test case ki ek row yaad rakhta hai: ID, Technique, Input, Expected, Actual, Pass/Fail,
 * aur aakhir mein ek Markdown table (RESULTS file) likh deta hai.
 * Black box ka matlab: hum code ke andar nahi dekhte, sirf input dete hain aur Controller ka output check karte hain.
 */
public final class BlackBox {

    /** Ek test case = table ki ek row. */
    private static final class Row {
        String id, technique, input, expected, actual;
        boolean pass;
    }

    private final String title;
    private final List<Row> rows = new ArrayList<>();
    private int passed = 0;
    private int failed = 0;

    public BlackBox(String title) {
        this.title = title;
    }

    /** Expected: kaam ho jaye (success). */
    public void expectOk(String id, String technique, String input, String expected, Result<?> result) {
        add(id, technique, input, expected, actual(result), result.isSuccess());
    }

    /** Expected: isi field ke neeche red error aaye. */
    public void expectFieldError(String id, String technique, String input, String expected, Result<?> result, String field) {
        add(id, technique, input, expected, actual(result), !result.isSuccess() && result.getFieldErrors().containsKey(field));
    }

    /** Expected: request refuse ho (popup message), message mein yeh text ho. */
    public void expectRefused(String id, String technique, String input, String expected, Result<?> result, String text) {
        boolean ok = !result.isSuccess() && result.getMessage() != null
                && result.getMessage().toLowerCase().contains(text.toLowerCase());
        add(id, technique, input, expected, actual(result), ok);
    }

    /** Koi bhi aur check jis ka jawab true / false ho. */
    public void expectTrue(String id, String technique, String input, String expected, String actual, boolean ok) {
        add(id, technique, input, expected, actual, ok);
    }

    /** Result ko ek chhoti line mein badalta hai, "Actual Output" column ke liye. */
    public static String actual(Result<?> result) {
        if (result.isSuccess()) {
            String size = result.getData() instanceof List ? " (" + ((List<?>) result.getData()).size() + " rows)" : "";
            return "Success: " + result.getMessage() + size;
        }
        if (!result.getFieldErrors().isEmpty()) return "Error " + result.getFieldErrors();
        return "Refused: " + result.getMessage();
    }

    private void add(String id, String technique, String input, String expected, String actual, boolean pass) {
        Row row = new Row();
        row.id = id;
        row.technique = technique;
        row.input = input;
        row.expected = expected;
        row.actual = actual;
        row.pass = pass;
        rows.add(row);
        if (pass) passed++; else failed++;
        System.out.println((pass ? "  PASS  " : "  FAIL  ") + id + "  " + input + "  ->  " + actual);
    }

    public int getFailed() { return failed; }

    /** RESULTS markdown file likhta hai (Ma'am ko dikhane ke liye). */
    public void writeMarkdown(Path file) throws IOException {
        StringBuilder md = new StringBuilder();
        md.append("# ").append(title).append("\n\n");
        md.append("Run: ").append(LocalDateTime.now().withNano(0)).append("  \n");
        md.append("Total: ").append(rows.size()).append(", Pass: ").append(passed).append(", Fail: ").append(failed).append("\n\n");
        md.append("| ID | Technique | Input | Expected Output | Actual Output | Pass/Fail |\n");
        md.append("|---|---|---|---|---|---|\n");
        for (Row r : rows) {
            md.append("| ").append(r.id).append(" | ").append(cell(r.technique)).append(" | ").append(cell(r.input))
              .append(" | ").append(cell(r.expected)).append(" | ").append(cell(r.actual))
              .append(" | ").append(r.pass ? "PASS" : "**FAIL**").append(" |\n");
        }
        Files.createDirectories(file.getParent());
        Files.write(file, md.toString().getBytes(StandardCharsets.UTF_8));
        System.out.println(title + ": " + passed + " passed, " + failed + " failed. Table written to " + file);
    }

    private static String cell(String text) {
        String t = text == null ? "" : text.replace("|", "/").replace("\n", " ");
        return t.length() > 160 ? t.substring(0, 157) + "..." : t;
    }

    /**
     * Test ke banaye hue sab rows delete karta hai. Sirf yeh pehchaan wale rows:
     * emails "bb-...@pulse.test", city "Zzbbcity" ki laboratories, aur "Zz ..." categories.
     * Purana (asli) data bilkul nahi chhua jata.
     */
    public static void cleanUp() {
        String users = "SELECT user_id FROM user_account WHERE email LIKE 'bb-%@pulse.test'";
        String labs = "SELECT l.lab_id FROM laboratory l JOIN location loc ON loc.location_id = l.location_id WHERE loc.city = 'Zzbbcity'";
        String[] statements = {
            "DELETE FROM lab_test_result WHERE record_id IN (SELECT record_id FROM lab_test_record WHERE patient_id IN (#USERS#))",
            "DELETE FROM lab_test_result WHERE record_id IN (SELECT r.record_id FROM lab_test_record r JOIN lab_test t ON t.test_id = r.test_id WHERE t.lab_id IN (#LABS#))",
            "DELETE FROM lab_test_record WHERE patient_id IN (#USERS#)",
            "DELETE FROM lab_test_record WHERE test_id IN (SELECT test_id FROM lab_test WHERE lab_id IN (#LABS#))",
            "DELETE FROM account_change_log WHERE admin_id IN (#USERS#) OR target_user_id IN (#USERS#)",
            "DELETE FROM lab_technician_profile WHERE user_id IN (#USERS#) OR lab_id IN (#LABS#)",
            "DELETE FROM lab_test WHERE lab_id IN (#LABS#)",
            "DELETE FROM laboratory WHERE lab_id IN (#LABS#)",
            "DELETE FROM doctor_profile WHERE user_id IN (#USERS#)",
            "DELETE FROM patient_profile WHERE user_id IN (#USERS#)",
            "DELETE FROM user_account WHERE user_id IN (#USERS#)",
            "DELETE FROM location WHERE city = 'Zzbbcity'",
            "DELETE FROM test_category WHERE category_name LIKE 'Zz %'"
        };
        List<String> problems = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open()) {
            for (String sql : statements) {
                // MySQL apni hi table ko sub-query mein parh kar delete nahi karta, is liye ids pehle parh lete hain
                String ready = sql.replace("#USERS#", ids(connection, users)).replace("#LABS#", ids(connection, labs));
                try (PreparedStatement statement = connection.prepareStatement(ready)) {
                    statement.executeUpdate();
                } catch (Exception exception) {
                    problems.add(exception.getMessage());
                }
            }
        } catch (Exception exception) {
            problems.add(exception.getMessage());
        }
        System.out.println(problems.isEmpty() ? "Test rows removed; existing data untouched." : "Clean-up problems: " + problems);
    }

    private static String ids(Connection connection, String sql) throws Exception {
        StringBuilder ids = new StringBuilder("0");
        try (PreparedStatement q = connection.prepareStatement(sql); ResultSet r = q.executeQuery()) {
            while (r.next()) ids.append(',').append(r.getLong(1));
        }
        return ids.toString();
    }
}
