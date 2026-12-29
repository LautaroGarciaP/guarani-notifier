package ar.guaraninotifier.schedule;

import ar.guaraninotifier.config.AppConfig;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CheckWindowTest {

    @Test
    void disabledWindowIsAlwaysOpen() {
        CheckWindow window = new CheckWindow(config(false));
        Clock sundayNight = Clock.fixed(Instant.parse("2026-12-27T03:00:00Z"), ZoneOffset.UTC);
        assertTrue(window.isOpen(sundayNight));
    }

    @Test
    void weekdayMorningInBuenosAiresIsOpen() {
        CheckWindow window = new CheckWindow(config(true));
        // 2026-12-29 is Tuesday. 12:00 UTC = 09:00 in Buenos Aires.
        Clock clock = Clock.fixed(Instant.parse("2026-12-29T12:00:00Z"), ZoneOffset.UTC);
        assertTrue(window.isOpen(clock));
    }

    @Test
    void weekendIsClosedWhenWindowEnabled() {
        CheckWindow window = new CheckWindow(config(true));
        Clock sunday = Clock.fixed(Instant.parse("2026-12-27T15:00:00Z"), ZoneOffset.UTC);
        assertFalse(window.isOpen(sunday));
    }

    private static AppConfig config(boolean enabled) {
        Map<String, String> env = new HashMap<>();
        env.put("GUARANI_BASE_URL", "https://example.edu/autogestion");
        env.put("GUARANI_USER", "user");
        env.put("GUARANI_PASSWORD", "pass");
        env.put("MAIL_TO", "alumno@example.com");
        env.put("MAIL_FROM", "alumno@example.com");
        env.put("MAIL_PROVIDER", "smtp");
        env.put("SMTP_USERNAME", "alumno@example.com");
        env.put("SMTP_PASSWORD", "app-password");
        env.put("CHECK_WINDOW_ENABLED", String.valueOf(enabled));
        env.put("CHECK_WINDOW_DAYS", "MON,TUE,WED,THU,FRI");
        env.put("CHECK_WINDOW_START", "08:00");
        env.put("CHECK_WINDOW_END", "22:00");
        env.put("CHECK_WINDOW_ZONE", "America/Argentina/Buenos_Aires");
        return AppConfig.fromMap(env);
    }
}
