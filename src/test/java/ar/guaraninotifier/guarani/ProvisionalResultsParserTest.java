package ar.guaraninotifier.guarani;

import ar.guaraninotifier.Fixtures;
import ar.guaraninotifier.model.AcademicSnapshot;
import ar.guaraninotifier.model.RecordSource;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProvisionalResultsParserTest {

    @Test
    void parsesCursadaAndExamenTables() {
        ProvisionalResultsParser parser = new ProvisionalResultsParser(new PageletParser());
        AcademicSnapshot snapshot = parser.parse(Fixtures.read("actuacion-provisoria.html"));

        assertEquals(2, snapshot.records().size());
        assertTrue(snapshot.records().stream().allMatch(record -> record.source() == RecordSource.PROVISORIA));
        assertEquals("Programación I", snapshot.records().get(0).subjectName());
        assertEquals("8", snapshot.records().get(0).grade());
        assertEquals("Física I", snapshot.records().get(1).subjectName());
        assertEquals("6", snapshot.records().get(1).grade());
    }
}
