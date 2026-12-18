package ar.edu.utn.frc.tup.lc.iii.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "acciones")
@Getter
@Setter
@NoArgsConstructor
public class Accion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Column(name = "registrada_en", nullable = false)
    private Instant registradaEn = Instant.now();

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "set_partido_id", nullable = false)
    private SetPartido setPartido;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "equipo_id", nullable = false)
    private Equipo equipo;

    // Puede ser nulo cuando se registra una acción colectiva o no se identifica al jugador.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "jugador_id")
    private Jugador jugador;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "habilidad_id", nullable = false)
    private Habilidad habilidad;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "evaluacion_id")
    private Evaluacion evaluacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "zona_cancha_id")
    private ZonaCancha zonaCancha;

    @Size(max = 500)
    @Column(length = 500)
    private String observacion;

    @Column(name = "activa")
    private Boolean activa = true;

    @Column(name = "lado_cancha", length = 12)
    private String ladoCancha;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "zona_destino_id")
    private ZonaCancha zonaDestino;

    @Column(name = "lado_destino", length = 12)
    private String ladoDestino;

    // Coordenadas relativas en el campo de destino: profundidad desde la red y ancho desde la izquierda propia.
    @Column(name = "destino_x")
    private Double destinoX;
    @Column(name = "destino_y")
    private Double destinoY;
    @Column(name = "destino_fuera")
    private Boolean destinoFuera;
    @Column(name = "precision_destino")
    private Integer precisionDestino;

    @Column(name = "punto_id")
    private Long puntoId;

    @Column(name = "video_segundos")
    private Double videoSegundos;

    @Column(name = "rally_clave", length = 36)
    private String rallyClave;

    @Column(name = "modificada_en")
    private Instant modificadaEn;
}
