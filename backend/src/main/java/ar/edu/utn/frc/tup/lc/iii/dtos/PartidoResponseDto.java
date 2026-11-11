package ar.edu.utn.frc.tup.lc.iii.dtos;

import ar.edu.utn.frc.tup.lc.iii.entities.EstadoPartido;
import ar.edu.utn.frc.tup.lc.iii.entities.EstadoSet;
import ar.edu.utn.frc.tup.lc.iii.entities.ModoMarcador;
import java.time.LocalDateTime;
import java.util.List;

public record PartidoResponseDto(Long id, LocalDateTime fechaHora, EstadoPartido estado,
                                ModoMarcador modoMarcador, EquipoDto local, EquipoDto visitante,
                                Integer setsLocal, Integer setsVisitante, List<SetDto> sets) {
    public record EquipoDto(Long id, String nombre) {}
    public record SetDto(Long id, Integer numero, Integer puntosLocal, Integer puntosVisitante,
                         EstadoSet estado, Long equipoSaqueInicialId, Long equipoAlSaqueId,
                         Long equipoGanadorId, List<RotacionDto> rotaciones, List<PuntoDto> puntos) {}
    public record PuntoDto(Long id, Integer secuencia, Long equipoAnotadorId,
                           Long equipoAnotadorOriginalId, boolean activo, String motivoCorreccion) {}
    public record RotacionDto(Long equipoId, Integer numero, Long liberoId, boolean liberoActivo,
                              Long jugadorReemplazadoPorLiberoId,
                              List<JugadorPosicionDto> titulares) {}
    public record JugadorPosicionDto(Long jugadorId, String nombre, Integer posicion) {}
}
