package ar.edu.utn.frc.tup.lc.iii.config;

import ar.edu.utn.frc.tup.lc.iii.entities.*;
import ar.edu.utn.frc.tup.lc.iii.repositories.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ScoutingCatalogInitializer implements CommandLineRunner {
    private final HabilidadRepository habilidades;
    private final EvaluacionRepository evaluaciones;
    private final ZonaCanchaRepository zonas;
    public ScoutingCatalogInitializer(HabilidadRepository h, EvaluacionRepository e, ZonaCanchaRepository z) {
        habilidades=h; evaluaciones=e; zonas=z;
    }
    @Override @Transactional public void run(String... args) {
        for (String nombre : new String[]{"Saque", "Recepción", "Armado", "Ataque", "Bloqueo", "Defensa"}) {
            if (habilidades.findByNombreIgnoreCase(nombre).isEmpty()) { Habilidad h=new Habilidad(); h.setNombre(nombre); habilidades.save(h); }
        }
        String[] nombres={"Positiva", "Continuidad", "Error"}; int[] valores={1,0,-1};
        for(int i=0;i<nombres.length;i++) if(evaluaciones.findByNombreIgnoreCase(nombres[i]).isEmpty()) {
            Evaluacion e=new Evaluacion();e.setNombre(nombres[i]);e.setValor(valores[i]);evaluaciones.save(e);
        }
        for(int i=1;i<=6;i++) { String codigo="Z"+i; if(zonas.findByCodigoIgnoreCase(codigo).isEmpty()) {
            ZonaCancha z=new ZonaCancha();z.setCodigo(codigo);z.setNombre("Zona "+i);zonas.save(z);
        }}
    }
}
