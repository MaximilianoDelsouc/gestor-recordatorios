package modelo;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

public final class Recordatorio {    

    private String identificador;
    private String titulo;
    private String descripcion;
    private LocalDateTime fechaHoraVencimiento;
    private int minutosAnticipacion;
    private EstadoRecordatorio estado;
    private boolean notificacionAnticipadaEnviada;
    private boolean vencimientoNotificado;

    public Recordatorio() {
        this.identificador = UUID.randomUUID().toString();
        this.estado = EstadoRecordatorio.PENDIENTE;
    }

    public Recordatorio(String identificador, String titulo, String descripcion, LocalDateTime fechaHoraVencimiento,
            int minutosAnticipacion, EstadoRecordatorio estado,
            boolean notificacionAnticipadaEnviada, boolean vencimientoNotificado) {
        this.identificador = Objects.requireNonNull(identificador);
        this.titulo = Objects.requireNonNull(titulo);
        this.descripcion = Objects.requireNonNullElse(descripcion, "");
        this.fechaHoraVencimiento = Objects.requireNonNull(fechaHoraVencimiento);
        this.minutosAnticipacion = minutosAnticipacion;
        this.estado = Objects.requireNonNullElse(estado, EstadoRecordatorio.PENDIENTE);
        this.notificacionAnticipadaEnviada = notificacionAnticipadaEnviada;
        this.vencimientoNotificado = vencimientoNotificado;
    }

    public String getId() {
        return identificador;
    }

    public String getTitle() {
        return titulo;
    }

    public String getDescription() {
        return descripcion;
    }

    public LocalDateTime getDueDateTime() {
        return fechaHoraVencimiento;
    }

    public int getAdvanceMinutes() {
        return minutosAnticipacion;
    }

    public EstadoRecordatorio getStatus() {
        return estado;
    }

    public boolean isAdvanceNotificationSent() {
        return notificacionAnticipadaEnviada;
    }

    public boolean isDueNotificationSent() {
        return vencimientoNotificado;
    }

    public void setId(String identificador) {
        this.identificador = Objects.requireNonNull(identificador);
    }

    public void setTitle(String titulo) {
        this.titulo = Objects.requireNonNull(titulo);
    }

    public void setDescription(String descripcion) {
        this.descripcion = Objects.requireNonNullElse(descripcion, "");
    }

    public void setDueDateTime(LocalDateTime fechaHoraVencimiento) {
        this.fechaHoraVencimiento = Objects.requireNonNull(fechaHoraVencimiento);
    }

    public void setAdvanceMinutes(int minutosAnticipacion) {
        this.minutosAnticipacion = minutosAnticipacion;
    }

    public void setStatus(EstadoRecordatorio estado) {
        this.estado = Objects.requireNonNull(estado);
    }

    public void setAdvanceNotificationSent(boolean notificacionAnticipadaEnviada) {
        this.notificacionAnticipadaEnviada = notificacionAnticipadaEnviada;
    }

    public void setDueNotificationSent(boolean vencimientoNotificado) {
        this.vencimientoNotificado = vencimientoNotificado;
    }

    public EstadoRecordatorio getDisplayStatus(LocalDateTime ahora) {
        if (estado == EstadoRecordatorio.COMPLETADO) {
            return EstadoRecordatorio.COMPLETADO;
        }
        return !ahora.isBefore(fechaHoraVencimiento) ? EstadoRecordatorio.VENCIDO : EstadoRecordatorio.PENDIENTE;
    }
}
