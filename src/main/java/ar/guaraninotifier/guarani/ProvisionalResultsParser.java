package ar.guaraninotifier.guarani;

import ar.guaraninotifier.model.AcademicRecord;
import ar.guaraninotifier.model.AcademicSnapshot;
import ar.guaraninotifier.model.RecordSource;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Actuación provisoria: notas cargadas en actas todavía no cerradas.
 * Pagelets habituales: {@code cursa}, {@code promo} y {@code exa}.
 */
public final class ProvisionalResultsParser {

    private final PageletParser pageletParser;

    public ProvisionalResultsParser(PageletParser pageletParser) {
        this.pageletParser = pageletParser;
    }

    public AcademicSnapshot parse(String pageHtml) {
        List<Pagelet> pagelets = pageletParser.parse(pageHtml);
        List<AcademicRecord> records = new ArrayList<>();
        if (pagelets.isEmpty()) {
            records.addAll(parseTables(pageHtml, "provisoria"));
        } else {
            for (Pagelet pagelet : pagelets) {
                if (pagelet.content() == null || pagelet.content().isBlank()) {
                    continue;
                }
                String kind = pagelet.id().isBlank() ? pagelet.operation() : pagelet.id();
                records.addAll(parseTables(pagelet.content(), kind));
            }
        }
        return new AcademicSnapshot(records);
    }

    public boolean looksLikeProvisionalPage(String pageHtml) {
        List<Pagelet> pagelets = pageletParser.parse(pageHtml);
        if (pagelets.stream().anyMatch(pagelet -> "actuacion_provisoria".equals(pagelet.operation())
                || List.of("cursa", "promo", "exa").contains(pagelet.id()))) {
            return true;
        }
        String combined = (pageletParser.combinedContent(pagelets) + pageHtml).toLowerCase(Locale.ROOT);
        return combined.contains("actuaci") && combined.contains("provisoria");
    }

    private List<AcademicRecord> parseTables(String html, String kind) {
        Document document = Jsoup.parse(html);
        List<AcademicRecord> records = new ArrayList<>();
        for (Element table : document.select("table")) {
            List<String> headers = headersOf(table);
            if (headers.isEmpty()) {
                continue;
            }
            for (Element row : table.select("tr")) {
                Elements cells = row.select("td");
                if (cells.size() < 4) {
                    continue;
                }
                Map<String, String> values = new LinkedHashMap<>();
                for (int i = 0; i < Math.min(headers.size(), cells.size()); i++) {
                    values.put(headers.get(i), cells.get(i).text().trim());
                }
                String activity = first(values, "actividad", "materia");
                if (activity.isBlank()) {
                    continue;
                }
                String grade = first(values, "nota");
                String result = first(values, "resultado");
                String date = first(values, "fecha", "fecha_de_regularidad");
                String detail = String.join(" | ", values.values());
                records.add(new AcademicRecord(
                        RecordSource.PROVISORIA,
                        activity,
                        "",
                        kind,
                        grade,
                        result,
                        date,
                        detail
                ));
            }
        }
        return records;
    }

    private static List<String> headersOf(Element table) {
        List<String> headers = new ArrayList<>();
        Element headerRow = table.selectFirst("tr");
        if (headerRow == null) {
            return headers;
        }
        Elements cells = headerRow.select("th");
        if (cells.isEmpty()) {
            cells = headerRow.select("td");
        }
        for (Element cell : cells) {
            headers.add(normalize(cell.text()));
        }
        boolean looksLikeHeader = headers.stream().anyMatch(header ->
                header.contains("actividad") || header.contains("nota") || header.contains("resultado"));
        return looksLikeHeader ? headers : List.of();
    }

    private static String first(Map<String, String> values, String... keys) {
        for (String key : keys) {
            for (Map.Entry<String, String> entry : values.entrySet()) {
                if (entry.getKey().contains(key) && !entry.getValue().isBlank()) {
                    return entry.getValue();
                }
            }
        }
        return "";
    }

    private static String normalize(String text) {
        String decomposed = Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
        return decomposed.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
    }
}
