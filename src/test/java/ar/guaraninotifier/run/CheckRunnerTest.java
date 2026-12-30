package ar.guaraninotifier.run;

import ar.guaraninotifier.config.AppConfig;
import ar.guaraninotifier.model.AcademicRecord;
import ar.guaraninotifier.model.AcademicSnapshot;
import ar.guaraninotifier.model.NotifierState;
import ar.guaraninotifier.model.RecordSource;
import ar.guaraninotifier.notify.MailMessage;
import ar.guaraninotifier.notify.MailSender;
import ar.guaraninotifier.state.StateEncryptor;
import ar.guaraninotifier.state.StateStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CheckRunnerTest {

    @TempDir
    Path tempDir;

    @Test
    void firstRunSavesBaselineWithoutMail() {
        RecordingMailSender mail = new RecordingMailSender();
        AcademicRecord record = record("Álgebra", "7");
        CheckRunner runner = runner(() -> new AcademicSnapshot(List.of(record)), mail, Instant.parse("2026-12-29T15:00:00Z"));

        assertEquals(RunOutcome.BASELINE_SAVED, runner.runOnce());
        assertTrue(mail.messages.isEmpty());

        NotifierState state = stateStore().load();
        assertTrue(state.isBaselineEstablished());
        assertEquals(1, state.getRecords().size());
    }

    @Test
    void plaintextLegacyStateRebuildsBaselineWithoutMail() throws Exception {
        Path path = tempDir.resolve("state.json");
        Files.writeString(path, """
                {"baselineEstablished":true,"records":[{"source":"HISTORIA","subjectName":"Álgebra","subjectCode":"X","kind":"Examen","grade":"7","result":"Aprobado","date":"18/12/2024","detail":"Álgebra"}]}
                """);

        RecordingMailSender mail = new RecordingMailSender();
        AcademicRecord current = record("Álgebra", "7");
        CheckRunner runner = runner(() -> new AcademicSnapshot(List.of(current)), mail, Instant.parse("2026-12-29T15:00:00Z"));

        assertEquals(RunOutcome.BASELINE_SAVED, runner.runOnce());
        assertTrue(mail.messages.isEmpty());
        assertTrue(stateStore().load().isBaselineEstablished());
    }

    @Test
    void secondRunNotifiesNewGrade() {
        RecordingMailSender mail = new RecordingMailSender();
        AcademicRecord first = record("Álgebra", "7");
        AcademicRecord second = record("Física I", "8");
        AtomicInteger calls = new AtomicInteger();
        CheckRunner runner = runner(() -> {
            if (calls.getAndIncrement() == 0) {
                return new AcademicSnapshot(List.of(first));
            }
            return new AcademicSnapshot(List.of(first, second));
        }, mail, Instant.parse("2026-12-29T15:00:00Z"));

        assertEquals(RunOutcome.BASELINE_SAVED, runner.runOnce());
        assertEquals(RunOutcome.NOTIFIED, runner.runOnce());
        assertEquals(1, mail.messages.size());
        assertTrue(mail.messages.get(0).body().contains("Física I"));
    }

    @Test
    void provisionalThenHistoryWithSameGradeDoesNotSendSecondMail() {
        RecordingMailSender mail = new RecordingMailSender();
        AcademicRecord provisional = provisional("Álgebra", "7");
        AcademicRecord history = history("Álgebra", "7");
        AtomicInteger calls = new AtomicInteger();
        CheckRunner runner = runner(() -> {
            int call = calls.getAndIncrement();
            if (call == 0) {
                return AcademicSnapshot.empty();
            }
            if (call == 1) {
                return new AcademicSnapshot(List.of(provisional));
            }
            return new AcademicSnapshot(List.of(history));
        }, mail, Instant.parse("2026-12-29T15:00:00Z"));

        assertEquals(RunOutcome.BASELINE_SAVED, runner.runOnce());
        assertEquals(RunOutcome.NOTIFIED, runner.runOnce());
        assertEquals(1, mail.messages.size());
        assertEquals(RunOutcome.NO_CHANGES, runner.runOnce());
        assertEquals(1, mail.messages.size());
    }

    @Test
    void rememberedProvisionalSurvivesDisappearanceBeforeHistoryAppears() {
        RecordingMailSender mail = new RecordingMailSender();
        AcademicRecord provisional = provisional("Álgebra", "7");
        AcademicRecord history = history("Álgebra", "7");
        AtomicInteger calls = new AtomicInteger();
        CheckRunner runner = runner(() -> {
            int call = calls.getAndIncrement();
            if (call == 0) {
                return AcademicSnapshot.empty();
            }
            if (call == 1) {
                return new AcademicSnapshot(List.of(provisional));
            }
            if (call == 2) {
                return AcademicSnapshot.empty();
            }
            return new AcademicSnapshot(List.of(history));
        }, mail, Instant.parse("2026-12-29T15:00:00Z"));

        assertEquals(RunOutcome.BASELINE_SAVED, runner.runOnce());
        assertEquals(RunOutcome.NOTIFIED, runner.runOnce());
        assertEquals(RunOutcome.NO_CHANGES, runner.runOnce());
        assertEquals(RunOutcome.NO_CHANGES, runner.runOnce());
        assertEquals(1, mail.messages.size());
    }

    @Test
    void legacyStateWithoutSeenProvisionalsDoesNotRenotifyKnownHistory() throws Exception {
        AcademicRecord history = history("Álgebra", "7");
        writeLegacyState("""
                {
                  "baselineEstablished": true,
                  "records": [
                    {
                      "source": "HISTORIA",
                      "subjectName": "Álgebra",
                      "subjectCode": "X",
                      "kind": "Examen",
                      "grade": "7",
                      "result": "Aprobado",
                      "date": "18/12/2024",
                      "detail": "Álgebra"
                    }
                  ]
                }
                """);

        RecordingMailSender mail = new RecordingMailSender();
        CheckRunner runner = runner(() -> new AcademicSnapshot(List.of(history)), mail, Instant.parse("2026-12-29T15:00:00Z"));

        assertEquals(RunOutcome.NO_CHANGES, runner.runOnce());
        assertTrue(mail.messages.isEmpty());
    }

    @Test
    void legacyProvisionalStateStillSuppressesSameHistoryGrade() throws Exception {
        writeLegacyState("""
                {
                  "baselineEstablished": true,
                  "records": [
                    {
                      "source": "PROVISORIA",
                      "subjectName": "Álgebra",
                      "subjectCode": "",
                      "kind": "exa",
                      "grade": "7",
                      "result": "Aprobado",
                      "date": "10/12/2024",
                      "detail": "Álgebra"
                    }
                  ]
                }
                """);

        RecordingMailSender mail = new RecordingMailSender();
        AcademicRecord history = history("Álgebra", "7");
        CheckRunner runner = runner(() -> new AcademicSnapshot(List.of(history)), mail, Instant.parse("2026-12-29T15:00:00Z"));

        assertEquals(RunOutcome.NO_CHANGES, runner.runOnce());
        assertTrue(mail.messages.isEmpty());
    }

    @Test
    void failedFetchRecordsBackoffAndSkipsNextRun() {
        RecordingMailSender mail = new RecordingMailSender();
        Instant now = Instant.parse("2026-12-29T15:00:00Z");
        CheckRunner failing = runner(() -> {
            throw new RuntimeException("login failed");
        }, mail, now);

        assertEquals(RunOutcome.FAILED, failing.runOnce());

        CheckRunner skipped = runner(() -> new AcademicSnapshot(List.of()), mail, now.plusSeconds(60));
        assertEquals(RunOutcome.SKIPPED_BACKOFF, skipped.runOnce());
        assertTrue(mail.messages.isEmpty());
    }

    private CheckRunner runner(AcademicDataSource source, MailSender mail, Instant now) {
        AppConfig config = AppConfig.fromMap(baseEnv());
        return new CheckRunner(
                config,
                source,
                stateStore(),
                mail,
                Clock.fixed(now, ZoneOffset.UTC)
        );
    }

    private StateStore stateStore() {
        return new StateStore(tempDir.resolve("state.json"), StateEncryptor.fromGuaraniCredentials("user", "pass"));
    }

    private void writeLegacyState(String json) throws Exception {
        StateEncryptor encryptor = StateEncryptor.fromGuaraniCredentials("user", "pass");
        Files.write(tempDir.resolve("state.json"), encryptor.encrypt(json.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    }

    private Map<String, String> baseEnv() {
        Map<String, String> env = new HashMap<>();
        env.put("GUARANI_BASE_URL", "https://example.edu/autogestion");
        env.put("GUARANI_USER", "user");
        env.put("GUARANI_PASSWORD", "pass");
        env.put("MAIL_TO", "alumno@example.com");
        env.put("MAIL_FROM", "avisos@example.com");
        env.put("MAIL_PROVIDER", "smtp");
        env.put("SMTP_USERNAME", "avisos@example.com");
        env.put("SMTP_PASSWORD", "secret");
        env.put("STATE_PATH", tempDir.resolve("state.json").toString());
        return env;
    }

    private static AcademicRecord record(String subject, String grade) {
        return history(subject, grade);
    }

    private static AcademicRecord history(String subject, String grade) {
        return new AcademicRecord(RecordSource.HISTORIA, subject, "X", "Examen", grade, "Aprobado", "18/12/2024", subject);
    }

    private static AcademicRecord provisional(String subject, String grade) {
        return new AcademicRecord(RecordSource.PROVISORIA, subject, "", "exa", grade, "Aprobado", "10/12/2024", subject);
    }

    private static final class RecordingMailSender implements MailSender {
        private final List<MailMessage> messages = new ArrayList<>();

        @Override
        public void send(MailMessage message) {
            messages.add(message);
        }
    }
}
