package ar.guaraninotifier.guarani;

import ar.guaraninotifier.Fixtures;
import ar.guaraninotifier.model.AcademicRecord;
import ar.guaraninotifier.model.AcademicSnapshot;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AcademicHistoryParserTest {

    private final AcademicHistoryParser parser = new AcademicHistoryParser(new PageletParser());

    @Test
    void parsesSubjectsGradesAndMixedQuotes() {
        AcademicSnapshot snapshot = parser.parse(Fixtures.read("historia-por-materia.html"));

        assertEquals(4, snapshot.records().size());

        AcademicRecord promocion = snapshot.records().get(0);
        assertEquals("Análisis Matemático I", promocion.subjectName());
        assertEquals("AM1", promocion.subjectCode());
        assertEquals("8", promocion.grade());
        assertEquals("Promocionado", promocion.result());
        assertEquals("12/07/2024", promocion.date());

        AcademicRecord examen = snapshot.records().stream()
                .filter(record -> record.kind().toLowerCase().contains("examen"))
                .findFirst()
                .orElseThrow();
        assertEquals("Álgebra", examen.subjectName());
        assertEquals("7", examen.grade());
        assertEquals("Aprobado", examen.result());
    }

    @Test
    void emptyHistoryIsAValidSnapshot() {
        AcademicSnapshot snapshot = parser.parse(Fixtures.read("historia-vacia.html"));
        assertTrue(snapshot.records().isEmpty());
        assertTrue(parser.looksLikeHistoryPage(Fixtures.read("historia-vacia.html")));
    }
}
