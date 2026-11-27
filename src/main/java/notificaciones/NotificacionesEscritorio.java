package notificaciones;

import javafx.application.Platform;
import observador.EventoRecordatorio;
import observador.ObservadorRecordatorios;
import observador.TipoEventoRecordatorio;

import java.awt.AWTException;
import java.awt.EventQueue;
import java.awt.MenuItem;
import java.awt.PopupMenu;
import java.awt.SystemTray;
import java.awt.TrayIcon;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.logging.Level;
import java.util.logging.Logger;

public class NotificacionesEscritorio implements ObservadorRecordatorios {
    private static final Logger LOGGER = Logger.getLogger(NotificacionesEscritorio.class.getName());
    private final Runnable accionMostrarVentana;
    private volatile TrayIcon iconoBandeja;

    public NotificacionesEscritorio(Runnable accionMostrarVentana, Runnable accionSalida) {
        this.accionMostrarVentana = accionMostrarVentana;
        initializeTray(accionSalida);
    }

    public boolean hasTrayIcon() {
        return iconoBandeja != null;
    }

    public void shutdown() {
        TrayIcon icono = iconoBandeja;
        iconoBandeja = null;
        if (icono != null && SystemTray.isSupported()) {
            SystemTray.getSystemTray().remove(icono);
        }
    }

    @Override
    public void recibirEventoRecordatorio(EventoRecordatorio evento) {
        boolean anticipado = evento.eventType() == TipoEventoRecordatorio.NOTIFICACION_ANTICIPADA;
        String titulo = anticipado ? "Recordatorio próximo" : "Recordatorio vencido";
        String mensaje = anticipado
                ? "Se acerca la hora de: " + evento.title()
                : "Es hora de realizar: " + evento.title();

        TrayIcon icono = iconoBandeja;
        if (icono != null) {
            EventQueue.invokeLater(() -> {
                if (icono == iconoBandeja) {
                    icono.displayMessage(titulo, mensaje, TrayIcon.MessageType.INFO);
                }
            });
        }
    }

    private void initializeTray(Runnable accionSalida) {
        if (!SystemTray.isSupported()) {
            LOGGER.warning("SystemTray no está soportado; las notificaciones de Windows no estarán disponibles.");
            return;
        }

        PopupMenu menu = new PopupMenu();
        MenuItem abrir = new MenuItem("Abrir gestor");
        abrir.addActionListener(evento -> Platform.runLater(accionMostrarVentana));
        MenuItem salir = new MenuItem("Salir");
        salir.addActionListener(evento -> Platform.runLater(accionSalida));
        menu.add(abrir);
        menu.addSeparator();
        menu.add(salir);

        TrayIcon icono = new TrayIcon(createIcon(), "Gestor de Recordatorios", menu);
        icono.setImageAutoSize(true);
        icono.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent evento) {
                if (evento.getButton() == MouseEvent.BUTTON1) {
                    Platform.runLater(accionMostrarVentana);
                }
            }
        });

        try {
            SystemTray.getSystemTray().add(icono);
            iconoBandeja = icono;
        } catch (AWTException excepcion) {
            LOGGER.log(Level.WARNING, "No se pudo agregar el icono al área de notificaciones", excepcion);
        }
    }

    private java.awt.Image createIcon() {
        BufferedImage imagen = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D graficos = imagen.createGraphics();
        graficos.setColor(new java.awt.Color(102, 84, 232));
        graficos.fillOval(2, 2, 28, 28);
        graficos.setColor(java.awt.Color.WHITE);
        graficos.drawLine(16, 8, 16, 17);
        graficos.drawLine(16, 17, 22, 21);
        graficos.dispose();
        return imagen;
    }
}
