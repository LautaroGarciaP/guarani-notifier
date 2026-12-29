package ar.guaraninotifier.guarani;

import ar.guaraninotifier.model.AcademicSnapshot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;

/**
 * Cliente HTTP secuencial contra una instalación de Guaraní 3 Autogestión.
 * No usa pedidos en paralelo y se identifica con un User-Agent propio.
 */
public final class GuaraniClient {

    public static final String USER_AGENT =
            "GuaraniNotifier/1.0 (self-hosted student grade notifier; +https://github.com)";

    static final String HISTORY_QUERY =
            "checks=PromocionA,RegularidadA,RegularidadR,RegularidadU,EnCurso,"
                    + "ExamenA,ExamenR,ExamenU,EquivalenciaA,EquivalenciaR,AprobResA,CreditosA,"
                    + "&modo=materia&param_modo=&e_cu=A&e_ex=A&e_re=A";

    private static final Logger LOG = LoggerFactory.getLogger(GuaraniClient.class);
    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    private final URI baseUri;
    private final HttpClient httpClient;
    private final PageletParser pageletParser;
    private final LoginFormParser loginFormParser;
    private final AcademicHistoryParser historyParser;
    private final ProvisionalResultsParser provisionalParser;

    public GuaraniClient(URI baseUri) {
        this(baseUri, defaultHttpClient());
    }

    GuaraniClient(URI baseUri, HttpClient httpClient) {
        this.baseUri = normalizeBase(baseUri);
        this.httpClient = httpClient;
        this.pageletParser = new PageletParser();
        this.loginFormParser = new LoginFormParser(pageletParser);
        this.historyParser = new AcademicHistoryParser(pageletParser);
        this.provisionalParser = new ProvisionalResultsParser(pageletParser);
    }

    public AcademicSnapshot fetchAcademicData(String username, String password, boolean includeProvisional) {
        login(username, password);
        AcademicSnapshot history = fetchHistory();
        if (!includeProvisional) {
            return history;
        }
        try {
            AcademicSnapshot provisional = fetchProvisional();
            LOG.info("Actuación provisoria leída: {} filas", provisional.records().size());
            return history.merge(provisional);
        } catch (GuaraniException ex) {
            LOG.warn("No se pudo leer la actuación provisoria; se continúa solo con la historia académica.");
            return history;
        }
    }

    void login(String username, String password) {
        PageResponse access = get(resolve("acceso"));
        LoginForm form = loginFormParser.parse(access.body(), access.uri());
        if (form.captchaPresent()) {
            LOG.warn("La instalación muestra reCAPTCHA. El login automático puede fallar si la facultad lo exige.");
        }
        String body = "usuario=" + encode(username)
                + "&password=" + encode(password)
                + "&login=Ingresar";
        PageResponse landing = post(URI.create(form.actionUrl()), body);
        if (pageletParser.hasLoginForm(landing.body())) {
            String reason = loginFormParser.loginErrorMessage(landing.body());
            if (reason.isBlank()) {
                reason = "Guaraní volvió a mostrar el formulario de acceso.";
            }
            throw new LoginFailedException("No se pudo iniciar sesión en Guaraní. " + reason);
        }
        LOG.info("Sesión iniciada en Guaraní.");
    }

    AcademicSnapshot fetchHistory() {
        PageResponse filtered = get(resolve("historia_academica/?" + HISTORY_QUERY));
        ensureAuthenticated(filtered);
        AcademicSnapshot snapshot = historyParser.parse(filtered.body());
        if (snapshot.records().isEmpty() && !historyParser.looksLikeHistoryPage(filtered.body())) {
            PageResponse fallback = get(resolve("historia_academica"));
            ensureAuthenticated(fallback);
            snapshot = historyParser.parse(fallback.body());
            if (!historyParser.looksLikeHistoryPage(fallback.body()) && snapshot.records().isEmpty()) {
                throw new GuaraniException("La página de historia académica no tiene el formato esperado.");
            }
        }
        LOG.info("Historia académica leída: {} filas", snapshot.records().size());
        return snapshot;
    }

    AcademicSnapshot fetchProvisional() {
        PageResponse page = get(resolve("actuacion_provisoria"));
        ensureAuthenticated(page);
        if (!provisionalParser.looksLikeProvisionalPage(page.body())
                && provisionalParser.parse(page.body()).records().isEmpty()) {
            throw new GuaraniException("La página de actuación provisoria no está disponible.");
        }
        return provisionalParser.parse(page.body());
    }

    private void ensureAuthenticated(PageResponse page) {
        if (pageletParser.hasLoginForm(page.body())) {
            throw new LoginFailedException("La sesión de Guaraní no quedó autenticada.");
        }
    }

    private PageResponse get(URI uri) {
        HttpRequest request = baseRequest(uri).GET().build();
        return send(request);
    }

    private PageResponse post(URI uri, String formBody) {
        HttpRequest request = baseRequest(uri)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(formBody, StandardCharsets.UTF_8))
                .build();
        return send(request);
    }

    private HttpRequest.Builder baseRequest(URI uri) {
        return HttpRequest.newBuilder(uri)
                .timeout(TIMEOUT)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml")
                .header("Accept-Language", "es-AR,es;q=0.9");
    }

    private PageResponse send(HttpRequest request) {
        try {
            HttpResponse<byte[]> response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() >= 400) {
                throw new GuaraniException("Guaraní respondió HTTP " + response.statusCode() + ".");
            }
            Charset charset = charsetOf(response);
            String body = new String(response.body(), charset);
            return new PageResponse(response.uri(), body);
        } catch (IOException ex) {
            throw new GuaraniException("Error de red al consultar Guaraní.", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new GuaraniException("La consulta a Guaraní fue interrumpida.", ex);
        }
    }

    private static Charset charsetOf(HttpResponse<?> response) {
        String contentType = response.headers().firstValue("Content-Type").orElse("");
        String lower = contentType.toLowerCase(Locale.ROOT);
        if (lower.contains("iso-8859-1") || lower.contains("latin1")) {
            return StandardCharsets.ISO_8859_1;
        }
        if (lower.contains("utf-8")) {
            return StandardCharsets.UTF_8;
        }
        return StandardCharsets.ISO_8859_1;
    }

    private URI resolve(String path) {
        String base = baseUri.toString();
        if (!base.endsWith("/")) {
            base = base + "/";
        }
        return URI.create(base).resolve(path);
    }

    private static URI normalizeBase(URI baseUri) {
        String value = baseUri.toString().trim();
        if (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        return URI.create(value);
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static HttpClient defaultHttpClient() {
        CookieManager cookies = new CookieManager();
        cookies.setCookiePolicy(CookiePolicy.ACCEPT_ALL);
        return HttpClient.newBuilder()
                .cookieHandler(cookies)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(TIMEOUT)
                .build();
    }

    private record PageResponse(URI uri, String body) {
    }
}
