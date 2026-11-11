package ar.edu.utn.frc.tup.lc.iii.dtos;

import ar.edu.utn.frc.tup.lc.iii.entities.PosicionJugador;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record JugadorRequestDto(
        @NotBlank(message = "El nombre del jugador es obligatorio")
        @Size(max = 100, message = "El nombre del jugador no puede superar los 100 caracteres")
        String nombre,

        @NotNull(message = "El número de camiseta es obligatorio")
        @Min(value = 0, message = "El número de camiseta no puede ser negativo")
        Integer numeroCamiseta,

        @NotNull(message = "La posición del jugador es obligatoria")
        PosicionJugador posicion
) {
}
