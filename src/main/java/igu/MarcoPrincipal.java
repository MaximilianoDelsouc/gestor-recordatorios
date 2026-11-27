package igu;

import modelo.Recordatorio;
import modelo.EstadoRecordatorio;
import notificaciones.NotificacionesEscritorio;
import servicios.GestorRecordatorios;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.UUID;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;

public class MarcoPrincipal extends JFrame {
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");

    private final GestorRecordatorios gestor;
    private final Runnable accionSalida;
    private final ModeloTablaRecordatorios modeloTabla = new ModeloTablaRecordatorios();
    private final JTable tabla = new JTable(modeloTabla);

    private final JTextField campoTitulo = new JTextField();
    private final JTextField campoDescripcion = new JTextField();
    private final JTextField campoFecha = new JTextField();
    private final JTextField campoHora = new JTextField();
    private final JTextField campoAnticipacion = new JTextField("15");

    private final NotificacionesEscritorio notificacionesEscritorio;

    public MarcoPrincipal(GestorRecordatorios gestor, Runnable accionSalida) {
        super("Gestor de Recordatorios");
        this.gestor = gestor;
        this.accionSalida = accionSalida;
        this.notificacionesEscritorio = new NotificacionesEscritorio(this, accionSalida);

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setSize(980, 620);
        setLocationRelativeTo(null);
        setMinimumSize(new Dimension(820, 520));
        setLayout(new BorderLayout(10, 10));

        add(createTablePanel(), BorderLayout.CENTER);
        add(createFormPanel(), BorderLayout.SOUTH);

        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setRowHeight(28);
        tabla.getColumnModel().getColumn(5).setCellRenderer(new StatusRenderer());
        tabla.getSelectionModel().addListSelectionListener(evento -> {
            if (!evento.getValueIsAdjusting()) {
                loadSelectedRecordatorio();
            }
        });

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent evento) {
                setVisible(false);
            }
        });

        refresh();
    }

    public NotificacionesEscritorio getDesktopNotifications() {
        return notificacionesEscritorio;
    }

    private JPanel createTablePanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 5, 10));
        panel.add(new JLabel("Recordatorios"), BorderLayout.NORTH);
        panel.add(new JScrollPane(tabla), BorderLayout.CENTER);

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton completar = new JButton("Marcar completado");
        JButton eliminar = new JButton("Eliminar");
        JButton nuevo = new JButton("Nuevo");
        completar.addActionListener(evento -> completeSelected());
        eliminar.addActionListener(evento -> deleteSelected());
        nuevo.addActionListener(evento -> clearForm());
        botones.add(nuevo);
        botones.add(completar);
        botones.add(eliminar);
        panel.add(botones, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createFormPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Datos del recordatorio"));
        GridBagConstraints restricciones = new GridBagConstraints();
        restricciones.insets = new Insets(5, 5, 5, 5);
        restricciones.fill = GridBagConstraints.HORIZONTAL;

        addField(panel, restricciones, 0, "Título:", campoTitulo);
        addField(panel, restricciones, 1, "Descripción:", campoDescripcion);
        addField(panel, restricciones, 2, "Fecha (dd/MM/yyyy):", campoFecha);
        addField(panel, restricciones, 3, "Hora (HH:mm):", campoHora);
        addField(panel, restricciones, 4, "Minutos antes:", campoAnticipacion);

        restricciones.gridx = 4;
        restricciones.gridy = 1;
        restricciones.gridheight = 4;
        JButton guardar = new JButton("Guardar");
        guardar.setPreferredSize(new Dimension(130, 40));
        guardar.addActionListener(evento -> saveRecordatorio());
        panel.add(guardar, restricciones);
        return panel;
    }

    private void addField(JPanel panel, GridBagConstraints restricciones, int fila,
                          String etiqueta, JTextField campo) {
        restricciones.gridx = 0;
        restricciones.gridy = fila;
        restricciones.gridheight = 1;
        restricciones.weightx = 0;
        panel.add(new JLabel(etiqueta), restricciones);
        restricciones.gridx = 1;
        restricciones.gridwidth = 3;
        restricciones.weightx = 1;
        panel.add(campo, restricciones);
        restricciones.gridwidth = 1;
    }

    public void refresh() {
        modeloTabla.setRecordatorios(gestor.getRecordatorios());
    }

    private void saveRecordatorio() {
        try {
            String titulo = campoTitulo.getText().trim();
            String descripcion = campoDescripcion.getText().trim();
            if (titulo.isEmpty() || titulo.length() > 100) {
                throw new IllegalArgumentException("El título debe tener entre 1 y 100 caracteres.");
            }
            if (descripcion.length() > 500) {
                throw new IllegalArgumentException("La descripción no puede superar 500 caracteres.");
            }

            LocalDate fecha = LocalDate.parse(campoFecha.getText().trim(), FORMATO_FECHA);
            LocalTime hora = LocalTime.parse(campoHora.getText().trim(), FORMATO_HORA);
            LocalDateTime vencimiento = LocalDateTime.of(fecha, hora);

            int anticipacion;
            try {
                anticipacion = Integer.parseInt(campoAnticipacion.getText().trim());
            } catch (NumberFormatException excepcion) {
                throw new IllegalArgumentException("Los minutos de anticipación deben ser un número.");
            }
            if (anticipacion < 0 || anticipacion > 10080) {
                throw new IllegalArgumentException("Los minutos deben estar entre 0 y 10080.");
            }

            Recordatorio seleccionado = modeloTabla.getRecordatorio(tabla.getSelectedRow());
            if (seleccionado == null) {
                Recordatorio recordatorio = new Recordatorio(UUID.randomUUID().toString(), titulo,
                        descripcion, vencimiento, anticipacion, EstadoRecordatorio.PENDIENTE, false, false);
                gestor.addRecordatorio(recordatorio);
            } else {
                Recordatorio actualizado = new Recordatorio(seleccionado.getId(), titulo, descripcion, vencimiento,
                        anticipacion, seleccionado.getStatus(), false, false);
                gestor.updateRecordatorio(actualizado);
            }
            clearForm();
            refresh();
        } catch (DateTimeParseException excepcion) {
            JOptionPane.showMessageDialog(this,
                    "Ingrese fecha y hora con formatos válidos.",
                    "Datos incorrectos", JOptionPane.WARNING_MESSAGE);
        } catch (IllegalArgumentException excepcion) {
            JOptionPane.showMessageDialog(this, excepcion.getMessage(),
                    "Datos incorrectos", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void loadSelectedRecordatorio() {
        Recordatorio recordatorio = modeloTabla.getRecordatorio(tabla.getSelectedRow());
        if (recordatorio == null) {
            return;
        }
        campoTitulo.setText(recordatorio.getTitle());
        campoDescripcion.setText(recordatorio.getDescription());
        campoFecha.setText(recordatorio.getDueDateTime().format(FORMATO_FECHA));
        campoHora.setText(recordatorio.getDueDateTime().format(FORMATO_HORA));
        campoAnticipacion.setText(Integer.toString(recordatorio.getAdvanceMinutes()));
    }

    private void completeSelected() {
        Recordatorio recordatorio = modeloTabla.getRecordatorio(tabla.getSelectedRow());
        if (recordatorio == null) {
            JOptionPane.showMessageDialog(this, "Seleccione un recordatorio.");
            return;
        }
        gestor.markCompleted(recordatorio.getId());
        refresh();
    }

    private void deleteSelected() {
        Recordatorio recordatorio = modeloTabla.getRecordatorio(tabla.getSelectedRow());
        if (recordatorio == null) {
            JOptionPane.showMessageDialog(this, "Seleccione un recordatorio.");
            return;
        }
        int opcion = JOptionPane.showConfirmDialog(this,
                "¿Eliminar el recordatorio seleccionado?", "Confirmar",
                JOptionPane.YES_NO_OPTION);
        if (opcion == JOptionPane.YES_OPTION) {
            gestor.deleteRecordatorio(recordatorio.getId());
            clearForm();
            refresh();
        }
    }

    private void clearForm() {
        tabla.clearSelection();
        campoTitulo.setText("");
        campoDescripcion.setText("");
        campoFecha.setText("");
        campoHora.setText("");
        campoAnticipacion.setText("15");
    }

    private static class StatusRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            Component component = super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            if (!isSelected) {
                EstadoRecordatorio estado = (EstadoRecordatorio) value;
                if (estado == EstadoRecordatorio.COMPLETADO) {
                    component.setBackground(new Color(210, 235, 210));
                    component.setForeground(new Color(35, 105, 35));
                } else if (estado == EstadoRecordatorio.VENCIDO) {
                    component.setBackground(new Color(255, 215, 215));
                    component.setForeground(new Color(155, 35, 35));
                } else {
                    component.setBackground(new Color(255, 245, 205));
                    component.setForeground(new Color(120, 90, 20));
                }
            }
            return component;
        }
    }
}
