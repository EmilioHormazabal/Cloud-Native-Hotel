package Hotel.reserva.dto;

import java.time.LocalDateTime;

public record EventoReservaView(
        Long id,
        String tipo,
        String estado,
        int intentos,
        LocalDateTime creadoEn,
        LocalDateTime enviadoEn,
        String destino,
        String eventId) {
}
