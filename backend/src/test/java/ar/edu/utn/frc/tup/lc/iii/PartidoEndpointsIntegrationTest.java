package ar.edu.utn.frc.tup.lc.iii;

import ar.edu.utn.frc.tup.lc.iii.repositories.EquipoRepository;
import ar.edu.utn.frc.tup.lc.iii.repositories.JugadorRepository;
import ar.edu.utn.frc.tup.lc.iii.repositories.PartidoRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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
@Import({EquipoController.class, JugadorController.class, PartidoController.class, PuntajeController.class,
        ApiExceptionHandler.class, EquipoServiceImpl.class, JugadorServiceImpl.class, PartidoService.class})
class PartidoEndpointsIntegrationTest {
    @Autowired MockMvc http;
    private final ObjectMapper json = new ObjectMapper();
    @Autowired PartidoRepository partidos;
    @Autowired JugadorRepository jugadores;
    @Autowired EquipoRepository equipos;

    @BeforeEach void limpiar() {
        partidos.deleteAll();
        jugadores.deleteAll();
        equipos.deleteAll();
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

    private Fixture fixture(String modo) throws Exception {
        long local=crearEquipo("Local"), visitante=crearEquipo("Visitante");
        List<Long> l=crearJugadores(local), v=crearJugadores(visitante);
        Map<String,Object> req=new LinkedHashMap<>();
        req.put("fechaHora","2026-11-11T18:00:00"); req.put("equipoLocalId",local); req.put("equipoVisitanteId",visitante);
        req.put("equipoSaqueInicialId",local); req.put("modoMarcador",modo);
        req.put("local",formacion(l)); req.put("visitante",formacion(v));
        JsonNode partido=request("POST","/api/partidos",req,201);
        return new Fixture(local,visitante,partido.get("id").asLong(),v.get(0));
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
        var result=http.perform(body==null?builder:builder.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body)))
                .andExpect(status().is(expected)).andReturn();
        if(result.getResponse().getContentAsByteArray().length==0)return json.createObjectNode();
        return json.readTree(result.getResponse().getContentAsByteArray());
    }
    private record Fixture(long local,long visitante,long partido,long visitanteTitular1){}
}
