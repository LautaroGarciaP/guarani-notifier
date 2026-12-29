package ar.guaraninotifier.notify;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TestMailComposerTest {

    @Test
    void buildsShortMessageWithoutAcademicData() {
        MailMessage message = new TestMailComposer().compose("from@example.com", "to@example.com");

        assertEquals("from@example.com", message.from());
        assertEquals("to@example.com", message.to());
        assertTrue(message.subject().contains("prueba"));
        assertTrue(message.body().contains("configuración de correo"));
        assertFalse(message.body().contains("nota"));
    }
}
