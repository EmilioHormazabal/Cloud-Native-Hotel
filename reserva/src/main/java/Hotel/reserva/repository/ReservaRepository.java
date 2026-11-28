package Hotel.reserva.repository;

import Hotel.reserva.entity.Reserva;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReservaRepository extends JpaRepository<Reserva, Integer>{

    List<Reserva> findByIdUsuario(Integer idUsuario);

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
