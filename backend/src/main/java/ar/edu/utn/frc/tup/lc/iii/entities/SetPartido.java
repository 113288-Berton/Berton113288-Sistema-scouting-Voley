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
@Table(name = "sets_partido", uniqueConstraints = @UniqueConstraint(
        name = "uk_set_partido_numero", columnNames = {"partido_id", "numero"}))
@Getter
@Setter
@NoArgsConstructor
public class SetPartido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Min(1)
    @Column(nullable = false)
    private Integer numero;

    @Column(name = "puntos_local", nullable = false)
    private Integer puntosLocal = 0;

    @Column(name = "puntos_visitante", nullable = false)
    private Integer puntosVisitante = 0;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoSet estado = EstadoSet.PENDIENTE;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "equipo_saque_inicial_id")
    private Equipo equipoSaqueInicial;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "equipo_al_saque_id")
    private Equipo equipoAlSaque;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "equipo_ganador_id")
    private Equipo equipoGanador;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "partido_id", nullable = false)
    private Partido partido;

    @OneToMany(mappedBy = "setPartido", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Rotacion> rotaciones = new ArrayList<>();

    @OneToMany(mappedBy = "setPartido", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("registradaEn ASC")
    private List<Accion> acciones = new ArrayList<>();

    @OneToMany(mappedBy = "setPartido", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("secuencia ASC")
    private List<PuntoSet> puntos = new ArrayList<>();
}
