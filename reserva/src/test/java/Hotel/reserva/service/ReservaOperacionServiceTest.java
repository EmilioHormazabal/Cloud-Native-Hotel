package Hotel.reserva.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import Hotel.reserva.client.ServicioClient;
import Hotel.reserva.client.ServicioInfo;
import Hotel.reserva.client.UsuarioClient;
import Hotel.reserva.client.UsuarioMe;
import Hotel.reserva.dto.PagoRequest;
import Hotel.reserva.dto.EventoReservaView;
import Hotel.reserva.dto.ReservaCreateRequest;
import Hotel.reserva.dto.ReservaSelfRequest;
import Hotel.reserva.dto.ReservaUpdateRequest;
import Hotel.reserva.entity.Reserva;
import Hotel.reserva.exception.BusinessRuleException;
import Hotel.reserva.exception.EntidadNoEncontradaException;
import Hotel.reserva.repository.ReservaRepository;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

@ExtendWith(MockitoExtension.class)
class ReservaOperacionServiceTest {

    private static final ZoneId ZONA_HOTEL = ZoneId.of("America/Santiago");
    private static final LocalDate INICIO = LocalDate.now(ZONA_HOTEL).plusDays(1);
    private static final LocalDate FIN = INICIO.plusDays(2);
    private static final String INICIO_TEXTO = INICIO.toString();
    private static final String FIN_TEXTO = FIN.toString();

    @Mock
    private ReservaRepository rep;

    @Mock
    private ReservaService reservaService;

    @Mock
    private UsuarioClient usuarioClient;

    @Mock
    private ServicioClient servicioClient;

    @Mock
    private OutboxService outbox;

    @Mock
    private TransactionTemplate transactionTemplate;

    @InjectMocks
    private ReservaOperacionService service;

    @BeforeEach
    void ejecutarCallbacksTransaccionales() {
        lenient().when(transactionTemplate.execute(any())).thenAnswer(inv ->
                ((TransactionCallback<?>) inv.getArgument(0)).doInTransaction(new SimpleTransactionStatus()));
    }

    @Test
    void crearSelfCalculaUsuarioPrecioYNoches() {
        when(usuarioClient.obtenerActual("token")).thenReturn(new UsuarioMe(2));
        when(servicioClient.obtener(1, "token")).thenReturn(habitacion(1, 50000, 3, true));
        when(rep.findSolapadas(1, INICIO_TEXTO, FIN_TEXTO, null)).thenReturn(List.of());
        when(reservaService.r_guardar(any(Reserva.class), isNull())).thenAnswer(inv -> inv.getArgument(0));

        Reserva reserva = service.crearSelf(new ReservaSelfRequest(1, INICIO, FIN, 2), "token");

        assertEquals(2, reserva.getIdUsuario());
        assertEquals(1, reserva.getIdServicio());
        assertEquals("Habitacion 1", reserva.getTipoReserva());
        assertEquals(100000, reserva.getValorFinal());
        assertEquals(INICIO_TEXTO, reserva.getFechaReserva());
        assertEquals(FIN_TEXTO, reserva.getFechaTermino());
        assertEquals(2, reserva.getNoches());
    }

    @Test
    void crearAdminValidaUsuarioDelTokenAdmin() {
        when(usuarioClient.obtenerPorId(2, "token")).thenReturn(new UsuarioMe(2));
        when(servicioClient.obtener(1, "token")).thenReturn(habitacion(1, 50000, 3, true));
        when(rep.findSolapadas(1, INICIO_TEXTO, FIN_TEXTO, null)).thenReturn(List.of());
        when(reservaService.r_guardar(any(Reserva.class), eq("key"))).thenAnswer(inv -> inv.getArgument(0));

        Reserva reserva = service.crearAdmin(new ReservaCreateRequest(2, 1, INICIO, FIN, 2), "key", "token");

        assertEquals(2, reserva.getIdUsuario());
        assertEquals(100000, reserva.getValorFinal());
        verify(usuarioClient).obtenerPorId(2, "token");
    }

    @Test
    void crearAdminConIdempotencyKeyRepetidaDevuelveLaOriginalSinConsultarCatalogo() {
        Reserva previa = reserva(7, 2);
        when(usuarioClient.obtenerPorId(2, "token")).thenReturn(new UsuarioMe(2));
        when(reservaService.r_buscarIdempotente(eq("key"), any(Reserva.class))).thenReturn(previa);

        Reserva reserva = service.crearAdmin(new ReservaCreateRequest(2, 1, INICIO, FIN, 2), "key", "token");

        assertSame(previa, reserva);
        ArgumentCaptor<Reserva> captor = ArgumentCaptor.forClass(Reserva.class);
        verify(reservaService).r_buscarIdempotente(eq("key"), captor.capture());
        assertNull(captor.getValue().getTipoReserva());
        assertNull(captor.getValue().getValorFinal());
        verify(servicioClient, never()).obtener(any(), anyString());
        verify(rep, never()).findSolapadas(any(), anyString(), anyString(), any());
        verify(reservaService, never()).r_guardar(any(Reserva.class), anyString());
    }

    @Test
    void crearSelfMismoDiaDevuelveRes005() {
        BusinessRuleException error = assertThrows(BusinessRuleException.class,
                () -> service.crearSelf(new ReservaSelfRequest(1, INICIO, INICIO, 2), "token"));

        assertEquals("RES-005", error.getCode());
        assertEquals(HttpStatus.BAD_REQUEST, error.getHttpStatus());
    }

    @Test
    void crearSelfMasDeTreintaNochesDevuelveRes006() {
        BusinessRuleException error = assertThrows(BusinessRuleException.class,
                () -> service.crearSelf(new ReservaSelfRequest(1, INICIO, INICIO.plusDays(31), 2), "token"));

        assertEquals("RES-006", error.getCode());
        assertEquals(HttpStatus.BAD_REQUEST, error.getHttpStatus());
    }

    @Test
    void crearSelfFechaPasadaDevuelveRes012() {
        LocalDate pasado = LocalDate.of(2020, 1, 1);
        BusinessRuleException error = assertThrows(BusinessRuleException.class,
                () -> service.crearSelf(new ReservaSelfRequest(1, pasado, pasado.plusDays(1), 2), "token"));

        assertEquals("RES-012", error.getCode());
        assertEquals(HttpStatus.BAD_REQUEST, error.getHttpStatus());
    }

    @Test
    void crearSelfFechaHoyEnChileFunciona() {
        LocalDate hoy = LocalDate.now(ZONA_HOTEL);
        when(usuarioClient.obtenerActual("token")).thenReturn(new UsuarioMe(2));
        when(servicioClient.obtener(1, "token")).thenReturn(habitacion(1, 50000, 3, true));
        when(rep.findSolapadas(1, hoy.toString(), hoy.plusDays(2).toString(), null)).thenReturn(List.of());
        when(reservaService.r_guardar(any(Reserva.class), isNull())).thenAnswer(inv -> inv.getArgument(0));

        Reserva reserva = service.crearSelf(new ReservaSelfRequest(1, hoy, hoy.plusDays(2), 2), "token");

        assertEquals(hoy.toString(), reserva.getFechaReserva());
        assertEquals(2, reserva.getNoches());
        assertEquals(100000, reserva.getValorFinal());
    }

    @Test
    void crearSelfSolapadoDevuelveRes004ConDetalle() {
        when(usuarioClient.obtenerActual("token")).thenReturn(new UsuarioMe(2));
        when(servicioClient.obtener(1, "token")).thenReturn(habitacion(1, 50000, 3, true));
        when(rep.findSolapadas(1, INICIO_TEXTO, FIN_TEXTO, null)).thenReturn(List.of(conflicto(5)));

        BusinessRuleException error = assertThrows(BusinessRuleException.class,
                () -> service.crearSelf(new ReservaSelfRequest(1, INICIO, FIN, 2), "token"));

        assertEquals("RES-004", error.getCode());
        assertEquals(HttpStatus.CONFLICT, error.getHttpStatus());
        org.junit.jupiter.api.Assertions.assertTrue(error.getMessage().contains("reserva #5"));
    }

    @Test
    void crearSelfServicioNoHabitacionDevuelveRes007() {
        when(usuarioClient.obtenerActual("token")).thenReturn(new UsuarioMe(2));
        when(servicioClient.obtener(1, "token")).thenReturn(habitacion(1, 50000, 3, false));

        BusinessRuleException error = assertThrows(BusinessRuleException.class,
                () -> service.crearSelf(new ReservaSelfRequest(1, INICIO, FIN, 2), "token"));

        assertEquals("RES-007", error.getCode());
    }

    @Test
    void crearSelfPrecioCeroDevuelveRes009() {
        when(usuarioClient.obtenerActual("token")).thenReturn(new UsuarioMe(2));
        when(servicioClient.obtener(1, "token")).thenReturn(habitacion(1, 0, 3, true));

        BusinessRuleException error = assertThrows(BusinessRuleException.class,
                () -> service.crearSelf(new ReservaSelfRequest(1, INICIO, FIN, 2), "token"));

        assertEquals("RES-009", error.getCode());
    }

    @Test
    void crearSelfCapacidadExcedidaDevuelveRes008() {
        when(usuarioClient.obtenerActual("token")).thenReturn(new UsuarioMe(2));
        when(servicioClient.obtener(1, "token")).thenReturn(habitacion(1, 50000, 3, true));

        BusinessRuleException error = assertThrows(BusinessRuleException.class,
                () -> service.crearSelf(new ReservaSelfRequest(1, INICIO, FIN, 4), "token"));

        assertEquals("RES-008", error.getCode());
    }

    @Test
    void pagarSelfAjenoDevuelve403() {
        when(reservaService.r_recuperar(7)).thenReturn(reserva(7, 9));
        when(usuarioClient.obtenerActual("token")).thenReturn(new UsuarioMe(2));

        BusinessRuleException error = assertThrows(BusinessRuleException.class,
                () -> service.pagarSelf(7, new PagoRequest("TARJETA"), "token"));

        assertEquals("AUTH-003", error.getCode());
        assertEquals(HttpStatus.FORBIDDEN, error.getHttpStatus());
        verify(reservaService, never()).r_confirmarPago(any(), any());
    }

    @Test
    void pagarSelfPropioDelegaEnConfirmarPago() {
        when(reservaService.r_recuperar(7)).thenReturn(reserva(7, 2));
        when(usuarioClient.obtenerActual("token")).thenReturn(new UsuarioMe(2));
        when(reservaService.r_confirmarPago(eq(7), any(PagoRequest.class))).thenReturn(reserva(7, 2));

        service.pagarSelf(7, new PagoRequest("TARJETA"), "token");

        verify(reservaService).r_confirmarPago(eq(7), any(PagoRequest.class));
    }

    @Test
    void cancelarSelfPendienteDelegaEnCancelar() {
        when(reservaService.r_recuperar(7)).thenReturn(reserva(7, 2));
        when(usuarioClient.obtenerActual("token")).thenReturn(new UsuarioMe(2));
        when(reservaService.r_cancelar(7)).thenReturn(true);

        assertTrue(service.cancelarSelf(7, "token"));
        verify(reservaService).r_cancelar(7);
    }

    @Test
    void cancelarSelfAjenoDevuelve403() {
        when(reservaService.r_recuperar(7)).thenReturn(reserva(7, 9));
        when(usuarioClient.obtenerActual("token")).thenReturn(new UsuarioMe(2));

        BusinessRuleException error = assertThrows(BusinessRuleException.class,
                () -> service.cancelarSelf(7, "token"));

        assertEquals("AUTH-003", error.getCode());
        verify(reservaService, never()).r_cancelar(7);
    }

    @Test
    void cancelarSelfConfirmadaDevuelveRes013() {
        Reserva reserva = reserva(7, 2);
        reserva.setEstadoPago(Reserva.ESTADO_PAGO_CONFIRMADO);
        when(reservaService.r_recuperar(7)).thenReturn(reserva);
        when(usuarioClient.obtenerActual("token")).thenReturn(new UsuarioMe(2));

        BusinessRuleException error = assertThrows(BusinessRuleException.class,
                () -> service.cancelarSelf(7, "token"));

        assertEquals("RES-013", error.getCode());
        assertEquals(HttpStatus.CONFLICT, error.getHttpStatus());
        verify(reservaService, never()).r_cancelar(7);
    }

    @Test
    void recuperarParaPropietarioDevuelveReserva() {
        Reserva reserva = reserva(7, 2);
        when(reservaService.r_recuperar(7)).thenReturn(reserva);
        when(usuarioClient.obtenerActual("token")).thenReturn(new UsuarioMe(2));

        assertSame(reserva, service.recuperarPara(7, "token", false));
    }

    @Test
    void recuperarParaAjenoDevuelve403() {
        when(reservaService.r_recuperar(7)).thenReturn(reserva(7, 9));
        when(usuarioClient.obtenerActual("token")).thenReturn(new UsuarioMe(2));

        BusinessRuleException error = assertThrows(BusinessRuleException.class,
                () -> service.recuperarPara(7, "token", false));

        assertEquals("AUTH-003", error.getCode());
    }

    @Test
    void recuperarParaAdminNoConsultaUsuario() {
        Reserva reserva = reserva(7, 9);
        when(reservaService.r_recuperar(7)).thenReturn(reserva);

        assertSame(reserva, service.recuperarPara(7, "token", true));
        verifyNoInteractions(usuarioClient);
    }

    @Test
    void eventosParaPropioDevuelveEventos() {
        when(reservaService.r_recuperar(7)).thenReturn(reserva(7, 2));
        when(usuarioClient.obtenerActual("token")).thenReturn(new UsuarioMe(2));
        when(outbox.eventosDeReserva(7)).thenReturn(List.of(evento()));

        List<EventoReservaView> eventos = service.eventosPara(7, "token", false);

        assertEquals(1, eventos.size());
        assertEquals("Rabbit + Kafka", eventos.get(0).destino());
    }

    @Test
    void eventosParaAjenoDevuelve403() {
        when(reservaService.r_recuperar(7)).thenReturn(reserva(7, 9));
        when(usuarioClient.obtenerActual("token")).thenReturn(new UsuarioMe(2));

        BusinessRuleException error = assertThrows(BusinessRuleException.class,
                () -> service.eventosPara(7, "token", false));

        assertEquals("AUTH-003", error.getCode());
        verify(outbox, never()).eventosDeReserva(7);
    }

    @Test
    void eventosParaCanceladaPropiaValidaSnapshot() {
        when(reservaService.r_recuperar(7))
                .thenThrow(new EntidadNoEncontradaException("RES-001", "No existe"));
        when(outbox.eventosDeReserva(7)).thenReturn(List.of(evento()));
        when(outbox.idUsuarioDeReserva(7)).thenReturn(2);
        when(usuarioClient.obtenerActual("token")).thenReturn(new UsuarioMe(2));

        assertEquals(1, service.eventosPara(7, "token", false).size());
    }

    @Test
    void listarParaAjenoDevuelve403() {
        when(usuarioClient.obtenerActual("token")).thenReturn(new UsuarioMe(2));

        BusinessRuleException error = assertThrows(BusinessRuleException.class,
                () -> service.listarPara(9, "token", false));

        assertEquals("AUTH-003", error.getCode());
    }

    @Test
    void listarParaPropioDevuelveLista() {
        when(usuarioClient.obtenerActual("token")).thenReturn(new UsuarioMe(2));
        when(reservaService.r_listar_por_usuario(2)).thenReturn(List.of(reserva(7, 2)));

        assertEquals(1, service.listarPara(2, "token", false).size());
    }

    @Test
    void disponiblesExcluyeHabitacionesOcupadasYNoHabitaciones() {
        when(servicioClient.listar("token")).thenReturn(List.of(
                habitacion(1, 50000, 3, true),
                habitacion(2, 80000, 2, true),
                new ServicioInfo(3, "Spa", "recreativo", 10000, 1, true)));
        when(rep.findIdServiciosOcupados(INICIO_TEXTO, FIN_TEXTO)).thenReturn(List.of(1));

        List<ServicioInfo> disponibles = service.disponibles(INICIO, FIN, "token");

        assertEquals(1, disponibles.size());
        assertEquals(2, disponibles.get(0).id());
    }

    @Test
    void modificarAdminExcluyeLaPropiaReservaEnSolapamiento() {
        Reserva existente = reserva(5, 2);
        when(reservaService.r_recuperar(5)).thenReturn(existente);
        when(servicioClient.obtener(1, "token")).thenReturn(habitacion(1, 50000, 3, true));
        when(rep.findSolapadas(1, INICIO_TEXTO, FIN_TEXTO, 5)).thenReturn(List.of());
        when(rep.save(any(Reserva.class))).thenAnswer(inv -> inv.getArgument(0));

        Reserva modificada = service.modificarAdmin(5, new ReservaUpdateRequest(1, INICIO, FIN, 2), "token");

        verify(rep).findSolapadas(1, INICIO_TEXTO, FIN_TEXTO, 5);
        assertEquals("Habitacion 1", modificada.getTipoReserva());
        assertEquals(100000, modificada.getValorFinal());
    }

    private ServicioInfo habitacion(int id, int precio, int capacidad, boolean disponible) {
        return new ServicioInfo(id, "Habitacion " + id, "habitacion", precio, capacidad, disponible);
    }

    private EventoReservaView evento() {
        return new EventoReservaView(1L, "RESERVA_CREADA", "ENVIADO", 0,
                null, null, "Rabbit + Kafka", null);
    }

    private Reserva conflicto(int id) {
        Reserva reserva = reserva(id, 9);
        reserva.setFechaReserva(INICIO_TEXTO);
        reserva.setFechaTermino(FIN_TEXTO);
        return reserva;
    }

    private Reserva reserva(int id, int idUsuario) {
        Reserva reserva = new Reserva();
        reserva.setId(id);
        reserva.setIdUsuario(idUsuario);
        reserva.setIdServicio(1);
        reserva.setFechaReserva(INICIO_TEXTO);
        reserva.setFechaTermino(FIN_TEXTO);
        reserva.setTipoReserva("Habitacion");
        reserva.setCantidadPersonas(2);
        reserva.setValorFinal(100000);
        return reserva;
    }
}
