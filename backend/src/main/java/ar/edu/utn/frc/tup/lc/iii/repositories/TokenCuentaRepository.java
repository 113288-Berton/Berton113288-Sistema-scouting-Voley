package ar.edu.utn.frc.tup.lc.iii.repositories;
import ar.edu.utn.frc.tup.lc.iii.entities.TokenCuenta;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface TokenCuentaRepository extends JpaRepository<TokenCuenta,Long> {
    Optional<TokenCuenta> findByTokenHashAndTipoAndUsadoEnIsNull(String tokenHash,String tipo);
    void deleteByUsuarioIdAndTipo(Long usuarioId,String tipo);
}
