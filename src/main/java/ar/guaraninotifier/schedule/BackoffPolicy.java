package ar.guaraninotifier.schedule;

import ar.guaraninotifier.model.NotifierState;

import java.time.Duration;
import java.time.Instant;

/**
 * Backoff exponencial para no insistirle al servidor de la facultad cuando
 * falla el login o la red. El estado se persiste para que GitHub Actions
 * recuerde los fallos entre corridas.
 */
public final class BackoffPolicy {

    static final Duration BASE_DELAY = Duration.ofMinutes(10);
    static final Duration MAX_DELAY = Duration.ofHours(6);

    public boolean shouldSkip(NotifierState state, Instant now) {
        Instant next = state.getNextAttemptAt();
        return next != null && now.isBefore(next);
    }

    public void recordFailure(NotifierState state, Instant now) {
        int failures = state.getConsecutiveFailures() + 1;
        state.setConsecutiveFailures(failures);
        state.setLastAttemptAt(now);
        state.setNextAttemptAt(now.plus(delayFor(failures)));
    }

    public void recordSuccess(NotifierState state, Instant now) {
        state.setConsecutiveFailures(0);
        state.setLastAttemptAt(now);
        state.setLastSuccessAt(now);
        state.setNextAttemptAt(null);
    }

    Duration delayFor(int consecutiveFailures) {
        int exponent = Math.max(0, consecutiveFailures - 1);
        long minutes = BASE_DELAY.toMinutes() * (1L << Math.min(exponent, 10));
        Duration delay = Duration.ofMinutes(minutes);
        return delay.compareTo(MAX_DELAY) > 0 ? MAX_DELAY : delay;
    }
}
