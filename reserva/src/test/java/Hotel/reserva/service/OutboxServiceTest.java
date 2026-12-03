package Hotel.reserva.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import Hotel.reserva.dto.EventoReservaView;
import Hotel.reserva.dto.ReservaEvent;
import Hotel.reserva.entity.OutboxEvent;
import Hotel.reserva.entity.Reserva;
import Hotel.reserva.repository.OutboxEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class OutboxServiceTest {

    private final OutboxEventRepository repo = mock(OutboxEventRepository.class);
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final OutboxService service = new OutboxService(repo, objectMapper);

    @Test
    void registraCancelacionConSnapshotYEventIdEstable() throws Exception {
        Reserva reserva = reserva();

        service.registrarCancelacion(reserva);

        ArgumentCaptor<OutboxEvent> captor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(repo).save(captor.capture());
        OutboxEvent evento = captor.getValue();
        assertEquals(OutboxEvent.RESERVA_CANCELADA, evento.getTipo());
        assertEquals(7, evento.getReservaId());
        assertEquals(OutboxEvent.PENDIENTE, evento.getEstado());
        assertNotNull(evento.getPayload());

        ReservaEvent payload = objectMapper.readValue(evento.getPayload(), ReservaEvent.class);
        assertNotNull(payload.eventId());
        assertEquals("RESERVA_CANCELADA", payload.eventType());
        assertEquals(7, payload.reservaId());
        assertEquals(9, payload.idUsuario());
        assertEquals("PENDIENTE", payload.estadoPago());
    }

    @Test
    void eventosDeReservaMapeaDestinoYEventId() throws Exception {
        ReservaEvent cancelacion = new ReservaEvent(
                "evt-cancel", "RESERVA_CANCELADA", "2026-11-30T00:00:00Z", 1,
                7, 9, "2026-12-01", "2026-12-03", "Doble", 2, 100000,
                "PENDIENTE", null);
        LocalDateTime ahora = LocalDateTime.now();
        OutboxEvent creada = new OutboxEvent(1L, 7, OutboxEvent.RESERVA_CREADA,
                OutboxEvent.ENVIADO, 0, ahora, ahora, ahora, null);
        OutboxEvent cancelada = new OutboxEvent(2L, 7, OutboxEvent.RESERVA_CANCELADA,
                OutboxEvent.ENVIADO, 0, ahora, ahora, ahora,
                objectMapper.writeValueAsString(cancelacion));
        when(repo.findByReservaIdOrderByIdAsc(7)).thenReturn(List.of(creada, cancelada));

        List<EventoReservaView> eventos = service.eventosDeReserva(7);

        assertEquals(2, eventos.size());
        assertEquals("Rabbit + Kafka", eventos.get(0).destino());
        assertEquals("evt-cancel", eventos.get(1).eventId());
        assertEquals(9, service.idUsuarioDeReserva(7));
    }

    private Reserva reserva() {
        Reserva reserva = new Reserva();
        reserva.setId(7);
        reserva.setIdUsuario(9);
        reserva.setFechaReserva("2026-12-01");
        reserva.setFechaTermino("2026-12-03");
        reserva.setTipoReserva("Doble");
        reserva.setCantidadPersonas(2);
        reserva.setValorFinal(100000);
        reserva.setEstadoPago(Reserva.ESTADO_PAGO_PENDIENTE);
        return reserva;
    }
}
