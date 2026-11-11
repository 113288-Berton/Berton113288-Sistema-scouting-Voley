package ar.edu.utn.frc.tup.lc.iii.dtos;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record PuntoManualRequestDto(@NotNull Long equipoId,
                                   @NotNull @Pattern(regexp = "\\+1|-1") String cambio,
                                   String motivo) {
}
