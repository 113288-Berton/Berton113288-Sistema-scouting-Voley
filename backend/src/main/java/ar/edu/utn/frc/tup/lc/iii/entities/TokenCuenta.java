package ar.edu.utn.frc.tup.lc.iii.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.Instant;

@Entity @Table(name="tokens_cuenta", indexes=@Index(name="idx_token_cuenta_hash",columnList="token_hash",unique=true))
@Getter @Setter @NoArgsConstructor
public class TokenCuenta {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="usuario_id",nullable=false) private Usuario usuario;
    @Column(name="token_hash",nullable=false,length=64) private String tokenHash;
    @Column(nullable=false,length=24) private String tipo;
    @Column(name="expira_en",nullable=false) private Instant expiraEn;
    @Column(name="usado_en") private Instant usadoEn;
}
