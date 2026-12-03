package Hotel.reserva.messaging;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import Hotel.reserva.dto.PagoEvent;
import Hotel.reserva.dto.ReservaEvent;
import Hotel.reserva.entity.Reserva;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

@ExtendWith(MockitoExtension.class)
class KafkaEventPublisherTest {

    @Mock
    private KafkaTemplate<Object, Object> kafkaTemplate;

    private KafkaEventPublisher publisher;

    @BeforeEach
    void armar() {
        publisher = new KafkaEventPublisher(kafkaTemplate, "reservas", "pagos");
    }

    @Test
    void publicaReservaConTopicKeyYDtoCorrectos() {
        when(kafkaTemplate.send(anyString(), anyString(), any()))
                .thenReturn(futuroCorrecto());
        Reserva reserva = reservaPendiente();

        publisher.publicarReservaCreada(reserva);

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(kafkaTemplate).send(eq("reservas"), eq("9"), captor.capture());
        ReservaEvent evento = assertInstanceOf(ReservaEvent.class, captor.getValue());
        assertNotNull(evento.eventId());
        assertEquals("RESERVA_CREADA", evento.eventType());
        assertEquals(7, evento.reservaId());
        assertEquals(9, evento.idUsuario());
        assertEquals(Reserva.ESTADO_PAGO_PENDIENTE, evento.estadoPago());
    }

    @Test
    void publicaPagoConTopicKeyYDtoCorrectos() {
        when(kafkaTemplate.send(anyString(), anyString(), any()))
                .thenReturn(futuroCorrecto());
        Reserva reserva = reservaPendiente();
        reserva.setEstadoPago(Reserva.ESTADO_PAGO_CONFIRMADO);
        reserva.setMetodoPago("TARJETA");
        reserva.setReferenciaPago("pago-123");

        publisher.publicarPago(reserva);

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(kafkaTemplate).send(eq("pagos"), eq("9"), captor.capture());
        PagoEvent evento = assertInstanceOf(PagoEvent.class, captor.getValue());
        assertEquals("PAGO_CONFIRMADO", evento.eventType());
        assertEquals("pago-123", evento.pagoId());
        assertEquals(7, evento.reservaId());
        assertEquals(9, evento.idUsuario());
        assertEquals(100000, evento.monto());
        assertEquals("TARJETA", evento.metodoPago());
        assertEquals(Reserva.ESTADO_PAGO_CONFIRMADO, evento.estadoPago());
    }

    @Test
    void publicaCancelacionEnTopicReservasConElEventoDelOutbox() {
        SendResult<Object, Object> resultado = mock(SendResult.class);
        when(resultado.getRecordMetadata()).thenReturn(mock(RecordMetadata.class));
        when(kafkaTemplate.send(anyString(), anyString(), any()))
                .thenReturn(CompletableFuture.completedFuture(resultado));
        ReservaEvent evento = new ReservaEvent("evt-c", "RESERVA_CANCELADA",
                Instant.now().toString(), 1, 7, 9, "2026-12-01", "2026-12-03",
                "Doble", 2, 100000, "PENDIENTE", null);

        publisher.enviarReservaCancelada(evento);

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(kafkaTemplate).send(eq("reservas"), eq("9"), captor.capture());
        assertSame(evento, captor.getValue());
    }

    @Test
    void usaLaMismaKeyDeUsuarioEnReservasYPagos() {
        when(kafkaTemplate.send(anyString(), anyString(), any()))
                .thenReturn(futuroCorrecto());
        Reserva reserva = reservaPendiente();

        publisher.publicarReservaCreada(reserva);
        publisher.publicarPago(reserva);

        verify(kafkaTemplate).send(eq("reservas"), eq("9"), any());
        verify(kafkaTemplate).send(eq("pagos"), eq("9"), any());
    }

    @Test
    void noPublicaReservaSinIdUsuario() {
        Reserva reserva = reservaPendiente();
        reserva.setIdUsuario(null);

        assertThrows(IllegalArgumentException.class, () -> publisher.publicarReservaCreada(reserva));
        verifyNoInteractions(kafkaTemplate);
    }

    @Test
    void noPublicaPagoSinIdUsuario() {
        Reserva reserva = reservaPendiente();
        reserva.setIdUsuario(null);

        assertThrows(IllegalArgumentException.class, () -> publisher.publicarPago(reserva));
        verifyNoInteractions(kafkaTemplate);
    }

    @Test
    void noEnviaCancelacionSinIdUsuario() {
        ReservaEvent evento = new ReservaEvent("evt-c", "RESERVA_CANCELADA",
                Instant.now().toString(), 1, 7, null, "2026-12-01", "2026-12-03",
                "Doble", 2, 100000, "PENDIENTE", null);

        assertThrows(IllegalArgumentException.class, () -> publisher.enviarReservaCancelada(evento));
        verifyNoInteractions(kafkaTemplate);
    }

    @Test
    void noPublicaConIdUsuarioNoPositivo() {
        Reserva reserva = reservaPendiente();
        reserva.setIdUsuario(0);

        assertThrows(IllegalArgumentException.class, () -> publisher.publicarReservaCreada(reserva));
        verifyNoInteractions(kafkaTemplate);
    }

    @Test
    void siKafkaFallaLaOperacionNoSePierde() {
        when(kafkaTemplate.send(anyString(), anyString(), any()))
                .thenThrow(new RuntimeException("kafka caido"));

        assertDoesNotThrow(() -> publisher.publicarReservaCreada(reservaPendiente()));
    }

    @Test
    void registraLaMetadataCuandoElEnvioEsExitoso() {
        SendResult<Object, Object> resultado = mock(SendResult.class);
        when(resultado.getRecordMetadata()).thenReturn(mock(RecordMetadata.class));
        when(kafkaTemplate.send(anyString(), anyString(), any()))
                .thenReturn(CompletableFuture.completedFuture(resultado));

        assertDoesNotThrow(() -> publisher.publicarReservaCreada(reservaPendiente()));
    }

    @Test
    void registraElFalloAsincronoCuandoElEnvioFalla() {
        when(kafkaTemplate.send(anyString(), anyString(), any()))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("kafka async caido")));

        assertDoesNotThrow(() -> publisher.publicarReservaCreada(reservaPendiente()));
    }

    @Test
    void usaPendienteCuandoElEstadoEsNulo() {
        when(kafkaTemplate.send(anyString(), anyString(), any()))
                .thenReturn(futuroCorrecto());
        Reserva reserva = reservaPendiente();
        reserva.setEstadoPago(null);

        publisher.publicarReservaCreada(reserva);

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(kafkaTemplate).send(eq("reservas"), eq("9"), captor.capture());
        ReservaEvent evento = assertInstanceOf(ReservaEvent.class, captor.getValue());
        assertEquals(Reserva.ESTADO_PAGO_PENDIENTE, evento.estadoPago());
    }

    @Test
    void usaPendienteCuandoElEstadoEstaEnBlanco() {
        when(kafkaTemplate.send(anyString(), anyString(), any()))
                .thenReturn(futuroCorrecto());
        Reserva reserva = reservaPendiente();
        reserva.setEstadoPago(" ");

        publisher.publicarReservaCreada(reserva);

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(kafkaTemplate).send(eq("reservas"), eq("9"), captor.capture());
        ReservaEvent evento = assertInstanceOf(ReservaEvent.class, captor.getValue());
        assertEquals(Reserva.ESTADO_PAGO_PENDIENTE, evento.estadoPago());
    }

    private Reserva reservaPendiente() {
        Reserva reserva = new Reserva();
        reserva.setId(7);
        reserva.setIdUsuario(9);
        reserva.setFechaReserva("2026-11-01");
        reserva.setFechaTermino("2026-11-05");
        reserva.setTipoReserva("Doble");
        reserva.setCantidadPersonas(2);
        reserva.setValorFinal(100000);
        return reserva;
    }

    private CompletableFuture<SendResult<Object, Object>> futuroCorrecto() {
        return CompletableFuture.completedFuture(null);
    }
}
