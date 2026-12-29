package ar.guaraninotifier.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class SnapshotDiff {

    private SnapshotDiff() {
    }

    public static ChangeSet compare(AcademicSnapshot previous, AcademicSnapshot current) {
        Map<String, AcademicRecord> before = previous.byIdentity();
        List<RecordChange> changes = new ArrayList<>();
        for (AcademicRecord record : current.records()) {
            AcademicRecord old = before.get(record.identity());
            if (old == null) {
                changes.add(RecordChange.added(record));
            } else if (!old.contentFingerprint().equals(record.contentFingerprint())) {
                changes.add(RecordChange.updated(old, record));
            }
        }
        return new ChangeSet(changes);
    }
}
