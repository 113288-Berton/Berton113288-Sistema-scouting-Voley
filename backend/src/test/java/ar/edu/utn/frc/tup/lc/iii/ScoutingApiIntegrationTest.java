package ar.edu.utn.frc.tup.lc.iii;

import ar.edu.utn.frc.tup.lc.iii.controllers.ScoutingController;
import ar.edu.utn.frc.tup.lc.iii.controllers.InformeController;
import ar.edu.utn.frc.tup.lc.iii.config.ScoutingCatalogInitializer;
import ar.edu.utn.frc.tup.lc.iii.entities.*;
import ar.edu.utn.frc.tup.lc.iii.exceptions.ApiExceptionHandler;
import ar.edu.utn.frc.tup.lc.iii.repositories.*;
import ar.edu.utn.frc.tup.lc.iii.services.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import ar.edu.utn.frc.tup.lc.iii.config.SecurityConfig;
import org.springframework.security.test.context.support.WithMockUser;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.HashMap;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes=ScoutingApiIntegrationTest.Config.class,properties={
    "spring.datasource.url=jdbc:h2:mem:scoutingapi;DB_CLOSE_DELAY=-1;MODE=MySQL", "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa", "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create-drop", "spring.session.store-type=none"})
@AutoConfigureMockMvc
@WithMockUser(username = "test@example.local")
class ScoutingApiIntegrationTest {
    @TestConfiguration @EnableAutoConfiguration @EntityScan("ar.edu.utn.frc.tup.lc.iii.entities")
    @EnableJpaRepositories("ar.edu.utn.frc.tup.lc.iii.repositories")
    @Import({SecurityConfig.class, UsuarioActual.class, ScoutingController.class,InformeController.class,InformeExcelService.class,ScoutingService.class,ScoutingCatalogInitializer.class,ApiExceptionHandler.class})
    static class Config {}
    @Autowired MockMvc http; @Autowired ObjectMapper json; @Autowired UsuarioRepository usuarios;
    @Autowired EquipoRepository equipos; @Autowired JugadorRepository jugadores; @Autowired PartidoRepository partidos;
    @Autowired SetPartidoRepository sets; @Autowired PuntoSetRepository puntos; @Autowired HabilidadRepository habilidades;
    @Autowired EvaluacionRepository evaluaciones; @Autowired ZonaCanchaRepository zonas;
    @Autowired RotacionRepository rotaciones; @Autowired PosicionRotacionRepository posiciones; @Autowired AccionRepository acciones;

    @Test @WithMockUser(username="informe@example.local")
    void informeExcelExigePartidoFinalizadoYCuentaSoloDatosConocidos() throws Exception {
        Usuario u=new Usuario();u.setNombre("Analista");u.setEmail("informe@example.local");u.setPasswordHash("hash");u=usuarios.save(u);
        Equipo a=new Equipo();a.setNombre("Equipo A");a.setPropietario(u);a=equipos.save(a);
        Equipo b=new Equipo();b.setNombre("Equipo B");b.setPropietario(u);b=equipos.save(b);
        Jugador j=new Jugador();j.setNombre("=Jugador");j.setNumeroCamiseta(1);j.setPosicion(PosicionJugador.PUNTA);j.setEquipo(a);j=jugadores.save(j);
        Partido p=new Partido();p.setFechaHora(LocalDateTime.now());p.setPropietario(u);p.setEquipoLocal(a);p.setEquipoVisitante(b);p.setEstado(EstadoPartido.EN_CURSO);p=partidos.save(p);
        SetPartido s=new SetPartido();s.setPartido(p);s.setNumero(1);s.setEstado(EstadoSet.FINALIZADO);s.setEquipoGanador(a);s.setPuntosLocal(25);s.setPuntosVisitante(20);s=sets.save(s);
        PuntoSet pt=new PuntoSet();pt.setSetPartido(s);pt.setSecuencia(1);pt.setEquipoAnotador(a);pt=puntos.save(pt);
        var h=habilidades.findByNombreIgnoreCase("Ataque").orElseThrow();
        Accion action=new Accion();action.setSetPartido(s);action.setEquipo(a);action.setJugador(j);action.setHabilidad(h);action.setLadoDestino("VISITANTE");action.setDestinoX(1.0/6);action.setDestinoY(.5);action.setPuntoId(pt.getId());acciones.save(action);
        Accion anulada=new Accion();anulada.setSetPartido(s);anulada.setEquipo(a);anulada.setJugador(j);anulada.setHabilidad(h);anulada.setActiva(false);acciones.save(anulada);
        var zona=zonas.findByCodigoIgnoreCase("Z1").orElseThrow();
        var evaluada=new HashMap<String,Object>();evaluada.put("equipoId",a.getId());evaluada.put("jugadorId",j.getId());evaluada.put("habilidadId",h.getId());evaluada.put("zonaId",zona.getId());evaluada.put("ladoCancha","LOCAL");evaluada.put("zonaDestinoId",zona.getId());evaluada.put("ladoDestino","VISITANTE");
        String accionesPath="/api/scouting/sets/"+s.getId()+"/acciones";
        evaluada.put("evaluacionId",evaluaciones.findByNombreIgnoreCase("Positiva").orElseThrow().getId());
        http.perform(post(accionesPath).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(evaluada))).andExpect(status().isCreated()).andExpect(jsonPath("$.evaluacion").value("Positiva"));
        evaluada.put("evaluacionId",evaluaciones.findByNombreIgnoreCase("Error").orElseThrow().getId());
        http.perform(post(accionesPath).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(evaluada))).andExpect(status().isCreated()).andExpect(jsonPath("$.evaluacion").value("Error"));
        String path="/api/scouting/partidos/"+p.getId()+"/informe.xlsx";
        http.perform(get(path)).andExpect(status().isConflict());
        p.setEstado(EstadoPartido.FINALIZADO);partidos.save(p);
        byte[] archivo=http.perform(get(path)).andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        try(var workbook=new org.apache.poi.xssf.usermodel.XSSFWorkbook(new java.io.ByteArrayInputStream(archivo))){
            assertEquals(5,workbook.getNumberOfSheets());
            assertEquals(1,workbook.getSheet("Partido").getRow(4).getCell(1).getNumericCellValue());
            var jugador=workbook.getSheet("Jugadores").getRow(4);
            assertEquals("=Jugador",jugador.getCell(2).getStringCellValue());
            assertEquals(org.apache.poi.ss.usermodel.CellType.STRING,jugador.getCell(2).getCellType());
            assertEquals(3,jugador.getCell(5).getNumericCellValue());
            assertEquals(1,jugador.getCell(6).getNumericCellValue());
            assertEquals(1,jugador.getCell(8).getNumericCellValue());
            assertEquals(1,jugador.getCell(10).getNumericCellValue());
            assertEquals("Sin datos",workbook.getSheet("Jugadores").getRow(1).getCell(6).getStringCellValue());
            assertEquals(4,workbook.getSheet("Acciones").getPhysicalNumberOfRows());
        }
        http.perform(get(path).with(user("test@example.local"))).andExpect(status().isNotFound());
        http.perform(get(path).with(anonymous())).andExpect(status().isUnauthorized());
    }

    @Test @WithMockUser(username="saque@example.local")
    void saqueSoloComoPrimerContactoDelServidorDeZonaUno() throws Exception {
        Usuario u=new Usuario();u.setNombre("Test saque");u.setEmail("saque@example.local");u.setPasswordHash("hash");u=usuarios.save(u);
        Equipo a=new Equipo();a.setNombre("Local saque");a.setPropietario(u);a=equipos.save(a);
        Equipo b=new Equipo();b.setNombre("Visitante saque");b.setPropietario(u);b=equipos.save(b);
        Jugador servidor=new Jugador();servidor.setNombre("Servidor");servidor.setNumeroCamiseta(1);servidor.setPosicion(PosicionJugador.PUNTA);servidor.setEquipo(a);servidor=jugadores.save(servidor);
        Jugador otro=new Jugador();otro.setNombre("Otro");otro.setNumeroCamiseta(2);otro.setPosicion(PosicionJugador.PUNTA);otro.setEquipo(a);otro=jugadores.save(otro);
        Partido p=new Partido();p.setFechaHora(LocalDateTime.now());p.setPropietario(u);p.setEquipoLocal(a);p.setEquipoVisitante(b);p=partidos.save(p);
        SetPartido s=new SetPartido();s.setPartido(p);s.setNumero(1);s.setEstado(EstadoSet.EN_CURSO);s.setEquipoAlSaque(a);s=sets.save(s);
        Rotacion rot=new Rotacion();rot.setSetPartido(s);rot.setEquipo(a);rot.setNumero(1);rot=rotaciones.save(rot);
        PosicionRotacion slot=new PosicionRotacion();slot.setRotacion(rot);slot.setJugador(servidor);slot.setPosicion(1);posiciones.save(slot);
        var saque=habilidades.findByNombreIgnoreCase("Saque").orElseThrow(); var recepcion=habilidades.findByNombreIgnoreCase("Recepción").orElseThrow(); var zona=zonas.findByCodigoIgnoreCase("Z1").orElseThrow();
        String path="/api/scouting/sets/"+s.getId()+"/acciones";
        var data=new HashMap<String,Object>();data.put("equipoId",a.getId());data.put("jugadorId",otro.getId());data.put("habilidadId",saque.getId());data.put("zonaId",zona.getId());data.put("ladoCancha","LOCAL");data.put("rallyClave",java.util.UUID.randomUUID().toString());data.put("zonaDestinoId",zona.getId());data.put("ladoDestino","VISITANTE");
        http.perform(post(path).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(data))).andExpect(status().isConflict());
        data.put("jugadorId",servidor.getId());
        http.perform(post(path).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(data))).andExpect(status().isCreated());
        http.perform(post(path).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(data))).andExpect(status().isConflict());
        data.put("rallyClave",java.util.UUID.randomUUID().toString());data.put("habilidadId",recepcion.getId());
        http.perform(post(path).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(data))).andExpect(status().isCreated());
        data.put("habilidadId",saque.getId());
        http.perform(post(path).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(data))).andExpect(status().isConflict());
    }

    @Test void guardaCorrigeAnulaYPersisteSinAlterarTanteador() throws Exception {
        Usuario u=new Usuario();u.setNombre("Test");u.setEmail("test@example.local");u.setPasswordHash("hash");u=usuarios.save(u);
        Equipo a=new Equipo();a.setNombre("Local test");a.setPropietario(u);a=equipos.save(a);
        Equipo b=new Equipo();b.setNombre("Visitante test");b.setPropietario(u);b=equipos.save(b);
        Jugador j=new Jugador();j.setNombre("Jugador");j.setNumeroCamiseta(1);j.setPosicion(PosicionJugador.PUNTA);j.setEquipo(a);j=jugadores.save(j);
        Partido p=new Partido();p.setFechaHora(LocalDateTime.now());p.setPropietario(u);p.setEquipoLocal(a);p.setEquipoVisitante(b);p=partidos.save(p);
        SetPartido s=new SetPartido();s.setPartido(p);s.setNumero(1);s.setEstado(EstadoSet.EN_CURSO);s=sets.save(s);
        var h=habilidades.findByNombreIgnoreCase("Recepción").orElseThrow();var e=evaluaciones.findByNombreIgnoreCase("Positiva").orElseThrow();var z=zonas.findByCodigoIgnoreCase("Z1").orElseThrow();
        String path="/api/scouting/sets/"+s.getId()+"/acciones";
        var data=Map.of("equipoId",a.getId(),"jugadorId",j.getId(),"habilidadId",h.getId(),"zonaId",z.getId(),"ladoCancha","LOCAL", "rallyClave", "b20d5b1b-0601-43a7-9a35-0d47b331c313", "zonaDestinoId", z.getId(), "ladoDestino", "VISITANTE");
        var missingDestination=new HashMap<String,Object>(data); missingDestination.remove("zonaDestinoId");
        http.perform(post(path).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(missingDestination))).andExpect(status().isConflict());
        JsonNode created=json.readTree(http.perform(post(path).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(data))).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        long id=created.get("id").asLong();
        assertTrue(created.get("evaluacionId").isNull());
        assertEquals(z.getId(), created.get("zonaDestinoId").asLong());
        http.perform(get("/api/scouting/estadisticas/jugadores")).andExpect(status().isOk())
            .andExpect(jsonPath("$[0].jugadorId").value(j.getId()))
            .andExpect(jsonPath("$[0].contactos").value(1))
            .andExpect(jsonPath("$[0].acciones[0].nombre").value("Recepción"));
        assertEquals("b20d5b1b-0601-43a7-9a35-0d47b331c313", created.get("rallyClave").asText());
        PuntoSet punto = new PuntoSet();
        punto.setSetPartido(s); punto.setSecuencia(1); punto.setEquipoAnotador(a);
        punto = puntos.save(punto);
        String linkPath = "/api/scouting/sets/"+s.getId()+"/rallies/"+data.get("rallyClave")+"/punto";
        http.perform(put(linkPath).with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(Map.of("puntoId", punto.getId()))))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].puntoId").value(punto.getId()));
        String matchPath="/api/scouting/partidos/"+p.getId()+"/acciones";
        var corrected=new HashMap<String,Object>(data);
        corrected.put("ladoCancha","VISITANTE");
        corrected.put("zonaDestinoId", z.getId());
        corrected.put("ladoDestino", "LOCAL");
        corrected.put("videoSegundos", 23.5);
        http.perform(put(path+"/"+id).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(corrected)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.ladoCancha").value("VISITANTE"))
            .andExpect(jsonPath("$.videoSegundos").value(23.5)).andExpect(jsonPath("$.zonaDestinoId").value(z.getId()));

        corrected.remove("zonaDestinoId"); corrected.put("destinoX",0.5); corrected.put("destinoY",1.0/6); corrected.put("precisionDestino",3);
        http.perform(put(path+"/"+id).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(corrected)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.destinoX").value(0.5)).andExpect(jsonPath("$.destinoFuera").value(false));
        corrected.put("destinoX",1.0/12); corrected.put("destinoY",11.0/12); corrected.put("precisionDestino",6);
        http.perform(put(path+"/"+id).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(corrected)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.precisionDestino").value(6));
        corrected.put("destinoX",1.1);
        http.perform(put(path+"/"+id).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(corrected))).andExpect(status().isBadRequest());
        corrected.remove("destinoX"); corrected.remove("destinoY"); corrected.remove("precisionDestino"); corrected.put("destinoFuera",true);
        http.perform(put(path+"/"+id).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(corrected)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.destinoFuera").value(true));

        corrected.put("jugadorId",-1L);
        http.perform(put(path+"/"+id).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(corrected)))
            .andExpect(status().isConflict()).andExpect(jsonPath("$.errores.jugadorId").exists());

        SetPartido second=new SetPartido();second.setPartido(p);second.setNumero(2);second.setEstado(EstadoSet.EN_CURSO);second=sets.save(second);
        String secondPath="/api/scouting/sets/"+second.getId()+"/acciones";
        http.perform(post(secondPath).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(data))).andExpect(status().isCreated());
        http.perform(post(secondPath+"/"+id+"/anular").with(csrf())).andExpect(status().isNotFound());
        http.perform(post(path+"/"+id+"/anular").with(csrf())).andExpect(status().isOk());
        http.perform(post(path+"/"+id+"/anular").with(csrf())).andExpect(status().isConflict());

        http.perform(get(matchPath)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].id").value(id)).andExpect(jsonPath("$[0].activa").value(false))
            .andExpect(jsonPath("$[0].ladoCancha").value("VISITANTE"))
            .andExpect(jsonPath("$[0].rallyClave").value("b20d5b1b-0601-43a7-9a35-0d47b331c313"))
            .andExpect(jsonPath("$[1].setId").value(second.getId())).andExpect(jsonPath("$[1].activa").value(true));
        assertEquals(0,sets.findById(s.getId()).orElseThrow().getPuntosLocal());
        Usuario externo = new Usuario();
        externo.setNombre("Segundo analista");
        externo.setEmail("otro@example.local");
        externo.setPasswordHash("test");
        usuarios.save(externo);
        var otro = user(externo.getEmail());
        http.perform(get("/api/scouting/estadisticas/jugadores").with(otro)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        http.perform(get("/api/scouting/estadisticas/jugadores")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].setId").value(second.getId()));
        http.perform(get(matchPath).with(anonymous())).andExpect(status().isUnauthorized());
        http.perform(get(path).with(otro)).andExpect(status().isNotFound());
        http.perform(put(linkPath).with(otro).with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(Map.of("puntoId", punto.getId())))).andExpect(status().isNotFound());
        http.perform(get(matchPath).with(otro)).andExpect(status().isNotFound());
        http.perform(put(path+"/"+id).with(otro).with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(data))).andExpect(status().isNotFound());
        http.perform(post(path+"/"+id+"/anular").with(otro).with(csrf())).andExpect(status().isNotFound());
    }
}
