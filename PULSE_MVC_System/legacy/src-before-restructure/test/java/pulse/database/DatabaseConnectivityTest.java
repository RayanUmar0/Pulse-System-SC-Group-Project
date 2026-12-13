package pulse.database;

import pulse.model.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.List;

/** Integration smoke check to run after the schema and local DB settings are installed. */
public final class DatabaseConnectivityTest {
    private DatabaseConnectivityTest() { }
    public static void main(String[] args) throws Exception {
        List<String> tables=List.of("location","user_account","patient_profile","doctor_profile","laboratory",
                "lab_technician_profile","lab_test","doctor_schedule","doctor_appointment","lab_test_record",
                "lab_test_result","payment","disease","consultation","consultation_disease","prescription","account_change_log");
        try(Connection connection=DatabaseConnection.open()){
            for(String table:tables){
                try(PreparedStatement statement=connection.prepareStatement("SELECT COUNT(*) FROM "+table);
                    ResultSet result=statement.executeQuery()){
                    if(!result.next())throw new IllegalStateException("Could not read table "+table);
                }
            }
        }
        System.out.println("Database connection verified; all "+tables.size()+" required tables are readable.");
    }
}
