package ar.guaraninotifier.guarani;

import ar.guaraninotifier.Fixtures;
import org.junit.jupiter.api.Test;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoginFormParserTest {

    private final LoginFormParser parser = new LoginFormParser(new PageletParser());

    @Test
    void readsActionFromUnicenArteLogin() {
        LoginForm form = parser.parse(
                Fixtures.read("login-unicen-arte.html"),
                URI.create("https://guarani.unicen.edu.ar/autogestion/arte/acceso"));

        assertEquals("https://guarani.unicen.edu.ar/autogestion/arte/acceso?auth=form", form.actionUrl());
        assertFalse(form.captchaPresent());
    }

    @Test
    void stripsDefaultHttpsPortAndDetectsCaptchaOnUnlp() {
        LoginForm form = parser.parse(
                Fixtures.read("login-unlp.html"),
                URI.create("https://autogestion.guarani.unlp.edu.ar/"));

        assertEquals("https://autogestion.guarani.unlp.edu.ar/acceso?auth=form", form.actionUrl());
        assertTrue(form.captchaPresent());
    }
}
