package ar.edu.utn.frc.tup.lc.iii.config;

import ar.edu.utn.frc.tup.lc.iii.entities.Equipo;
import ar.edu.utn.frc.tup.lc.iii.entities.Jugador;
import ar.edu.utn.frc.tup.lc.iii.entities.PosicionJugador;
import ar.edu.utn.frc.tup.lc.iii.repositories.EquipoRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.seed-data", havingValue = "true")
public class DemoDataInitializer implements CommandLineRunner {

    private final EquipoRepository equipoRepository;

    public DemoDataInitializer(EquipoRepository equipoRepository) {
        this.equipoRepository = equipoRepository;
    }

    @Override
    public void run(String... args) {
        if (equipoRepository.count() > 0) {
            return;
        }

        equipoRepository.save(crearEquipoDemo("Equipo Demo A"));
        equipoRepository.save(crearEquipoDemo("Equipo Demo B"));
    }

    private Equipo crearEquipoDemo(String nombre) {
        Equipo equipo = new Equipo();
        equipo.setNombre(nombre);

        PosicionJugador[] posiciones = {
                PosicionJugador.ARMADOR, PosicionJugador.ARMADOR,
                PosicionJugador.PUNTA, PosicionJugador.PUNTA, PosicionJugador.PUNTA,
                PosicionJugador.CENTRAL, PosicionJugador.CENTRAL, PosicionJugador.CENTRAL,
                PosicionJugador.OPUESTO, PosicionJugador.OPUESTO,
                PosicionJugador.LIBERO, PosicionJugador.LIBERO
        };

        for (int numero = 1; numero <= posiciones.length; numero++) {
            Jugador jugador = new Jugador();
            jugador.setNombre("Jugador " + numero);
            jugador.setNumeroCamiseta(numero);
            jugador.setPosicion(posiciones[numero - 1]);
            jugador.setEquipo(equipo);
            equipo.getJugadores().add(jugador);
        }

        return equipo;
    }
}
