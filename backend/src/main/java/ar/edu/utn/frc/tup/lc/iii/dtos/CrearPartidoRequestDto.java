package ar.edu.utn.frc.tup.lc.iii.dtos;

import ar.edu.utn.frc.tup.lc.iii.entities.ModoMarcador;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public record CrearPartidoRequestDto(@NotNull LocalDateTime fechaHora,
                                     @NotNull Long equipoLocalId,
                                     @NotNull Long equipoVisitanteId,
                                     @NotNull Long equipoSaqueInicialId,
                                     @NotNull ModoMarcador modoMarcador,
                                     @NotNull @Valid FormacionInicialDto local,
                                     @NotNull @Valid FormacionInicialDto visitante) {
}
