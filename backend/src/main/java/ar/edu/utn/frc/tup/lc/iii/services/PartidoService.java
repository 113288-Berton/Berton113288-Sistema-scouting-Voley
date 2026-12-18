package ar.edu.utn.frc.tup.lc.iii.services;

import ar.edu.utn.frc.tup.lc.iii.dtos.*;
import ar.edu.utn.frc.tup.lc.iii.entities.*;
import ar.edu.utn.frc.tup.lc.iii.exceptions.ConflictoException;
import ar.edu.utn.frc.tup.lc.iii.exceptions.RecursoNoEncontradoException;
import ar.edu.utn.frc.tup.lc.iii.repositories.*;
import ar.edu.utn.frc.tup.lc.iii.services.UsuarioActual;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class PartidoService {
    private final PartidoRepository partidos;
    private final EquipoRepository equipos;
    private final JugadorRepository jugadores;
    private final SetPartidoRepository sets;
    private final RotacionRepository rotaciones;
    private final PosicionRotacionRepository posiciones;
    private final PuntoSetRepository puntos;
    private final AccionRepository acciones;
    private final SustitucionRepository sustituciones;
    private final UsuarioActual usuarioActual;

    public PartidoService(PartidoRepository partidos, EquipoRepository equipos, JugadorRepository jugadores,
                          SetPartidoRepository sets, RotacionRepository rotaciones,
                          PosicionRotacionRepository posiciones, PuntoSetRepository puntos, UsuarioActual usuarioActual, AccionRepository acciones, SustitucionRepository sustituciones) {
        this.partidos = partidos; this.equipos = equipos; this.jugadores = jugadores;
        this.sets = sets; this.rotaciones = rotaciones; this.posiciones = posiciones; this.puntos = puntos;
        this.usuarioActual = usuarioActual; this.acciones = acciones; this.sustituciones = sustituciones;
    }

    @Transactional
    public PartidoResponseDto crear(CrearPartidoRequestDto req) {
        Equipo local = equipo(req.equipoLocalId()), visitante = equipo(req.equipoVisitanteId());
        if (local.getId().equals(visitante.getId())) throw new ConflictoException("Un partido requiere dos equipos distintos.");
        Equipo saque = equipo(req.equipoSaqueInicialId());
        if (!esParticipante(saque, local, visitante)) throw new ConflictoException("El equipo que saca debe participar del partido.");
        Partido p = new Partido(); p.setPropietario(usuarioActual.get()); p.setFechaHora(req.fechaHora()); p.setEquipoLocal(local); p.setEquipoVisitante(visitante); p.setModoMarcador(req.modoMarcador());
        p = partidos.save(p);
        crearSet(p, 1, saque, local, req.local(), visitante, req.visitante());
        return respuesta(p);
    }

    @Transactional(readOnly = true)
    public List<PartidoResponseDto> listar() { return partidos.findAllByPropietarioIdOrderByFechaHoraDesc(usuarioActual.id()).stream().map(this::respuesta).toList(); }
    @Transactional(readOnly = true)
    public PartidoResponseDto obtener(Long id) { return respuesta(partido(id)); }

    @Transactional
    public PartidoResponseDto iniciar(Long id) {
        Partido p = partido(id);
        if (p.getEstado() != EstadoPartido.PROGRAMADO) throw new ConflictoException("Solo puede iniciarse un partido programado.");
        SetPartido set = sets.findByPartidoIdAndNumero(id, 1).orElseThrow();
        if (rotaciones.countBySetPartidoId(set.getId()) != 2) throw new ConflictoException("El set inicial requiere la formación completa de ambos equipos.");
        set.setEstado(EstadoSet.EN_CURSO); p.setEstado(EstadoPartido.EN_CURSO);
        return respuesta(p);
    }

    @Transactional
    public PartidoResponseDto crearSet(Long partidoId, CrearSetRequestDto req) {
        Partido p = partido(partidoId);
        if (p.getEstado() == EstadoPartido.FINALIZADO) throw new ConflictoException("El partido ya está finalizado.");
        SetPartido anterior = sets.findTopByPartidoIdOrderByNumeroDesc(partidoId).orElseThrow();
        if (anterior.getEstado() != EstadoSet.FINALIZADO) throw new ConflictoException("Debe finalizarse el set actual antes de crear otro.");
        if (anterior.getNumero() >= 5) throw new ConflictoException("Un partido no puede tener más de cinco sets.");
        Equipo saque;
        if (anterior.getNumero() == 4) {
            if (req.equipoSaqueInicialId() == null) throw new ConflictoException("Elegí el equipo que inicia el saque según el sorteo del tie-break.");
            saque = equipo(req.equipoSaqueInicialId());
            if (!esParticipante(saque, p.getEquipoLocal(), p.getEquipoVisitante())) throw new ConflictoException("El equipo que saca debe participar del partido.");
        } else {
            saque = anterior.getEquipoSaqueInicial().getId().equals(p.getEquipoLocal().getId())
                    ? p.getEquipoVisitante() : p.getEquipoLocal();
            if (req.equipoSaqueInicialId() != null && !req.equipoSaqueInicialId().equals(saque.getId()))
                throw new ConflictoException("En los sets 2 a 4 inicia el saque el equipo que no sacó primero en el set anterior.");
        }
        crearSet(p, anterior.getNumero()+1, saque, p.getEquipoLocal(), req.local(), p.getEquipoVisitante(), req.visitante());
        SetPartido nuevo = sets.findByPartidoIdAndNumero(partidoId, anterior.getNumero()+1).orElseThrow();
        nuevo.setEstado(EstadoSet.EN_CURSO); p.setEstado(EstadoPartido.EN_CURSO);
        return respuesta(p);
    }

    private void crearSet(Partido p, int numero, Equipo saque, Equipo local, FormacionInicialDto fLocal, Equipo visitante, FormacionInicialDto fVisitante) {
        validarFormacion(local, fLocal); validarFormacion(visitante, fVisitante);
        SetPartido set = new SetPartido(); set.setPartido(p); set.setNumero(numero); set.setEquipoSaqueInicial(saque); set.setEquipoAlSaque(saque);
        sets.save(set);
        crearRotacion(set, local, fLocal); crearRotacion(set, visitante, fVisitante);
    }

    private void validarFormacion(Equipo equipo, FormacionInicialDto f) {
        if (f.titulares() == null || f.titulares().size()!=6) throw new ConflictoException("Cada equipo debe presentar seis titulares.");
        Set<Integer> slots = f.titulares().stream().map(PosicionInicialDto::posicion).collect(Collectors.toSet());
        Set<Long> ids = f.titulares().stream().map(PosicionInicialDto::jugadorId).collect(Collectors.toSet());
        if (slots.size()!=6 || !slots.equals(Set.of(1,2,3,4,5,6)) || ids.size()!=6) throw new ConflictoException("Las posiciones 1 a 6 y los seis titulares deben ser únicos.");
        Map<Long, Jugador> found = jugadores.findAllById(ids).stream().collect(Collectors.toMap(Jugador::getId, j->j));
        if (found.size()!=6 || found.values().stream().anyMatch(j->!j.getEquipo().getId().equals(equipo.getId()) || j.getPosicion()==PosicionJugador.LIBERO))
            throw new ConflictoException("Los seis titulares deben pertenecer al equipo y no pueden ser líberos.");
        if (f.liberoId()!=null) {
            Jugador libero=jugador(f.liberoId());
            if (!libero.getEquipo().getId().equals(equipo.getId()) || libero.getPosicion()!=PosicionJugador.LIBERO || ids.contains(libero.getId()))
                throw new ConflictoException("El líbero debe pertenecer al equipo, tener esa posición y no estar entre los titulares.");
        }
    }

    private void crearRotacion(SetPartido set, Equipo equipo, FormacionInicialDto f) {
        Rotacion r=new Rotacion(); r.setSetPartido(set); r.setEquipo(equipo); r.setNumero(1);
        if(f.liberoId()!=null) r.setJugadorLibero(jugador(f.liberoId()));
        rotaciones.save(r);
        for(PosicionInicialDto slot:f.titulares()) { PosicionRotacion pr=new PosicionRotacion(); pr.setRotacion(r); pr.setPosicion(slot.posicion()); pr.setJugador(jugador(slot.jugadorId())); posiciones.save(pr); r.getJugadoresEnCancha().add(pr); }
    }

    @Transactional
    public PartidoResponseDto anotarManual(Long setId, PuntoManualRequestDto req) {
        SetPartido set=set(setId); if(set.getPartido().getModoMarcador()!=ModoMarcador.MANUAL) throw new ConflictoException("Este partido está configurado para anotación automática.");
        if("+1".equals(req.cambio())) { sumar(set, equipo(req.equipoId())); }
        else { restar(set, equipo(req.equipoId()), req.motivo()); }
        recalcular(set); return respuesta(set.getPartido());
    }

    @Transactional
    public PartidoResponseDto registrarRally(Long setId, RallyRequestDto req) {
        SetPartido set=set(setId); if(set.getPartido().getModoMarcador()!=ModoMarcador.AUTOMATICO) throw new ConflictoException("Este partido está configurado para anotación manual.");
        sumar(set, equipo(req.equipoGanadorId())); recalcular(set); return respuesta(set.getPartido());
    }

    @Transactional
    public PartidoResponseDto corregirPunto(Long setId, Long puntoId, CorregirPuntoRequestDto req) {
        SetPartido set=set(setId); PuntoSet point=puntos.findById(puntoId).orElseThrow(()->new RecursoNoEncontradoException("No existe el punto indicado."));
        if(!point.getSetPartido().getId().equals(setId)) throw new RecursoNoEncontradoException("El punto no pertenece al set indicado.");
        Equipo nuevo=equipo(req.equipoAnotadorId()); validarParticipante(set,nuevo);
        if (point.getEquipoAnotadorOriginal()==null) point.setEquipoAnotadorOriginal(point.getEquipoAnotador());
        point.setEquipoAnotador(nuevo); point.setMotivoCorreccion(req.motivo().trim()); point.setCorregidoEn(Instant.now()); puntos.save(point);
        recalcular(set); return respuesta(set.getPartido());
    }

    @Transactional
    public PartidoResponseDto cerrarRallyScouting(Long setId, java.util.UUID clave, Long ganadorId) {
        SetPartido set = set(setId);
        String rally = clave.toString();
        var anterior = puntos.findByRallyClave(rally);
        if (anterior.isPresent()) {
            PuntoSet punto = anterior.get();
            if (!punto.getSetPartido().getId().equals(setId) || !punto.getEquipoAnotador().getId().equals(ganadorId))
                throw new ConflictoException("El rally ya fue cerrado con otro resultado.");
            return respuesta(set.getPartido());
        }
        var contactos = acciones.findBySetPartidoIdAndRallyClave(setId, rally);
        if (contactos.stream().anyMatch(a -> a.getPuntoId() != null))
            throw new ConflictoException("Este rally ya está vinculado a un punto.");
        PuntoSet punto = sumar(set, equipo(ganadorId));
        punto.setRallyClave(rally);
        puntos.saveAndFlush(punto);
        contactos.forEach(a -> a.setPuntoId(punto.getId()));
        recalcular(set);
        return respuesta(set.getPartido());
    }

    private PuntoSet sumar(SetPartido set, Equipo anotador) {
        if(set.getEstado()!=EstadoSet.EN_CURSO) throw new ConflictoException("Solo se pueden anotar puntos en un set en curso.");
        validarParticipante(set, anotador);
        int seq=puntos.maxSecuencia(set.getId())+1;
        PuntoSet point=new PuntoSet(); point.setSetPartido(set); point.setSecuencia(seq); point.setEquipoAnotador(anotador); point.setEquipoSaqueAntes(set.getEquipoAlSaque()); point.setRegistradoEn(Instant.now()); return puntos.save(point);
    }
    private void restar(SetPartido set, Equipo team, String motivo) {
        if(set.getEstado()==EstadoSet.PENDIENTE) throw new ConflictoException("El set todavía no comenzó.");
        PuntoSet point=puntos.findFirstBySetPartidoIdAndEquipoAnotadorIdAndActivoTrueOrderBySecuenciaDesc(set.getId(), team.getId()).orElseThrow(()->new ConflictoException("Ese equipo no tiene puntos que puedan quitarse."));
        if(set.getEstado()==EstadoSet.FINALIZADO && (motivo==null || motivo.isBlank())) throw new ConflictoException("Para corregir un set cerrado se requiere explicar el motivo.");
        point.setActivo(false); point.setMotivoCorreccion(motivo==null?"Punto quitado manualmente":motivo.trim()); point.setCorregidoEn(Instant.now()); puntos.save(point);
    }

    @Transactional
    public PartidoResponseDto sustituir(Long setId,Long equipoId,Long saleId,Long entraId) {
        SetPartido set=set(setId);
        if(set.getEstado()!=EstadoSet.EN_CURSO) throw new ConflictoException("Los cambios solo se pueden realizar en un set en curso.");
        Equipo equipo=equipo(equipoId); validarParticipante(set,equipo);
        Jugador sale=jugador(saleId), entra=jugador(entraId);
        if(!sale.getEquipo().getId().equals(equipoId)||!entra.getEquipo().getId().equals(equipoId)) throw new ConflictoException("Ambos jugadores deben pertenecer al equipo.");
        if(sale.getPosicion()==PosicionJugador.LIBERO||entra.getPosicion()==PosicionJugador.LIBERO) throw new ConflictoException("El reemplazo del líbero se gestiona por separado de los cambios regulares.");
        List<Rotacion> rotations=rotaciones.findBySetPartidoIdAndEquipoIdOrderByNumero(setId,equipoId);
        Rotacion inicial=rotations.get(0), actual=rotations.get(rotations.size()-1);
        if(actual.getJugadoresEnCancha().stream().noneMatch(p->p.getJugador().getId().equals(saleId))) throw new ConflictoException("El jugador que sale debe estar en cancha.");
        if(actual.getJugadoresEnCancha().stream().anyMatch(p->p.getJugador().getId().equals(entraId)) || (actual.isLiberoActivo() && actual.getJugadorReemplazadoPorLibero().getId().equals(entraId))) throw new ConflictoException("El jugador que entra ya participa en la formación.");
        List<Sustitucion> prev=sustituciones.findBySetPartidoIdOrderByDespuesSecuenciaAscIdAsc(setId).stream().filter(s->s.getEquipo().getId().equals(equipoId)).toList();
        if(prev.size()>=6) throw new ConflictoException("El equipo ya utilizó sus seis sustituciones en este set.");
        Set<Long> titulares=inicial.getJugadoresEnCancha().stream().map(p->p.getJugador().getId()).collect(Collectors.toSet());
        boolean primera=titulares.contains(saleId) && !titulares.contains(entraId)
            && prev.stream().noneMatch(s->s.getSale().getId().equals(saleId)||s.getEntra().getId().equals(entraId));
        boolean regreso=!titulares.contains(saleId) && titulares.contains(entraId)
            && prev.stream().anyMatch(s->s.getSale().getId().equals(entraId)&&s.getEntra().getId().equals(saleId))
            && prev.stream().noneMatch(s->s.getSale().getId().equals(saleId));
        if(!primera&&!regreso) throw new ConflictoException("El titular puede regresar una vez, únicamente por el suplente que lo reemplazó.");
        Sustitucion evento=new Sustitucion(); evento.setSetPartido(set); evento.setEquipo(equipo); evento.setSale(sale); evento.setEntra(entra); evento.setDespuesSecuencia(puntos.maxSecuencia(setId));
        sustituciones.saveAndFlush(evento); recalcular(set); return respuesta(set.getPartido());
    }

    private void recalcular(SetPartido set) {
        int local=0, visitante=0; Equipo servidor=set.getEquipoSaqueInicial(); int nroRot=1;
        Map<Long,Rotacion> current=new HashMap<>();
        rotaciones.deleteAll(rotaciones.findBySetPartidoIdAndNumeroGreaterThanOrderByNumeroAsc(set.getId(),1));
        for(Rotacion r:rotaciones.findBySetPartidoIdAndNumeroGreaterThanOrderByNumeroAsc(set.getId(),0)) current.putIfAbsent(r.getEquipo().getId(),r);
        List<Sustitucion> cambios=sustituciones.findBySetPartidoIdOrderByDespuesSecuenciaAscIdAsc(set.getId()); int cambioIndex=0;
        while(cambioIndex<cambios.size()&&cambios.get(cambioIndex).getDespuesSecuencia()==0){Sustitucion c=cambios.get(cambioIndex++);current.put(c.getEquipo().getId(),aplicarCambio(current.get(c.getEquipo().getId()),c,++nroRot));}
        for(PuntoSet point:puntos.findBySetPartidoIdOrderBySecuenciaAsc(set.getId())) {
          if(point.isActivo()) {
            Equipo scorer=point.getEquipoAnotador(); if(scorer.getId().equals(set.getPartido().getEquipoLocal().getId())) local++; else visitante++;
            if(!scorer.getId().equals(servidor.getId())) {
                Equipo previousServer=servidor;
                Rotacion before=current.get(scorer.getId());
                if(before!=null) { Rotacion next=rotar(before, nroRot+1); nroRot++; current.put(scorer.getId(),next); }
                Rotacion receiving=current.get(scorer.getId());
                if(receiving!=null && receiving.isLiberoActivo() && (jugadorEn(receiving,4).getJugador().getId().equals(receiving.getJugadorLibero().getId()) || jugadorEn(receiving,1).getJugador().getId().equals(receiving.getJugadorLibero().getId()))) {
                    Rotacion restored=sustituirLibero(receiving,nroRot+1,false);nroRot++;current.put(scorer.getId(),restored);
                }
                servidor=scorer;
                Rotacion lostServe=current.get(previousServer.getId());
                if(lostServe!=null && lostServe.getJugadorLibero()!=null && !lostServe.isLiberoActivo()) {
                    PosicionRotacion servingSlot=jugadorEn(lostServe,1);
                    if(servingSlot!=null && servingSlot.getPosicion()==1 && servingSlot.getJugador().getPosicion()==PosicionJugador.CENTRAL) {
                        Rotacion defensive=sustituirLibero(lostServe,nroRot+1,true);nroRot++;current.put(previousServer.getId(),defensive);
                    }
                }
            }
          }
          while(cambioIndex<cambios.size()&&cambios.get(cambioIndex).getDespuesSecuencia()==point.getSecuencia()){Sustitucion c=cambios.get(cambioIndex++);current.put(c.getEquipo().getId(),aplicarCambio(current.get(c.getEquipo().getId()),c,++nroRot));}
        }
        set.setPuntosLocal(local); set.setPuntosVisitante(visitante); set.setEquipoAlSaque(servidor);
        int objetivo=set.getNumero()==5?15:25;
        Equipo ganador=local>=objetivo && local-visitante>=2?set.getPartido().getEquipoLocal():visitante>=objetivo && visitante-local>=2?set.getPartido().getEquipoVisitante():null;
        set.setEquipoGanador(ganador); set.setEstado(ganador==null?EstadoSet.EN_CURSO:EstadoSet.FINALIZADO);
        List<SetPartido> todos=sets.findByPartidoIdOrderByNumero(set.getPartido().getId());
        long winsLocal=todos.stream().filter(s->s.getEquipoGanador()!=null && s.getEquipoGanador().getId().equals(set.getPartido().getEquipoLocal().getId())).count();
        long winsVisit=todos.stream().filter(s->s.getEquipoGanador()!=null && s.getEquipoGanador().getId().equals(set.getPartido().getEquipoVisitante().getId())).count();
        Partido p=set.getPartido(); p.setEstado(winsLocal>=3||winsVisit>=3?EstadoPartido.FINALIZADO:EstadoPartido.EN_CURSO);
        sets.save(set); partidos.save(p);
    }

    private Rotacion rotar(Rotacion old,int number) {
        List<PosicionRotacion> slots=old.getJugadoresEnCancha().stream().sorted(Comparator.comparing(PosicionRotacion::getPosicion)).toList();
        Rotacion r=new Rotacion(); r.setSetPartido(old.getSetPartido()); r.setEquipo(old.getEquipo()); r.setJugadorLibero(old.getJugadorLibero()); r.setJugadorReemplazadoPorLibero(old.getJugadorReemplazadoPorLibero()); r.setLiberoActivo(old.isLiberoActivo()); r.setNumero(number); rotaciones.save(r);
        for(PosicionRotacion slot:slots) { PosicionRotacion n=new PosicionRotacion(); n.setRotacion(r); n.setPosicion(slot.getPosicion()==1?6:slot.getPosicion()-1); n.setJugador(slot.getJugador()); posiciones.save(n); r.getJugadoresEnCancha().add(n); }
        return r;
    }

    private PosicionRotacion jugadorEn(Rotacion rotation,int position) {
        return rotation.getJugadoresEnCancha().stream().filter(slot->slot.getPosicion()==position).findFirst().orElseThrow();
    }

    private Rotacion sustituirLibero(Rotacion old,int number,boolean entra) {
        Rotacion next=new Rotacion();next.setSetPartido(old.getSetPartido());next.setEquipo(old.getEquipo());next.setJugadorLibero(old.getJugadorLibero());next.setNumero(number);
        next.setLiberoActivo(entra);next.setJugadorReemplazadoPorLibero(entra?jugadorEn(old,1).getJugador():null);rotaciones.save(next);
        for(PosicionRotacion slot:old.getJugadoresEnCancha()) {
            PosicionRotacion copy=new PosicionRotacion();copy.setRotacion(next);copy.setPosicion(slot.getPosicion());
            copy.setJugador(entra&&slot.getPosicion()==1?old.getJugadorLibero():!entra&&slot.getJugador().getId().equals(old.getJugadorLibero().getId())?old.getJugadorReemplazadoPorLibero():slot.getJugador());
            posiciones.save(copy);next.getJugadoresEnCancha().add(copy);
        }
        return next;
    }

    private Rotacion aplicarCambio(Rotacion old,Sustitucion cambio,int number){
        if(old==null || old.getJugadoresEnCancha().stream().noneMatch(p->p.getJugador().getId().equals(cambio.getSale().getId())) || old.getJugadoresEnCancha().stream().anyMatch(p->p.getJugador().getId().equals(cambio.getEntra().getId()))) throw new ConflictoException("La corrección entra en conflicto con un cambio registrado. Revisá la secuencia de sustituciones.");
        Rotacion next=new Rotacion();next.setSetPartido(old.getSetPartido());next.setEquipo(old.getEquipo());next.setNumero(number);next.setJugadorLibero(old.getJugadorLibero());next.setJugadorReemplazadoPorLibero(old.getJugadorReemplazadoPorLibero());next.setLiberoActivo(old.isLiberoActivo());rotaciones.save(next);
        for(PosicionRotacion slot:old.getJugadoresEnCancha()){PosicionRotacion copy=new PosicionRotacion();copy.setRotacion(next);copy.setPosicion(slot.getPosicion());copy.setJugador(slot.getJugador().getId().equals(cambio.getSale().getId())?cambio.getEntra():slot.getJugador());posiciones.save(copy);next.getJugadoresEnCancha().add(copy);}return next;
    }

    private PartidoResponseDto respuesta(Partido p) {
        Equipo localEquipo=equipo(p.getEquipoLocal().getId());
        Equipo visitanteEquipo=equipo(p.getEquipoVisitante().getId());
        List<SetPartido> partidoSets=sets.findByPartidoIdOrderByNumero(p.getId());
        int wl=(int)partidoSets.stream().filter(s->s.getEquipoGanador()!=null&&s.getEquipoGanador().getId().equals(p.getEquipoLocal().getId())).count();
        int wv=(int)partidoSets.stream().filter(s->s.getEquipoGanador()!=null&&s.getEquipoGanador().getId().equals(p.getEquipoVisitante().getId())).count();
        var setDtos=partidoSets.stream().map(s->{var rs=rotaciones.findBySetPartidoIdAndNumeroGreaterThanOrderByNumeroAsc(s.getId(),0); Map<Long,Rotacion> latest=new LinkedHashMap<>(); rs.forEach(r->latest.put(r.getEquipo().getId(),r));
            var rd=latest.values().stream().map(r->new PartidoResponseDto.RotacionDto(r.getEquipo().getId(),r.getNumero(),r.getJugadorLibero()==null?null:r.getJugadorLibero().getId(),r.isLiberoActivo(),r.getJugadorReemplazadoPorLibero()==null?null:r.getJugadorReemplazadoPorLibero().getId(),r.getJugadoresEnCancha().stream().sorted(Comparator.comparing(PosicionRotacion::getPosicion)).map(pos->new PartidoResponseDto.JugadorPosicionDto(pos.getJugador().getId(),pos.getJugador().getNombre(),pos.getPosicion())).toList())).toList();
            var pd=puntos.findBySetPartidoIdOrderBySecuenciaAsc(s.getId()).stream().map(pt->new PartidoResponseDto.PuntoDto(pt.getId(),pt.getSecuencia(),pt.getEquipoAnotador().getId(),pt.getEquipoAnotadorOriginal()==null?null:pt.getEquipoAnotadorOriginal().getId(),pt.isActivo(),pt.getMotivoCorreccion())).toList();
            return new PartidoResponseDto.SetDto(s.getId(),s.getNumero(),s.getPuntosLocal(),s.getPuntosVisitante(),s.getEstado(),s.getEquipoSaqueInicial()==null?null:s.getEquipoSaqueInicial().getId(),s.getEquipoAlSaque()==null?null:s.getEquipoAlSaque().getId(),s.getEquipoGanador()==null?null:s.getEquipoGanador().getId(),rd,pd);
        }).toList();
        return new PartidoResponseDto(p.getId(),p.getFechaHora(),p.getEstado(),p.getModoMarcador(),new PartidoResponseDto.EquipoDto(localEquipo.getId(),localEquipo.getNombre()),new PartidoResponseDto.EquipoDto(visitanteEquipo.getId(),visitanteEquipo.getNombre()),wl,wv,setDtos);
    }
    private Equipo equipo(Long id){return equipos.findByIdAndPropietarioId(id, usuarioActual.id()).orElseThrow(()->new RecursoNoEncontradoException("No existe el equipo solicitado."));}
    private Jugador jugador(Long id){return jugadores.findById(id).orElseThrow(()->new RecursoNoEncontradoException("No existe el jugador solicitado."));}
    private Partido partido(Long id){return partidos.findByIdAndPropietarioId(id, usuarioActual.id()).orElseThrow(()->new RecursoNoEncontradoException("No existe el partido solicitado."));}
    private SetPartido set(Long id){SetPartido s=sets.bloquear(id).orElseThrow(()->new RecursoNoEncontradoException("No existe el set solicitado.")); if(s.getPartido().getPropietario()==null || !s.getPartido().getPropietario().getId().equals(usuarioActual.id()))throw new RecursoNoEncontradoException("No existe el set solicitado."); return s;}
    private boolean esParticipante(Equipo e,Equipo l,Equipo v){return e.getId().equals(l.getId())||e.getId().equals(v.getId());}
    private void validarParticipante(SetPartido s,Equipo e){if(!esParticipante(e,s.getPartido().getEquipoLocal(),s.getPartido().getEquipoVisitante()))throw new ConflictoException("El equipo no pertenece a este partido.");}
}
