package ar.edu.utn.frc.tup.lc.iii.repositories;

import ar.edu.utn.frc.tup.lc.iii.entities.Rotacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.List;

public interface RotacionRepository extends JpaRepository<Rotacion, Long> {
    List<Rotacion> findBySetPartidoIdAndEquipoIdOrderByNumero(Long setId, Long equipoId);
    long countBySetPartidoId(Long setId);
    @EntityGraph(attributePaths = {"jugadoresEnCancha", "jugadoresEnCancha.jugador", "equipo", "jugadorLibero"})
    List<Rotacion> findBySetPartidoIdAndNumeroGreaterThanOrderByNumeroAsc(Long setId, Integer numero);
}
