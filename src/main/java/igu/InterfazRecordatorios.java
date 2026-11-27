package igu;

import observador.EventoRecordatorio;
import observador.ObservadorRecordatorios;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.SwingUtilities;

public class InterfazRecordatorios implements ObservadorRecordatorios {
    private final AtomicReference<Runnable> accionActualizar = new AtomicReference<>();

    public void setRefreshAction(Runnable accionActualizar) {
        this.accionActualizar.set(accionActualizar);
    }

    @Override
    public void recibirEventoRecordatorio(EventoRecordatorio evento) {
        Runnable accion = accionActualizar.get();
        if (accion != null) {
            SwingUtilities.invokeLater(accion);
        }
    }
}
