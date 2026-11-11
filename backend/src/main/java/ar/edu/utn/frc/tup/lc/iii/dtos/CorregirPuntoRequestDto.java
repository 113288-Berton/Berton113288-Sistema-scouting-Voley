package ar.edu.utn.frc.tup.lc.iii.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CorregirPuntoRequestDto(@NotNull Long equipoAnotadorId,
                                     @NotBlank @Size(max = 500) String motivo) {
}
