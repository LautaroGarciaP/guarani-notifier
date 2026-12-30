package ar.guaraninotifier.state;

import ar.guaraninotifier.model.AcademicRecord;
import ar.guaraninotifier.model.NotifierState;
import ar.guaraninotifier.model.RecordSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StateStoreTest {

    @TempDir
    Path tempDir;

    @Test
    void roundTripKeepsBaselineAndBackoff() throws Exception {
        Path path = tempDir.resolve("nested/state.json");
        StateStore store = store(path, "user", "pass");

        NotifierState state = sampleState();
        store.save(state);

        byte[] onDisk = Files.readAllBytes(path);
        String asText = new String(onDisk, StandardCharsets.UTF_8);
        assertTrue(StateEncryptor.fromGuaraniCredentials("user", "pass").looksEncrypted(onDisk));
        assertFalse(asText.contains("Álgebra"));
        assertFalse(asText.contains("baselineEstablished"));

        NotifierState loaded = store.load();
        assertTrue(loaded.isBaselineEstablished());
        assertEquals(2, loaded.getConsecutiveFailures());
        assertEquals(Instant.parse("2026-12-29T19:00:00Z"), loaded.getNextAttemptAt());
        assertEquals("Álgebra", loaded.getRecords().get(0).subjectName());
    }

    @Test
    void wrongKeyDiscardsStateAndStartsClean() throws Exception {
        Path path = tempDir.resolve("state.json");
        store(path, "user", "pass").save(sampleState());

        NotifierState loaded = store(path, "user", "otra-clave").load();
        assertFalse(loaded.isBaselineEstablished());
        assertTrue(loaded.getRecords().isEmpty());
        assertFalse(Files.exists(path));
    }

    @Test
    void tamperedFileIsRejected() throws Exception {
        Path path = tempDir.resolve("state.json");
        store(path, "user", "pass").save(sampleState());

        byte[] blob = Files.readAllBytes(path);
        blob[blob.length - 1] ^= 0x01;
        Files.write(path, blob);

        NotifierState loaded = store(path, "user", "pass").load();
        assertFalse(loaded.isBaselineEstablished());
        assertTrue(loaded.getRecords().isEmpty());
        assertFalse(Files.exists(path));
    }

    @Test
    void plaintextLegacyStateIsDiscarded() throws Exception {
        Path path = tempDir.resolve("state.json");
        Files.writeString(path, """
                {
                  "baselineEstablished": true,
                  "consecutiveFailures": 0,
                  "records": [
                    {
                      "source": "HISTORIA",
                      "subjectName": "Álgebra",
                      "subjectCode": "ALG",
                      "kind": "Examen",
                      "grade": "7",
                      "result": "Aprobado",
                      "date": "18/12/2024",
                      "detail": "detalle"
                    }
                  ]
                }
                """);

        NotifierState loaded = store(path, "user", "pass").load();
        assertFalse(loaded.isBaselineEstablished());
        assertTrue(loaded.getRecords().isEmpty());
        assertFalse(Files.exists(path));
    }

    @Test
    void loadsLegacyEncryptedStateWithoutSeenProvisionals() throws Exception {
        Path path = tempDir.resolve("state.json");
        StateEncryptor encryptor = StateEncryptor.fromGuaraniCredentials("user", "pass");
        byte[] plaintext = """
                {
                  "baselineEstablished": true,
                  "consecutiveFailures": 0,
                  "records": [
                    {
                      "source": "PROVISORIA",
                      "subjectName": "Álgebra",
                      "subjectCode": "",
                      "kind": "exa",
                      "grade": "7",
                      "result": "Aprobado",
                      "date": "10/12/2024",
                      "detail": "detalle"
                    }
                  ]
                }
                """.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        Files.write(path, encryptor.encrypt(plaintext));

        NotifierState loaded = new StateStore(path, encryptor).load();
        assertTrue(loaded.isBaselineEstablished());
        assertEquals(1, loaded.getRecords().size());
        assertEquals("Álgebra", loaded.getRecords().get(0).subjectName());
        assertTrue(loaded.getSeenProvisionals().isEmpty());
    }

    @Test
    void dedicatedKeyTakesPriorityOverGuaraniPassword() throws Exception {
        Path path = tempDir.resolve("state.json");
        StateEncryptor dedicated = StateEncryptor.fromSecret("clave-dedicada");
        new StateStore(path, dedicated).save(sampleState());

        NotifierState loaded = new StateStore(path, dedicated).load();
        assertTrue(loaded.isBaselineEstablished());
        assertEquals("Álgebra", loaded.getRecords().get(0).subjectName());

        NotifierState withPassword = store(path, "user", "pass").load();
        assertFalse(withPassword.isBaselineEstablished());
    }

    private static StateStore store(Path path, String user, String password) {
        return new StateStore(path, StateEncryptor.fromGuaraniCredentials(user, password));
    }

    private static NotifierState sampleState() {
        NotifierState state = new NotifierState();
        state.setBaselineEstablished(true);
        state.setConsecutiveFailures(2);
        state.setNextAttemptAt(Instant.parse("2026-12-29T19:00:00Z"));
        state.setRecords(List.of(new AcademicRecord(
                RecordSource.HISTORIA, "Álgebra", "ALG", "Examen", "7", "Aprobado", "18/12/2024", "detalle")));
        return state;
    }
}
