package ar.guaraninotifier.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
    private List<AcademicRecord> seenProvisionals = List.of();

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

    public List<AcademicRecord> getSeenProvisionals() {
        return seenProvisionals;
    }

    public void setSeenProvisionals(List<AcademicRecord> seenProvisionals) {
        this.seenProvisionals = seenProvisionals == null ? List.of() : List.copyOf(seenProvisionals);
    }

    public AcademicSnapshot snapshot() {
        return new AcademicSnapshot(records);
    }

    /**
     * Pasa al snapshot actual y recuerda las filas provisorias, incluso si
     * después desaparecen de esa página. Un estado viejo sin este campo
     * arranca vacío y se completa con las provisorias que sigan en {@code records}.
     */
    public void advanceTo(AcademicSnapshot current) {
        rememberProvisionals(records);
        rememberProvisionals(current.records());
        setRecords(current.records());
    }

    private void rememberProvisionals(List<AcademicRecord> source) {
        Map<String, AcademicRecord> remembered = new LinkedHashMap<>();
        for (AcademicRecord record : seenProvisionals) {
            remembered.put(record.identity(), record);
        }
        for (AcademicRecord record : source) {
            if (record.source() == RecordSource.PROVISORIA) {
                remembered.put(record.identity(), record);
            }
        }
        seenProvisionals = List.copyOf(new ArrayList<>(remembered.values()));
    }
}
