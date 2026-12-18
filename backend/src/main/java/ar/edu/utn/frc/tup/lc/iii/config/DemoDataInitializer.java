package ar.edu.utn.frc.tup.lc.iii.config;

import ar.edu.utn.frc.tup.lc.iii.entities.Equipo;
import ar.edu.utn.frc.tup.lc.iii.entities.Jugador;
import ar.edu.utn.frc.tup.lc.iii.entities.PosicionJugador;
import ar.edu.utn.frc.tup.lc.iii.repositories.EquipoRepository;
import ar.edu.utn.frc.tup.lc.iii.repositories.PartidoRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "app.seed-data", havingValue = "true")
public class DemoDataInitializer implements CommandLineRunner {

    private final EquipoRepository equipoRepository;
    private final PartidoRepository partidoRepository;
    private final ar.edu.utn.frc.tup.lc.iii.repositories.UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final String demoEmail;
    private final String demoPassword;

    public DemoDataInitializer(EquipoRepository equipoRepository, PartidoRepository partidoRepository,
                               ar.edu.utn.frc.tup.lc.iii.repositories.UsuarioRepository usuarioRepository,
                               PasswordEncoder passwordEncoder,
                               @Value("${APP_DEMO_EMAIL:demo@scouting.local}") String demoEmail,
                               @Value("${APP_DEMO_PASSWORD:demo-local-only}") String demoPassword) {
        this.equipoRepository = equipoRepository;
        this.partidoRepository = partidoRepository;
        this.usuarioRepository = usuarioRepository; this.passwordEncoder = passwordEncoder;
        this.demoEmail = demoEmail; this.demoPassword = demoPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        var demoUser = usuarioRepository.findByEmailIgnoreCase(demoEmail).orElseGet(() -> {
            var user = new ar.edu.utn.frc.tup.lc.iii.entities.Usuario();
            user.setNombre("Cuenta de demostración"); user.setEmail(demoEmail.toLowerCase());
            return usuarioRepository.save(user);
        });
        demoUser.setNombre("Cuenta de demostración");
        demoUser.setEmail(demoEmail.toLowerCase());
        demoUser.setPasswordHash(passwordEncoder.encode(demoPassword));
        demoUser.setEmailVerificado(true);
        final var demoOwner = usuarioRepository.save(demoUser);
        var legacyTeams = equipoRepository.findAll().stream().filter(team -> team.getPropietario() == null).toList();
        legacyTeams.forEach(team -> team.setPropietario(demoOwner));
        equipoRepository.saveAll(legacyTeams);
        var legacyMatches = partidoRepository.findAll().stream().filter(match -> match.getPropietario() == null).toList();
        legacyMatches.forEach(match -> match.setPropietario(demoOwner));
        partidoRepository.saveAll(legacyMatches);
        asegurarEquipoDemo("Cóndores del Plata", "Equipo Demo A", demoOwner);
        asegurarEquipoDemo("Marea Azul", "Equipo Demo B", demoOwner);
        asegurarEquipoDemo("Tormenta Andina", null, demoOwner);
    }

    private void asegurarEquipoDemo(String nombre, String nombreAnterior, ar.edu.utn.frc.tup.lc.iii.entities.Usuario propietario) {
        var equipo = equipoRepository.findByNombreIgnoreCaseAndPropietarioId(nombre, propietario.getId()).orElse(null);
        if (equipo == null && nombreAnterior != null) {
            equipo = equipoRepository.findByNombreIgnoreCaseAndPropietarioId(nombreAnterior, propietario.getId()).orElse(null);
            if (equipo != null) equipo.setNombre(nombre);
        }
        if (equipo == null) equipo = crearEquipoDemo(nombre, propietario);
        else if (equipo.getJugadores().isEmpty()) agregarPlantel(equipo);
        equipoRepository.save(equipo);
    }

    private Equipo crearEquipoDemo(String nombre, ar.edu.utn.frc.tup.lc.iii.entities.Usuario propietario) {
        Equipo equipo = new Equipo();
        equipo.setNombre(nombre);
        equipo.setPropietario(propietario);

        agregarPlantel(equipo);
        return equipo;
    }

    private void agregarPlantel(Equipo equipo) {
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
    }
}
