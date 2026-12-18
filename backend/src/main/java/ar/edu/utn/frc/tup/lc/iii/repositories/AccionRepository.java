package ar.edu.utn.frc.tup.lc.iii.repositories;

import ar.edu.utn.frc.tup.lc.iii.entities.Accion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;

public interface AccionRepository extends JpaRepository<Accion, Long> {
    List<Accion> findBySetPartidoIdOrderByRegistradaEn(Long setId);
    @EntityGraph(attributePaths = {"setPartido", "equipo", "jugador", "habilidad", "evaluacion", "zonaCancha"})
    List<Accion> findBySetPartidoPartidoIdOrderBySetPartidoNumeroAscRegistradaEnAscIdAsc(Long partidoId);

    @EntityGraph(attributePaths = {"setPartido", "setPartido.partido", "setPartido.partido.equipoLocal", "setPartido.partido.equipoVisitante", "equipo", "jugador", "habilidad"})
    List<Accion> findBySetPartidoPartidoPropietarioIdAndActivaTrueAndJugadorIsNotNull(Long propietarioId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Accion> findBySetPartidoIdAndRallyClave(Long setId, String rallyClave);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    java.util.Optional<Accion> findByIdAndSetPartidoId(Long id, Long setId);
}
