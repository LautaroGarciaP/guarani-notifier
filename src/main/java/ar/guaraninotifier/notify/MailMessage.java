package ar.guaraninotifier.notify;

public record MailMessage(String from, String to, String subject, String body) {
}
