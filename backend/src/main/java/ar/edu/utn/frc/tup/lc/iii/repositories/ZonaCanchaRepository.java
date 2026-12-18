package ar.edu.utn.frc.tup.lc.iii.repositories;

import ar.edu.utn.frc.tup.lc.iii.entities.ZonaCancha;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ZonaCanchaRepository extends JpaRepository<ZonaCancha, Long> {
    java.util.Optional<ZonaCancha> findByCodigoIgnoreCase(String codigo);
}
