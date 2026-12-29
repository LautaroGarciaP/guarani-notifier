package ar.guaraninotifier.schedule;

import ar.guaraninotifier.model.NotifierState;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BackoffPolicyTest {

    private final BackoffPolicy policy = new BackoffPolicy();

    @Test
    void doublesDelayUntilCap() {
        assertEquals(Duration.ofMinutes(10), policy.delayFor(1));
        assertEquals(Duration.ofMinutes(20), policy.delayFor(2));
        assertEquals(Duration.ofMinutes(40), policy.delayFor(3));
        assertEquals(Duration.ofHours(6), policy.delayFor(12));
    }

    @Test
    void skipsUntilNextAttemptAndResetsOnSuccess() {
        NotifierState state = new NotifierState();
        Instant now = Instant.parse("2026-12-29T18:00:00Z");

        policy.recordFailure(state, now);
        assertTrue(policy.shouldSkip(state, now.plus(Duration.ofMinutes(5))));
        assertFalse(policy.shouldSkip(state, now.plus(Duration.ofMinutes(10))));

        policy.recordSuccess(state, now.plus(Duration.ofMinutes(11)));
        assertEquals(0, state.getConsecutiveFailures());
        assertFalse(policy.shouldSkip(state, now.plus(Duration.ofMinutes(11))));
    }
}
