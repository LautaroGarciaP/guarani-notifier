package ar.guaraninotifier.notify;

import ar.guaraninotifier.model.AcademicRecord;
import ar.guaraninotifier.model.ChangeSet;
import ar.guaraninotifier.model.RecordChange;
import ar.guaraninotifier.model.RecordSource;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ChangeMailComposerTest {

    @Test
    void includesSubjectAndGradeInBody() {
        AcademicRecord record = new AcademicRecord(
                RecordSource.HISTORIA, "Álgebra", "ALG", "Examen", "8", "Aprobado", "18/12/2024", "detalle");
        MailMessage message = new ChangeMailComposer().compose(
                "from@example.com",
                "to@example.com",
                new ChangeSet(List.of(RecordChange.added(record))));

        assertTrue(message.subject().contains("1 novedad"));
        assertTrue(message.body().contains("Álgebra"));
        assertTrue(message.body().contains("nota 8"));
    }

    @Test
    void updateShowsPreviousProvisionalGrade() {
        AcademicRecord previous = new AcademicRecord(
                RecordSource.PROVISORIA, "Álgebra", "", "exa", "7", "Aprobado", "10/12/2024", "detalle");
        AcademicRecord current = new AcademicRecord(
                RecordSource.HISTORIA, "Álgebra", "ALG", "Examen", "8", "Aprobado", "18/12/2024", "detalle");
        MailMessage message = new ChangeMailComposer().compose(
                "from@example.com",
                "to@example.com",
                new ChangeSet(List.of(RecordChange.updated(previous, current))));

        assertTrue(message.body().contains("Actualizada:"));
        assertTrue(message.body().contains("nota 8"));
        assertTrue(message.body().contains("Antes:"));
        assertTrue(message.body().contains("nota 7"));
    }
}
