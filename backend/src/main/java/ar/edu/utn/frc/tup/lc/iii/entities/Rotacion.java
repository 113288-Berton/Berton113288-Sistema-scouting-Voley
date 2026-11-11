package ar.edu.utn.frc.tup.lc.iii.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "rotaciones", uniqueConstraints = @UniqueConstraint(
        name = "uk_rotacion_set_equipo_numero", columnNames = {"set_partido_id", "equipo_id", "numero"}))
@Getter
@Setter
@NoArgsConstructor
public class Rotacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Min(1)
    @Column(nullable = false)
    private Integer numero;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "set_partido_id", nullable = false)
    private SetPartido setPartido;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "equipo_id", nullable = false)
    private Equipo equipo;

    // El líbero elegido para el equipo puede no estar ocupando una de las seis posiciones.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "jugador_libero_id")
    private Jugador jugadorLibero;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "jugador_reemplazado_por_libero_id")
    private Jugador jugadorReemplazadoPorLibero;

    @Column(nullable = false, columnDefinition = "boolean not null default false")
    private boolean liberoActivo;

    @OneToMany(mappedBy = "rotacion", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("posicion ASC")
    private List<PosicionRotacion> jugadoresEnCancha = new ArrayList<>();
}
