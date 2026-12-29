package ar.guaraninotifier.notify;

import ar.guaraninotifier.config.AppConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TestMailSenderTest {

    @TempDir
    Path tempDir;

    @Test
    void sendsTestMailWithoutWritingState() throws Exception {
        Path statePath = tempDir.resolve("state.json");
        Map<String, String> env = new HashMap<>();
        env.put("MAIL_TO", "alumno@example.com");
        env.put("MAIL_FROM", "avisos@example.com");
        env.put("MAIL_PROVIDER", "smtp");
        env.put("SMTP_USERNAME", "avisos@example.com");
        env.put("SMTP_PASSWORD", "secret");
        env.put("STATE_PATH", statePath.toString());

        RecordingMailSender mail = new RecordingMailSender();
        new TestMailSender(AppConfig.fromMailMap(env), mail).send();

        assertEquals(1, mail.messages.size());
        assertEquals("alumno@example.com", mail.messages.get(0).to());
        assertTrue(mail.messages.get(0).subject().contains("prueba"));
        assertFalse(Files.exists(statePath));
    }

    private static final class RecordingMailSender implements MailSender {
        private final List<MailMessage> messages = new ArrayList<>();

        @Override
        public void send(MailMessage message) {
            messages.add(message);
        }
    }
}
