package ar.guaraninotifier.guarani;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.net.URI;
import java.util.List;

public final class LoginFormParser {

    private final PageletParser pageletParser;

    public LoginFormParser(PageletParser pageletParser) {
        this.pageletParser = pageletParser;
    }

    public LoginForm parse(String pageHtml, URI pageUri) {
        String formHtml = findFormHtml(pageHtml);
        Document document = Jsoup.parse(formHtml, pageUri.toString());
        Element form = document.selectFirst("form#guarani_form_login");
        if (form == null) {
            throw new GuaraniException("No se encontró el formulario de login de Guaraní.");
        }
        String action = form.absUrl("action");
        if (action.isBlank()) {
            action = form.attr("action");
        }
        if (action.isBlank()) {
            throw new GuaraniException("El formulario de login no tiene URL de destino.");
        }
        boolean captcha = formHtml.toLowerCase().contains("recaptcha")
                || pageHtml.toLowerCase().contains("recaptcha");
        return new LoginForm(stripDefaultHttpsPort(action), captcha);
    }

    public String loginErrorMessage(String pageHtml) {
        String formHtml = findFormHtml(pageHtml);
        Document document = Jsoup.parse(formHtml);
        Element error = document.selectFirst("#error_login");
        if (error == null) {
            return "";
        }
        return error.text().replaceAll("\\s+", " ").trim();
    }

    private String findFormHtml(String pageHtml) {
        List<Pagelet> pagelets = pageletParser.parse(pageHtml);
        String loginContent = pageletParser.contentById(pagelets, "login");
        if (loginContent.contains("guarani_form_login")) {
            return loginContent;
        }
        String combined = pageletParser.combinedContent(pagelets);
        if (combined.contains("guarani_form_login")) {
            return combined;
        }
        return pageHtml;
    }

    /**
     * Algunas instalaciones publican el action con {@code :443}. El cliente HTTP
     * compara mejor las URLs si se saca el puerto por defecto.
     */
    static String stripDefaultHttpsPort(String url) {
        return url.replace("https://", "HTTPS://")
                .replace(":443/", "/")
                .replace("HTTPS://", "https://");
    }
}
