package persistencia;

import modelo.Recordatorio;
import modelo.EstadoRecordatorio;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

public class RepositorioRecordatorios {
    private static final Logger LOGGER = Logger.getLogger(RepositorioRecordatorios.class.getName());
    private final Path archivo;

    public RepositorioRecordatorios() {
        Path directorio = Path.of(System.getProperty("user.home"), ".gestor_recordatorios");
        try {
            Files.createDirectories(directorio);
        } catch (IOException excepcion) {
            LOGGER.log(Level.SEVERE, "No se pudo crear el directorio de almacenamiento", excepcion);
        }
        this.archivo = directorio.resolve("recordatorios.properties");
    }

    public synchronized List<Recordatorio> load() {
        List<Recordatorio> recordatorios = new ArrayList<>();
        if (!Files.exists(archivo)) {
            return recordatorios;
        }

        Properties propiedades = new Properties();
        try (InputStream entrada = Files.newInputStream(archivo)) {
            propiedades.load(entrada);
        } catch (IOException excepcion) {
            LOGGER.log(Level.SEVERE, "No se pudo cargar la persistencia", excepcion);
            return recordatorios;
        }

        int cantidad = Integer.parseInt(propiedades.getProperty("count", "0"));
        for (int indice = 0; indice < cantidad; indice++) {
            String prefijo = "reminder." + indice + ".";
            try {
                Recordatorio recordatorio = new Recordatorio(
                        propiedades.getProperty(prefijo + "id"),
                        propiedades.getProperty(prefijo + "title", ""),
                        propiedades.getProperty(prefijo + "description", ""),
                        LocalDateTime.parse(propiedades.getProperty(prefijo + "due")),
                        Integer.parseInt(propiedades.getProperty(prefijo + "advance", "15")),
                        EstadoRecordatorio.valueOf(propiedades.getProperty(prefijo + "status",
                                EstadoRecordatorio.PENDIENTE.name())),
                        Boolean.parseBoolean(propiedades.getProperty(prefijo + "advanceSent", "false")),
                        Boolean.parseBoolean(propiedades.getProperty(prefijo + "dueSent", "false"))
                );
                recordatorios.add(recordatorio);
            } catch (RuntimeException excepcion) {
                LOGGER.log(Level.WARNING, "Se omitió un recordatorio inválido", excepcion);
            }
        }
        return recordatorios;
    }

    public synchronized void save(List<Recordatorio> recordatorios) {
        Properties propiedades = new Properties();
        propiedades.setProperty("count", Integer.toString(recordatorios.size()));
        for (int indice = 0; indice < recordatorios.size(); indice++) {
            Recordatorio recordatorio = recordatorios.get(indice);
            String prefijo = "reminder." + indice + ".";
            propiedades.setProperty(prefijo + "id", recordatorio.getId());
            propiedades.setProperty(prefijo + "title", recordatorio.getTitle());
            propiedades.setProperty(prefijo + "description", recordatorio.getDescription());
            propiedades.setProperty(prefijo + "due", recordatorio.getDueDateTime().toString());
            propiedades.setProperty(prefijo + "advance", Integer.toString(recordatorio.getAdvanceMinutes()));
            propiedades.setProperty(prefijo + "status", recordatorio.getStatus().name());
            propiedades.setProperty(prefijo + "advanceSent",
                    Boolean.toString(recordatorio.isAdvanceNotificationSent()));
            propiedades.setProperty(prefijo + "dueSent",
                    Boolean.toString(recordatorio.isDueNotificationSent()));
        }

        try (OutputStream salida = Files.newOutputStream(archivo)) {
            propiedades.store(salida, "Gestor de Recordatorios");
        } catch (IOException excepcion) {
            LOGGER.log(Level.SEVERE, "No se pudo guardar la persistencia", excepcion);
        }
    }
}
