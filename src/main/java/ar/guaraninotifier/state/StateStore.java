package ar.guaraninotifier.state;

import ar.guaraninotifier.model.NotifierState;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;

public final class StateStore {

    private static final Logger LOG = LoggerFactory.getLogger(StateStore.class);

    private final Path path;
    private final StateEncryptor encryptor;
    private final ObjectMapper mapper;

    public StateStore(Path path, StateEncryptor encryptor) {
        this.path = path;
        this.encryptor = encryptor;
        this.mapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .enable(SerializationFeature.INDENT_OUTPUT);
    }

    public NotifierState load() {
        if (!Files.exists(path)) {
            return new NotifierState();
        }
        try {
            byte[] blob = Files.readAllBytes(path);
            if (!encryptor.looksEncrypted(blob)) {
                discardUnreadableState();
                return new NotifierState();
            }
            byte[] plaintext = encryptor.decrypt(blob);
            return mapper.readValue(plaintext, NotifierState.class);
        } catch (IOException | GeneralSecurityException | RuntimeException ex) {
            discardUnreadableState();
            return new NotifierState();
        }
    }

    public void save(NotifierState state) {
        try {
            Path parent = path.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            byte[] plaintext = mapper.writeValueAsBytes(state);
            byte[] encrypted = encryptor.encrypt(plaintext);
            Path temporary = path.resolveSibling(path.getFileName() + ".tmp");
            Files.write(temporary, encrypted);
            try {
                Files.move(temporary, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                        java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException ex) {
                Files.move(temporary, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("No se pudo guardar el estado.", ex);
        }
    }

    private void discardUnreadableState() {
        LOG.warn("No se pudo descifrar el estado guardado (formato anterior o clave distinta); se descarta y se restablece la línea base.");
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
            // El próximo guardado pisa el archivo; no hace falta abortar la corrida.
        }
    }
}
