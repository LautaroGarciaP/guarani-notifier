package ar.guaraninotifier.model;

import java.util.Objects;

/**
 * Una fila de la historia académica o de la actuación provisoria.
 * La identidad no incluye nota ni resultado: si esos campos cambian, es una actualización.
 */
public record AcademicRecord(
        RecordSource source,
        String subjectName,
        String subjectCode,
        String kind,
        String grade,
        String result,
        String date,
        String detail
) {
    public AcademicRecord {
        source = Objects.requireNonNull(source, "source");
        subjectName = blankToEmpty(subjectName);
        subjectCode = blankToEmpty(subjectCode);
        kind = blankToEmpty(kind);
        grade = blankToEmpty(grade);
        result = blankToEmpty(result);
        date = blankToEmpty(date);
        detail = blankToEmpty(detail);
    }

    public String identity() {
        return String.join("|",
                source.name(),
                subjectCode,
                subjectName,
                kind,
                date,
                identityFallback());
    }

    public String contentFingerprint() {
        return String.join("|", grade, result, detail);
    }

    public boolean hasGradeOrResult() {
        return !grade.isBlank() || !result.isBlank();
    }

    private String identityFallback() {
        if (!date.isBlank()) {
            return "";
        }
        return detail;
    }

    private static String blankToEmpty(String value) {
        return value == null ? "" : value.trim();
    }
}
