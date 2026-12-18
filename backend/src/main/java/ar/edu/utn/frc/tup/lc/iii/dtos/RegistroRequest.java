package ar.edu.utn.frc.tup.lc.iii.dtos;
import jakarta.validation.constraints.*;
public record RegistroRequest(@NotBlank @Size(max=120) String nombre,
                              @NotBlank @Email @Size(max=190) String email,
                              @NotBlank @Size(min=10,max=72) String password) {}
