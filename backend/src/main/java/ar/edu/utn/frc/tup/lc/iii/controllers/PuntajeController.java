package ar.edu.utn.frc.tup.lc.iii.controllers;

import ar.edu.utn.frc.tup.lc.iii.dtos.*;
import ar.edu.utn.frc.tup.lc.iii.services.PartidoService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/sets/{setId}")
public class PuntajeController {
    private final PartidoService service;
    public PuntajeController(PartidoService service){this.service=service;}
    @PostMapping("/puntos") public PartidoResponseDto puntoManual(@PathVariable Long setId,@Valid @RequestBody PuntoManualRequestDto req){return service.anotarManual(setId,req);}
    @PostMapping("/rallies") public PartidoResponseDto rally(@PathVariable Long setId,@Valid @RequestBody RallyRequestDto req){return service.registrarRally(setId,req);}
    public record SustitucionRequest(@jakarta.validation.constraints.NotNull Long equipoId, @jakarta.validation.constraints.NotNull Long saleId, @jakarta.validation.constraints.NotNull Long entraId) {}
    @PostMapping("/sustituciones") public PartidoResponseDto sustituir(@PathVariable Long setId,@Valid @RequestBody SustitucionRequest req){return service.sustituir(setId,req.equipoId(),req.saleId(),req.entraId());}
    public record CerrarRallyRequest(@jakarta.validation.constraints.NotNull Long equipoGanadorId) {}
    @PostMapping("/scouting/rallies/{clave}/cerrar")
    public PartidoResponseDto cerrarRally(@PathVariable Long setId, @PathVariable java.util.UUID clave,
                                          @Valid @RequestBody CerrarRallyRequest request) {
        return service.cerrarRallyScouting(setId, clave, request.equipoGanadorId());
    }
    @PutMapping("/puntos/{puntoId}") public PartidoResponseDto corregir(@PathVariable Long setId,@PathVariable Long puntoId,@Valid @RequestBody CorregirPuntoRequestDto req){return service.corregirPunto(setId,puntoId,req);}
}
