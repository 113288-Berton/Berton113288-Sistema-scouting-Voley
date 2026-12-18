package ar.edu.utn.frc.tup.lc.iii.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name="sustituciones_set")
@Getter @Setter @NoArgsConstructor
public class Sustitucion {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="set_partido_id",nullable=false) private SetPartido setPartido;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="equipo_id",nullable=false) private Equipo equipo;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="sale_id",nullable=false) private Jugador sale;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="entra_id",nullable=false) private Jugador entra;
    @Column(name="despues_secuencia",nullable=false) private int despuesSecuencia;
}
