package main;

import igu.InterfazRecordatorios;
import igu.MarcoPrincipal;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.stage.Stage;
import notificaciones.NotificacionesEscritorio;
import notificaciones.Registro;
import persistencia.RepositorioRecordatorios;
import servicios.GestorRecordatorios;
import servicios.ServicioSonido;

public class Main extends Application {
    private static GestorRecordatorios gestor;
    private static ServicioSonido servicioSonido;
    private static NotificacionesEscritorio notificacionesEscritorio;
    private static InterfazRecordatorios observadorInterfaz;

    @Override
    public void start(Stage stage) {
        gestor = new GestorRecordatorios(new RepositorioRecordatorios());
        servicioSonido = new ServicioSonido();
        observadorInterfaz = new InterfazRecordatorios();

        MarcoPrincipal marco = new MarcoPrincipal(stage, gestor, Main::shutdownAndExit);
        notificacionesEscritorio = marco.getDesktopNotifications();
        observadorInterfaz.setEventAction(marco::handleEvent);

        gestor.agregarObservador(notificacionesEscritorio);
        gestor.agregarObservador(servicioSonido);
        gestor.agregarObservador(new Registro());
        gestor.agregarObservador(observadorInterfaz);

        gestor.start();
        marco.show();
    }

    @Override
    public void stop() {
        shutdown();
    }

    private static void shutdownAndExit() {
        shutdown();
        Platform.exit();
    }

    private static synchronized void shutdown() {
        if (gestor != null) {
            gestor.eliminarObservador(servicioSonido);
            gestor.eliminarObservador(notificacionesEscritorio);
            gestor.eliminarObservador(observadorInterfaz);
            gestor.shutdown();
            gestor = null;
        }
        if (servicioSonido != null) {
            servicioSonido.shutdown();
            servicioSonido = null;
        }
        if (notificacionesEscritorio != null) {
            notificacionesEscritorio.shutdown();
            notificacionesEscritorio = null;
        }
        observadorInterfaz = null;
    }

    public static void main(String[] argumentos) {
        Application.launch(Main.class, argumentos);
    }
}
