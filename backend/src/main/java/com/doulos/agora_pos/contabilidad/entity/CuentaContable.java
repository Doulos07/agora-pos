package com.doulos.agora_pos.contabilidad.entity;

import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "cuentas_contables")
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class CuentaContable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Relación recursiva: varias cuentas hijas apuntan a una cuenta agrupadora padre (null si es raíz)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "padre_id")
    private CuentaContable padre;

    @Column(nullable = false, unique = true, length = 50)
    private String codigo;

    @Column(nullable = false, unique = true)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false)
    private TipoCuentaContable tipo;

    @Builder.Default
    @Column(nullable = false)
    private boolean imputable = true;

    @Builder.Default
    @Column(nullable = false)
    private boolean activo = true;

    // ===============

    public void validarOperable() {
        if (!this.activo) {
            throw new IllegalStateException("La cuenta contable '" + this.nombre + "' está inactiva");
        }
        if (!this.imputable) {
            throw new IllegalStateException("La cuenta contable '" + this.nombre + "' no es imputable");
        }
    }

    public void validarTipo(TipoCuentaContable esperado) {
        if (this.tipo != esperado) {
            throw new IllegalArgumentException(
                    "Se esperaba una cuenta de tipo " + esperado + " y se recibió " + this.tipo
            );
        }
    }
}