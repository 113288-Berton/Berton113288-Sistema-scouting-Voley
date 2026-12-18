package ar.edu.utn.frc.tup.lc.iii.repositories;

import ar.edu.utn.frc.tup.lc.iii.entities.Sustitucion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SustitucionRepository extends JpaRepository<Sustitucion,Long> {
    List<Sustitucion> findBySetPartidoIdOrderByDespuesSecuenciaAscIdAsc(Long setId);
}
