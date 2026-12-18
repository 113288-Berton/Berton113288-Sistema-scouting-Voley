package ar.edu.utn.frc.tup.lc.iii.dtos;
import jakarta.validation.constraints.*;
public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}
