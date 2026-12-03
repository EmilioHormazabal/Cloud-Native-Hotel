package Hotel.reserva.service;

import Hotel.reserva.dto.EventoReservaView;
import Hotel.reserva.dto.ReservaEvent;
import Hotel.reserva.entity.OutboxEvent;
import Hotel.reserva.entity.Reserva;
import Hotel.reserva.repository.OutboxEventRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class OutboxService {

    private static final int VERSION_EVENTO = 1;

    private final OutboxEventRepository repo;
    private final ObjectMapper objectMapper;

    public OutboxService(OutboxEventRepository repo, ObjectMapper objectMapper) {
        this.repo = repo;
        this.objectMapper = objectMapper;
    }

    public void registrarReserva(Integer reservaId) {
        repo.save(nuevo(reservaId, OutboxEvent.RESERVA_CREADA, null));
    }

    public void registrarPago(Integer reservaId) {
        repo.save(nuevo(reservaId, OutboxEvent.PAGO_CONFIRMADO, null));
    }

    public void registrarCancelacion(Reserva reserva) {
        ReservaEvent evento = new ReservaEvent(
                UUID.randomUUID().toString(),
                OutboxEvent.RESERVA_CANCELADA,
                Instant.now().toString(),
                VERSION_EVENTO,
                reserva.getId(),
                reserva.getIdUsuario(),
                reserva.getFechaReserva(),
                reserva.getFechaTermino(),
                reserva.getTipoReserva(),
                reserva.getCantidadPersonas(),
                reserva.getValorFinal(),
                estadoPago(reserva),
                reserva.getReferenciaPago());
        try {
            repo.save(nuevo(reserva.getId(), OutboxEvent.RESERVA_CANCELADA,
                    objectMapper.writeValueAsString(evento)));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("No se pudo serializar el evento de cancelacion", e);
        }
    }

    public List<EventoReservaView> eventosDeReserva(Integer reservaId) {
        return repo.findByReservaIdOrderByIdAsc(reservaId).stream()
                .map(evento -> new EventoReservaView(
                        evento.getId(),
                        evento.getTipo(),
                        evento.getEstado(),
                        evento.getIntentos(),
                        evento.getCreadoEn(),
                        evento.getEnviadoEn(),
                        destino(evento.getTipo()),
                        eventId(evento.getPayload())))
                .toList();
    }

    public Integer idUsuarioDeReserva(Integer reservaId) {
        return repo.findByReservaIdOrderByIdAsc(reservaId).stream()
                .map(evento -> payload(evento.getPayload()))
                .filter(Objects::nonNull)
                .map(ReservaEvent::idUsuario)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    public Map<String, Object> resumen() {
        Map<String, Object> salida = new LinkedHashMap<>();
        salida.put("pendientes", repo.countByEstado(OutboxEvent.PENDIENTE));
        salida.put("fallidos", repo.countByEstado(OutboxEvent.FALLIDO));
        salida.put("enviados", repo.countByEstado(OutboxEvent.ENVIADO));
        salida.put("agotados", repo.countByEstado(OutboxEvent.AGOTADO));
        salida.put("ultimos", List.copyOf(repo.findTop10ByOrderByIdDesc()));
        return salida;
    }

    private ReservaEvent payload(String payload) {
        if (payload == null || payload.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(payload, ReservaEvent.class);
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    private String eventId(String payload) {
        ReservaEvent evento = payload(payload);
        return evento == null ? null : evento.eventId();
    }

    private String destino(String tipo) {
        return switch (tipo) {
            case OutboxEvent.RESERVA_CREADA -> "Rabbit + Kafka";
            case OutboxEvent.PAGO_CONFIRMADO -> "Kafka (pagos)";
            case OutboxEvent.RESERVA_CANCELADA -> "Kafka (reservas)";
            default -> "Desconocido";
        };
    }

    private OutboxEvent nuevo(Integer reservaId, String tipo, String payload) {
        LocalDateTime ahora = LocalDateTime.now(ZoneOffset.UTC);
        return new OutboxEvent(null, reservaId, tipo, OutboxEvent.PENDIENTE, 0, ahora, ahora, null, payload);
    }

    private String estadoPago(Reserva reserva) {
        return reserva.getEstadoPago() == null || reserva.getEstadoPago().isBlank()
                ? Reserva.ESTADO_PAGO_PENDIENTE
                : reserva.getEstadoPago();
    }
}
