package ar.guaraninotifier.model;

import java.util.List;

public record ChangeSet(List<RecordChange> changes) {

    public ChangeSet {
        changes = List.copyOf(changes);
    }

    public boolean isEmpty() {
        return changes.isEmpty();
    }

    public int size() {
        return changes.size();
    }

    public static ChangeSet none() {
        return new ChangeSet(List.of());
    }
}
