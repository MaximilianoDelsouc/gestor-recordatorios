package servicios;

import modelo.Recordatorio;
import modelo.EstadoRecordatorio;
import observador.EventoRecordatorio;
import observador.TipoEventoRecordatorio;
import observador.SujetoRecordatorios;
import persistencia.RepositorioRecordatorios;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class GestorRecordatorios extends SujetoRecordatorios {

    private final List<Recordatorio> recordatorios = new CopyOnWriteArrayList<>();
    private final RepositorioRecordatorios repositorio;
    private final ScheduledExecutorService scheduler
            = Executors.newSingleThreadScheduledExecutor(tarea -> {
                Thread hilo = new Thread(tarea, "recordatorios-vencimientos");
                hilo.setDaemon(true);
                return hilo;
            });

    public GestorRecordatorios(RepositorioRecordatorios repositorio) {
        this.repositorio = repositorio;
        recordatorios.addAll(repositorio.load());
    }

    public void start() {
        scheduler.scheduleAtFixedRate(this::checkRecordatorios, 0, 1, TimeUnit.SECONDS);
    }

    public synchronized void addRecordatorio(Recordatorio recordatorio) {
        recordatorios.add(recordatorio);
        recordatorio.setAdvanceNotificationSent(false);
        recordatorio.setDueNotificationSent(false);
        save();
    }

    public synchronized void updateRecordatorio(Recordatorio actualizado) {
        for (int indice = 0; indice < recordatorios.size(); indice++) {
            if (recordatorios.get(indice).getId().equals(actualizado.getId())) {
                actualizado.setAdvanceNotificationSent(false);
                actualizado.setDueNotificationSent(false);
                recordatorios.set(indice, actualizado);
                save();
                return;
            }
        }
    }

    public synchronized void deleteRecordatorio(String identificador) {
        recordatorios.removeIf(recordatorio -> recordatorio.getId().equals(identificador));
        save();
    }

    public synchronized void markCompleted(String identificador) {
        for (Recordatorio recordatorio : recordatorios) {
            if (recordatorio.getId().equals(identificador)) {
                recordatorio.setStatus(EstadoRecordatorio.COMPLETADO);
                save();
                return;
            }
        }
    }

    public synchronized List<Recordatorio> getRecordatorios() {
        return new ArrayList<>(recordatorios);
    }

    public synchronized void shutdown() {
        save();
        scheduler.shutdownNow();
    }

    private synchronized void checkRecordatorios() {
        LocalDateTime ahora = LocalDateTime.now();
        boolean huboCambios = false;

        for (Recordatorio recordatorio : recordatorios) {
            if (recordatorio.getStatus() == EstadoRecordatorio.COMPLETADO) {
                continue;
            }

            LocalDateTime vencimiento = recordatorio.getDueDateTime();
            if (!ahora.isBefore(vencimiento) && !recordatorio.isDueNotificationSent()) {
                recordatorio.setDueNotificationSent(true);
                huboCambios = true;
                notificarObservadores(createEvent(recordatorio, TipoEventoRecordatorio.RECORDATORIO_VENCIDO));
            } else if (recordatorio.getAdvanceMinutes() > 0
                    && !ahora.isBefore(vencimiento.minusMinutes(recordatorio.getAdvanceMinutes()))
                    && !recordatorio.isAdvanceNotificationSent()) {
                recordatorio.setAdvanceNotificationSent(true);
                huboCambios = true;
                notificarObservadores(createEvent(recordatorio, TipoEventoRecordatorio.NOTIFICACION_ANTICIPADA));
            }
        }

        if (huboCambios) {
            save();
        }
    }

    private EventoRecordatorio createEvent(Recordatorio recordatorio, TipoEventoRecordatorio tipo) {
        return new EventoRecordatorio(
                recordatorio.getId(),
                recordatorio.getTitle(),
                recordatorio.getDescription(),
                recordatorio.getDueDateTime(),
                tipo
        );
    }

    private void save() {
        repositorio.save(recordatorios);
    }
}
