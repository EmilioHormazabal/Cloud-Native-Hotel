package Hotel.reserva.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import Hotel.reserva.client.ServicioClient;
import Hotel.reserva.client.UsuarioClient;
import Hotel.reserva.client.UsuarioMe;
import Hotel.reserva.dto.ReservaSelfRequest;
import Hotel.reserva.entity.Reserva;
import Hotel.reserva.exception.BusinessRuleException;
import Hotel.reserva.repository.IdempotencyRecordRepository;
import Hotel.reserva.repository.ReservaRepository;
import Hotel.reserva.service.OutboxService;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * Prueba de concurrencia de sobrebooking: dos peticiones simultáneas para la
 * misma habitacion y fechas deben dejar una sola reserva y una RES-004.
 */
@SpringBootTest
@ActiveProfiles({"test", "integration"})
class ReservaOverbookingConcurrencyTest {

    @Autowired
    private ReservaOperacionService servicio;

    @Autowired
    private ReservaRepository rep;

    @MockitoBean
    private ServicioClient servicioClient;

    @MockitoBean
    private UsuarioClient usuarioClient;

    @MockitoBean
    private OutboxService outboxService;

    @MockitoBean
    private IdempotencyRecordRepository idempotencyRecordRepository;

    private static final int ID_SERVICIO = 10;
    private static final LocalDate INICIO = LocalDate.of(2026, 12, 10);
    private static final LocalDate FIN = LocalDate.of(2026, 12, 12);
    private static final String TOKEN = "fake-token";

    @BeforeEach
    void setup() {
        Hotel.reserva.client.ServicioInfo servicioInfo = new Hotel.reserva.client.ServicioInfo(
                ID_SERVICIO, "Doble", "habitacion", 100000, 2, true);
        when(servicioClient.obtener(ID_SERVICIO, TOKEN)).thenReturn(servicioInfo);
        when(usuarioClient.obtenerActual(TOKEN)).thenReturn(new UsuarioMe(9));
    }

    @Test
    void solicitudesConcurrentesDejanUnaSolaReserva() throws Exception {
        rep.deleteAll();

        int hilos = 10;
        ExecutorService executor = Executors.newFixedThreadPool(hilos);
        List<Future<Reserva>> exitosos = new ArrayList<>();
        List<Throwable> fallos = new ArrayList<>();
        AtomicInteger res404 = new AtomicInteger(0);

        List<Callable<Reserva>> tareas = new ArrayList<>();
        for (int i = 0; i < hilos; i++) {
            tareas.add(() -> {
                try {
                    ReservaSelfRequest req = new ReservaSelfRequest(ID_SERVICIO, INICIO, FIN, 2);
                    return servicio.crearSelf(req, TOKEN);
                } catch (BusinessRuleException e) {
                    if ("RES-004".equals(e.getCode())) {
                        res404.incrementAndGet();
                    }
                    return null;
                }
            });
        }

        List<Future<Reserva>> resultados = executor.invokeAll(tareas);
        executor.shutdown();

        int creadasExitosas = 0;
        for (Future<Reserva> f : resultados) {
            Reserva r = f.get();
            if (r != null) {
                creadasExitosas++;
            }
        }

        assertEquals(1, creadasExitosas, "Debe crearse exactamente una reserva");
        assertEquals(hilos - 1, res404.get(),
                "Las demás solicitudes deben fallar con RES-004");
        assertEquals(1, rep.count(), "Debe existir una sola fila en la base de datos");
    }
}
