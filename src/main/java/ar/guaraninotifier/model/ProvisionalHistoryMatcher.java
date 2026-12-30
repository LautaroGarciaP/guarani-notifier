package ar.guaraninotifier.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Relaciona una fila nueva de historia académica con una nota que ya se vio
 * en actuación provisoria. El código manda si está en ambos lados; si no,
 * se compara el nombre normalizado. Fecha y tipo pueden diferir: la fecha
 * solo desempata cuando hay varias candidatas.
 */
final class ProvisionalHistoryMatcher {

    private ProvisionalHistoryMatcher() {
    }

    static AcademicRecord findMatch(AcademicRecord history, List<AcademicRecord> candidates) {
        List<AcademicRecord> subjectMatches = new ArrayList<>();
        for (AcademicRecord candidate : candidates) {
            if (candidate.source() == RecordSource.PROVISORIA && sameSubject(history, candidate)) {
                subjectMatches.add(candidate);
            }
        }
        if (subjectMatches.isEmpty()) {
            return null;
        }
        if (subjectMatches.size() == 1) {
            return subjectMatches.get(0);
        }
        List<AcademicRecord> sameDate = new ArrayList<>();
        String historyDate = RecordNormalizer.date(history.date());
        if (!historyDate.isBlank()) {
            for (AcademicRecord candidate : subjectMatches) {
                if (historyDate.equals(RecordNormalizer.date(candidate.date()))) {
                    sameDate.add(candidate);
                }
            }
        }
        List<AcademicRecord> pool = sameDate.isEmpty() ? subjectMatches : sameDate;
        for (AcademicRecord candidate : pool) {
            if (RecordNormalizer.sameGradeAndResult(history, candidate)) {
                return candidate;
            }
        }
        return pool.get(0);
    }

    static boolean sameSubject(AcademicRecord left, AcademicRecord right) {
        String leftCode = RecordNormalizer.code(left.subjectCode());
        String rightCode = RecordNormalizer.code(right.subjectCode());
        if (!leftCode.isBlank() && !rightCode.isBlank()) {
            return leftCode.equals(rightCode);
        }
        String leftName = RecordNormalizer.subject(left.subjectName());
        String rightName = RecordNormalizer.subject(right.subjectName());
        return !leftName.isBlank() && leftName.equals(rightName);
    }
}
