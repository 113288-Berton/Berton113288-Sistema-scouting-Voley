package ar.edu.utn.frc.tup.lc.iii.services;

import ar.edu.utn.frc.tup.lc.iii.dtos.*;
import ar.edu.utn.frc.tup.lc.iii.entities.*;
import ar.edu.utn.frc.tup.lc.iii.exceptions.*;
import ar.edu.utn.frc.tup.lc.iii.repositories.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class ScoutingService {
    private final PartidoRepository partidos;
    private final PuntoSetRepository puntos;
    private final AccionRepository acciones; private final SetPartidoRepository sets;
    private final JugadorRepository jugadores; private final EquipoRepository equipos;
    private final HabilidadRepository habilidades; private final EvaluacionRepository evaluaciones;
    private final ZonaCanchaRepository zonas; private final UsuarioActual usuario;
    private final RotacionRepository rotaciones;
    public ScoutingService(AccionRepository a, SetPartidoRepository s, JugadorRepository j, EquipoRepository e,
                           HabilidadRepository h, EvaluacionRepository ev, ZonaCanchaRepository z, UsuarioActual u, PartidoRepository partidos, PuntoSetRepository puntos, RotacionRepository rotaciones){
        this.puntos = puntos; this.rotaciones=rotaciones;
        this.partidos = partidos;
        acciones=a;sets=s;jugadores=j;equipos=e;habilidades=h;evaluaciones=ev;zonas=z;usuario=u;
    }
    public record Opcion(Long id,String nombre) {}
    public record Zona(Long id,String codigo,String nombre) {}
    public record Catalogos(List<Opcion> habilidades,List<Opcion> evaluaciones,List<Zona> zonas,String aviso) {}
    public record DesgloseAccion(String nombre, long cantidad) {}
    public record EstadisticaJugador(Long jugadorId, String jugador, Integer numeroCamiseta, String posicion,
                                    Long equipoId, String equipo, Long partidoId, java.time.LocalDateTime fechaHora,
                                    String local, String visitante, String estadoPartido, Long setId, Integer setNumero,
                                    long contactos, List<DesgloseAccion> acciones) {}
    private record ClaveEstadistica(Long jugadorId, Long setId) {}
    @Transactional(readOnly=true)
    public List<EstadisticaJugador> estadisticasJugadores() {
        Map<ClaveEstadistica, List<Accion>> grupos = acciones
            .findBySetPartidoPartidoPropietarioIdAndActivaTrueAndJugadorIsNotNull(usuario.id()).stream()
            .collect(java.util.stream.Collectors.groupingBy(a -> new ClaveEstadistica(a.getJugador().getId(), a.getSetPartido().getId()), LinkedHashMap::new, java.util.stream.Collectors.toList()));
        return grupos.values().stream().map(grupo -> {
            Accion primera=grupo.get(0); Jugador jugador=primera.getJugador(); SetPartido set=primera.getSetPartido(); Partido partido=set.getPartido();
            Map<String,Long> habilidades=grupo.stream().collect(java.util.stream.Collectors.groupingBy(a -> a.getHabilidad().getNombre(), java.util.TreeMap::new, java.util.stream.Collectors.counting()));
            return new EstadisticaJugador(jugador.getId(),jugador.getNombre(),jugador.getNumeroCamiseta(),jugador.getPosicion().name(),
                primera.getEquipo().getId(),primera.getEquipo().getNombre(),partido.getId(),partido.getFechaHora(),
                partido.getEquipoLocal().getNombre(),partido.getEquipoVisitante().getNombre(),partido.getEstado().name(),set.getId(),set.getNumero(),
                grupo.size(),habilidades.entrySet().stream().map(e -> new DesgloseAccion(e.getKey(),e.getValue())).toList());
        }).sorted(java.util.Comparator.comparing(EstadisticaJugador::fechaHora).reversed().thenComparing(EstadisticaJugador::setNumero).thenComparing(EstadisticaJugador::jugador)).toList();
    }
    @Transactional(readOnly=true) public Catalogos catalogos(){return new Catalogos(
        habilidades.findAll().stream().filter(Habilidad::isActiva).map(x->new Opcion(x.getId(),x.getNombre())).toList(),
        evaluaciones.findAll().stream().filter(Evaluacion::isActiva).map(x->new Opcion(x.getId(),x.getNombre())).toList(),
        zonas.findAll().stream().filter(ZonaCancha::isActiva).map(x->new Zona(x.getId(),x.getCodigo(),x.getNombre())).toList(),
        "Registrá el origen y el destino de cada contacto.");}
    @Transactional(readOnly=true) public List<AccionResponseDto> listar(Long setId){setPropio(setId);return acciones.findBySetPartidoIdOrderByRegistradaEn(setId).stream().map(this::dto).toList();}
    @Transactional(readOnly = true)
    public List<AccionResponseDto> listarPartido(Long partidoId) {
        partidos.findByIdAndPropietarioId(partidoId, usuario.id())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el partido solicitado."));
        return acciones.findBySetPartidoPartidoIdOrderBySetPartidoNumeroAscRegistradaEnAscIdAsc(partidoId)
                .stream().map(this::dto).toList();
    }

    @Transactional public AccionResponseDto crear(Long setId, AccionRequestDto req){
        SetPartido set=sets.bloquear(setId).orElseThrow(() -> new RecursoNoEncontradoException("No existe el set solicitado."));
        setPropio(setId);
        if (req.rallyClave() != null && puntos.findByRallyClave(req.rallyClave()).isPresent())
            throw new ConflictoException("El rally ya está cerrado.");
        if(set.getEstado()==EstadoSet.PENDIENTE)throw new ConflictoException("Iniciá el partido antes de registrar acciones.");
        Accion accion=new Accion();accion.setSetPartido(set);accion.setRallyClave(req.rallyClave());
        if (req.rallyClave() != null) {
            acciones.findBySetPartidoIdAndRallyClave(setId, req.rallyClave()).stream()
                .map(Accion::getPuntoId).filter(java.util.Objects::nonNull).findFirst().ifPresent(accion::setPuntoId);
        }
        aplicar(accion,req); validarSaqueNuevo(accion,null); return dto(acciones.save(accion));
    }
    @Transactional public AccionResponseDto corregir(Long setId,Long id,AccionRequestDto req){
        setPropio(setId);Accion a=buscar(setId,id);if(Boolean.FALSE.equals(a.getActiva()))throw new ConflictoException("Una acción anulada no se puede editar.");
        boolean eraSaque=a.getHabilidad()!=null && a.getHabilidad().getNombre().equalsIgnoreCase("Saque");
        aplicar(a,req);
        if(!eraSaque && a.getHabilidad().getNombre().equalsIgnoreCase("Saque")) validarSaqueNuevo(a,a.getId());
        a.setModificadaEn(Instant.now());return dto(acciones.save(a));
    }
    @Transactional public AccionResponseDto anular(Long setId,Long id){
        setPropio(setId);Accion a=buscar(setId,id);if(Boolean.FALSE.equals(a.getActiva()))throw new ConflictoException("La acción ya está anulada.");
        a.setActiva(false);a.setModificadaEn(Instant.now());return dto(acciones.save(a));
    }
    @Transactional
    public List<AccionResponseDto> vincularRally(Long setId, String clave, Long puntoId) {
        setPropio(setId);
        PuntoSet punto = puntos.findById(puntoId)
            .filter(p -> p.getSetPartido().getId().equals(setId))
            .orElseThrow(() -> new RecursoNoEncontradoException("No existe el punto en este set."));
        if (!punto.isActivo()) throw new ConflictoException("El punto está anulado.");
        List<Accion> contactos = acciones.findBySetPartidoIdAndRallyClave(setId, clave);
        if (contactos.isEmpty()) throw new RecursoNoEncontradoException("No existe el rally solicitado.");
        for (Accion contacto : contactos) contacto.setPuntoId(puntoId);
        return contactos.stream().map(this::dto).toList();
    }

    private void aplicar(Accion a,AccionRequestDto r){
        Partido p=a.getSetPartido().getPartido();
        Equipo equipo=equipos.findByIdAndPropietarioId(r.equipoId(),usuario.id()).orElseThrow(()->new RecursoNoEncontradoException("No existe el equipo solicitado."));
        if(!equipo.getId().equals(p.getEquipoLocal().getId())&&!equipo.getId().equals(p.getEquipoVisitante().getId()))throw new ConflictoException("equipoId", "El equipo no participa en este partido.");
        Jugador jugador=jugadores.findByIdAndEquipoId(r.jugadorId(),equipo.getId()).orElseThrow(()->new ConflictoException("jugadorId", "El jugador debe pertenecer al equipo seleccionado."));
        Habilidad h=habilidades.findById(r.habilidadId()).filter(Habilidad::isActiva).orElseThrow(()->new ConflictoException("habilidadId", "Elegí una acción válida."));
        Evaluacion e=r.evaluacionId()==null ? null : evaluaciones.findById(r.evaluacionId()).filter(Evaluacion::isActiva).orElseThrow(()->new ConflictoException("evaluacionId", "Elegí una evaluación válida."));
        ZonaCancha z=zonas.findById(r.zonaId()).filter(ZonaCancha::isActiva).orElseThrow(()->new ConflictoException("zonaId", "Elegí una zona válida."));
        boolean fuera=Boolean.TRUE.equals(r.destinoFuera());
        boolean coordenadas=r.destinoX()!=null && r.destinoY()!=null;
        if (r.ladoDestino()==null || (r.destinoX()==null)!=(r.destinoY()==null)
            || (fuera && (coordenadas || r.zonaDestinoId()!=null))
            || (!fuera && !coordenadas && r.zonaDestinoId()==null)
            || (coordenadas && r.zonaDestinoId()!=null)
            || (coordenadas && (r.precisionDestino()==null || (r.precisionDestino()!=3 && r.precisionDestino()!=6)))
            || (!coordenadas && r.precisionDestino()!=null)) {
            throw new ConflictoException("zonaDestinoId", "Elegí el campo y la zona de destino.");
        }
        ZonaCancha destino = r.zonaDestinoId() == null ? null : zonas.findById(r.zonaDestinoId())
            .filter(ZonaCancha::isActiva).orElseThrow(() -> new ConflictoException("zonaDestinoId", "Elegí una zona de destino válida."));
        a.setZonaDestino(destino);
        a.setLadoDestino(r.ladoDestino());
        a.setDestinoX(r.destinoX()); a.setDestinoY(r.destinoY()); a.setDestinoFuera(fuera); a.setPrecisionDestino(r.precisionDestino());
        a.setVideoSegundos(r.videoSegundos());
        a.setEquipo(equipo);a.setJugador(jugador);a.setHabilidad(h);a.setEvaluacion(e);a.setZonaCancha(z);a.setLadoCancha(r.ladoCancha());a.setObservacion(r.observacion()==null?null:r.observacion().trim());
    }
    private void validarSaqueNuevo(Accion accion,Long editId){
        if(!accion.getHabilidad().getNombre().equalsIgnoreCase("Saque"))return;
        SetPartido set=accion.getSetPartido(); String rally=accion.getRallyClave();
        if(set.getEstado()!=EstadoSet.EN_CURSO || rally==null || accion.getPuntoId()!=null)
            throw new ConflictoException("habilidadId","El saque se registra al comienzo de un rally activo.");
        var contactos=acciones.findBySetPartidoIdAndRallyClave(set.getId(),rally).stream().filter(a->!Boolean.FALSE.equals(a.getActiva())).sorted(java.util.Comparator.comparing(Accion::getRegistradaEn).thenComparing(Accion::getId)).toList();
        if((editId==null && !contactos.isEmpty()) || (editId!=null && (contactos.isEmpty() || !contactos.get(0).getId().equals(editId))))
            throw new ConflictoException("habilidadId","El saque solo puede ser el primer contacto del rally.");
        if(set.getEquipoAlSaque()==null || !set.getEquipoAlSaque().getId().equals(accion.getEquipo().getId()))
            throw new ConflictoException("equipoId","El saque corresponde al equipo que tiene el servicio.");
        var historial=rotaciones.findBySetPartidoIdAndEquipoIdOrderByNumero(set.getId(),accion.getEquipo().getId());
        Rotacion rotacion=historial.isEmpty()?null:historial.get(historial.size()-1);
        boolean servidor=rotacion!=null && rotacion.getJugadoresEnCancha().stream().anyMatch(p->p.getPosicion()==1 && p.getJugador().getId().equals(accion.getJugador().getId()));
        String lado=accion.getEquipo().getId().equals(set.getPartido().getEquipoLocal().getId())?"LOCAL":"VISITANTE";
        if(!servidor || accion.getJugador().getPosicion()==PosicionJugador.LIBERO || !"Z1".equals(accion.getZonaCancha().getCodigo()) || !lado.equals(accion.getLadoCancha()))
            throw new ConflictoException("jugadorId","El saque lo realiza el jugador del equipo al servicio ubicado en zona 1.");
    }
    private SetPartido setPropio(Long id){SetPartido s=sets.findById(id).orElseThrow(()->new RecursoNoEncontradoException("No existe el set solicitado."));
        if(s.getPartido().getPropietario()==null||!s.getPartido().getPropietario().getId().equals(usuario.id()))throw new RecursoNoEncontradoException("No existe el set solicitado.");return s;}
    private Accion buscar(Long setId,Long id){return acciones.findByIdAndSetPartidoId(id,setId).orElseThrow(()->new RecursoNoEncontradoException("No existe la acción solicitada."));}
    private AccionResponseDto dto(Accion a){return new AccionResponseDto(a.getId(),a.getSetPartido().getId(),a.getEquipo().getId(),a.getEquipo().getNombre(),
        a.getJugador()==null?null:a.getJugador().getId(),a.getJugador()==null?null:a.getJugador().getNombre(),a.getHabilidad().getId(),a.getHabilidad().getNombre(),
        a.getEvaluacion()==null?null:a.getEvaluacion().getId(),a.getEvaluacion()==null?null:a.getEvaluacion().getNombre(),a.getZonaCancha()==null?null:a.getZonaCancha().getId(),a.getZonaCancha()==null?null:a.getZonaCancha().getNombre(),
        a.getLadoCancha(),a.getObservacion(),!Boolean.FALSE.equals(a.getActiva()),a.getRegistradaEn(),a.getModificadaEn(),a.getRallyClave(), a.getZonaDestino()==null?null:a.getZonaDestino().getId(), a.getLadoDestino(), a.getVideoSegundos(), a.getPuntoId(),a.getDestinoX(),a.getDestinoY(),a.getDestinoFuera(),a.getPrecisionDestino());}
}
