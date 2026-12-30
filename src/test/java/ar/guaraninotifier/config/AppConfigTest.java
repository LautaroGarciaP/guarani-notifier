package ar.guaraninotifier.config;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AppConfigTest {

    @Test
    void readsSmtpDefaults() {
        AppConfig config = AppConfig.fromMap(base());
        assertEquals(MailProvider.SMTP, config.mailProvider());
        assertEquals("smtp.gmail.com", config.smtpHost());
        assertEquals(587, config.smtpPort());
        assertEquals("", config.stateEncryptionKey());
        assertEquals(20, config.loopIntervalMinutes());
    }

    @Test
    void readsOptionalStateEncryptionKey() {
        Map<String, String> env = base();
        env.put("STATE_ENCRYPTION_KEY", "clave-dedicada");
        AppConfig config = AppConfig.fromMap(env);
        assertEquals("clave-dedicada", config.stateEncryptionKey());
    }

    @Test
    void mailOnlyConfigDoesNotRequireGuaraniCredentials() {
        Map<String, String> env = new HashMap<>();
        env.put("MAIL_TO", "alumno@example.com");
        env.put("SMTP_USERNAME", "alumno@gmail.com");
        env.put("SMTP_PASSWORD", "app-password");

        AppConfig config = AppConfig.fromMailMap(env);
        assertEquals("alumno@example.com", config.mailTo());
        assertEquals(MailProvider.SMTP, config.mailProvider());
    }

    @Test
    void resendRequiresApiKey() {
        Map<String, String> env = base();
        env.put("MAIL_PROVIDER", "resend");
        env.remove("SMTP_USERNAME");
        env.remove("SMTP_PASSWORD");
        assertThrows(IllegalArgumentException.class, () -> AppConfig.fromMap(env));
    }

    private static Map<String, String> base() {
        Map<String, String> env = new HashMap<>();
        env.put("GUARANI_BASE_URL", "https://guarani.unicen.edu.ar/autogestion/exactas");
        env.put("GUARANI_USER", "user");
        env.put("GUARANI_PASSWORD", "pass");
        env.put("MAIL_TO", "alumno@example.com");
        env.put("SMTP_USERNAME", "alumno@gmail.com");
        env.put("SMTP_PASSWORD", "app-password");
        return env;
    }
}
