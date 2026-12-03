package Hotel.reserva.service;

import Hotel.reserva.dto.ReservaEvent;
import Hotel.reserva.entity.OutboxEvent;
import Hotel.reserva.entity.Reserva;
import Hotel.reserva.messaging.KafkaEventPublisher;
import Hotel.reserva.messaging.ReservaEventPublisher;
import Hotel.reserva.repository.OutboxEventRepository;
import Hotel.reserva.repository.ReservaRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);
    private static final int MAX_INTENTOS = 10;
    private static final long BASE_BACKOFF_SEGUNDOS = 2;

    private final OutboxEventRepository outbox;
    private final ReservaRepository reservas;
    private final ReservaEventPublisher rabbitPublisher;
    private final KafkaEventPublisher kafkaPublisher;
    private final ObjectMapper objectMapper;

    public OutboxRelay(OutboxEventRepository outbox, ReservaRepository reservas,
            ReservaEventPublisher rabbitPublisher, KafkaEventPublisher kafkaPublisher,
            ObjectMapper objectMapper) {
        this.outbox = outbox;
        this.reservas = reservas;
        this.rabbitPublisher = rabbitPublisher;
        this.kafkaPublisher = kafkaPublisher;
        this.objectMapper = objectMapper;
    }

    @Scheduled(
            fixedDelayString = "${hotel.outbox.fixed-delay-ms:2000}",
            initialDelayString = "${hotel.outbox.initial-delay-ms:2000}")
    public void procesar() {
        List<OutboxEvent> pendientes = outbox
                .findTop50ByEstadoInAndProximoIntentoLessThanEqualOrderByIdAsc(
                        List.of(OutboxEvent.PENDIENTE, OutboxEvent.FALLIDO), LocalDateTime.now(ZoneOffset.UTC));
        for (OutboxEvent evento : pendientes) {
            procesar(evento);
        }
    }

    private void procesar(OutboxEvent evento) {
        try {
            if (OutboxEvent.RESERVA_CANCELADA.equals(evento.getTipo())) {
                publicarCancelacion(evento);
                return;
            }
            Reserva reserva = reservas.findById(evento.getReservaId()).orElse(null);
            if (reserva == null) {
                agotar(evento, "La reserva ya no existe");
                return;
            }
            if (OutboxEvent.RESERVA_CREADA.equals(evento.getTipo())) {
                rabbitPublisher.enviarReservaCreada(reserva);
                kafkaPublisher.enviarReservaCreada(reserva);
            } else if (OutboxEvent.PAGO_CONFIRMADO.equals(evento.getTipo())) {
                kafkaPublisher.enviarPago(reserva);
            } else {
                agotar(evento, "Tipo de evento desconocido");
                return;
            }
            marcarEnviado(evento);
        } catch (Exception e) {
            evento.setIntentos(evento.getIntentos() + 1);
            evento.setEstado(evento.getIntentos() >= MAX_INTENTOS
                    ? OutboxEvent.AGOTADO
                    : OutboxEvent.FALLIDO);
            long espera = Math.min(60, BASE_BACKOFF_SEGUNDOS * (1L << Math.min(evento.getIntentos(), 5)));
            evento.setProximoIntento(LocalDateTime.now(ZoneOffset.UTC).plusSeconds(espera));
            outbox.save(evento);
            log.warn("Outbox evento id={} tipo={} fallo intento {}/{}: {}",
                    evento.getId(), evento.getTipo(), evento.getIntentos(), MAX_INTENTOS, e.getMessage());
        }
    }

    private void publicarCancelacion(OutboxEvent evento) {
        String payload = evento.getPayload();
        if (payload == null || payload.isBlank()) {
            agotar(evento, "Evento de cancelacion sin payload");
            return;
        }
        ReservaEvent cancelacion;
        try {
            cancelacion = objectMapper.readValue(payload, ReservaEvent.class);
        } catch (JsonProcessingException e) {
            agotar(evento, "Payload de cancelacion invalido: " + e.getOriginalMessage());
            return;
        }
        if (cancelacion.reservaId() == null) {
            agotar(evento, "Payload de cancelacion sin reservaId");
            return;
        }
        kafkaPublisher.enviarReservaCancelada(cancelacion);
        marcarEnviado(evento);
    }

    private void marcarEnviado(OutboxEvent evento) {
        evento.setEstado(OutboxEvent.ENVIADO);
        evento.setEnviadoEn(LocalDateTime.now(ZoneOffset.UTC));
        outbox.save(evento);
    }

    private void agotar(OutboxEvent evento, String motivo) {
        evento.setEstado(OutboxEvent.AGOTADO);
        outbox.save(evento);
        log.error("Outbox evento id={} agotado: {}", evento.getId(), motivo);
    }
}
