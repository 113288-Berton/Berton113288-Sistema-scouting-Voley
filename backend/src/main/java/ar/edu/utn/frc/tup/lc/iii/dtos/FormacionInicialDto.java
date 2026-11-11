package ar.edu.utn.frc.tup.lc.iii.dtos;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record FormacionInicialDto(
        @NotNull @Size(min = 6, max = 6) List<@Valid PosicionInicialDto> titulares,
        Long liberoId) {
}
