package pulse.model.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

/** Immutable data returned by repositories and passed between controllers and views. */
public final class Domain {
    private Domain() { }

    public enum Role { PATIENT, DOCTOR, LAB_TECHNICIAN, ADMIN }
    public enum AppointmentType { ONLINE, PHYSICAL }

    public record UserAccount(long id, String name, String email, Role role, boolean active) { }
    public record Credentials(UserAccount user, String passwordHash) { }
    public record Location(long id, String address, String city, String region, String postalCode) { }
    public record Doctor(long userId, String name, String email, String specialty, String qualifications,
                         Integer experienceYears, String city, BigDecimal fee, boolean available) { }
    public record ScheduleSlot(long id, long doctorId, String doctorName, LocalDate date,
                               LocalTime start, LocalTime end, String status) { }
    public record Appointment(long id, long patientId, String patientName, long doctorId,
                              String doctorName, LocalDate date, LocalTime start, LocalTime end,
                              String type, String status, BigDecimal fee, String paymentStatus) { }
    public record LabOffering(long id, String testName, String category, String labName,
                              String city, BigDecimal price, String preparation, boolean available,
                              boolean hasPastResult) { }
    public record LabTestEntry(long id, long labId, String testName, String category,
                               String labName, String city, BigDecimal price,
                               String preparation, boolean available) { }
    public record LabRecord(long id, long patientId, String patientName, long testId,
                            String testName, String labName, LocalDate date, LocalTime time,
                            String status, boolean resultUploaded, BigDecimal price,
                            String paymentStatus) { }
    public record BillableItem(String targetType, long targetId, String description,
                               LocalDate date, BigDecimal amount, String status) { }
    public record PaymentRecord(long id, String description, String method, BigDecimal amount,
                                String status, String receipt, String createdAt) { }
    public record LabResult(long id, long recordId, long patientId, String patientName,
                            String testName, String labName, LocalDate reportDate,
                            String fileName, String mimeType) { }
    public record ResultFile(LabResult result, byte[] content) { }
    public record Disease(long id, String name, String symptoms, String causes,
                          String description, String treatment, String specialty) { }
    public record Consultation(long id, long appointmentId, long patientId, String patientName,
                               String doctorName, LocalDate appointmentDate, String attendance,
                               String symptoms, String diagnosis, String advice,
                               String diseaseNames, String prescription, String status) { }
    public record Profile(String name, String email, String contact, LocalDate dateOfBirth,
                          String address, String city, String region, String specialty,
                          String qualifications, Integer experienceYears, BigDecimal fee) { }
    public record AccountChange(long id, String name, String email, Role role,
                                boolean active, String action, String changedAt) { }
}
