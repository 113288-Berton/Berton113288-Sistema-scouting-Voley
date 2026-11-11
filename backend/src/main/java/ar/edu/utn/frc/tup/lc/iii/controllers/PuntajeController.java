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
    @PutMapping("/puntos/{puntoId}") public PartidoResponseDto corregir(@PathVariable Long setId,@PathVariable Long puntoId,@Valid @RequestBody CorregirPuntoRequestDto req){return service.corregirPunto(setId,puntoId,req);}
}
