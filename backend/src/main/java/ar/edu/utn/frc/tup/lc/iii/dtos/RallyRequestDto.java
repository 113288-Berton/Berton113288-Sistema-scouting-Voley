package ar.edu.utn.frc.tup.lc.iii.dtos;

import jakarta.validation.constraints.NotNull;

public record RallyRequestDto(@NotNull Long equipoGanadorId) {
}
