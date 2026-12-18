package ar.edu.utn.frc.tup.lc.iii.repositories;

import ar.edu.utn.frc.tup.lc.iii.entities.PuntoSet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PuntoSetRepository extends JpaRepository<PuntoSet, Long> {
    List<PuntoSet> findBySetPartidoIdOrderBySecuenciaAsc(Long setPartidoId);
    Optional<PuntoSet> findFirstBySetPartidoIdAndEquipoAnotadorIdAndActivoTrueOrderBySecuenciaDesc(
            Long setPartidoId, Long equipoId);
    Optional<PuntoSet> findByRallyClave(String rallyClave);
    @Query("select coalesce(max(p.secuencia), 0) from PuntoSet p where p.setPartido.id = :setId")
    Integer maxSecuencia(@Param("setId") Long setId);
}
