package ar.edu.utn.frc.tup.lc.iii.services.impl;

import ar.edu.utn.frc.tup.lc.iii.dtos.EquipoRequestDto;
import ar.edu.utn.frc.tup.lc.iii.dtos.EquipoResponseDto;
import ar.edu.utn.frc.tup.lc.iii.entities.Equipo;
import ar.edu.utn.frc.tup.lc.iii.exceptions.ConflictoException;
import ar.edu.utn.frc.tup.lc.iii.exceptions.RecursoNoEncontradoException;
import ar.edu.utn.frc.tup.lc.iii.repositories.EquipoRepository;
import ar.edu.utn.frc.tup.lc.iii.services.EquipoService;
import ar.edu.utn.frc.tup.lc.iii.services.UsuarioActual;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class EquipoServiceImpl implements EquipoService {

    private final EquipoRepository equipoRepository;
    private final UsuarioActual usuarioActual;

    public EquipoServiceImpl(EquipoRepository equipoRepository, UsuarioActual usuarioActual) {
        this.equipoRepository = equipoRepository;
        this.usuarioActual = usuarioActual;
    }

    @Override
    @Transactional(readOnly = true)
    public List<EquipoResponseDto> listar() {
        return equipoRepository.findAllByPropietarioIdOrderByNombreAsc(usuarioActual.id()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public EquipoResponseDto obtener(Long id) {
        return toResponse(buscarEquipo(id));
    }

    @Override
    @Transactional
    public EquipoResponseDto crear(EquipoRequestDto request) {
        String nombre = normalizarNombre(request.nombre());
        equipoRepository.findByNombreIgnoreCaseAndPropietarioId(nombre, usuarioActual.id()).ifPresent(equipo -> {
            throw new ConflictoException("Ya existe un equipo con ese nombre.");
        });

        Equipo equipo = new Equipo();
        equipo.setNombre(nombre);
        equipo.setPropietario(usuarioActual.get());
        return toResponse(equipoRepository.save(equipo));
    }

    @Override
    @Transactional
    public EquipoResponseDto actualizar(Long id, EquipoRequestDto request) {
        Equipo equipo = buscarEquipo(id);
        String nombre = normalizarNombre(request.nombre());

        if (equipoRepository.existsByNombreIgnoreCaseAndPropietarioIdAndIdNot(nombre, usuarioActual.id(), id)) {
            throw new ConflictoException("Ya existe otro equipo con ese nombre.");
        }

        equipo.setNombre(nombre);
        return toResponse(equipoRepository.save(equipo));
    }

    @Override
    @Transactional
    public void eliminar(Long id) {
        Equipo equipo = buscarEquipo(id);
        equipoRepository.delete(equipo);
    }

    private Equipo buscarEquipo(Long id) {
        return equipoRepository.findByIdAndPropietarioId(id, usuarioActual.id())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el equipo solicitado."));
    }

    private String normalizarNombre(String nombre) {
        return nombre.trim().replaceAll("\\s+", " ");
    }

    private EquipoResponseDto toResponse(Equipo equipo) {
        return new EquipoResponseDto(equipo.getId(), equipo.getNombre());
    }
}
