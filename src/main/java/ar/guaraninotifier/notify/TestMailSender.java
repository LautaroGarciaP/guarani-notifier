package ar.guaraninotifier.notify;

import ar.guaraninotifier.config.AppConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class TestMailSender {

    private static final Logger LOG = LoggerFactory.getLogger(TestMailSender.class);

    private final AppConfig config;
    private final MailSender mailSender;
    private final TestMailComposer composer;

    public TestMailSender(AppConfig config, MailSender mailSender) {
        this.config = config;
        this.mailSender = mailSender;
        this.composer = new TestMailComposer();
    }

    public void send() {
        mailSender.send(composer.compose(config.mailFrom(), config.mailTo()));
        LOG.info("Se envió un mail de prueba. No se consultó Guaraní ni se modificó el estado.");
    }
}
