package ar.edu.utn.frc.tup.lc.iii.dtos;

import ar.edu.utn.frc.tup.lc.iii.entities.PosicionJugador;

public record JugadorResponseDto(
        Long id,
        String nombre,
        Integer numeroCamiseta,
        PosicionJugador posicion,
        Long equipoId
) {
}
