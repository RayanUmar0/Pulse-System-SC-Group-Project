package pulse.view;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;

/** Common doctor specialties shown as suggestions; editable fields still allow new specialties. */
public final class SpecialtyOptions {
    private SpecialtyOptions() { }

    private static final List<String> COMMON = List.of(
            "Cardiologist", "Dermatologist", "Endocrinologist", "ENT Specialist",
            "Gastroenterologist", "General Physician", "Gynecologist", "Neurologist",
            "Oncologist", "Ophthalmologist", "Orthopedic Surgeon", "Pediatrician",
            "Psychiatrist", "Pulmonologist", "Urologist"
    );

    public static List<String> common() { return COMMON; }

    /** Merges built-in suggestions with specialties actually registered by active doctors. */
    public static List<String> merge(Collection<String> databaseValues) {
        LinkedHashMap<String, String> unique = new LinkedHashMap<>();
        for (String value : COMMON) add(unique, value);
        if (databaseValues != null) {
            databaseValues.stream().filter(value -> value != null && !value.isBlank())
                    .sorted(String.CASE_INSENSITIVE_ORDER).forEach(value -> add(unique, value.trim()));
        }
        return List.copyOf(unique.values());
    }

    private static void add(LinkedHashMap<String, String> values, String value) {
        values.putIfAbsent(value.toLowerCase(Locale.ROOT), value);
    }
}
