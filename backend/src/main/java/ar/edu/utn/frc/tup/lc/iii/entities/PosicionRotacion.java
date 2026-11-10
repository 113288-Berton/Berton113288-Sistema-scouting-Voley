package ar.edu.utn.frc.tup.lc.iii.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "posiciones_rotacion", uniqueConstraints = {
        @UniqueConstraint(name = "uk_rotacion_posicion", columnNames = {"rotacion_id", "posicion"}),
        @UniqueConstraint(name = "uk_rotacion_jugador", columnNames = {"rotacion_id", "jugador_id"})
})
@Getter
@Setter
@NoArgsConstructor
public class PosicionRotacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Min(1)
    @Max(6)
    @Column(nullable = false)
    private Integer posicion;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rotacion_id", nullable = false)
    private Rotacion rotacion;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "jugador_id", nullable = false)
    private Jugador jugador;
}
