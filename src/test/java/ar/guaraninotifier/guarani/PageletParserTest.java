package ar.guaraninotifier.guarani;

import ar.guaraninotifier.Fixtures;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PageletParserTest {

    private final PageletParser parser = new PageletParser();

    @Test
    void extractsLoginFormFromRealUnicenPagelets() {
        String html = Fixtures.read("login-unicen-arte.html");
        List<Pagelet> pagelets = parser.parse(html);

        assertEquals(2, pagelets.size());
        assertTrue(parser.hasLoginForm(html));
        assertTrue(parser.contentById(pagelets, "login").contains("guarani_form_login"));
        assertTrue(parser.contentById(pagelets, "login").contains("acceso?auth=form"));
    }

    @Test
    void detectsFailedLoginErrorOnRealUnicenResponse() {
        String html = Fixtures.read("login-failed-unicen-arte.html");
        LoginFormParser loginFormParser = new LoginFormParser(parser);

        assertTrue(parser.hasLoginForm(html));
        assertTrue(loginFormParser.loginErrorMessage(html).toLowerCase().contains("incorrecto"));
    }
}
