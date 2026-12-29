package ar.guaraninotifier;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

public final class Fixtures {

    private Fixtures() {
    }

    public static String read(String name) {
        Charset charset = name.startsWith("login-") ? StandardCharsets.ISO_8859_1 : StandardCharsets.UTF_8;
        try (InputStream input = Fixtures.class.getResourceAsStream("/fixtures/" + name)) {
            if (input == null) {
                throw new IllegalArgumentException("No está el fixture " + name);
            }
            return new String(input.readAllBytes(), charset);
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
