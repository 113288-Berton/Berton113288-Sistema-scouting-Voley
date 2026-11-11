package ar.edu.utn.frc.tup.lc.iii.repositories;

import ar.edu.utn.frc.tup.lc.iii.entities.Jugador;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface JugadorRepository extends JpaRepository<Jugador, Long> {
    List<Jugador> findByEquipoIdOrderByNumeroCamiseta(Long equipoId);
    boolean existsByEquipoIdAndNumeroCamiseta(Long equipoId, Integer numeroCamiseta);
    boolean existsByEquipoIdAndNumeroCamisetaAndIdNot(Long equipoId, Integer numeroCamiseta, Long id);
    Optional<Jugador> findByIdAndEquipoId(Long id, Long equipoId);
}
