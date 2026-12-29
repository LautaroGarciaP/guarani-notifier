package ar.guaraninotifier.run;

import ar.guaraninotifier.config.AppConfig;
import ar.guaraninotifier.model.AcademicSnapshot;
import ar.guaraninotifier.model.ChangeSet;
import ar.guaraninotifier.model.NotifierState;
import ar.guaraninotifier.model.SnapshotDiff;
import ar.guaraninotifier.notify.ChangeMailComposer;
import ar.guaraninotifier.notify.MailSender;
import ar.guaraninotifier.schedule.BackoffPolicy;
import ar.guaraninotifier.schedule.CheckWindow;
import ar.guaraninotifier.state.StateStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.time.Instant;

public final class CheckRunner {

    private static final Logger LOG = LoggerFactory.getLogger(CheckRunner.class);

    private final AppConfig config;
    private final AcademicDataSource dataSource;
    private final StateStore stateStore;
    private final MailSender mailSender;
    private final CheckWindow checkWindow;
    private final BackoffPolicy backoffPolicy;
    private final ChangeMailComposer mailComposer;
    private final Clock clock;

    public CheckRunner(
            AppConfig config,
            AcademicDataSource dataSource,
            StateStore stateStore,
            MailSender mailSender,
            Clock clock
    ) {
        this.config = config;
        this.dataSource = dataSource;
        this.stateStore = stateStore;
        this.mailSender = mailSender;
        this.checkWindow = new CheckWindow(config);
        this.backoffPolicy = new BackoffPolicy();
        this.mailComposer = new ChangeMailComposer();
        this.clock = clock;
    }

    public RunOutcome runOnce() {
        Instant now = clock.instant();
        NotifierState state = stateStore.load();

        if (!checkWindow.isOpen(clock)) {
            LOG.info("Fuera de la ventana horaria configurada; se omite esta corrida.");
            return RunOutcome.SKIPPED_WINDOW;
        }
        if (backoffPolicy.shouldSkip(state, now)) {
            LOG.info("Hay un backoff activo por fallos anteriores; se omite esta corrida.");
            return RunOutcome.SKIPPED_BACKOFF;
        }

        try {
            AcademicSnapshot current = dataSource.fetch();
            if (!state.isBaselineEstablished()) {
                state.setRecords(current.records());
                state.setBaselineEstablished(true);
                backoffPolicy.recordSuccess(state, now);
                stateStore.save(state);
                LOG.info("Primera corrida: se guardó la línea base con {} registro(s), sin enviar mail.",
                        current.records().size());
                return RunOutcome.BASELINE_SAVED;
            }

            ChangeSet changes = SnapshotDiff.compare(state.snapshot(), current);
            if (changes.isEmpty()) {
                state.setRecords(current.records());
                backoffPolicy.recordSuccess(state, now);
                stateStore.save(state);
                LOG.info("Sin novedades. Filas actuales: {}.", current.records().size());
                return RunOutcome.NO_CHANGES;
            }

            mailSender.send(mailComposer.compose(config.mailFrom(), config.mailTo(), changes));
            state.setRecords(current.records());
            backoffPolicy.recordSuccess(state, now);
            stateStore.save(state);
            LOG.info("Se notificaron {} novedades.", changes.size());
            return RunOutcome.NOTIFIED;
        } catch (RuntimeException ex) {
            backoffPolicy.recordFailure(state, now);
            stateStore.save(state);
            LOG.error("La corrida falló. Fallos consecutivos: {}. Próximo intento después de {}.",
                    state.getConsecutiveFailures(), state.getNextAttemptAt());
            LOG.debug("Detalle del fallo", ex);
            return RunOutcome.FAILED;
        }
    }
}
