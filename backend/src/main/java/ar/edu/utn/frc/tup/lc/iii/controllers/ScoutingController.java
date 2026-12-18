package ar.edu.utn.frc.tup.lc.iii.controllers;
import ar.edu.utn.frc.tup.lc.iii.dtos.*;
import ar.edu.utn.frc.tup.lc.iii.services.ScoutingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/scouting")
public class ScoutingController {
    private final ScoutingService service;
    public ScoutingController(ScoutingService service){this.service=service;}
    @GetMapping("/catalogos") public ScoutingService.Catalogos catalogos(){return service.catalogos();}
    @GetMapping("/estadisticas/jugadores") public List<ScoutingService.EstadisticaJugador> estadisticasJugadores(){return service.estadisticasJugadores();}
    @GetMapping("/partidos/{partidoId}/acciones")
    public List<AccionResponseDto> listarPartido(@PathVariable Long partidoId) {
        return service.listarPartido(partidoId);
    }
    @GetMapping("/sets/{setId}/acciones") public List<AccionResponseDto> listar(@PathVariable Long setId){return service.listar(setId);}
    public record VincularPunto(@jakarta.validation.constraints.NotNull Long puntoId) {}
    @PutMapping("/sets/{setId}/rallies/{clave}/punto")
    public List<AccionResponseDto> vincularRally(@PathVariable Long setId, @PathVariable java.util.UUID clave,
                                                  @Valid @RequestBody VincularPunto request) {
        return service.vincularRally(setId, clave.toString(), request.puntoId());
    }
    @PostMapping("/sets/{setId}/acciones") @ResponseStatus(HttpStatus.CREATED) public AccionResponseDto crear(@PathVariable Long setId,@Valid @RequestBody AccionRequestDto req){return service.crear(setId,req);}
    @PutMapping("/sets/{setId}/acciones/{id}") public AccionResponseDto corregir(@PathVariable Long setId,@PathVariable Long id,@Valid @RequestBody AccionRequestDto req){return service.corregir(setId,id,req);}
    @PostMapping("/sets/{setId}/acciones/{id}/anular") public AccionResponseDto anular(@PathVariable Long setId,@PathVariable Long id){return service.anular(setId,id);}
}
