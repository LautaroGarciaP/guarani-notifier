package ar.guaraninotifier.model;

import java.time.Instant;
import java.util.List;

/**
 * Estado persistido entre corridas. Nunca se commitea: vive cifrado en disco
 * local, en un volumen Docker o en el cache de GitHub Actions.
 */
public class NotifierState {

    private boolean baselineEstablished;
    private Instant lastSuccessAt;
    private Instant lastAttemptAt;
    private Instant nextAttemptAt;
    private int consecutiveFailures;
    private List<AcademicRecord> records = List.of();

    public boolean isBaselineEstablished() {
        return baselineEstablished;
    }

    public void setBaselineEstablished(boolean baselineEstablished) {
        this.baselineEstablished = baselineEstablished;
    }

    public Instant getLastSuccessAt() {
        return lastSuccessAt;
    }

    public void setLastSuccessAt(Instant lastSuccessAt) {
        this.lastSuccessAt = lastSuccessAt;
    }

    public Instant getLastAttemptAt() {
        return lastAttemptAt;
    }

    public void setLastAttemptAt(Instant lastAttemptAt) {
        this.lastAttemptAt = lastAttemptAt;
    }

    public Instant getNextAttemptAt() {
        return nextAttemptAt;
    }

    public void setNextAttemptAt(Instant nextAttemptAt) {
        this.nextAttemptAt = nextAttemptAt;
    }

    public int getConsecutiveFailures() {
        return consecutiveFailures;
    }

    public void setConsecutiveFailures(int consecutiveFailures) {
        this.consecutiveFailures = consecutiveFailures;
    }

    public List<AcademicRecord> getRecords() {
        return records;
    }

    public void setRecords(List<AcademicRecord> records) {
        this.records = records == null ? List.of() : List.copyOf(records);
    }

    public AcademicSnapshot snapshot() {
        return new AcademicSnapshot(records);
    }
}
