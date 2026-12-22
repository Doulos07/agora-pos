package com.doulos.agora_pos.contabilidad.repository;

import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CuentaFondoRepository extends JpaRepository<CuentaFondo, Long> {

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);
    boolean existsByNombreIgnoreCase(String nombre);

    // Verifica que la cuenta contable no esté asignada a otro fondo (RN-CON-08)
    boolean existsByCuentaContableId(Long cuentaContableId);

    boolean existsByCuentaContableIdAndActivoTrue(Long cuentaContableId);

    List<CuentaFondo> findByActivoTrueOrderByNombreAsc();
    List<CuentaFondo> findAllByOrderByNombreAsc();

    // Proyecta solo IDs ordenados para bloquear luego con FOR UPDATE sin contaminar caché L1
    @Query("""
        SELECT cf.id AS id, cf.cuentaContable.id AS cuentaContableId
        FROM CuentaFondo cf
        WHERE cf.cuentaContable.id IN :cuentaContableIds
        ORDER BY cf.id ASC
    """)
    List<FondoContableProjection> findIdsPorCuentaContableIdsOrdenados(
            @Param("cuentaContableIds") Collection<Long> cuentaContableIds
    );

    // Bloquea la fila hasta el fin de la transacción
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT cf FROM CuentaFondo cf WHERE cf.id = :id")
    Optional<CuentaFondo> findByIdForUpdate(@Param("id") Long id);

    interface FondoContableProjection {
        Long getId();
        Long getCuentaContableId();

        static FondoContableProjection of(Long id, Long cuentaContableId) {
            return new FondoContableProjection() {
                @Override public Long getId() { return id; }
                @Override public Long getCuentaContableId() { return cuentaContableId; }
            };
        }
    }
}