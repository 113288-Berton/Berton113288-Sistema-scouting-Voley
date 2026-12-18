package ar.edu.utn.frc.tup.lc.iii.services;

import ar.edu.utn.frc.tup.lc.iii.entities.*;
import ar.edu.utn.frc.tup.lc.iii.exceptions.*;
import ar.edu.utn.frc.tup.lc.iii.repositories.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class InformeExcelService {
    private static final List<String> ACCIONES=List.of("Saque","Recepción","Armado","Ataque","Bloqueo","Defensa");
    private final PartidoRepository partidos; private final SetPartidoRepository sets; private final PuntoSetRepository puntos;
    private final AccionRepository acciones; private final JugadorRepository jugadores; private final UsuarioActual usuario;
    public InformeExcelService(PartidoRepository partidos,SetPartidoRepository sets,PuntoSetRepository puntos,AccionRepository acciones,JugadorRepository jugadores,UsuarioActual usuario){
        this.partidos=partidos;this.sets=sets;this.puntos=puntos;this.acciones=acciones;this.jugadores=jugadores;this.usuario=usuario;
    }

    @Transactional(readOnly=true)
    public byte[] generar(Long id){
        Partido partido=partidos.findByIdAndPropietarioId(id,usuario.id()).orElseThrow(()->new RecursoNoEncontradoException("No existe el partido solicitado."));
        if(partido.getEstado()!=EstadoPartido.FINALIZADO)throw new ConflictoException("El informe está disponible cuando finaliza el partido.");
        List<SetPartido> parciales=sets.findByPartidoIdOrderByNumero(id);
        List<PuntoSet> puntosActivos=parciales.stream().flatMap(s->puntos.findBySetPartidoIdOrderBySecuenciaAsc(s.getId()).stream()).filter(PuntoSet::isActivo).toList();
        Map<Long,PuntoSet> puntosPorId=puntosActivos.stream().collect(Collectors.toMap(PuntoSet::getId,p->p));
        List<Accion> registros=acciones.findBySetPartidoPartidoIdOrderBySetPartidoNumeroAscRegistradaEnAscIdAsc(id).stream().filter(a->!Boolean.FALSE.equals(a.getActiva())).toList();
        Map<Long,Accion> ultimoPorPunto=new LinkedHashMap<>();
        for(Accion a:registros)if(a.getPuntoId()!=null && puntosPorId.containsKey(a.getPuntoId()))ultimoPorPunto.put(a.getPuntoId(),a);
        try(XSSFWorkbook libro=new XSSFWorkbook();ByteArrayOutputStream output=new ByteArrayOutputStream()){
            CellStyle titulo=libro.createCellStyle(); Font fuente=libro.createFont();fuente.setBold(true);fuente.setColor(IndexedColors.WHITE.getIndex());titulo.setFont(fuente);titulo.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());titulo.setFillPattern(FillPatternType.SOLID_FOREGROUND);titulo.setWrapText(true);
            Sheet resumen=libro.createSheet("Partido");
            row(resumen,0,titulo,"SEIS EN JUEGO · INFORME DEL PARTIDO");
            row(resumen,1,null,"Encuentro",partido.getEquipoLocal().getNombre()+" vs "+partido.getEquipoVisitante().getNombre());
            row(resumen,2,null,"Fecha y hora",partido.getFechaHora().toString().replace('T',' '));
            row(resumen,3,null,"Resultado en sets",parciales.stream().filter(s->s.getEquipoGanador()!=null&&s.getEquipoGanador().getId().equals(partido.getEquipoLocal().getId())).count()+" - "+parciales.stream().filter(s->s.getEquipoGanador()!=null&&s.getEquipoGanador().getId().equals(partido.getEquipoVisitante().getId())).count());
            row(resumen,4,null,"Puntos activos",puntosActivos.size());
            row(resumen,5,null,"Puntos con al menos una acción vinculada",ultimoPorPunto.size());
            row(resumen,6,null,"Puntos sin acciones vinculadas",puntosActivos.size()-ultimoPorPunto.size());
            row(resumen,7,null,"Acciones activas",registros.size());
            row(resumen,8,null,"Acciones sin campo de destino",registros.stream().filter(a->!"LOCAL".equals(a.getLadoDestino())&&!"VISITANTE".equals(a.getLadoDestino())).count());
            row(resumen,9,titulo,"Set",partido.getEquipoLocal().getNombre(),partido.getEquipoVisitante().getNombre(),"Ganador");
            int ri=10;for(SetPartido s:parciales)row(resumen,ri++,null,s.getNumero(),s.getPuntosLocal(),s.getPuntosVisitante(),s.getEquipoGanador()==null?"Sin definir":s.getEquipoGanador().getNombre());
            ri+=1;row(resumen,ri++,titulo,"Cómo interpretar el informe");
            row(resumen,ri++,null,"Las acciones sin evaluación se muestran como 'Sin evaluar'; no se consideran positivas ni errores.");
            row(resumen,ri++,null,"Los puntos pertenecen al equipo. La última acción vinculada es orientativa y no atribuye el punto al jugador.");
            row(resumen,ri++,null,"Los destinos muestran dónde se registró la pelota; no demuestran por sí solos un error o una vulnerabilidad.");
            row(resumen,ri++,null,"Las acciones activas se incluyen aunque no estén vinculadas a un punto; los puntos anulados no se cuentan.");
            row(resumen,ri++,null,"Jugadores incluye los planteles actuales; cero contactos no demuestra participación en cancha.");
            row(resumen,ri,null,"Sin datos suficientes no se calcula MVP, eficacia, asistencias, aces ni puntos individuales.");

            Sheet equipos=libro.createSheet("Equipos");row(equipos,0,titulo,"Equipo","Acción","Contactos","Positivas","Continuidad","Errores","Otras evaluaciones","Sin evaluar");
            int er=1;for(Equipo e:List.of(partido.getEquipoLocal(),partido.getEquipoVisitante()))for(String habilidad:ACCIONES){List<Accion> grupo=registros.stream().filter(a->a.getEquipo().getId().equals(e.getId())&&a.getHabilidad().getNombre().equalsIgnoreCase(habilidad)).toList();row(equipos,er++,null,e.getNombre(),habilidad,grupo.size(),resultado(grupo,"Positiva"),resultado(grupo,"Continuidad"),resultado(grupo,"Error"),otras(grupo),sinEvaluar(grupo));}
            Sheet jugadoresSheet=libro.createSheet("Jugadores");row(jugadoresSheet,0,titulo,"Equipo","N°","Jugador","Posición","Acción","Contactos","Positivas","Continuidad","Errores","Otras evaluaciones","Sin evaluar");
            int jr=1;for(Equipo equipo:List.of(partido.getEquipoLocal(),partido.getEquipoVisitante()))for(Jugador jugador:jugadores.findByEquipoIdOrderByNumeroCamiseta(equipo.getId()))for(String habilidad:ACCIONES){List<Accion> grupo=registros.stream().filter(a->a.getJugador()!=null&&a.getJugador().getId().equals(jugador.getId())&&a.getHabilidad().getNombre().equalsIgnoreCase(habilidad)).toList();row(jugadoresSheet,jr++,null,equipo.getNombre(),jugador.getNumeroCamiseta(),jugador.getNombre(),jugador.getPosicion().name(),habilidad,grupo.size(),resultado(grupo,"Positiva"),resultado(grupo,"Continuidad"),resultado(grupo,"Error"),otras(grupo),sinEvaluar(grupo));}

            Sheet zonas=libro.createSheet("Zonas");row(zonas,0,titulo,"Campo de destino","Zona táctica","Destinos de acciones","Últimos contactos vinculados: punto del dueño del campo","Últimos contactos vinculados: punto del rival");
            int zr=1;for(String lado:List.of("LOCAL","VISITANTE")){Equipo campo=lado.equals("LOCAL")?partido.getEquipoLocal():partido.getEquipoVisitante();for(String zona:List.of("1","2","3","4","5","6","7","8","9","Afuera","Sin precisión")){
                long destinos=registros.stream().filter(a->lado.equals(a.getLadoDestino())&&zona.equals(zona(a))).count();
                long propio=ultimoPorPunto.entrySet().stream().filter(e->lado.equals(e.getValue().getLadoDestino())&&zona.equals(zona(e.getValue()))&&puntosPorId.get(e.getKey()).getEquipoAnotador().getId().equals(campo.getId())).count();
                long rival=ultimoPorPunto.entrySet().stream().filter(e->lado.equals(e.getValue().getLadoDestino())&&zona.equals(zona(e.getValue()))&&!puntosPorId.get(e.getKey()).getEquipoAnotador().getId().equals(campo.getId())).count();
                row(zonas,zr++,null,campo.getNombre(),zona,destinos,propio,rival);
            }}
            Sheet detalle=libro.createSheet("Acciones");row(detalle,0,titulo,"Set","Registrada UTC","Equipo","Jugador","Acción","Evaluación","Zona de origen","Campo de origen","Campo de destino","Zona táctica","X desde red","Y ancho","Fuera","Precisión","Punto vinculado","Rally","Observación");
            int dr=1;for(Accion a:registros)row(detalle,dr++,null,a.getSetPartido().getNumero(),a.getRegistradaEn().toString(),a.getEquipo().getNombre(),a.getJugador()==null?"Sin identificar":a.getJugador().getNombre(),a.getHabilidad().getNombre(),a.getEvaluacion()==null?"Sin evaluar":a.getEvaluacion().getNombre(),a.getZonaCancha()==null?"Sin datos":a.getZonaCancha().getNombre(),a.getLadoCancha(),a.getLadoDestino(),zona(a),a.getDestinoX(),a.getDestinoY(),Boolean.TRUE.equals(a.getDestinoFuera())?"Sí":"No",a.getPrecisionDestino(),a.getPuntoId(),a.getRallyClave(),a.getObservacion());
            for(Sheet hoja:libro){hoja.createFreezePane(0,1);int columnas=hoja.getRow(0).getLastCellNum();for(int c=0;c<columnas;c++)hoja.setColumnWidth(c,Math.min(9000,(c==0?32:24)*256));}
            libro.write(output);return output.toByteArray();
        }catch(IOException e){throw new IllegalStateException("No se pudo generar el informe.",e);}
    }
    private static Object resultado(List<Accion> acciones,String nombre){return acciones.size()==sinEvaluar(acciones)?"Sin datos":evaluadas(acciones,nombre);}
    private static long evaluadas(List<Accion> acciones,String nombre){return acciones.stream().filter(a->a.getEvaluacion()!=null&&a.getEvaluacion().getNombre().equalsIgnoreCase(nombre)).count();}
    private static long sinEvaluar(List<Accion> acciones){return acciones.stream().filter(a->a.getEvaluacion()==null).count();}
    private static long otras(List<Accion> acciones){return acciones.size()-sinEvaluar(acciones)-evaluadas(acciones,"Positiva")-evaluadas(acciones,"Continuidad")-evaluadas(acciones,"Error");}
    private static String zona(Accion a){
        if(Boolean.TRUE.equals(a.getDestinoFuera()))return "Afuera";
        if(a.getDestinoX()==null||a.getDestinoY()==null)return "Sin precisión";
        int d=Math.min(2,(int)(a.getDestinoX()*3)),l=Math.min(2,(int)(a.getDestinoY()*3));
        return new String[][]{{"4","3","2"},{"7","8","9"},{"5","6","1"}}[d][l];
    }
    private static void row(Sheet sheet,int index,CellStyle style,Object... values){Row row=sheet.createRow(index);for(int i=0;i<values.length;i++){Cell cell=row.createCell(i);Object value=values[i];if(value instanceof Number number)cell.setCellValue(number.doubleValue());else if(value!=null)cell.setCellValue(value.toString());if(style!=null)cell.setCellStyle(style);}}
}
