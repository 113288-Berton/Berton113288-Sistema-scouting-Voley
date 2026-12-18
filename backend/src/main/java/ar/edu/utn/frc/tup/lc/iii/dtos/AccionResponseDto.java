package ar.edu.utn.frc.tup.lc.iii.dtos;
import java.time.Instant;
public record AccionResponseDto(Long id, Long setId, Long equipoId, String equipo, Long jugadorId, String jugador,
                                Long habilidadId, String habilidad, Long evaluacionId, String evaluacion,
                                Long zonaId, String zona, String ladoCancha, String observacion,
                                boolean activa, Instant registradaEn, Instant modificadaEn, String rallyClave, Long zonaDestinoId, String ladoDestino, Double videoSegundos, Long puntoId,
                                Double destinoX, Double destinoY, Boolean destinoFuera, Integer precisionDestino) {}
