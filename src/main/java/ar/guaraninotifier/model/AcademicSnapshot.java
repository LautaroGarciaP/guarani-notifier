package ar.guaraninotifier.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class AcademicSnapshot {

    private final List<AcademicRecord> records;

    public AcademicSnapshot(List<AcademicRecord> records) {
        this.records = List.copyOf(records);
    }

    public List<AcademicRecord> records() {
        return records;
    }

    public Map<String, AcademicRecord> byIdentity() {
        Map<String, AcademicRecord> indexed = new LinkedHashMap<>();
        for (AcademicRecord record : records) {
            indexed.put(record.identity(), record);
        }
        return indexed;
    }

    public static AcademicSnapshot empty() {
        return new AcademicSnapshot(List.of());
    }

    public AcademicSnapshot merge(AcademicSnapshot other) {
        List<AcademicRecord> combined = new ArrayList<>(records);
        combined.addAll(other.records);
        return new AcademicSnapshot(combined);
    }
}
