package ar.edu.utn.frc.tup.lc.iii.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "puntos_set", uniqueConstraints = @UniqueConstraint(
        name = "uk_punto_set_secuencia", columnNames = {"set_partido_id", "secuencia"}))
@Getter
@Setter
@NoArgsConstructor
public class PuntoSet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "rally_clave", length = 36, unique = true)
    private String rallyClave;

    @NotNull
    @Min(1)
    @Column(nullable = false)
    private Integer secuencia;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "set_partido_id", nullable = false)
    private SetPartido setPartido;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "equipo_anotador_id", nullable = false)
    private Equipo equipoAnotador;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "equipo_anotador_original_id")
    private Equipo equipoAnotadorOriginal;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "equipo_saque_antes_id")
    private Equipo equipoSaqueAntes;

    @Column(nullable = false)
    private boolean activo = true;

    @Size(max = 500)
    @Column(name = "motivo_correccion", length = 500)
    private String motivoCorreccion;

    @NotNull
    @Column(name = "registrado_en", nullable = false)
    private Instant registradoEn = Instant.now();

    @Column(name = "corregido_en")
    private Instant corregidoEn;
}
