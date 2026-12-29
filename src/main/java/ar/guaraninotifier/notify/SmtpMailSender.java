package ar.guaraninotifier.notify;

import ar.guaraninotifier.config.AppConfig;
import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

import java.util.Properties;

public final class SmtpMailSender implements MailSender {

    private final AppConfig config;

    public SmtpMailSender(AppConfig config) {
        this.config = config;
    }

    @Override
    public void send(MailMessage message) {
        Properties properties = new Properties();
        properties.put("mail.smtp.host", config.smtpHost());
        properties.put("mail.smtp.port", String.valueOf(config.smtpPort()));
        properties.put("mail.smtp.auth", "true");
        properties.put("mail.smtp.starttls.enable", String.valueOf(config.smtpStartTls()));
        properties.put("mail.smtp.connectiontimeout", "20000");
        properties.put("mail.smtp.timeout", "20000");

        Session session = Session.getInstance(properties, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(config.smtpUsername(), config.smtpPassword());
            }
        });

        try {
            MimeMessage mime = new MimeMessage(session);
            mime.setFrom(new InternetAddress(message.from()));
            mime.setRecipient(Message.RecipientType.TO, new InternetAddress(message.to()));
            mime.setSubject(message.subject(), "UTF-8");
            mime.setText(message.body(), "UTF-8");
            Transport.send(mime);
        } catch (MessagingException ex) {
            throw new MailException("No se pudo enviar el mail por SMTP.", ex);
        }
    }
}
