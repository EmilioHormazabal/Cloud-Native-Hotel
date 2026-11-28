package Hotel.reserva.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import Hotel.reserva.entity.Reserva;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
class ReservaRepositoryTest {

    @Autowired
    private ReservaRepository rep;

    private Reserva reserva1;
    private Reserva reserva2;

    @BeforeEach
    void setUp() {
        reserva1 = rep.save(reserva(1, 1, "2026-12-01", "2026-12-03"));
        reserva2 = rep.save(reserva(2, 2, "2026-12-02", "2026-12-04"));
    }

    @Test
    void reservaContiguaNoSeSolapa() {
        assertTrue(rep.findSolapadas(1, "2026-12-03", "2026-12-05", null).isEmpty());
    }

    @Test
    void reservaParcialSeSolapa() {
        List<Reserva> solapadas = rep.findSolapadas(1, "2026-12-02", "2026-12-04", null);

        assertEquals(1, solapadas.size());
        assertEquals(reserva1.getId(), solapadas.get(0).getId());
    }

    @Test
    void reservaIdenticaSeSolapa() {
        assertEquals(1, rep.findSolapadas(1, "2026-12-01", "2026-12-03", null).size());
    }

    @Test
    void autoExclusionNoDevuelveLaMismaReserva() {
        assertTrue(rep.findSolapadas(1, "2026-12-01", "2026-12-03", reserva1.getId()).isEmpty());
    }

    @Test
    void otraHabitacionNoSeSolapa() {
        assertTrue(rep.findSolapadas(3, "2026-12-01", "2026-12-03", null).isEmpty());
    }

    @Test
    void serviciosOcupadosEnRangoSoloDevuelveLosSolapados() {
        assertEquals(List.of(1), rep.findIdServiciosOcupados("2026-12-01", "2026-12-02"));
        assertEquals(List.of(2), rep.findIdServiciosOcupados("2026-12-03", "2026-12-05"));
    }

    @Test
    void serviciosOcupadosIgnoraReservasSinServicio() {
        Reserva legacy = new Reserva();
        legacy.setIdUsuario(1);
        legacy.setFechaReserva("2026-12-10");
        legacy.setFechaTermino("2026-12-12");
        legacy.setTipoReserva("Legacy");
        legacy.setCantidadPersonas(1);
        legacy.setValorFinal(1000);
        rep.save(legacy);

        assertTrue(rep.findIdServiciosOcupados("2026-12-10", "2026-12-12").isEmpty());
    }

    private Reserva reserva(int idServicio, int idUsuario, String inicio, String fin) {
        Reserva reserva = new Reserva();
        reserva.setIdServicio(idServicio);
        reserva.setIdUsuario(idUsuario);
        reserva.setFechaReserva(inicio);
        reserva.setFechaTermino(fin);
        reserva.setTipoReserva("Habitacion");
        reserva.setCantidadPersonas(1);
        reserva.setValorFinal(50000);
        return reserva;
    }
}
