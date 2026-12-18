package ar.edu.utn.frc.tup.lc.iii.repositories;

import ar.edu.utn.frc.tup.lc.iii.entities.Equipo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;

public interface EquipoRepository extends JpaRepository<Equipo, Long> {
    Optional<Equipo> findByNombreIgnoreCase(String nombre);
    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);
    List<Equipo> findAllByOrderByNombreAsc();
    List<Equipo> findAllByPropietarioIdOrderByNombreAsc(Long propietarioId);
    Optional<Equipo> findByIdAndPropietarioId(Long id, Long propietarioId);
    Optional<Equipo> findByNombreIgnoreCaseAndPropietarioId(String nombre, Long propietarioId);
    boolean existsByNombreIgnoreCaseAndPropietarioIdAndIdNot(String nombre, Long propietarioId, Long id);
}
