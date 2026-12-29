package ar.guaraninotifier.guarani;

public class GuaraniException extends RuntimeException {

    public GuaraniException(String message) {
        super(message);
    }

    public GuaraniException(String message, Throwable cause) {
        super(message, cause);
    }
}
