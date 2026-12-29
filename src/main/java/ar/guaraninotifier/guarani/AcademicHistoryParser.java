package ar.guaraninotifier.guarani;

import ar.guaraninotifier.model.AcademicRecord;
import ar.guaraninotifier.model.AcademicSnapshot;
import ar.guaraninotifier.model.RecordSource;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parsea el pagelet {@code info_historia}. El HTML real usa {@code div.catedras},
 * {@code h3.titulo-corte} y filas {@code div.catedra} / {@code .catedra_nombre}.
 * Algunas instalaciones mezclan comillas simples y atributos en mayúscula.
 */
public final class AcademicHistoryParser {

    private static final Pattern SUBJECT_WITH_CODE = Pattern.compile("^(.*)\\(([^)]+)\\)\\s*$");
    private static final Pattern DATE = Pattern.compile("\\d{2}/\\d{2}/\\d{4}");
    private static final Pattern GRADE = Pattern.compile("^(\\d+(?:[.,]\\d+)?)\\b");
    private static final List<String> KINDS = List.of(
            "Promoción", "Promocion", "Regularidad", "Examen", "En curso",
            "Equivalencia Total", "Equivalencia Parcial", "Equivalencia Regularidad",
            "Equivalencia", "Aprob. por Resolución", "Aprobacion por Resolucion",
            "Créditos", "Creditos"
    );

    private final PageletParser pageletParser;

    public AcademicHistoryParser(PageletParser pageletParser) {
        this.pageletParser = pageletParser;
    }

    public AcademicSnapshot parse(String pageHtml) {
        List<Pagelet> pagelets = pageletParser.parse(pageHtml);
        String content = pageletParser.contentById(pagelets, "info_historia");
        if (content.isBlank()) {
            content = pageletParser.combinedContent(pagelets);
        }
        if (content.isBlank()) {
            content = pageHtml;
        }
        Document document = Jsoup.parse(content);
        Elements groups = document.select("div.catedras");
        List<AcademicRecord> records = new ArrayList<>();
        if (!groups.isEmpty()) {
            for (Element group : groups) {
                records.addAll(parseGroup(group));
            }
        } else {
            records.addAll(parseLooseRows(document));
        }
        return new AcademicSnapshot(records);
    }

    public boolean looksLikeHistoryPage(String pageHtml) {
        List<Pagelet> pagelets = pageletParser.parse(pageHtml);
        if (pagelets.stream().anyMatch(pagelet -> "info_historia".equals(pagelet.id())
                || "historia_academica".equals(pagelet.operation()))) {
            return true;
        }
        String combined = pageletParser.combinedContent(pagelets) + pageHtml;
        return combined.contains("catedras") || combined.contains("Historia Académica")
                || combined.contains("Historia Academica");
    }

    private List<AcademicRecord> parseGroup(Element group) {
        SubjectTitle title = parseSubjectTitle(group.selectFirst("h3.titulo-corte"));
        List<AcademicRecord> records = new ArrayList<>();
        Elements rows = group.select("div.catedra");
        if (rows.isEmpty()) {
            rows = group.select(".catedra_nombre");
        }
        for (Element row : rows) {
            AcademicRecord record = parseRow(title, row);
            if (record != null) {
                records.add(record);
            }
        }
        return records;
    }

    private List<AcademicRecord> parseLooseRows(Document document) {
        List<AcademicRecord> records = new ArrayList<>();
        for (Element row : document.select("div.catedra, .catedra_nombre")) {
            AcademicRecord record = parseRow(new SubjectTitle("", ""), row);
            if (record != null) {
                records.add(record);
            }
        }
        return records;
    }

    private AcademicRecord parseRow(SubjectTitle title, Element row) {
        Element nameNode = row.hasClass("catedra_nombre") ? row : row.selectFirst(".catedra_nombre");
        String text = nameNode == null ? row.text() : nameNode.text();
        text = text.replace('\u00a0', ' ').replaceAll("\\s+", " ").trim();
        if (text.isBlank()) {
            return null;
        }
        String kind = detectKind(row, text);
        String withoutDetail = text.replaceAll("(?i)\\s*-\\s*Detalle\\s*$", "").trim();
        String date = lastDate(withoutDetail);
        String grade = extractGrade(withoutDetail);
        String result = extractResult(withoutDetail, kind);
        return new AcademicRecord(
                RecordSource.HISTORIA,
                title.name(),
                title.code(),
                kind,
                grade,
                result,
                date,
                withoutDetail
        );
    }

    private String detectKind(Element row, String text) {
        for (String attribute : List.of("promocion", "examen", "regularidad", "encurso", "equivalencia", "aprobres")) {
            if (row.hasAttr(attribute) || (row.parent() != null && row.parent().hasAttr(attribute))) {
                return capitalize(attribute);
            }
        }
        String lower = text.toLowerCase(Locale.ROOT);
        for (String kind : KINDS) {
            if (lower.startsWith(kind.toLowerCase(Locale.ROOT))) {
                return kind;
            }
        }
        int dash = text.indexOf(" - ");
        return dash > 0 ? text.substring(0, dash).trim() : "";
    }

    private static String extractGrade(String text) {
        String payload = payloadAfterKind(text);
        Matcher matcher = GRADE.matcher(payload);
        if (matcher.find()) {
            return matcher.group(1).replace(',', '.');
        }
        return "";
    }

    private static String extractResult(String text, String kind) {
        String payload = payloadAfterKind(text);
        payload = DATE.matcher(payload).replaceAll(" ").replaceAll("\\s+", " ").trim();
        payload = payload.replaceAll("(?i)\\s*-\\s*Libro\\s+\\S+", "");
        payload = payload.replaceAll("(?i)\\s*-\\s*Folio\\s+\\S+", "");
        payload = payload.replaceAll("\\(\\s*Vencida\\s*\\)", "").trim();
        if (payload.isBlank()) {
            return kind;
        }
        String[] tokens = payload.split(" ");
        if (tokens.length == 0) {
            return "";
        }
        // "10 (Diez) Promocionado" -> Promocionado; "Aprobada (Aprobada) Aprobado" -> Aprobado
        for (int i = tokens.length - 1; i >= 0; i--) {
            String token = tokens[i].replaceAll("[()]", "");
            if (token.matches("(?i)promocionado|aprobado|desaprobado|reprobado|ausente|regular|libre")) {
                return token;
            }
        }
        if (payload.toLowerCase(Locale.ROOT).contains("inicio de dictado")) {
            return "Inicio de dictado";
        }
        return tokens[tokens.length - 1];
    }

    private static String payloadAfterKind(String text) {
        int dash = text.indexOf(" - ");
        return dash >= 0 ? text.substring(dash + 3).trim() : text;
    }

    private static String lastDate(String text) {
        Matcher matcher = DATE.matcher(text);
        String last = "";
        while (matcher.find()) {
            last = matcher.group();
        }
        return last;
    }

    private static SubjectTitle parseSubjectTitle(Element heading) {
        if (heading == null) {
            return new SubjectTitle("", "");
        }
        String text = heading.text().replace('\u00a0', ' ').replaceAll("\\s+", " ").trim();
        Matcher matcher = SUBJECT_WITH_CODE.matcher(text);
        if (matcher.matches()) {
            return new SubjectTitle(matcher.group(1).trim(), matcher.group(2).trim());
        }
        return new SubjectTitle(text, "");
    }

    private static String capitalize(String value) {
        if (value.equals("encurso")) {
            return "En curso";
        }
        if (value.equals("aprobres")) {
            return "Aprob. por Resolución";
        }
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }

    private record SubjectTitle(String name, String code) {
    }
}
