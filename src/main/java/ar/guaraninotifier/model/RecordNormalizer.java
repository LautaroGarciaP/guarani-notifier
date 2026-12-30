package ar.guaraninotifier.model;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.Locale;

/**
 * Normaliza textos de Guaraní para comparar filas de historia y de actuación
 * provisoria, donde la misma nota puede venir con otro formato.
 */
final class RecordNormalizer {

    private RecordNormalizer() {
    }

    static String subject(String value) {
        return fold(value);
    }

    static String code(String value) {
        return fold(value);
    }

    static String result(String value) {
        return fold(value);
    }

    static String date(String value) {
        return value == null ? "" : value.trim();
    }

    static String grade(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        String compact = value.trim().replace(',', '.');
        try {
            return new BigDecimal(compact).stripTrailingZeros().toPlainString();
        } catch (NumberFormatException ex) {
            return fold(value);
        }
    }

    static boolean sameGradeAndResult(AcademicRecord left, AcademicRecord right) {
        return grade(left.grade()).equals(grade(right.grade()))
                && result(left.result()).equals(result(right.result()));
    }

    private static String fold(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        String decomposed = Normalizer.normalize(value.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
        return decomposed.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }
}
