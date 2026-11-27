package main;

import notificaciones.NotificacionesEscritorio;
import notificaciones.Registro;
import persistencia.RepositorioRecordatorios;
import servicios.GestorRecordatorios;
import servicios.ServicioSonido;
import igu.MarcoPrincipal;
import igu.InterfazRecordatorios;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class Main {
    private static GestorRecordatorios gestor;
    private static ServicioSonido servicioSonido;
    private static NotificacionesEscritorio notificacionesEscritorio;

    public static void main(String[] argumentos) {
        SwingUtilities.invokeLater(Main::startApplication);
        Runtime.getRuntime().addShutdownHook(new Thread(Main::shutdown, "cierre-recordatorios"));
    }

    private static void startApplication() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception excepcionIgnorada) {
        }

        gestor = new GestorRecordatorios(new RepositorioRecordatorios());
        servicioSonido = new ServicioSonido();
        InterfazRecordatorios observadorInterfaz = new InterfazRecordatorios();

        MarcoPrincipal marco = new MarcoPrincipal(gestor, Main::shutdownAndExit);
        notificacionesEscritorio = marco.getDesktopNotifications();
        observadorInterfaz.setRefreshAction(marco::refresh);

        gestor.agregarObservador(notificacionesEscritorio);
        gestor.agregarObservador(servicioSonido);
        gestor.agregarObservador(new Registro());
        gestor.agregarObservador(observadorInterfaz);

        gestor.start();
        marco.setVisible(true);
    }

    private static void shutdownAndExit() {
        shutdown();
        System.exit(0);
    }

    private static synchronized void shutdown() {
        if (gestor != null) {
            gestor.eliminarObservador(servicioSonido);
            gestor.shutdown();
            gestor = null;
        }
        if (servicioSonido != null) {
            servicioSonido.shutdown();
            servicioSonido = null;
        }
        if (notificacionesEscritorio != null) {
            notificacionesEscritorio.removeTrayIcon();
            notificacionesEscritorio = null;
        }
    }
}
