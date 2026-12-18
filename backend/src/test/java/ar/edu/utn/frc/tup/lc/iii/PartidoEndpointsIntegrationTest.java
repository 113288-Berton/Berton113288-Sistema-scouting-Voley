package ar.edu.utn.frc.tup.lc.iii;

import ar.edu.utn.frc.tup.lc.iii.repositories.EquipoRepository;
import ar.edu.utn.frc.tup.lc.iii.entities.Usuario;
import ar.edu.utn.frc.tup.lc.iii.repositories.UsuarioRepository;
import ar.edu.utn.frc.tup.lc.iii.services.UsuarioActual;
import org.springframework.security.test.context.support.WithMockUser;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import ar.edu.utn.frc.tup.lc.iii.repositories.JugadorRepository;
import ar.edu.utn.frc.tup.lc.iii.repositories.SustitucionRepository;
import ar.edu.utn.frc.tup.lc.iii.repositories.PartidoRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import ar.edu.utn.frc.tup.lc.iii.controllers.EquipoController;
import ar.edu.utn.frc.tup.lc.iii.controllers.JugadorController;
import ar.edu.utn.frc.tup.lc.iii.controllers.PartidoController;
import ar.edu.utn.frc.tup.lc.iii.controllers.PuntajeController;
import ar.edu.utn.frc.tup.lc.iii.exceptions.ApiExceptionHandler;
import ar.edu.utn.frc.tup.lc.iii.services.PartidoService;
import ar.edu.utn.frc.tup.lc.iii.services.impl.EquipoServiceImpl;
import ar.edu.utn.frc.tup.lc.iii.services.impl.JugadorServiceImpl;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK, properties = {
        "spring.datasource.url=jdbc:h2:mem:scoutingtest;DB_CLOSE_DELAY=-1;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop", "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect"
})
@AutoConfigureMockMvc
@EntityScan("ar.edu.utn.frc.tup.lc.iii.entities")
@EnableJpaRepositories("ar.edu.utn.frc.tup.lc.iii.repositories")
@EnableTransactionManagement
@ImportAutoConfiguration({DataSourceAutoConfiguration.class, HibernateJpaAutoConfiguration.class,
        JacksonAutoConfiguration.class, WebMvcAutoConfiguration.class})
@WithMockUser(username = "planillero@example.local")
@Import({UsuarioActual.class, EquipoController.class, JugadorController.class, PartidoController.class, PuntajeController.class,
        ApiExceptionHandler.class, EquipoServiceImpl.class, JugadorServiceImpl.class, PartidoService.class})
class PartidoEndpointsIntegrationTest {
    @Autowired MockMvc http;
    private final ObjectMapper json = new ObjectMapper();
    @Autowired PartidoRepository partidos;
    @Autowired JugadorRepository jugadores;
    @Autowired EquipoRepository equipos;
    @Autowired SustitucionRepository sustituciones;

    @Autowired UsuarioRepository usuarios;

    @BeforeEach void limpiar() {
        sustituciones.deleteAll();
        partidos.deleteAll();
        jugadores.deleteAll();
        equipos.deleteAll();
        usuarios.deleteAll();
        Usuario usuario = new Usuario();
        usuario.setNombre("Planillero");
        usuario.setEmail("planillero@example.local");
        usuario.setPasswordHash("test");
        usuarios.save(usuario);
    }

    @Test void cambiosPersistenAlRecalcularYRespetanLaPareja() throws Exception {
        Fixture f=fixture("AUTOMATICO");
        long suplente=request("POST","/api/equipos/"+f.local+"/jugadores",Map.of("nombre","Suplente","numeroCamiseta",8,"posicion","PUNTA"),201).get("id").asLong();
        JsonNode state=request("POST","/api/partidos/"+f.partido+"/iniciar",null,200);
        long set=state.at("/sets/0/id").asLong(), titular=playerAt(state,f.local,2);
        String url="/api/sets/"+set+"/sustituciones";
        state=request("POST",url,Map.of("equipoId",f.local,"saleId",titular,"entraId",suplente),200);
        assertEquals("EN_CURSO",state.get("estado").asText());
        assertEquals(suplente,playerAt(state,f.local,2));
        state=request("POST","/api/sets/"+set+"/rallies",Map.of("equipoGanadorId",f.visitante),200);
        assertEquals(suplente,playerAt(state,f.local,2));
        long punto=state.at("/sets/0/puntos/0/id").asLong();
        state=request("PUT","/api/sets/"+set+"/puntos/"+punto,Map.of("equipoAnotadorId",f.local,"motivo","Corrección de prueba"),200);
        assertEquals(suplente,playerAt(state,f.local,2));
        request("POST",url,Map.of("equipoId",f.local,"saleId",suplente,"entraId",f.localLibero),409);
        state=request("POST",url,Map.of("equipoId",f.local,"saleId",suplente,"entraId",titular),200);
        assertEquals(titular,playerAt(state,f.local,2));
        request("POST",url,Map.of("equipoId",f.local,"saleId",titular,"entraId",suplente),409);
    }

    @Test void scoutingCierraRallyUnaSolaVezYValidaGanador() throws Exception {
        Fixture f=fixture("MANUAL");
        JsonNode started=request("POST","/api/partidos/"+f.partido+"/iniciar",null,200);
        long set=started.at("/sets/0/id").asLong();
        assertEquals(f.local,started.at("/sets/0/equipoAlSaqueId").asLong());
        String key=UUID.randomUUID().toString();
        String endpoint="/api/sets/"+set+"/scouting/rallies/"+key+"/cerrar";
        JsonNode result=request("POST",endpoint,Map.of("equipoGanadorId",f.visitante),200);
        assertEquals(1,result.at("/sets/0/puntosVisitante").asInt());
        assertEquals(f.visitante,result.at("/sets/0/equipoAlSaqueId").asLong());
        result=request("POST",endpoint,Map.of("equipoGanadorId",f.visitante),200);
        assertEquals(1,result.at("/sets/0/puntosVisitante").asInt());
        request("POST",endpoint,Map.of("equipoGanadorId",f.local),409);
        String next="/api/sets/"+set+"/scouting/rallies/"+UUID.randomUUID()+"/cerrar";
        result=request("POST",next,Map.of("equipoGanadorId",f.visitante),200);
        assertEquals(f.visitante,result.at("/sets/0/equipoAlSaqueId").asLong());
        next="/api/sets/"+set+"/scouting/rallies/"+UUID.randomUUID()+"/cerrar";
        result=request("POST",next,Map.of("equipoGanadorId",f.local),200);
        assertEquals(f.local,result.at("/sets/0/equipoAlSaqueId").asLong());
    }

    @Test void modoManualPermiteSumarYRestarYRechazaRallyAutomatico() throws Exception {
        Fixture f=fixture("MANUAL");
        JsonNode started=request("POST","/api/partidos/"+f.partido+"/iniciar",null,200);
        long set=started.at("/sets/0/id").asLong();
        JsonNode score=request("POST","/api/sets/"+set+"/puntos",Map.of("equipoId",f.local,"cambio","+1"),200);
        assertEquals(1,score.at("/sets/0/puntosLocal").asInt());
        score=request("POST","/api/sets/"+set+"/puntos",Map.of("equipoId",f.local,"cambio","-1"),200);
        assertEquals(0,score.at("/sets/0/puntosLocal").asInt());
        request("POST","/api/sets/"+set+"/rallies",Map.of("equipoGanadorId",f.local),409);
    }

    @Test void modoAutomaticoCierraSetYPermiteCorregirloYReabrirlo() throws Exception {
        Fixture f=fixture("AUTOMATICO");
        JsonNode started=request("POST","/api/partidos/"+f.partido+"/iniciar",null,200);
        long set=started.at("/sets/0/id").asLong();
        JsonNode state=null;
        for(int i=0;i<25;i++) state=request("POST","/api/sets/"+set+"/rallies",Map.of("equipoGanadorId",f.local),200);
        assertEquals("FINALIZADO",state.at("/sets/0/estado").asText());
        assertEquals(25,state.at("/sets/0/puntosLocal").asInt());
        long pointId=state.at("/sets/0/puntos/24/id").asLong();
        state=request("PUT","/api/sets/"+set+"/puntos/"+pointId,
                Map.of("equipoAnotadorId",f.visitante,"motivo","Anotación asignada al equipo incorrecto"),200);
        assertEquals("EN_CURSO",state.at("/sets/0/estado").asText());
        assertEquals(24,state.at("/sets/0/puntosLocal").asInt());
        assertEquals(1,state.at("/sets/0/puntosVisitante").asInt());
        assertEquals(f.visitante,state.at("/sets/0/puntos/24/equipoAnotadorId").asLong());
        assertEquals(f.local,state.at("/sets/0/puntos/24/equipoAnotadorOriginalId").asLong());
        assertEquals("Anotación asignada al equipo incorrecto",state.at("/sets/0/puntos/24/motivoCorreccion").asText());
    }

    @Test void recuperacionDelSaqueActualizaEquipoAlSaqueYRotaAlEquipoQueRecupera() throws Exception {
        Fixture f=fixture("AUTOMATICO");
        JsonNode started=request("POST","/api/partidos/"+f.partido+"/iniciar",null,200);
        long set=started.at("/sets/0/id").asLong();
        JsonNode state=request("POST","/api/sets/"+set+"/rallies",Map.of("equipoGanadorId",f.visitante),200);
        assertEquals(f.visitante,state.at("/sets/0/equipoAlSaqueId").asLong());
        JsonNode rots=state.at("/sets/0/rotaciones");
        JsonNode visitorRotation=null;
        for(JsonNode rotation:rots) if(rotation.get("equipoId").asLong()==f.visitante) visitorRotation=rotation;
        assertNotNull(visitorRotation);
        assertEquals(2,visitorRotation.get("numero").asInt());
        assertEquals(f.visitanteTitular1,visitorRotation.at("/titulares/5/jugadorId").asLong());
    }

    @Test void liberoReemplazaAlCentralZagueroYRegresaCuandoVuelveALaRed() throws Exception {
        long local=crearEquipo("Local libero"), visitante=crearEquipo("Visitante libero");
        List<Long> localPlayers=crearJugadores(local), visitorPlayers=crearJugadores(visitante);
        Map<String,Object> request=new LinkedHashMap<>();request.put("fechaHora","2026-11-11T18:00:00");
        request.put("equipoLocalId",local);request.put("equipoVisitanteId",visitante);
        request.put("equipoSaqueInicialId",local);request.put("modoMarcador","AUTOMATICO");
        request.put("local",formacionConCentralEnZonaUno(localPlayers));request.put("visitante",formacion(visitorPlayers));
        JsonNode match=request("POST","/api/partidos",request,201);
        long matchId=match.get("id").asLong();
        JsonNode state=request("POST","/api/partidos/"+matchId+"/iniciar",null,200);
        long set=state.at("/sets/0/id").asLong();

        state=request("POST","/api/sets/"+set+"/rallies",Map.of("equipoGanadorId",visitante),200);
        JsonNode localRotation=rotation(state,local);
        assertTrue(localRotation.get("liberoActivo").asBoolean());
        assertEquals(localPlayers.get(6),playerAt(state,local,1));
        assertEquals(localPlayers.get(3),localRotation.get("jugadorReemplazadoPorLiberoId").asLong());

        state=request("POST","/api/sets/"+set+"/rallies",Map.of("equipoGanadorId",visitante),200);
        assertEquals(localPlayers.get(6),playerAt(state,local,1));
        state=request("POST","/api/sets/"+set+"/rallies",Map.of("equipoGanadorId",local),200);
        assertEquals(localPlayers.get(6),playerAt(state,local,6));
        state=request("POST","/api/sets/"+set+"/rallies",Map.of("equipoGanadorId",local),200);
        assertEquals(localPlayers.get(6),playerAt(state,local,6));
        state=request("POST","/api/sets/"+set+"/rallies",Map.of("equipoGanadorId",visitante),200);
        state=request("POST","/api/sets/"+set+"/rallies",Map.of("equipoGanadorId",local),200);
        assertEquals(localPlayers.get(6),playerAt(state,local,5));
        state=request("POST","/api/sets/"+set+"/rallies",Map.of("equipoGanadorId",local),200);
        state=request("POST","/api/sets/"+set+"/rallies",Map.of("equipoGanadorId",visitante),200);
        state=request("POST","/api/sets/"+set+"/rallies",Map.of("equipoGanadorId",local),200);
        localRotation=rotation(state,local);
        assertFalse(localRotation.get("liberoActivo").asBoolean());
        assertEquals(localPlayers.get(3),playerAt(state,local,4));
    }

    private JsonNode rotation(JsonNode state,long teamId){for(JsonNode r:state.at("/sets/0/rotaciones"))if(r.get("equipoId").asLong()==teamId)return r;throw new AssertionError("Falta la rotación del equipo "+teamId);}
    private long playerAt(JsonNode state,long teamId,int zone){for(JsonNode r:state.at("/sets/0/rotaciones"))if(r.get("equipoId").asLong()==teamId)for(JsonNode p:r.get("titulares"))if(p.get("posicion").asInt()==zone)return p.get("jugadorId").asLong();throw new AssertionError("Falta la zona "+zone);}
    private Map<String,Object> formacionConCentralEnZonaUno(List<Long> ids){List<Map<String,Object>> titular=new ArrayList<>();int[] order={3,0,1,4,2,5};for(int zone=1;zone<=6;zone++)titular.add(Map.of("jugadorId",ids.get(order[zone-1]),"posicion",zone));return Map.of("titulares",titular,"liberoId",ids.get(6));}

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void alternaPrimerSaqueYExigeSorteoEnTieBreak(boolean sacaLocalEnTieBreak) throws Exception {
        Fixture f=fixture("AUTOMATICO");
        String endpoint="/api/partidos/"+f.partido+"/sets";
        JsonNode state=request("POST","/api/partidos/"+f.partido+"/iniciar",null,200);
        // The first set ends with the visitor serving; set 2 must also start with
        // the visitor, because alternation uses the INITIAL server, not the last.
        for(int index=0;index<4;index++) {
            long expectedServer=index%2==0?f.local:f.visitante;
            assertEquals(expectedServer,state.at("/sets/"+index+"/equipoSaqueInicialId").asLong());
            long setId=state.at("/sets/"+index+"/id").asLong();
            long winner=index%2==0?f.visitante:f.local;
            if(index==0)request("POST",endpoint,formacionesDelUltimoSet(state),409);
            for(int point=0;point<25;point++)
                state=request("POST","/api/sets/"+setId+"/rallies",Map.of("equipoGanadorId",winner),200);
            Map<String,Object> body=formacionesDelUltimoSet(state);
            if(index<3){
                body.put("equipoSaqueInicialId",expectedServer);
                request("POST",endpoint,body,409);
                body.remove("equipoSaqueInicialId");
                state=request("POST",endpoint,body,200);
                assertEquals(winner,state.at("/sets/"+(index+1)+"/equipoAlSaqueId").asLong());
            }
        }
        assertEquals(2,state.get("setsLocal").asInt());
        assertEquals(2,state.get("setsVisitante").asInt());
        Map<String,Object> body=formacionesDelUltimoSet(state);
        request("POST",endpoint,body,409);
        body.put("equipoSaqueInicialId",crearEquipo("Ajeno"));
        request("POST",endpoint,body,409);
        long tieServer=sacaLocalEnTieBreak?f.local:f.visitante;
        body.put("equipoSaqueInicialId",tieServer);
        state=request("POST",endpoint,body,200);
        assertEquals(tieServer,state.at("/sets/4/equipoSaqueInicialId").asLong());
        assertEquals(tieServer,state.at("/sets/4/equipoAlSaqueId").asLong());
        long setId=state.at("/sets/4/id").asLong();
        for(int point=0;point<14;point++){
            state=request("POST","/api/sets/"+setId+"/rallies",Map.of("equipoGanadorId",f.local),200);
            state=request("POST","/api/sets/"+setId+"/rallies",Map.of("equipoGanadorId",f.visitante),200);
        }
        state=request("POST","/api/sets/"+setId+"/rallies",Map.of("equipoGanadorId",f.local),200);
        assertEquals("EN_CURSO",state.at("/sets/4/estado").asText());
        state=request("POST","/api/sets/"+setId+"/rallies",Map.of("equipoGanadorId",f.local),200);
        assertEquals("FINALIZADO",state.get("estado").asText());
        assertEquals(16,state.at("/sets/4/puntosLocal").asInt());
        assertEquals(3,state.get("setsLocal").asInt());
        request("POST",endpoint,body,409);
    }

    private Map<String,Object> formacionesDelUltimoSet(JsonNode state) {
        Map<String,Object> body=new LinkedHashMap<>();
        JsonNode last=state.get("sets").get(state.get("sets").size()-1);
        for(JsonNode rotation:last.get("rotaciones")){
            List<Map<String,Object>> titulares=new ArrayList<>();
            for(JsonNode slot:rotation.get("titulares"))
                titulares.add(Map.of("jugadorId",slot.get("jugadorId").asLong(),"posicion",slot.get("posicion").asInt()));
            String side=rotation.get("equipoId").asLong()==state.at("/local/id").asLong()?"local":"visitante";
            body.put(side,Map.of("titulares",titulares));
        }
        return body;
    }

    private Fixture fixture(String modo) throws Exception {
        long local=crearEquipo("Local"), visitante=crearEquipo("Visitante");
        List<Long> l=crearJugadores(local), v=crearJugadores(visitante);
        Map<String,Object> req=new LinkedHashMap<>();
        req.put("fechaHora","2026-11-11T18:00:00"); req.put("equipoLocalId",local); req.put("equipoVisitanteId",visitante);
        req.put("equipoSaqueInicialId",local); req.put("modoMarcador",modo);
        req.put("local",formacion(l)); req.put("visitante",formacion(v));
        JsonNode partido=request("POST","/api/partidos",req,201);
        return new Fixture(local,visitante,partido.get("id").asLong(),v.get(0),l.get(3),l.get(6));
    }
    private long crearEquipo(String nombre) throws Exception {
        return request("POST","/api/equipos",Map.of("nombre",nombre+UUID.randomUUID().toString().substring(0,5)),201).get("id").asLong();
    }
    private List<Long> crearJugadores(long equipo) throws Exception {
        List<Long> ids=new ArrayList<>();
        String[] pos={"ARMADOR","PUNTA","PUNTA","CENTRAL","CENTRAL","OPUESTO","LIBERO"};
        for(int i=0;i<pos.length;i++) ids.add(request("POST","/api/equipos/"+equipo+"/jugadores",
                Map.of("nombre","Jugador "+(i+1),"numeroCamiseta",i+1,"posicion",pos[i]),201).get("id").asLong());
        return ids;
    }
    private Map<String,Object> formacion(List<Long> ids) {
        List<Map<String,Object>> titulares=new ArrayList<>();
        for(int i=0;i<6;i++) titulares.add(Map.of("jugadorId",ids.get(i),"posicion",i+1));
        return Map.of("titulares",titulares,"liberoId",ids.get(6));
    }
    private JsonNode request(String method,String path,Object body,int expected) throws Exception {
        var builder=switch(method){case "POST"->post(path);case "PUT"->put(path);default->get(path);};
        builder.with(csrf());
        var result=http.perform(body==null?builder:builder.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body)))
                .andExpect(status().is(expected)).andReturn();
        if(result.getResponse().getContentAsByteArray().length==0)return json.createObjectNode();
        return json.readTree(result.getResponse().getContentAsByteArray());
    }
    private record Fixture(long local,long visitante,long partido,long visitanteTitular1,long localCentral,long localLibero){}
}
