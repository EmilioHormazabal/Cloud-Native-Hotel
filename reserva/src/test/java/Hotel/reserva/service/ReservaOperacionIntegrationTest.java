package Hotel.reserva.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import Hotel.reserva.client.ServicioClient;
import Hotel.reserva.client.ServicioInfo;
import Hotel.reserva.client.UsuarioClient;
import Hotel.reserva.client.UsuarioMe;
import Hotel.reserva.dto.ReservaCreateRequest;
import Hotel.reserva.dto.ReservaSelfRequest;
import Hotel.reserva.entity.OutboxEvent;
import Hotel.reserva.entity.Reserva;
import Hotel.reserva.messaging.KafkaEventPublisher;
import Hotel.reserva.messaging.ReservaEventPublisher;
import Hotel.reserva.repository.OutboxEventRepository;
import Hotel.reserva.repository.ReservaRepository;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
@ActiveProfiles("test")
class ReservaOperacionIntegrationTest {

    private static final ZoneId ZONA_HOTEL = ZoneId.of("America/Santiago");

    @Autowired
    private ReservaOperacionService ops;

    @Autowired
    private ReservaRepository reservas;

    @Autowired
    private OutboxEventRepository outbox;

    @MockitoBean
    private UsuarioClient usuarioClient;

    @MockitoBean
    private ServicioClient servicioClient;

    @MockitoBean
    private KafkaEventPublisher kafkaEventPublisher;

    @MockitoBean
    private ReservaEventPublisher reservaEventPublisher;

    @Test
    void crearAdminConMismaIdempotencyKeyDevuelveLaReservaOriginal() {
        LocalDate inicio = LocalDate.now(ZONA_HOTEL).plusDays(10);
        LocalDate fin = inicio.plusDays(2);
        when(usuarioClient.obtenerPorId(2, "token")).thenReturn(new UsuarioMe(2));
        when(servicioClient.obtener(2, "token"))
                .thenReturn(new ServicioInfo(2, "Doble", "habitacion", 80000, 2, true));

        ReservaCreateRequest req = new ReservaCreateRequest(2, 2, inicio, fin, 2);
        Reserva primera = ops.crearAdmin(req, "retry-key", "token");
        Reserva segunda = ops.crearAdmin(req, "retry-key", "token");

        assertEquals(primera.getId(), segunda.getId());
        assertEquals(1, reservas.findAll().stream()
                .filter(r -> Integer.valueOf(2).equals(r.getIdServicio()))
                .filter(r -> inicio.toString().equals(r.getFechaReserva()))
                .count());
    }

    @Test
    void crearSelfPersisteReservaYCreaEventoOutboxPendiente() {
        LocalDate inicio = LocalDate.now(ZONA_HOTEL).plusDays(1);
        LocalDate fin = inicio.plusDays(2);
        when(usuarioClient.obtenerActual("token")).thenReturn(new UsuarioMe(2));
        when(servicioClient.obtener(1, "token"))
                .thenReturn(new ServicioInfo(1, "Suite", "habitacion", 50000, 3, true));

        Reserva reserva = ops.crearSelf(new ReservaSelfRequest(1, inicio, fin, 2), "token");

        assertNotNull(reserva.getId());
        assertTrue(reservas.findById(reserva.getId()).isPresent());
        assertEquals(2, reserva.getIdUsuario());
        assertEquals(1, reserva.getIdServicio());
        assertEquals("Suite", reserva.getTipoReserva());
        assertEquals(100000, reserva.getValorFinal());
        assertEquals(2, reserva.getNoches());

        List<OutboxEvent> eventos = outbox.findAll();
        assertTrue(eventos.stream().anyMatch(evento -> evento.getReservaId().equals(reserva.getId())
                && OutboxEvent.RESERVA_CREADA.equals(evento.getTipo())
                && OutboxEvent.PENDIENTE.equals(evento.getEstado())),
                "Debe existir un evento RESERVA_CREADA PENDIENTE para la reserva");
    }
}
