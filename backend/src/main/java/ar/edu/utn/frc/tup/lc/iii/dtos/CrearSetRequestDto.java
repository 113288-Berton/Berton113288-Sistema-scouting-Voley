package ar.edu.utn.frc.tup.lc.iii.dtos;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record CrearSetRequestDto(@NotNull Long equipoSaqueInicialId,
                                 @NotNull @Valid FormacionInicialDto local,
                                 @NotNull @Valid FormacionInicialDto visitante) {
}
