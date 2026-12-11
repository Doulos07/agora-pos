package com.doulos.agora_pos.contabilidad.entity;

import com.doulos.agora_pos.contabilidad.entity.enums.ConceptoContable;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "cuentas_automaticas")
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class CuentaAutomatica {

    @Id
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false, unique = true)
    private ConceptoContable concepto;

    @ManyToOne(fetch =  FetchType.LAZY, optional = false)
    @JoinColumn(name = "cuenta_contable_id", nullable = false)
    private CuentaContable cuentaContable;
}
