package Hotel.reserva.repository;

import Hotel.reserva.entity.Reserva;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReservaRepository extends JpaRepository<Reserva, Integer>{

    List<Reserva> findByIdUsuario(Integer idUsuario);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Reserva r where r.id = :id")
    Optional<Reserva> findByIdForUpdate(@Param("id") Integer id);

    @Query("""
            select r from Reserva r
            where r.idServicio = :idServicio
              and r.fechaReserva < :fechaTermino
              and r.fechaTermino > :fechaReserva
              and (:idExcluir is null or r.id <> :idExcluir)
            order by r.fechaReserva asc
            """)
    List<Reserva> findSolapadas(@Param("idServicio") Integer idServicio,
            @Param("fechaReserva") String fechaReserva,
            @Param("fechaTermino") String fechaTermino,
            @Param("idExcluir") Integer idExcluir);

    @Query("""
            select distinct r.idServicio from Reserva r
            where r.idServicio is not null
              and r.fechaReserva < :fechaTermino
              and r.fechaTermino > :fechaReserva
            """)
    List<Integer> findIdServiciosOcupados(@Param("fechaReserva") String fechaReserva,
            @Param("fechaTermino") String fechaTermino);
}
