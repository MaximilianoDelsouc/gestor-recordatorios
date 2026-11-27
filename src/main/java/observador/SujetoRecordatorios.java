package observador;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Level;
import java.util.logging.Logger;

public class SujetoRecordatorios {

    private static final Logger LOGGER = Logger.getLogger(SujetoRecordatorios.class.getName());
    private final List<ObservadorRecordatorios> observadores = new CopyOnWriteArrayList<>();

    public void agregarObservador(ObservadorRecordatorios observador) {
        if (observador != null) {
            observadores.add(observador);
        }
    }

    public void eliminarObservador(ObservadorRecordatorios observador) {
        if (observador != null) {
            observadores.remove(observador);
        }
    }

    public void notificarObservadores(EventoRecordatorio evento) {
        for (ObservadorRecordatorios observador : observadores) {
            try {
                observador.recibirEventoRecordatorio(evento);
            } catch (Exception excepcion) {
                LOGGER.log(Level.WARNING, "Falló al notificar al observador "
                        + observador.getClass().getName(), excepcion);
            }
        }
    }
}
