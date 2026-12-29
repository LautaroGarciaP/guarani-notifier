package ar.guaraninotifier.notify;

import ar.guaraninotifier.config.AppConfig;
import ar.guaraninotifier.config.MailProvider;

public final class MailSenderFactory {

    private MailSenderFactory() {
    }

    public static MailSender create(AppConfig config) {
        if (config.mailProvider() == MailProvider.RESEND) {
            return new ResendMailSender(config);
        }
        return new SmtpMailSender(config);
    }
}
