package ar.edu.utn.frc.tup.lc.iii.services;

import ar.edu.utn.frc.tup.lc.iii.dtos.EquipoRequestDto;
import ar.edu.utn.frc.tup.lc.iii.dtos.EquipoResponseDto;

import java.util.List;

public interface EquipoService {
    List<EquipoResponseDto> listar();
    EquipoResponseDto obtener(Long id);
    EquipoResponseDto crear(EquipoRequestDto request);
    EquipoResponseDto actualizar(Long id, EquipoRequestDto request);
    void eliminar(Long id);
}
