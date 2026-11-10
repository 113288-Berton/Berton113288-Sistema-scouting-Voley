package ar.edu.utn.frc.tup.lc.iii.repositories;

import ar.edu.utn.frc.tup.lc.iii.entities.Accion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AccionRepository extends JpaRepository<Accion, Long> {
    List<Accion> findBySetPartidoIdOrderByRegistradaEn(Long setId);
}
