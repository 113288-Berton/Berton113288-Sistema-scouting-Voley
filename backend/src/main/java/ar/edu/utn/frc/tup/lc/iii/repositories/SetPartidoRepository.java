package ar.edu.utn.frc.tup.lc.iii.repositories;

import ar.edu.utn.frc.tup.lc.iii.entities.SetPartido;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SetPartidoRepository extends JpaRepository<SetPartido, Long> {
    List<SetPartido> findByPartidoIdOrderByNumero(Long partidoId);
    java.util.Optional<SetPartido> findByPartidoIdAndNumero(Long partidoId, Integer numero);
    java.util.Optional<SetPartido> findTopByPartidoIdOrderByNumeroDesc(Long partidoId);
}
