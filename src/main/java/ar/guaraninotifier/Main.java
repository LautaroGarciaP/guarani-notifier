package ar.guaraninotifier;

import ar.guaraninotifier.config.AppConfig;
import ar.guaraninotifier.guarani.GuaraniClient;
import ar.guaraninotifier.notify.MailSenderFactory;
import ar.guaraninotifier.run.CheckRunner;
import ar.guaraninotifier.run.RunOutcome;
import ar.guaraninotifier.state.StateStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.util.Locale;

public final class Main {

    private static final Logger LOG = LoggerFactory.getLogger(Main.class);

    private Main() {
    }

    public static void main(String[] args) {
        String mode = args.length == 0 ? "once" : args[0].trim().toLowerCase(Locale.ROOT);
        if (!mode.equals("once") && !mode.equals("loop")) {
            System.err.println("Uso: java -jar guarani-notifier.jar [once|loop]");
            System.exit(2);
        }

        AppConfig config;
        try {
            config = AppConfig.fromEnvironment();
        } catch (RuntimeException ex) {
            LOG.error("Configuración inválida: {}", ex.getMessage());
            System.exit(2);
            return;
        }

        GuaraniClient client = new GuaraniClient(config.guaraniBaseUrl());
        CheckRunner runner = new CheckRunner(
                config,
                () -> client.fetchAcademicData(
                        config.guaraniUser(),
                        config.guaraniPassword(),
                        config.includeProvisional()),
                new StateStore(config.statePath()),
                MailSenderFactory.create(config),
                Clock.systemUTC()
        );

        if (mode.equals("once")) {
            RunOutcome outcome = runner.runOnce();
            System.exit(outcome == RunOutcome.FAILED ? 1 : 0);
            return;
        }

        LOG.info("Modo loop: una consulta cada {} minutos.", config.loopIntervalMinutes());
        while (true) {
            runner.runOnce();
            try {
                Thread.sleep(config.loopIntervalMinutes() * 60_000L);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                LOG.info("Loop interrumpido.");
                return;
            }
        }
    }
}
