package ar.guaraninotifier.guarani;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;

/**
 * Guaraní 3 Autogestión no entrega el HTML armado: cada pagelet viaja dentro de
 * {@code kernel.renderer.on_arrival({...})} como JSON con el HTML en {@code content}.
 */
public final class PageletParser {

    private static final String MARKER = "kernel.renderer.on_arrival(";
    private static final String END = ");</script>";
    private static final ObjectMapper MAPPER = new ObjectMapper();

    public List<Pagelet> parse(String html) {
        List<Pagelet> pagelets = new ArrayList<>();
        if (html == null || html.isBlank()) {
            return pagelets;
        }
        int from = 0;
        while (true) {
            int start = html.indexOf(MARKER, from);
            if (start < 0) {
                break;
            }
            int jsonStart = start + MARKER.length();
            int jsonEnd = html.indexOf(END, jsonStart);
            if (jsonEnd < 0) {
                break;
            }
            String json = html.substring(jsonStart, jsonEnd);
            try {
                JsonNode node = MAPPER.readTree(json);
                String operation = text(node, "op");
                String id = node.path("info").path("id").asText("");
                String content = node.path("content").asText("");
                pagelets.add(new Pagelet(operation, id, content));
            } catch (Exception ignored) {
                // Un pagelet ilegible no debe frenar el resto de la página.
            }
            from = jsonEnd + END.length();
        }
        return pagelets;
    }

    public String combinedContent(List<Pagelet> pagelets) {
        StringBuilder combined = new StringBuilder();
        for (Pagelet pagelet : pagelets) {
            if (pagelet.content() != null && !pagelet.content().isBlank()) {
                combined.append(pagelet.content()).append('\n');
            }
        }
        return combined.toString();
    }

    public String contentById(List<Pagelet> pagelets, String id) {
        for (Pagelet pagelet : pagelets) {
            if (id.equals(pagelet.id())) {
                return pagelet.content();
            }
        }
        return "";
    }

    public boolean hasLoginForm(String html) {
        if (html != null && html.contains("guarani_form_login")) {
            return true;
        }
        return parse(html).stream().anyMatch(pagelet -> pagelet.content().contains("guarani_form_login"));
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? "" : value.asText("");
    }
}
