package ar.edu.utn.frc.tup.lc.iii.dtos;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
public record TokenPasswordRequest(@NotBlank String token,@NotBlank @Size(min=10,max=72) String passwordNueva) {}
