package igu;

import modelo.Recordatorio;
import modelo.EstadoRecordatorio;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.table.AbstractTableModel;

public class ModeloTablaRecordatorios extends AbstractTableModel {
    private static final String[] COLUMNAS =
            {"Título", "Descripción", "Fecha", "Hora", "Anticipación", "Estado"};
    private final List<Recordatorio> recordatorios = new ArrayList<>();
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");

    public void setRecordatorios(List<Recordatorio> recordatorios) {
        this.recordatorios.clear();
        this.recordatorios.addAll(recordatorios);
        fireTableDataChanged();
    }

    public Recordatorio getRecordatorio(int fila) {
        return fila >= 0 && fila < recordatorios.size() ? recordatorios.get(fila) : null;
    }

    @Override public int getRowCount() { return recordatorios.size(); }
    @Override public int getColumnCount() { return COLUMNAS.length; }
    @Override public String getColumnName(int columna) { return COLUMNAS[columna]; }

    @Override
    public Object getValueAt(int indiceFila, int indiceColumna) {
        Recordatorio recordatorio = recordatorios.get(indiceFila);
        LocalDateTime vencimiento = recordatorio.getDueDateTime();
        return switch (indiceColumna) {
            case 0 -> recordatorio.getTitle();
            case 1 -> recordatorio.getDescription();
            case 2 -> vencimiento.format(FORMATO_FECHA);
            case 3 -> vencimiento.format(FORMATO_HORA);
            case 4 -> recordatorio.getAdvanceMinutes() == 0
                    ? "Desactivada" : recordatorio.getAdvanceMinutes() + " min";
            case 5 -> recordatorio.getDisplayStatus(LocalDateTime.now());
            default -> "";
        };
    }
}
