package ar.guaraninotifier.notify;

public class MailException extends RuntimeException {

    public MailException(String message, Throwable cause) {
        super(message, cause);
    }

    public MailException(String message) {
        super(message);
    }
}
