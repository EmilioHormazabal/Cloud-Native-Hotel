package Hotel.reserva.service;

import Hotel.reserva.client.ServicioClient;
import Hotel.reserva.client.ServicioInfo;
import Hotel.reserva.client.UsuarioClient;
import Hotel.reserva.client.UsuarioMe;
import Hotel.reserva.dto.EventoReservaView;
import Hotel.reserva.dto.PagoRequest;
import Hotel.reserva.dto.ReservaCreateRequest;
import Hotel.reserva.dto.ReservaSelfRequest;
import Hotel.reserva.dto.ReservaUpdateRequest;
import Hotel.reserva.entity.Reserva;
import Hotel.reserva.exception.BusinessRuleException;
import Hotel.reserva.exception.EntidadNoEncontradaException;
import Hotel.reserva.repository.ReservaRepository;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class ReservaOperacionService {

    public static final int MAX_NOCHES = 30;
    private static final ZoneId ZONA_HOTEL = ZoneId.of("America/Santiago");

    private final ReservaRepository rep;
    private final ReservaService reservaService;
    private final UsuarioClient usuarioClient;
    private final ServicioClient servicioClient;
    private final OutboxService outbox;
    private final TransactionTemplate transactionTemplate;

    public ReservaOperacionService(ReservaRepository rep, ReservaService reservaService,
            UsuarioClient usuarioClient, ServicioClient servicioClient, OutboxService outbox,
            TransactionTemplate transactionTemplate) {
        this.rep = rep;
        this.reservaService = reservaService;
        this.usuarioClient = usuarioClient;
        this.servicioClient = servicioClient;
        this.outbox = outbox;
        this.transactionTemplate = transactionTemplate;
    }

    // synchronized + TransactionTemplate mantiene el lock hasta el commit.
    // Sigue sin ser distribuido: la limitacion de una sola instancia se mantiene.
    public synchronized Reserva crearSelf(ReservaSelfRequest req, String token) {
        return transactionTemplate.execute(status -> {
            validarEstadia(req.fechaReserva(), req.fechaTermino());
            UsuarioMe usuario = usuarioClient.obtenerActual(token);
            return crear(req.idServicio(), usuario.id(), req.fechaReserva(), req.fechaTermino(),
                    req.cantidadPersonas(), token, null);
        });
    }

    public synchronized Reserva crearAdmin(ReservaCreateRequest req, String idempotencyKey, String token) {
        return transactionTemplate.execute(status -> {
            validarEstadia(req.fechaReserva(), req.fechaTermino());
            usuarioClient.obtenerPorId(req.idUsuario(), token);
            return crear(req.idServicio(), req.idUsuario(), req.fechaReserva(), req.fechaTermino(),
                    req.cantidadPersonas(), token, idempotencyKey);
        });
    }

    public synchronized Reserva modificarAdmin(Integer id, ReservaUpdateRequest req, String token) {
        return transactionTemplate.execute(status -> {
            int noches = validarEstadia(req.fechaReserva(), req.fechaTermino());
            Reserva reserva = reservaService.r_recuperar(id);
            ServicioInfo servicio = servicioClient.obtener(req.idServicio(), token);
            validarServicio(servicio, req.cantidadPersonas());
            validarSolapamiento(req.idServicio(), req.fechaReserva(), req.fechaTermino(), id);
            reserva.setIdServicio(req.idServicio());
            reserva.setFechaReserva(req.fechaReserva().toString());
            reserva.setFechaTermino(req.fechaTermino().toString());
            reserva.setTipoReserva(servicio.nombre());
            reserva.setCantidadPersonas(req.cantidadPersonas());
            reserva.setValorFinal(valorFinal(servicio, noches));
            return rep.save(reserva);
        });
    }

    public Reserva pagarSelf(Integer id, PagoRequest req, String token) {
        Reserva reserva = reservaService.r_recuperar(id);
        UsuarioMe usuario = usuarioClient.obtenerActual(token);
        if (!Objects.equals(reserva.getIdUsuario(), usuario.id())) {
            throw new BusinessRuleException("AUTH-003", HttpStatus.FORBIDDEN,
                    "No autorizado para pagar esta reserva");
        }
        return reservaService.r_confirmarPago(id, req);
    }

    public Boolean cancelarSelf(Integer id, String token) {
        Reserva reserva = reservaService.r_recuperar(id);
        UsuarioMe usuario = usuarioClient.obtenerActual(token);
        if (!Objects.equals(reserva.getIdUsuario(), usuario.id())) {
            throw new BusinessRuleException("AUTH-003", HttpStatus.FORBIDDEN,
                    "No autorizado para cancelar esta reserva");
        }
        if (Reserva.ESTADO_PAGO_CONFIRMADO.equals(reserva.getEstadoPago())) {
            throw new BusinessRuleException("RES-013", HttpStatus.CONFLICT,
                    "La reserva ya esta pagada y no se puede cancelar");
        }
        return reservaService.r_cancelar(id);
    }

    public Reserva recuperarPara(Integer id, String token, boolean esAdmin) {
        Reserva reserva = reservaService.r_recuperar(id);
        if (!esAdmin && !Objects.equals(reserva.getIdUsuario(), usuarioClient.obtenerActual(token).id())) {
            throw new BusinessRuleException("AUTH-003", HttpStatus.FORBIDDEN,
                    "No autorizado para ver esta reserva");
        }
        return reserva;
    }

    public List<EventoReservaView> eventosPara(Integer id, String token, boolean esAdmin) {
        try {
            Reserva reserva = reservaService.r_recuperar(id);
            if (!esAdmin && !Objects.equals(reserva.getIdUsuario(), usuarioClient.obtenerActual(token).id())) {
                throw new BusinessRuleException("AUTH-003", HttpStatus.FORBIDDEN,
                        "No autorizado para ver los eventos de esta reserva");
            }
            return outbox.eventosDeReserva(id);
        } catch (EntidadNoEncontradaException e) {
            List<EventoReservaView> eventos = outbox.eventosDeReserva(id);
            if (eventos.isEmpty()) {
                throw e;
            }
            if (!esAdmin) {
                Integer idUsuario = outbox.idUsuarioDeReserva(id);
                if (idUsuario == null
                        || !Objects.equals(idUsuario, usuarioClient.obtenerActual(token).id())) {
                    throw new BusinessRuleException("AUTH-003", HttpStatus.FORBIDDEN,
                            "No autorizado para ver los eventos de esta reserva");
                }
            }
            return eventos;
        }
    }

    public List<Reserva> listarPara(Integer idUsuario, String token, boolean esAdmin) {
        if (!esAdmin && !Objects.equals(idUsuario, usuarioClient.obtenerActual(token).id())) {
            throw new BusinessRuleException("AUTH-003", HttpStatus.FORBIDDEN,
                    "No autorizado para ver estas reservas");
        }
        return reservaService.r_listar_por_usuario(idUsuario);
    }

    public List<ServicioInfo> disponibles(LocalDate fechaReserva, LocalDate fechaTermino, String token) {
        validarEstadia(fechaReserva, fechaTermino);
        Set<Integer> ocupados = new HashSet<>(
                rep.findIdServiciosOcupados(fechaReserva.toString(), fechaTermino.toString()));
        return servicioClient.listar(token).stream()
                .filter(s -> "habitacion".equalsIgnoreCase(s.tipoServicio()))
                .filter(s -> Boolean.TRUE.equals(s.disponible()))
                .filter(s -> s.precio() != null && s.precio() > 0)
                .filter(s -> !ocupados.contains(s.id()))
                .toList();
    }

    private Reserva crear(Integer idServicio, Integer idUsuario, LocalDate inicio, LocalDate fin,
            Integer cantidadPersonas, String token, String idempotencyKey) {
        int noches = validarEstadia(inicio, fin);
        ServicioInfo servicio = servicioClient.obtener(idServicio, token);
        validarServicio(servicio, cantidadPersonas);
        Reserva borrador = construir(idUsuario, servicio, inicio, fin, cantidadPersonas, noches);
        Reserva previa = reservaService.r_buscarIdempotente(idempotencyKey, borrador);
        if (previa != null) {
            return previa;
        }
        validarSolapamiento(idServicio, inicio, fin, null);
        return reservaService.r_guardar(borrador, idempotencyKey);
    }

    private void validarServicio(ServicioInfo servicio, Integer cantidadPersonas) {
        if (!"habitacion".equalsIgnoreCase(servicio.tipoServicio())) {
            throw new BusinessRuleException("RES-007", HttpStatus.CONFLICT,
                    "Solo se pueden reservar habitaciones");
        }
        if (!Boolean.TRUE.equals(servicio.disponible())) {
            throw new BusinessRuleException("RES-007", HttpStatus.CONFLICT,
                    "La habitacion no esta disponible");
        }
        if (servicio.precio() == null || servicio.precio() <= 0) {
            throw new BusinessRuleException("RES-009", HttpStatus.BAD_REQUEST,
                    "La habitacion no tiene un precio valido");
        }
        if (servicio.capacidad() != null && cantidadPersonas > servicio.capacidad()) {
            throw new BusinessRuleException("RES-008", HttpStatus.BAD_REQUEST,
                    "La cantidad de personas supera la capacidad de la habitacion");
        }
    }

    private int validarEstadia(LocalDate inicio, LocalDate fin) {
        long noches = ChronoUnit.DAYS.between(inicio, fin);
        if (noches <= 0) {
            throw new BusinessRuleException("RES-005", HttpStatus.BAD_REQUEST,
                    "La fecha de termino debe ser posterior a la fecha de reserva");
        }
        if (inicio.isBefore(LocalDate.now(ZONA_HOTEL))) {
            throw new BusinessRuleException("RES-012", HttpStatus.BAD_REQUEST,
                    "La fecha de reserva no puede estar en el pasado");
        }
        if (noches > MAX_NOCHES) {
            throw new BusinessRuleException("RES-006", HttpStatus.BAD_REQUEST,
                    "La estadia no puede superar las " + MAX_NOCHES + " noches");
        }
        return (int) noches;
    }

    private void validarSolapamiento(Integer idServicio, LocalDate inicio, LocalDate fin, Integer idExcluir) {
        List<Reserva> conflictos = rep.findSolapadas(idServicio, inicio.toString(), fin.toString(), idExcluir);
        if (!conflictos.isEmpty()) {
            Reserva conflicto = conflictos.get(0);
            throw new BusinessRuleException("RES-004", HttpStatus.CONFLICT,
                    "La habitacion ya esta reservada del " + conflicto.getFechaReserva()
                            + " al " + conflicto.getFechaTermino() + " (reserva #" + conflicto.getId() + ")");
        }
    }

    private Reserva construir(Integer idUsuario, ServicioInfo servicio, LocalDate inicio, LocalDate fin,
            Integer cantidadPersonas, int noches) {
        Reserva reserva = new Reserva();
        reserva.setIdUsuario(idUsuario);
        reserva.setIdServicio(servicio.id());
        reserva.setFechaReserva(inicio.toString());
        reserva.setFechaTermino(fin.toString());
        reserva.setTipoReserva(servicio.nombre());
        reserva.setCantidadPersonas(cantidadPersonas);
        reserva.setValorFinal(valorFinal(servicio, noches));
        return reserva;
    }

    private Integer valorFinal(ServicioInfo servicio, int noches) {
        try {
            return Math.multiplyExact(servicio.precio(), noches);
        } catch (ArithmeticException e) {
            throw new BusinessRuleException("RES-009", HttpStatus.BAD_REQUEST,
                    "El valor de la reserva excede el maximo permitido", e);
        }
    }
}
