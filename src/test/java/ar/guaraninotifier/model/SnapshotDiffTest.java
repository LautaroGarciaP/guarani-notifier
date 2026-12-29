package ar.guaraninotifier.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SnapshotDiffTest {

    @Test
    void detectsAddedAndUpdatedRecords() {
        AcademicRecord original = record("Álgebra", "7", "Aprobado");
        AcademicRecord updated = record("Álgebra", "8", "Aprobado");
        AcademicRecord added = record("Física I", "6", "Aprobado");

        ChangeSet changes = SnapshotDiff.compare(
                new AcademicSnapshot(List.of(original)),
                new AcademicSnapshot(List.of(updated, added)));

        assertEquals(2, changes.size());
        assertEquals(RecordChange.ChangeType.UPDATED, changes.changes().get(0).type());
        assertEquals(RecordChange.ChangeType.ADDED, changes.changes().get(1).type());
    }

    @Test
    void ignoresUnchangedRecords() {
        AcademicRecord record = record("Álgebra", "7", "Aprobado");
        ChangeSet changes = SnapshotDiff.compare(
                new AcademicSnapshot(List.of(record)),
                new AcademicSnapshot(List.of(record)));
        assertTrue(changes.isEmpty());
    }

    private static AcademicRecord record(String subject, String grade, String result) {
        return new AcademicRecord(
                RecordSource.HISTORIA, subject, "X", "Examen", grade, result, "18/12/2024", subject);
    }
}
