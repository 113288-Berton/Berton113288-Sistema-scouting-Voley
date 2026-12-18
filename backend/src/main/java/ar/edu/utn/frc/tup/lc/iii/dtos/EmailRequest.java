package ar.edu.utn.frc.tup.lc.iii.dtos;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
public record EmailRequest(@NotBlank @Email String email) {}
