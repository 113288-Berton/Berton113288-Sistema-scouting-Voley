package ar.edu.utn.frc.tup.lc.iii.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EquipoRequestDto(
        @NotBlank(message = "El nombre del equipo es obligatorio")
        @Size(max = 100, message = "El nombre del equipo no puede superar los 100 caracteres")
        String nombre
) {
}
