package ar.guaraninotifier.notify;

import ar.guaraninotifier.model.AcademicRecord;
import ar.guaraninotifier.model.ChangeSet;
import ar.guaraninotifier.model.RecordChange;

public final class ChangeMailComposer {

    public MailMessage compose(String from, String to, ChangeSet changeSet) {
        String subject = changeSet.size() == 1
                ? "Guaraní: hay 1 novedad en tus notas"
                : "Guaraní: hay " + changeSet.size() + " novedades en tus notas";
        StringBuilder body = new StringBuilder();
        body.append("Se detectaron cambios en tu historia académica o actuación provisoria.\n\n");
        for (RecordChange change : changeSet.changes()) {
            AcademicRecord current = change.current();
            if (change.type() == RecordChange.ChangeType.ADDED) {
                body.append("Nueva: ");
            } else {
                body.append("Actualizada: ");
            }
            body.append(format(current)).append('\n');
            if (change.previous() != null) {
                body.append("  Antes: ").append(format(change.previous())).append('\n');
            }
        }
        body.append("\nEste aviso lo generó tu copia de Guaraní Notifier. ");
        body.append("Revisá siempre la nota oficial en SIU Guaraní.\n");
        return new MailMessage(from, to, subject, body.toString());
    }

    private static String format(AcademicRecord record) {
        StringBuilder line = new StringBuilder();
        line.append(record.subjectName());
        if (!record.subjectCode().isBlank()) {
            line.append(" (").append(record.subjectCode()).append(')');
        }
        if (!record.kind().isBlank()) {
            line.append(" · ").append(record.kind());
        }
        if (!record.grade().isBlank()) {
            line.append(" · nota ").append(record.grade());
        }
        if (!record.result().isBlank()) {
            line.append(" · ").append(record.result());
        }
        if (!record.date().isBlank()) {
            line.append(" · ").append(record.date());
        }
        line.append(" · ").append(record.source().name().toLowerCase());
        return line.toString();
    }
}
