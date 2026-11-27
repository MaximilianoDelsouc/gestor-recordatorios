package servicios;

import observador.EventoRecordatorio;
import observador.TipoEventoRecordatorio;
import observador.ObservadorRecordatorios;
import java.io.ByteArrayInputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;

public class ServicioSonido implements ObservadorRecordatorios {

    private static final Logger LOGGER = Logger.getLogger(ServicioSonido.class.getName());
    private final ExecutorService ejecutorAudio
            = Executors.newSingleThreadExecutor(tarea -> {
                Thread hilo = new Thread(tarea, "sonidos-recordatorios");
                hilo.setDaemon(true);
                return hilo;
            });

    @Override
    public void recibirEventoRecordatorio(EventoRecordatorio evento) {
        TipoEventoRecordatorio tipo = evento.eventType();
        ejecutorAudio.execute(() -> playTone(tipo == TipoEventoRecordatorio.RECORDATORIO_VENCIDO
                ? 880 : 660, tipo == TipoEventoRecordatorio.RECORDATORIO_VENCIDO ? 650 : 350));
    }

    public void shutdown() {
        ejecutorAudio.shutdownNow();
    }

    private void playTone(int frecuencia, int duracionMillis) {
        float tasaMuestreo = 8000f;
        int cantidadMuestras = (int) (duracionMillis * tasaMuestreo / 1000);
        byte[] muestras = new byte[cantidadMuestras];
        for (int indice = 0; indice < cantidadMuestras; indice++) {
            double angulo = 2 * Math.PI * indice * frecuencia / tasaMuestreo;
            muestras[indice] = (byte) (Math.sin(angulo) * 0.35 * 127);
        }

        AudioFormat formato = new AudioFormat(tasaMuestreo, 8, 1, true, false);
        try (AudioInputStream flujo = new AudioInputStream(
                new ByteArrayInputStream(muestras), formato, muestras.length); Clip reproductor = AudioSystem.getClip()) {
            reproductor.open(flujo);
            reproductor.start();
            Thread.sleep(duracionMillis);
        } catch (InterruptedException excepcion) {
            Thread.currentThread().interrupt();
        } catch (Exception excepcion) {
            LOGGER.log(Level.WARNING, "No se pudo reproducir el sonido", excepcion);
        }
    }
}
