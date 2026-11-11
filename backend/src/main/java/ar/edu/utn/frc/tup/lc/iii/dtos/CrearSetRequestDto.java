package ar.edu.utn.frc.tup.lc.iii.dtos;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

// En los sets 2 a 4 el servicio se calcula; en el quinto se informa el sorteo.
public record CrearSetRequestDto(Long equipoSaqueInicialId,
                                 @NotNull @Valid FormacionInicialDto local,
                                 @NotNull @Valid FormacionInicialDto visitante) {
}
