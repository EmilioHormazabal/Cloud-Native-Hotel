package Hotel.reserva.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ServicioInfo(
        Integer id,
        String nombre,
        String tipoServicio,
        Integer precio,
        Integer capacidad,
        Boolean disponible) {
}
