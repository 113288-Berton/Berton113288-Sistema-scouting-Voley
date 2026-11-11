package ar.edu.utn.frc.tup.lc.iii.controllers;

import ar.edu.utn.frc.tup.lc.iii.dtos.*;
import ar.edu.utn.frc.tup.lc.iii.services.PartidoService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/partidos")
public class PartidoController {
    private final PartidoService service;
    public PartidoController(PartidoService service) { this.service=service; }

    @GetMapping public List<PartidoResponseDto> listar(){ return service.listar(); }
    @GetMapping("/{id}") public PartidoResponseDto obtener(@PathVariable Long id){ return service.obtener(id); }
    @PostMapping public ResponseEntity<PartidoResponseDto> crear(@Valid @RequestBody CrearPartidoRequestDto req){
        PartidoResponseDto dto=service.crear(req);
        URI location=ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(dto.id()).toUri();
        return ResponseEntity.created(location).body(dto);
    }
    @PostMapping("/{id}/iniciar") public PartidoResponseDto iniciar(@PathVariable Long id){return service.iniciar(id);}
    @PostMapping("/{id}/sets") public PartidoResponseDto crearSet(@PathVariable Long id,@Valid @RequestBody CrearSetRequestDto req){return service.crearSet(id,req);}
}
