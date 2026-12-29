package ar.guaraninotifier.state;

import ar.guaraninotifier.model.AcademicRecord;
import ar.guaraninotifier.model.NotifierState;
import ar.guaraninotifier.model.RecordSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StateStoreTest {

    @TempDir
    Path tempDir;

    @Test
    void roundTripKeepsBaselineAndBackoff() {
        Path path = tempDir.resolve("nested/state.json");
        StateStore store = new StateStore(path);

        NotifierState state = new NotifierState();
        state.setBaselineEstablished(true);
        state.setConsecutiveFailures(2);
        state.setNextAttemptAt(Instant.parse("2026-12-29T19:00:00Z"));
        state.setRecords(List.of(new AcademicRecord(
                RecordSource.HISTORIA, "Álgebra", "ALG", "Examen", "7", "Aprobado", "18/12/2024", "detalle")));
        store.save(state);

        NotifierState loaded = store.load();
        assertTrue(loaded.isBaselineEstablished());
        assertEquals(2, loaded.getConsecutiveFailures());
        assertEquals(Instant.parse("2026-12-29T19:00:00Z"), loaded.getNextAttemptAt());
        assertEquals("Álgebra", loaded.getRecords().get(0).subjectName());
    }
}
