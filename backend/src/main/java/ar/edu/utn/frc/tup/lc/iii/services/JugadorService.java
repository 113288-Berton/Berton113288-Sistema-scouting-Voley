package ar.edu.utn.frc.tup.lc.iii.services;

import ar.edu.utn.frc.tup.lc.iii.dtos.JugadorRequestDto;
import ar.edu.utn.frc.tup.lc.iii.dtos.JugadorResponseDto;

import java.util.List;

public interface JugadorService {
    List<JugadorResponseDto> listarPorEquipo(Long equipoId);
    JugadorResponseDto obtener(Long equipoId, Long jugadorId);
    JugadorResponseDto crear(Long equipoId, JugadorRequestDto request);
    JugadorResponseDto actualizar(Long equipoId, Long jugadorId, JugadorRequestDto request);
    void eliminar(Long equipoId, Long jugadorId);
}
