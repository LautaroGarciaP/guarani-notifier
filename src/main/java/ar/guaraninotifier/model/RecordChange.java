package ar.guaraninotifier.model;

public record RecordChange(ChangeType type, AcademicRecord previous, AcademicRecord current) {

    public enum ChangeType {
        ADDED,
        UPDATED
    }

    public static RecordChange added(AcademicRecord current) {
        return new RecordChange(ChangeType.ADDED, null, current);
    }

    public static RecordChange updated(AcademicRecord previous, AcademicRecord current) {
        return new RecordChange(ChangeType.UPDATED, previous, current);
    }
}
