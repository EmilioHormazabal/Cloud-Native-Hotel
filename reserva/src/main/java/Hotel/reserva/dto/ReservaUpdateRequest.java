package Hotel.reserva.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;

public record ReservaUpdateRequest(
        @NotNull(message = "El idServicio es obligatorio")
        @Positive(message = "El idServicio debe ser mayor a 0")
        Integer idServicio,
        @NotNull(message = "La fecha de reserva es obligatoria")
        LocalDate fechaReserva,
        @NotNull(message = "La fecha de termino es obligatoria")
        LocalDate fechaTermino,
        @NotNull(message = "La cantidad de personas es obligatoria")
        @Positive(message = "La cantidad de personas debe ser mayor a 0")
        Integer cantidadPersonas) {
}
