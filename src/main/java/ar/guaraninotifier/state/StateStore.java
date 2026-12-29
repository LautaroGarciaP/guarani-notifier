package ar.guaraninotifier.state;

import ar.guaraninotifier.model.NotifierState;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class StateStore {

    private final Path path;
    private final ObjectMapper mapper;

    public StateStore(Path path) {
        this.path = path;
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
            return mapper.readValue(path.toFile(), NotifierState.class);
        } catch (IOException ex) {
            throw new IllegalStateException("No se pudo leer el estado guardado.", ex);
        }
    }

    public void save(NotifierState state) {
        try {
            Path parent = path.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Path temporary = path.resolveSibling(path.getFileName() + ".tmp");
            mapper.writeValue(temporary.toFile(), state);
            Files.move(temporary, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                    java.nio.file.StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException ex) {
            try {
                mapper.writeValue(path.toFile(), state);
            } catch (IOException fallback) {
                throw new IllegalStateException("No se pudo guardar el estado.", fallback);
            }
        }
    }
}
