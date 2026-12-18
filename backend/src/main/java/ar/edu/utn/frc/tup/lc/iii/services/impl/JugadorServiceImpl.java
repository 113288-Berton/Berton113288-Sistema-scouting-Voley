package ar.edu.utn.frc.tup.lc.iii.services.impl;

import ar.edu.utn.frc.tup.lc.iii.dtos.JugadorRequestDto;
import ar.edu.utn.frc.tup.lc.iii.dtos.JugadorResponseDto;
import ar.edu.utn.frc.tup.lc.iii.entities.Equipo;
import ar.edu.utn.frc.tup.lc.iii.entities.Jugador;
import ar.edu.utn.frc.tup.lc.iii.exceptions.ConflictoException;
import ar.edu.utn.frc.tup.lc.iii.exceptions.RecursoNoEncontradoException;
import ar.edu.utn.frc.tup.lc.iii.repositories.EquipoRepository;
import ar.edu.utn.frc.tup.lc.iii.repositories.JugadorRepository;
import ar.edu.utn.frc.tup.lc.iii.services.JugadorService;
import ar.edu.utn.frc.tup.lc.iii.services.UsuarioActual;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class JugadorServiceImpl implements JugadorService {

    private final EquipoRepository equipoRepository;
    private final JugadorRepository jugadorRepository;
    private final UsuarioActual usuarioActual;

    public JugadorServiceImpl(EquipoRepository equipoRepository, JugadorRepository jugadorRepository, UsuarioActual usuarioActual) {
        this.equipoRepository = equipoRepository;
        this.jugadorRepository = jugadorRepository;
        this.usuarioActual = usuarioActual;
    }

    @Override
    @Transactional(readOnly = true)
    public List<JugadorResponseDto> listarPorEquipo(Long equipoId) {
        buscarEquipo(equipoId);
        return jugadorRepository.findByEquipoIdOrderByNumeroCamiseta(equipoId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public JugadorResponseDto obtener(Long equipoId, Long jugadorId) {
        return toResponse(buscarJugador(equipoId, jugadorId));
    }

    @Override
    @Transactional
    public JugadorResponseDto crear(Long equipoId, JugadorRequestDto request) {
        Equipo equipo = buscarEquipo(equipoId);
        validarNumeroDisponible(equipoId, request.numeroCamiseta(), null);

        Jugador jugador = new Jugador();
        jugador.setNombre(request.nombre().trim().replaceAll("\\s+", " "));
        jugador.setNumeroCamiseta(request.numeroCamiseta());
        jugador.setPosicion(request.posicion());
        jugador.setEquipo(equipo);
        return toResponse(jugadorRepository.save(jugador));
    }

    @Override
    @Transactional
    public JugadorResponseDto actualizar(Long equipoId, Long jugadorId, JugadorRequestDto request) {
        Jugador jugador = buscarJugador(equipoId, jugadorId);
        validarNumeroDisponible(equipoId, request.numeroCamiseta(), jugadorId);

        jugador.setNombre(request.nombre().trim().replaceAll("\\s+", " "));
        jugador.setNumeroCamiseta(request.numeroCamiseta());
        jugador.setPosicion(request.posicion());
        return toResponse(jugadorRepository.save(jugador));
    }

    @Override
    @Transactional
    public void eliminar(Long equipoId, Long jugadorId) {
        jugadorRepository.delete(buscarJugador(equipoId, jugadorId));
    }

    private Equipo buscarEquipo(Long equipoId) {
        return equipoRepository.findByIdAndPropietarioId(equipoId, usuarioActual.id())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el equipo solicitado."));
    }

    private Jugador buscarJugador(Long equipoId, Long jugadorId) {
        buscarEquipo(equipoId);
        return jugadorRepository.findByIdAndEquipoId(jugadorId, equipoId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe ese jugador dentro del equipo solicitado."));
    }

    private void validarNumeroDisponible(Long equipoId, Integer numero, Long jugadorActualId) {
        boolean repetido = jugadorActualId == null
                ? jugadorRepository.existsByEquipoIdAndNumeroCamiseta(equipoId, numero)
                : jugadorRepository.existsByEquipoIdAndNumeroCamisetaAndIdNot(equipoId, numero, jugadorActualId);

        if (repetido) {
            throw new ConflictoException("Ese número de camiseta ya está asignado en el equipo.");
        }
    }

    private JugadorResponseDto toResponse(Jugador jugador) {
        return new JugadorResponseDto(
                jugador.getId(),
                jugador.getNombre(),
                jugador.getNumeroCamiseta(),
                jugador.getPosicion(),
                jugador.getEquipo().getId()
        );
    }
}
