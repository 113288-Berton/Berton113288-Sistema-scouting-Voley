package ar.edu.utn.frc.tup.lc.iii.dtos;

import java.time.Instant;

public record ApiStatusDto(String estado, String servicio, Instant horaServidor) {
}
