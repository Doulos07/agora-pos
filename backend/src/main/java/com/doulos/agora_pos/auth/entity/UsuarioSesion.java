package com.doulos.agora_pos.auth.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "sesiones_usuario")
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class UsuarioSesion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // FK obligatoria hacia el usuario dueño de la sesión
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "token_hash", nullable = false, unique = true)
    private String tokenHash;

    @Column(name = "user_agent")
    private String userAgent;

    @Column(length = 45)
    private String ip;

    @Column(name = "expira_en", nullable = false)
    private OffsetDateTime expiraEn;

    @Column(name = "revocado_en")
    private OffsetDateTime revocadoEn;

    @Builder.Default
    @CreationTimestamp
    @Column(name = "creado_en", nullable = false)
    private OffsetDateTime creadoEn = OffsetDateTime.now(ZoneOffset.UTC);

    public boolean estaExpirada(OffsetDateTime ahora) {
        return this.expiraEn.isBefore(ahora);
    }

    public boolean estaRevocada() {
        return this.revocadoEn != null;
    }

    public void revocar(OffsetDateTime ahora) {
        this.revocadoEn = ahora;
    }
}