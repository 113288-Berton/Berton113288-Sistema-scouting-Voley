package ar.edu.utn.frc.tup.lc.iii.repositories;

import ar.edu.utn.frc.tup.lc.iii.entities.SetPartido;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SetPartidoRepository extends JpaRepository<SetPartido, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select s from SetPartido s where s.id = :id")
    java.util.Optional<SetPartido> bloquear(@org.springframework.data.repository.query.Param("id") Long id);
    List<SetPartido> findByPartidoIdOrderByNumero(Long partidoId);
    java.util.Optional<SetPartido> findByPartidoIdAndNumero(Long partidoId, Integer numero);
    java.util.Optional<SetPartido> findTopByPartidoIdOrderByNumeroDesc(Long partidoId);
}
