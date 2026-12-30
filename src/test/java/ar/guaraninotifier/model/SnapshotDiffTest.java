package ar.guaraninotifier.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SnapshotDiffTest {

    @Test
    void detectsAddedAndUpdatedRecords() {
        AcademicRecord original = history("Álgebra", "ALG", "7", "Aprobado", "18/12/2024");
        AcademicRecord updated = history("Álgebra", "ALG", "8", "Aprobado", "18/12/2024");
        AcademicRecord added = history("Física I", "FIS", "6", "Aprobado", "20/12/2024");

        ChangeSet changes = SnapshotDiff.compare(
                new AcademicSnapshot(List.of(original)),
                new AcademicSnapshot(List.of(updated, added)));

        assertEquals(2, changes.size());
        assertEquals(RecordChange.ChangeType.UPDATED, changes.changes().get(0).type());
        assertEquals(RecordChange.ChangeType.ADDED, changes.changes().get(1).type());
    }

    @Test
    void ignoresUnchangedRecords() {
        AcademicRecord record = history("Álgebra", "ALG", "7", "Aprobado", "18/12/2024");
        ChangeSet changes = SnapshotDiff.compare(
                new AcademicSnapshot(List.of(record)),
                new AcademicSnapshot(List.of(record)));
        assertTrue(changes.isEmpty());
    }

    @Test
    void sameGradeMovingFromProvisionalToHistoryIsNotNotified() {
        AcademicRecord provisional = provisional("Álgebra", "", "7", "Aprobado", "10/12/2024", "exa");
        AcademicRecord history = history("Álgebra", "ALG", "7", "Aprobado", "18/12/2024");

        ChangeSet changes = SnapshotDiff.compare(
                new AcademicSnapshot(List.of(provisional)),
                new AcademicSnapshot(List.of(history)));

        assertTrue(changes.isEmpty());
    }

    @Test
    void changedGradeMovingFromProvisionalToHistoryIsAnUpdate() {
        AcademicRecord provisional = provisional("Álgebra", "", "7", "Aprobado", "10/12/2024", "exa");
        AcademicRecord history = history("Álgebra", "ALG", "8", "Aprobado", "18/12/2024");

        ChangeSet changes = SnapshotDiff.compare(
                new AcademicSnapshot(List.of(provisional)),
                new AcademicSnapshot(List.of(history)));

        assertEquals(1, changes.size());
        RecordChange change = changes.changes().get(0);
        assertEquals(RecordChange.ChangeType.UPDATED, change.type());
        assertEquals("7", change.previous().grade());
        assertEquals(RecordSource.PROVISORIA, change.previous().source());
        assertEquals("8", change.current().grade());
    }

    @Test
    void historyAppearingWithoutProvisionalIsStillAdded() {
        AcademicRecord history = history("Álgebra", "ALG", "7", "Aprobado", "18/12/2024");

        ChangeSet changes = SnapshotDiff.compare(
                AcademicSnapshot.empty(),
                new AcademicSnapshot(List.of(history)));

        assertEquals(1, changes.size());
        assertEquals(RecordChange.ChangeType.ADDED, changes.changes().get(0).type());
    }

    @Test
    void provisionalDisappearanceDoesNotNotify() {
        AcademicRecord provisional = provisional("Álgebra", "", "7", "Aprobado", "10/12/2024", "exa");
        AcademicRecord history = history("Física I", "FIS", "6", "Aprobado", "20/12/2024");

        ChangeSet changes = SnapshotDiff.compare(
                new AcademicSnapshot(List.of(provisional, history)),
                new AcademicSnapshot(List.of(history)));

        assertTrue(changes.isEmpty());
    }

    @Test
    void matchesByNormalizedNameWhenCodeIsMissing() {
        AcademicRecord provisional = provisional("  Algebra  ", "", "7", "Aprobado", "10/12/2024", "exa");
        AcademicRecord history = history("Álgebra", "", "7", "Aprobado", "18/12/2024");

        ChangeSet changes = SnapshotDiff.compare(
                new AcademicSnapshot(List.of(provisional)),
                new AcademicSnapshot(List.of(history)));

        assertTrue(changes.isEmpty());
    }

    @Test
    void treatsEquivalentGradeFormatsAsTheSameGrade() {
        AcademicRecord provisional = provisional("Álgebra", "", "7,00", "APROBADO", "10/12/2024", "exa");
        AcademicRecord history = history("Álgebra", "ALG", "7.00", "Aprobado", "18/12/2024");

        ChangeSet changes = SnapshotDiff.compare(
                new AcademicSnapshot(List.of(provisional)),
                new AcademicSnapshot(List.of(history)));

        assertTrue(changes.isEmpty());
    }

    @Test
    void rememberedProvisionalStillMatchesAfterItDisappears() {
        AcademicRecord provisional = provisional("Álgebra", "", "7", "Aprobado", "10/12/2024", "exa");
        AcademicRecord history = history("Álgebra", "ALG", "7", "Aprobado", "18/12/2024");

        ChangeSet changes = SnapshotDiff.compare(
                AcademicSnapshot.empty(),
                new AcademicSnapshot(List.of(history)),
                List.of(provisional));

        assertTrue(changes.isEmpty());
    }

    @Test
    void dateBreaksTiesWhenTheSameSubjectHasTwoProvisionals() {
        AcademicRecord first = provisional("Álgebra", "", "4", "Desaprobado", "10/12/2024", "exa");
        AcademicRecord second = provisional("Álgebra", "", "7", "Aprobado", "18/12/2024", "exa");
        AcademicRecord history = history("Álgebra", "ALG", "8", "Aprobado", "18/12/2024");

        ChangeSet changes = SnapshotDiff.compare(
                new AcademicSnapshot(List.of(first, second)),
                new AcademicSnapshot(List.of(history)));

        assertEquals(1, changes.size());
        assertEquals(RecordChange.ChangeType.UPDATED, changes.changes().get(0).type());
        assertEquals("7", changes.changes().get(0).previous().grade());
    }

    private static AcademicRecord history(String subject, String code, String grade, String result, String date) {
        return new AcademicRecord(RecordSource.HISTORIA, subject, code, "Examen", grade, result, date, subject);
    }

    private static AcademicRecord provisional(
            String subject,
            String code,
            String grade,
            String result,
            String date,
            String kind
    ) {
        return new AcademicRecord(RecordSource.PROVISORIA, subject, code, kind, grade, result, date, subject);
    }
}
