package Hotel.reserva.controller;

import Hotel.reserva.client.ServicioInfo;
import Hotel.reserva.dto.EventoReservaView;
import Hotel.reserva.dto.PagoRequest;
import Hotel.reserva.dto.ReservaCreateRequest;
import Hotel.reserva.dto.ReservaSelfRequest;
import Hotel.reserva.dto.ReservaUpdateRequest;
import Hotel.reserva.entity.Reserva;
import Hotel.reserva.service.OutboxService;
import Hotel.reserva.service.ReservaOperacionService;
import Hotel.reserva.service.ReservaService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reserva")
public class ReservaController {

    private final ReservaService ser;
    private final ReservaOperacionService ops;
    private final OutboxService outbox;

    public ReservaController(ReservaService ser, ReservaOperacionService ops, OutboxService outbox) {
        this.ser = ser;
        this.ops = ops;
        this.outbox = outbox;
    }

    @PostMapping("/post")
    @PreAuthorize("hasRole('ADMIN')")
    public Reserva rc_guardar(@RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody ReservaCreateRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        return ops.crearAdmin(req, idempotencyKey, jwt.getTokenValue());
    }

    @PostMapping("/self")
    public Reserva rc_guardarSelf(@Valid @RequestBody ReservaSelfRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        return ops.crearSelf(req, jwt.getTokenValue());
    }

    @GetMapping("/get/{id}")
    public Reserva rc_recuperar(@PathVariable Integer id,
            @AuthenticationPrincipal Jwt jwt,
            Authentication auth) {
        return ops.recuperarPara(id, jwt.getTokenValue(), esAdmin(auth));
    }

    @GetMapping("/{id}/eventos")
    public List<EventoReservaView> rc_eventos(@PathVariable Integer id,
            @AuthenticationPrincipal Jwt jwt,
            Authentication auth) {
        return ops.eventosPara(id, jwt.getTokenValue(), esAdmin(auth));
    }

    @GetMapping("/list")
    @PreAuthorize("hasRole('ADMIN')")
    public List<Reserva> rc_listar() {
        return ser.r_listar();
    }

    @GetMapping("/outbox/resumen")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> rc_outbox() {
        return outbox.resumen();
    }

    @GetMapping("/usuario/{idUsuario}")
    public List<Reserva> rc_listar_por_usuario(@PathVariable Integer idUsuario,
            @AuthenticationPrincipal Jwt jwt,
            Authentication auth) {
        return ops.listarPara(idUsuario, jwt.getTokenValue(), esAdmin(auth));
    }

    @GetMapping("/disponibles")
    public List<ServicioInfo> rc_disponibles(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaReserva,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaTermino,
            @AuthenticationPrincipal Jwt jwt) {
        return ops.disponibles(fechaReserva, fechaTermino, jwt.getTokenValue());
    }

    @PutMapping("/put/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Reserva rc_modificar(@PathVariable Integer id,
            @Valid @RequestBody ReservaUpdateRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        return ops.modificarAdmin(id, req, jwt.getTokenValue());
    }

    @PutMapping("/{id}/pago")
    @PreAuthorize("hasRole('ADMIN')")
    public Reserva rc_confirmarPago(@PathVariable Integer id, @Valid @RequestBody PagoRequest req) {
        return ser.r_confirmarPago(id, req);
    }

    @PutMapping("/{id}/pago/self")
    public Reserva rc_confirmarPagoSelf(@PathVariable Integer id, @Valid @RequestBody PagoRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        return ops.pagarSelf(id, req, jwt.getTokenValue());
    }

    @DeleteMapping("/{id}/self")
    public Boolean rc_cancelarSelf(@PathVariable Integer id, @AuthenticationPrincipal Jwt jwt) {
        return ops.cancelarSelf(id, jwt.getTokenValue());
    }

    @DeleteMapping("/delete/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Boolean rc_eliminar(@PathVariable Integer id) {
        return ser.r_eliminar(id);
    }

    private boolean esAdmin(Authentication auth) {
        return auth.getAuthorities().stream()
                .anyMatch(autoridad -> "ROLE_ADMIN".equals(autoridad.getAuthority()));
    }
}
