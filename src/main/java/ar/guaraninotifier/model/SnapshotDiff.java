package ar.guaraninotifier.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class SnapshotDiff {

    private SnapshotDiff() {
    }

    public static ChangeSet compare(AcademicSnapshot previous, AcademicSnapshot current) {
        return compare(previous, current, List.of());
    }

    public static ChangeSet compare(
            AcademicSnapshot previous,
            AcademicSnapshot current,
            List<AcademicRecord> seenProvisionals
    ) {
        Map<String, AcademicRecord> before = previous.byIdentity();
        List<AcademicRecord> provisionalPool = provisionalPool(previous, current, seenProvisionals);
        List<RecordChange> changes = new ArrayList<>();
        for (AcademicRecord record : current.records()) {
            AcademicRecord old = before.get(record.identity());
            if (old == null) {
                RecordChange change = addedOrPromoted(record, provisionalPool);
                if (change != null) {
                    changes.add(change);
                }
            } else if (!old.contentFingerprint().equals(record.contentFingerprint())) {
                changes.add(RecordChange.updated(old, record));
            }
        }
        return new ChangeSet(changes);
    }

    private static RecordChange addedOrPromoted(AcademicRecord record, List<AcademicRecord> provisionalPool) {
        if (record.source() != RecordSource.HISTORIA) {
            return RecordChange.added(record);
        }
        AcademicRecord provisional = ProvisionalHistoryMatcher.findMatch(record, provisionalPool);
        if (provisional == null) {
            return RecordChange.added(record);
        }
        provisionalPool.remove(provisional);
        if (RecordNormalizer.sameGradeAndResult(provisional, record)) {
            return null;
        }
        return RecordChange.updated(provisional, record);
    }

    private static List<AcademicRecord> provisionalPool(
            AcademicSnapshot previous,
            AcademicSnapshot current,
            List<AcademicRecord> seenProvisionals
    ) {
        Map<String, AcademicRecord> pool = new LinkedHashMap<>();
        addProvisionals(pool, seenProvisionals);
        addProvisionals(pool, previous.records());
        addProvisionals(pool, current.records());
        return new ArrayList<>(pool.values());
    }

    private static void addProvisionals(Map<String, AcademicRecord> pool, List<AcademicRecord> records) {
        if (records == null) {
            return;
        }
        for (AcademicRecord record : records) {
            if (record.source() == RecordSource.PROVISORIA) {
                pool.put(record.identity(), record);
            }
        }
    }
}
