package ar.guaraninotifier.notify;

import ar.guaraninotifier.config.AppConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public final class ResendMailSender implements MailSender {

    private static final URI ENDPOINT = URI.create("https://api.resend.com/emails");

    private final AppConfig config;
    private final HttpClient httpClient;
    private final ObjectMapper mapper;

    public ResendMailSender(AppConfig config) {
        this(config, HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build());
    }

    ResendMailSender(AppConfig config, HttpClient httpClient) {
        this.config = config;
        this.httpClient = httpClient;
        this.mapper = new ObjectMapper();
    }

    @Override
    public void send(MailMessage message) {
        try {
            ObjectNode payload = mapper.createObjectNode();
            payload.put("from", message.from());
            ArrayNode recipients = payload.putArray("to");
            recipients.add(message.to());
            payload.put("subject", message.subject());
            payload.put("text", message.body());

            HttpRequest request = HttpRequest.newBuilder(ENDPOINT)
                    .timeout(Duration.ofSeconds(20))
                    .header("Authorization", "Bearer " + config.resendApiKey())
                    .header("Content-Type", "application/json")
                    .header("User-Agent", "GuaraniNotifier/1.0")
                    .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(payload)))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 300) {
                throw new MailException("Resend respondió HTTP " + response.statusCode() + ".");
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new MailException("El envío por Resend fue interrumpido.", ex);
        } catch (IOException ex) {
            throw new MailException("No se pudo enviar el mail por Resend.", ex);
        }
    }
}
