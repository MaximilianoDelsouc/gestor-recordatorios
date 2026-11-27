package igu;

import javafx.application.Platform;
import observador.EventoRecordatorio;
import observador.ObservadorRecordatorios;

import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

public class InterfazRecordatorios implements ObservadorRecordatorios {
    private final AtomicReference<Consumer<EventoRecordatorio>> accionEvento = new AtomicReference<>();

    public void setEventAction(Consumer<EventoRecordatorio> accionEvento) {
        this.accionEvento.set(accionEvento);
    }

    @Override
    public void recibirEventoRecordatorio(EventoRecordatorio evento) {
        Platform.runLater(() -> {
            Consumer<EventoRecordatorio> accion = accionEvento.get();
            if (accion != null) {
                accion.accept(evento);
            }
        });
    }
}
