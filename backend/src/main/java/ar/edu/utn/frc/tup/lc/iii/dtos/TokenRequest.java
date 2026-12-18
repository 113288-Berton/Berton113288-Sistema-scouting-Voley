package ar.edu.utn.frc.tup.lc.iii.dtos;
import jakarta.validation.constraints.NotBlank;
public record TokenRequest(@NotBlank String token) {}
