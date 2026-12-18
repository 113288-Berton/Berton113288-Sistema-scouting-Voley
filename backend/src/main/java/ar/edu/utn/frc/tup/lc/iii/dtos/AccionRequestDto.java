package ar.edu.utn.frc.tup.lc.iii.dtos;

import jakarta.validation.constraints.*;

public record AccionRequestDto(@NotNull Long equipoId, @NotNull Long jugadorId,
                               @NotNull Long habilidadId, Long evaluacionId,
                               @NotNull Long zonaId, @NotBlank @Pattern(regexp="LOCAL|VISITANTE") String ladoCancha,
                               @Size(max=500) String observacion,
                               @Pattern(regexp="[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}") String rallyClave,
                               Long zonaDestinoId,
                               @NotNull @Pattern(regexp="LOCAL|VISITANTE") String ladoDestino,
                               @DecimalMin("0.0") Double videoSegundos,
                               @DecimalMin("0.0") @DecimalMax("1.0") Double destinoX,
                               @DecimalMin("0.0") @DecimalMax("1.0") Double destinoY,
                               Boolean destinoFuera, Integer precisionDestino) {
    public AccionRequestDto(Long equipoId, Long jugadorId, Long habilidadId, Long evaluacionId,
                            Long zonaId, String ladoCancha, String observacion, String rallyClave,
                            Long zonaDestinoId, String ladoDestino, Double videoSegundos) {
        this(equipoId,jugadorId,habilidadId,evaluacionId,zonaId,ladoCancha,observacion,rallyClave,zonaDestinoId,ladoDestino,videoSegundos,null,null,null,null);
    }
    public AccionRequestDto(Long equipoId, Long jugadorId, Long habilidadId, Long evaluacionId,
                            Long zonaId, String ladoCancha, String observacion) {
        this(equipoId, jugadorId, habilidadId, evaluacionId, zonaId, ladoCancha, observacion, null, null, null, null,null,null,null,null);
    }
}
