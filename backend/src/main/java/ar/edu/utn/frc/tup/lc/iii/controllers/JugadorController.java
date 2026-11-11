package ar.edu.utn.frc.tup.lc.iii.controllers;

import ar.edu.utn.frc.tup.lc.iii.dtos.JugadorRequestDto;
import ar.edu.utn.frc.tup.lc.iii.dtos.JugadorResponseDto;
import ar.edu.utn.frc.tup.lc.iii.services.JugadorService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/equipos/{equipoId}/jugadores")
public class JugadorController {

    private final JugadorService jugadorService;

    public JugadorController(JugadorService jugadorService) {
        this.jugadorService = jugadorService;
    }

    @GetMapping
    public ResponseEntity<List<JugadorResponseDto>> listar(@PathVariable Long equipoId) {
        return ResponseEntity.ok(jugadorService.listarPorEquipo(equipoId));
    }

    @GetMapping("/{jugadorId}")
    public ResponseEntity<JugadorResponseDto> obtener(
            @PathVariable Long equipoId,
            @PathVariable Long jugadorId) {
        return ResponseEntity.ok(jugadorService.obtener(equipoId, jugadorId));
    }

    @PostMapping
    public ResponseEntity<JugadorResponseDto> crear(
            @PathVariable Long equipoId,
            @Valid @RequestBody JugadorRequestDto request) {
        JugadorResponseDto creado = jugadorService.crear(equipoId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{jugadorId}")
                .buildAndExpand(creado.id())
                .toUri();
        return ResponseEntity.created(location).body(creado);
    }

    @PutMapping("/{jugadorId}")
    public ResponseEntity<JugadorResponseDto> actualizar(
            @PathVariable Long equipoId,
            @PathVariable Long jugadorId,
            @Valid @RequestBody JugadorRequestDto request) {
        return ResponseEntity.ok(jugadorService.actualizar(equipoId, jugadorId, request));
    }

    @DeleteMapping("/{jugadorId}")
    public ResponseEntity<Void> eliminar(
            @PathVariable Long equipoId,
            @PathVariable Long jugadorId) {
        jugadorService.eliminar(equipoId, jugadorId);
        return ResponseEntity.noContent().build();
    }
}
