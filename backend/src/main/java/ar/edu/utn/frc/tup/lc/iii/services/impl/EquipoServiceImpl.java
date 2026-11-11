package ar.edu.utn.frc.tup.lc.iii.services.impl;

import ar.edu.utn.frc.tup.lc.iii.dtos.EquipoRequestDto;
import ar.edu.utn.frc.tup.lc.iii.dtos.EquipoResponseDto;
import ar.edu.utn.frc.tup.lc.iii.entities.Equipo;
import ar.edu.utn.frc.tup.lc.iii.exceptions.ConflictoException;
import ar.edu.utn.frc.tup.lc.iii.exceptions.RecursoNoEncontradoException;
import ar.edu.utn.frc.tup.lc.iii.repositories.EquipoRepository;
import ar.edu.utn.frc.tup.lc.iii.services.EquipoService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class EquipoServiceImpl implements EquipoService {

    private final EquipoRepository equipoRepository;

    public EquipoServiceImpl(EquipoRepository equipoRepository) {
        this.equipoRepository = equipoRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<EquipoResponseDto> listar() {
        return equipoRepository.findAllByOrderByNombreAsc().stream()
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
        equipoRepository.findByNombreIgnoreCase(nombre).ifPresent(equipo -> {
            throw new ConflictoException("Ya existe un equipo con ese nombre.");
        });

        Equipo equipo = new Equipo();
        equipo.setNombre(nombre);
        return toResponse(equipoRepository.save(equipo));
    }

    @Override
    @Transactional
    public EquipoResponseDto actualizar(Long id, EquipoRequestDto request) {
        Equipo equipo = buscarEquipo(id);
        String nombre = normalizarNombre(request.nombre());

        if (equipoRepository.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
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
        return equipoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el equipo solicitado."));
    }

    private String normalizarNombre(String nombre) {
        return nombre.trim().replaceAll("\\s+", " ");
    }

    private EquipoResponseDto toResponse(Equipo equipo) {
        return new EquipoResponseDto(equipo.getId(), equipo.getNombre());
    }
}
