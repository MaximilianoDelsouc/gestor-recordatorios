package notificaciones;

import observador.EventoRecordatorio;
import observador.TipoEventoRecordatorio;
import observador.ObservadorRecordatorios;
import java.awt.AWTException;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.MenuItem;
import java.awt.PopupMenu;
import java.awt.SystemTray;
import java.awt.TrayIcon;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JWindow;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

public class NotificacionesEscritorio implements ObservadorRecordatorios {
    private static final Logger LOGGER = Logger.getLogger(NotificacionesEscritorio.class.getName());
    private TrayIcon iconoBandeja;
    private final JFrame ventanaPrincipal;
    private final Runnable accionSalida;

    public NotificacionesEscritorio(JFrame ventanaPrincipal, Runnable accionSalida) {
        this.ventanaPrincipal = ventanaPrincipal;
        this.accionSalida = accionSalida;
        initializeTray();
    }

    private void initializeTray() {
        if (!SystemTray.isSupported()) {
            LOGGER.warning("SystemTray no está soportado; se usarán ventanas emergentes Swing.");
            return;
        }

        PopupMenu menuEmergente = new PopupMenu();
        MenuItem itemAbrir = new MenuItem("Abrir gestor");
        itemAbrir.addActionListener(evento -> SwingUtilities.invokeLater(() -> showWindow()));
        MenuItem itemSalir = new MenuItem("Salir");
        itemSalir.addActionListener(evento -> SwingUtilities.invokeLater(accionSalida));
        menuEmergente.add(itemAbrir);
        menuEmergente.addSeparator();
        menuEmergente.add(itemSalir);

        iconoBandeja = new TrayIcon(createIcon(), "Gestor de Recordatorios", menuEmergente);
        iconoBandeja.setImageAutoSize(true);
        iconoBandeja.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent evento) {
                if (evento.getButton() == MouseEvent.BUTTON1) {
                    SwingUtilities.invokeLater(() -> showWindow());
                }
            }
        });

        try {
            SystemTray.getSystemTray().add(iconoBandeja);
        } catch (AWTException excepcion) {
            LOGGER.log(Level.WARNING, "No se pudo agregar el icono al área de notificaciones", excepcion);
            iconoBandeja = null;
        }
    }

    public void showWindow() {
        ventanaPrincipal.setVisible(true);
        ventanaPrincipal.setState(JFrame.NORMAL);
        ventanaPrincipal.toFront();
    }

    public void removeTrayIcon() {
        if (iconoBandeja != null) {
            SystemTray.getSystemTray().remove(iconoBandeja);
        }
    }

    @Override
    public void recibirEventoRecordatorio(EventoRecordatorio evento) {
        String titulo = evento.eventType() == TipoEventoRecordatorio.NOTIFICACION_ANTICIPADA
                ? "Recordatorio próximo"
                : "Recordatorio vencido";
        String mensaje = evento.eventType() == TipoEventoRecordatorio.NOTIFICACION_ANTICIPADA
                ? "La notificación anticipada se activó para \"" + evento.title() + "\"."
                : "Es hora de realizar la tarea \"" + evento.title() + "\".";

        SwingUtilities.invokeLater(() -> {
            if (iconoBandeja != null) {
                try {
                    iconoBandeja.displayMessage(titulo, mensaje, TrayIcon.MessageType.INFO);
                } catch (Exception excepcion) {
                    LOGGER.log(Level.WARNING, "La API nativa no pudo mostrar la notificación", excepcion);
                    showFallback(titulo, mensaje);
                }
            } else {
                showFallback(titulo, mensaje);
            }
        });
    }

    private void showFallback(String titulo, String mensaje) {
        JWindow ventana = new JWindow();
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(80, 120, 180), 2),
                BorderFactory.createEmptyBorder(12, 12, 12, 12)));
        panel.add(new JLabel(titulo), BorderLayout.NORTH);
        panel.add(new JLabel("<html>" + escape(mensaje) + "</html>"), BorderLayout.CENTER);
        JButton botonCerrar = new JButton("Cerrar");
        botonCerrar.addActionListener(evento -> ventana.dispose());
        panel.add(botonCerrar, BorderLayout.SOUTH);
        ventana.setContentPane(panel);
        ventana.pack();
        ventana.setLocationRelativeTo(ventanaPrincipal);
        ventana.setAlwaysOnTop(true);
        ventana.setVisible(true);
        Timer temporizador = new Timer(7000, evento -> ventana.dispose());
        temporizador.setRepeats(false);
        temporizador.start();
    }

    private java.awt.Image createIcon() {
        BufferedImage image = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D graficos = image.createGraphics();
        graficos.setColor(new Color(55, 105, 170));
        graficos.fillOval(2, 2, 28, 28);
        graficos.setColor(Color.WHITE);
        graficos.drawLine(16, 8, 16, 17);
        graficos.drawLine(16, 17, 22, 21);
        graficos.dispose();
        return image;
    }

    private String escape(String valor) {
        return valor.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
