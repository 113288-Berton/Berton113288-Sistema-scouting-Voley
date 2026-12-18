package ar.edu.utn.frc.tup.lc.iii;

import ar.edu.utn.frc.tup.lc.iii.dtos.AccionRequestDto;
import ar.edu.utn.frc.tup.lc.iii.entities.*;
import ar.edu.utn.frc.tup.lc.iii.exceptions.*;
import ar.edu.utn.frc.tup.lc.iii.repositories.*;
import ar.edu.utn.frc.tup.lc.iii.services.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ScoutingServiceTest {
    @Mock PuntoSetRepository puntos; @Mock PartidoRepository partidos; @Mock AccionRepository acciones; @Mock SetPartidoRepository sets; @Mock JugadorRepository jugadores;
    @Mock EquipoRepository equipos; @Mock HabilidadRepository habilidades; @Mock EvaluacionRepository evaluaciones;
    @Mock ZonaCanchaRepository zonas; @Mock UsuarioActual usuario; @Mock RotacionRepository rotaciones;
    ScoutingService service; SetPartido set; Equipo local; Jugador jugador; Habilidad habilidad; Evaluacion evaluacion; ZonaCancha zona;
    AccionRequestDto request=new AccionRequestDto(10L,20L,30L,null,50L,"LOCAL",null,null,50L,"VISITANTE",null);
    @BeforeEach void setup(){
        service=new ScoutingService(acciones,sets,jugadores,equipos,habilidades,evaluaciones,zonas,usuario,partidos,puntos,rotaciones);
        Usuario owner=new Usuario();owner.setId(1L);local=new Equipo();local.setId(10L);local.setNombre("Local");
        Equipo visitante=new Equipo();visitante.setId(11L);Partido p=new Partido();p.setPropietario(owner);p.setEquipoLocal(local);p.setEquipoVisitante(visitante);
        set=new SetPartido();set.setId(5L);set.setPartido(p);set.setEstado(EstadoSet.EN_CURSO);
        jugador=new Jugador();jugador.setId(20L);jugador.setNombre("Jugador");jugador.setEquipo(local);
        habilidad=new Habilidad();habilidad.setId(30L);habilidad.setNombre("Recepción");
        evaluacion=new Evaluacion();evaluacion.setId(40L);evaluacion.setNombre("Positiva");
        zona=new ZonaCancha();zona.setId(50L);zona.setNombre("Zona 1");
        lenient().when(usuario.id()).thenReturn(1L);lenient().when(sets.findById(5L)).thenReturn(Optional.of(set));lenient().when(sets.bloquear(5L)).thenReturn(Optional.of(set));
    }
    private void valid(){when(equipos.findByIdAndPropietarioId(10L,1L)).thenReturn(Optional.of(local));when(jugadores.findByIdAndEquipoId(20L,10L)).thenReturn(Optional.of(jugador));
        when(habilidades.findById(30L)).thenReturn(Optional.of(habilidad));when(zonas.findById(50L)).thenReturn(Optional.of(zona));}
    @Test void registraConZonaSinModificarMarcador(){valid();when(acciones.save(any())).thenAnswer(i->i.getArgument(0));var result=service.crear(5L,request);
        assertEquals("Recepción",result.habilidad());assertEquals("Zona 1",result.zona());assertNull(result.evaluacion());assertEquals(50L,result.zonaDestinoId());assertTrue(result.activa());assertEquals(0,set.getPuntosLocal());}
    @Test void rechazaContactoSinDestino(){valid();var sinDestino=new AccionRequestDto(10L,20L,30L,null,50L,"LOCAL",null,null,null,null,null);
        assertThrows(ConflictoException.class,()->service.crear(5L,sinDestino));verify(acciones,never()).save(any());}
    @Test void rechazaJugadorDeOtroEquipo(){when(equipos.findByIdAndPropietarioId(10L,1L)).thenReturn(Optional.of(local));when(jugadores.findByIdAndEquipoId(20L,10L)).thenReturn(Optional.empty());
        assertThrows(ConflictoException.class,()->service.crear(5L,request));verify(acciones,never()).save(any());}
    @Test void impideConsultarSetDeOtroUsuario(){when(usuario.id()).thenReturn(2L);assertThrows(RecursoNoEncontradoException.class,()->service.listar(5L));verifyNoInteractions(acciones);}
    @Test void corrigeAccionExistente(){Accion a=new Accion();a.setId(8L);a.setSetPartido(set);when(acciones.findByIdAndSetPartidoId(8L,5L)).thenReturn(Optional.of(a));valid();when(acciones.save(any())).thenAnswer(i->i.getArgument(0));
        var result=service.corregir(5L,8L,request);assertEquals("Jugador",result.jugador());assertEquals("LOCAL",result.ladoCancha());assertNotNull(result.modificadaEn());}
    @Test void anulaYNoPermiteAnularNiEditarOtraVez(){Accion a=new Accion();a.setId(8L);a.setSetPartido(set);a.setEquipo(local);a.setJugador(jugador);a.setHabilidad(habilidad);a.setEvaluacion(evaluacion);a.setZonaCancha(zona);
        when(acciones.findByIdAndSetPartidoId(8L,5L)).thenReturn(Optional.of(a));when(acciones.save(any())).thenAnswer(i->i.getArgument(0));
        assertFalse(service.anular(5L,8L).activa());assertThrows(ConflictoException.class,()->service.anular(5L,8L));assertThrows(ConflictoException.class,()->service.corregir(5L,8L,request));}
}
