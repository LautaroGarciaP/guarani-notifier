package ar.guaraninotifier.guarani;

import ar.guaraninotifier.Fixtures;
import ar.guaraninotifier.model.AcademicSnapshot;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GuaraniClientTest {

    private HttpServer server;
    private URI baseUri;
    private boolean acceptLogin = true;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/acceso", exchange -> {
            if ("POST".equals(exchange.getRequestMethod())) {
                String body = acceptLogin
                        ? Fixtures.read("login-success-inicio.html")
                        : Fixtures.read("login-failed-unicen-arte.html");
                write(exchange, body);
                return;
            }
            String loginPage = Fixtures.read("login-unicen-arte.html")
                    .replace("https://guarani.unicen.edu.ar/autogestion/arte/acceso?auth=form",
                            baseUri + "/acceso?auth=form")
                    .replace("https:\\/\\/guarani.unicen.edu.ar\\/autogestion\\/arte\\/acceso?auth=form",
                            baseUri.toString().replace("/", "\\/") + "\\/acceso?auth=form");
            write(exchange, loginPage);
        });
        server.createContext("/historia_academica", exchange -> write(exchange, Fixtures.read("historia-por-materia.html")));
        server.createContext("/actuacion_provisoria", exchange -> write(exchange, Fixtures.read("actuacion-provisoria.html")));
        baseUri = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void logsInAndReadsHistoryPlusProvisional() {
        GuaraniClient client = new GuaraniClient(baseUri);
        AcademicSnapshot snapshot = client.fetchAcademicData("alumno", "clave", true);

        assertEquals(6, snapshot.records().size());
        assertTrue(snapshot.records().stream().anyMatch(record -> record.subjectName().contains("Análisis")));
        assertTrue(snapshot.records().stream().anyMatch(record -> record.subjectName().equals("Programación I")));
    }

    @Test
    void failedLoginRaisesWithoutLeakingPassword() {
        acceptLogin = false;
        GuaraniClient client = new GuaraniClient(baseUri);
        LoginFailedException error = assertThrows(
                LoginFailedException.class,
                () -> client.fetchAcademicData("alumno", "clave-secreta", false));
        assertTrue(error.getMessage().toLowerCase().contains("incorrecto"));
        assertTrue(!error.getMessage().contains("clave-secreta"));
    }

    private static void write(com.sun.net.httpserver.HttpExchange exchange, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.ISO_8859_1);
        exchange.getResponseHeaders().add("Content-Type", "text/html; charset=ISO-8859-1");
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }
}
