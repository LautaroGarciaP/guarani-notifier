package ar.guaraninotifier.notify;

public final class TestMailComposer {

    public MailMessage compose(String from, String to) {
        return new MailMessage(
                from,
                to,
                "Guaraní Notifier: mail de prueba",
                """
                Este es un mail de prueba de Guaraní Notifier.

                Si lo recibiste, la configuración de correo funciona.
                No se consultó SIU Guaraní y no se modificó el estado guardado.
                """
        );
    }
}
