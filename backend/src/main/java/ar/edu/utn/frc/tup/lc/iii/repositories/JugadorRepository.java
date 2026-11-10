package ar.edu.utn.frc.tup.lc.iii.repositories;

import ar.edu.utn.frc.tup.lc.iii.entities.Jugador;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JugadorRepository extends JpaRepository<Jugador, Long> {
    List<Jugador> findByEquipoIdOrderByNumeroCamiseta(Long equipoId);
    boolean existsByEquipoIdAndNumeroCamiseta(Long equipoId, Integer numeroCamiseta);
}
