package ar.edu.utn.frc.tup.lc.iii.dtos;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record PosicionInicialDto(@NotNull Long jugadorId,
                                 @NotNull @Min(1) @Max(6) Integer posicion) {
}
