package ar.edu.utn.frc.tup.lc.iii.repositories;

import ar.edu.utn.frc.tup.lc.iii.entities.Partido;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PartidoRepository extends JpaRepository<Partido, Long> {
    java.util.List<Partido> findAllByPropietarioIdOrderByFechaHoraDesc(Long propietarioId);
    java.util.Optional<Partido> findByIdAndPropietarioId(Long id, Long propietarioId);
}
