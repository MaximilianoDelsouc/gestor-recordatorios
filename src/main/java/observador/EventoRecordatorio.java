package observador;

import java.time.LocalDateTime;
import java.util.Objects;

public record EventoRecordatorio(
        String reminderId,
        String title,
        String description,
        LocalDateTime dueDateTime,
        TipoEventoRecordatorio eventType
) {
    public EventoRecordatorio {
        Objects.requireNonNull(reminderId);
        Objects.requireNonNull(title);
        Objects.requireNonNull(description);
        Objects.requireNonNull(dueDateTime);
        Objects.requireNonNull(eventType);
    }
}
