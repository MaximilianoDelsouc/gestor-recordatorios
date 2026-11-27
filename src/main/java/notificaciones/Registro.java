package notificaciones;

import observador.EventoRecordatorio;
import observador.ObservadorRecordatorios;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.logging.Level;
import java.util.logging.Logger;

public class Registro implements ObservadorRecordatorios {
    private static final Logger LOGGER = Logger.getLogger(Registro.class.getName());
    private final Path archivoRegistro;

    public Registro() {
        this.archivoRegistro = Path.of(System.getProperty("user.home"), ".gestor_recordatorios",
                "recordatorios.log");
    }

    @Override
    public synchronized void recibirEventoRecordatorio(EventoRecordatorio evento) {
        String linea = String.format("%s | %s | identificador=%s | título=%s | vencimiento=%s%n",
                LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                evento.eventType(),
                evento.reminderId(),
                evento.title(),
                evento.dueDateTime());
        try {
            Files.createDirectories(archivoRegistro.getParent());
            Files.writeString(archivoRegistro, linea, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException excepcion) {
            LOGGER.log(Level.WARNING, "No se pudo escribir el registro de eventos", excepcion);
        }
    }
}
