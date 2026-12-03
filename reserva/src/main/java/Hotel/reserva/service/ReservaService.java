package Hotel.reserva.service;

import Hotel.reserva.dto.PagoRequest;
import Hotel.reserva.entity.IdempotencyRecord;
import Hotel.reserva.entity.Reserva;
import Hotel.reserva.exception.BusinessRuleException;
import Hotel.reserva.exception.EntidadNoEncontradaException;
import Hotel.reserva.repository.IdempotencyRecordRepository;
import Hotel.reserva.repository.ReservaRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReservaService {

    private final ReservaRepository rep;

    private final IdempotencyRecordRepository idempotency;

    private final OutboxService outbox;

    public ReservaService(ReservaRepository rep, IdempotencyRecordRepository idempotency, OutboxService outbox) {
        this.rep = rep;
        this.idempotency = idempotency;
        this.outbox = outbox;
    }

    public Reserva r_guardar(Reserva req){
        return r_guardar(req, null);
    }

    @Transactional
    public Reserva r_guardar(Reserva req, String idempotencyKey){
        Reserva previa = r_buscarIdempotente(idempotencyKey, req);
        if (previa != null) {
            return previa;
        }
        String hash = hash(req);
        req.setEstadoPago(Reserva.ESTADO_PAGO_PENDIENTE);
        req.setMetodoPago(null);
        req.setReferenciaPago(null);
        Reserva guardada = rep.save(req);
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            idempotency.save(new IdempotencyRecord(idempotencyKey, hash, guardada.getId(), LocalDateTime.now(ZoneOffset.UTC)));
        }
        outbox.registrarReserva(guardada.getId());
        return guardada;
    }

    public Reserva r_buscarIdempotente(String idempotencyKey, Reserva req) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return null;
        }
        if (idempotencyKey.length() > 100) {
            throw new BusinessRuleException("RES-003", HttpStatus.BAD_REQUEST,
                    "La cabecera Idempotency-Key no puede superar los 100 caracteres");
        }
        var previa = idempotency.findById(idempotencyKey);
        if (previa.isEmpty()) {
            return null;
        }
        if (!Objects.equals(previa.get().getRequestHash(), hash(req))) {
            throw new BusinessRuleException("RES-002", HttpStatus.CONFLICT,
                    "La Idempotency-Key ya fue usada con otra carga");
        }
        return r_recuperar(previa.get().getReservaId());
    }

    private String hash(Reserva req) {
        String canonical = String.join("|",
                Objects.toString(req.getIdUsuario(), ""),
                Objects.toString(req.getIdServicio(), ""),
                Objects.toString(req.getFechaReserva(), ""),
                Objects.toString(req.getFechaTermino(), ""),
                Objects.toString(req.getTipoReserva(), ""),
                Objects.toString(req.getCantidadPersonas(), ""),
                Objects.toString(req.getValorFinal(), ""));
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(canonical.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }

    public Reserva r_recuperar(Integer id){
        return rep.findById(id)
                .orElseThrow(() -> new EntidadNoEncontradaException("RES-001",
                        "No existe una reserva con id: " + id));
    }

    public List<Reserva> r_listar(){
        return rep.findAll();
    }

    public List<Reserva> r_listar_por_usuario(Integer idUsuario){
        return rep.findByIdUsuario(idUsuario);
    }

    public Reserva r_modificar(Integer id, Reserva req){
        Reserva r_mod = rep.findById(id)
                .orElseThrow(() -> new EntidadNoEncontradaException("RES-001",
                        "No existe una reserva con id: " + id));
        r_mod.setIdUsuario(req.getIdUsuario());
        r_mod.setFechaReserva(req.getFechaReserva());
        r_mod.setFechaTermino(req.getFechaTermino());
        r_mod.setTipoReserva(req.getTipoReserva());
        r_mod.setCantidadPersonas(req.getCantidadPersonas());
        r_mod.setValorFinal(req.getValorFinal());
        return rep.save(r_mod);
    }

    @Transactional
    public Reserva r_confirmarPago(Integer id, PagoRequest req){
        Reserva reserva = rep.findByIdForUpdate(id)
                .orElseThrow(() -> new EntidadNoEncontradaException("RES-001",
                        "No existe una reserva con id: " + id));
        if (Reserva.ESTADO_PAGO_CONFIRMADO.equals(reserva.getEstadoPago())) {
            return reserva;
        }
        reserva.setEstadoPago(Reserva.ESTADO_PAGO_CONFIRMADO);
        reserva.setMetodoPago(req.metodoPago());
        reserva.setReferenciaPago(UUID.randomUUID().toString());
        Reserva guardada = rep.save(reserva);
        outbox.registrarPago(guardada.getId());
        return guardada;
    }

    @Transactional
    public Boolean r_cancelar(Integer id){
        Reserva reserva = rep.findByIdForUpdate(id)
                .orElseThrow(() -> new EntidadNoEncontradaException("RES-001",
                        "No existe una reserva con id: " + id));
        if (Reserva.ESTADO_PAGO_CONFIRMADO.equals(reserva.getEstadoPago())) {
            throw new BusinessRuleException("RES-013", HttpStatus.CONFLICT,
                    "La reserva ya esta pagada y no se puede cancelar");
        }
        outbox.registrarCancelacion(reserva);
        rep.delete(reserva);
        return true;
    }

    @Transactional
    public Boolean r_eliminar(Integer id){
        Reserva reserva = rep.findByIdForUpdate(id)
                .orElseThrow(() -> new EntidadNoEncontradaException("RES-001",
                        "No existe una reserva con id: " + id));
        rep.delete(reserva);
        return true;
    }
}
