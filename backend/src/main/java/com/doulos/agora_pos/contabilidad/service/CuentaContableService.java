package com.doulos.agora_pos.contabilidad.service;

import com.doulos.agora_pos.contabilidad.dto.cuentaContable.CrearCuentaContableDTO;
import com.doulos.agora_pos.contabilidad.dto.cuentaContable.CuentaContableResponse;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import com.doulos.agora_pos.contabilidad.repository.CuentaContableRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CuentaContableService {

    private final CuentaContableRepository cuentaContableRepository;

    @Transactional(readOnly = true)
    public CuentaContableResponse obtenerCuenta (Long cuentaId){
        CuentaContable cuenta = cuentaContableRepository.findById(cuentaId)
                .orElseThrow()
        return CuentaContableResponse.fromEntity(cuenta);

    }

    @Transactional
    public CuentaContableResponse crearCuentaContable(CrearCuentaContableDTO dto) {
        if (cuentaContableRepository.existsByCodigo(dto.codigo())) {
            throw new IllegalArgumentException("Ya existe una cuenta contable con el código: " + dto.codigo());
        }

        CuentaContable padreContable = resolverYValidarPadre(null, dto.padreId(), dto.tipo());

        CuentaContable cuentaContable = CuentaContable.builder()
                .padre(padreContable)
                .codigo(dto.codigo())
                .nombre(dto.nombre())
                .tipo(dto.tipo())
                .imputable(dto.imputable())
                .build();

        return CuentaContableResponse.fromEntity(cuentaContableRepository.save(cuentaContable));
    }

    @Transactional
    public CuentaContableResponse editarCuenta(Long cuentaId, CrearCuentaContableDTO dto) {
        CuentaContable cuenta = obtenerCuentaActiva(cuentaId, "No existe la cuenta contable con ID: " + cuentaId);

        // Si el código enviado es distinto al que ya tiene esta cuenta, recién ahí verificás si otro lo usa
        if (!cuenta.getCodigo().equals(dto.codigo()) && cuentaContableRepository.existsByCodigo(dto.codigo())) {
            throw new IllegalArgumentException(
                    "El código '" + dto.codigo() + "' ya pertenece a otra cuenta contable (actual: '" + cuenta.getCodigo() + "')"
            );
        }

        CuentaContable nuevoPadre = resolverYValidarPadre(cuentaId, dto.padreId(), dto.tipo());
        validarImpactoEnSubcuentas(cuenta, dto);

        cuenta.setPadre(nuevoPadre);
        cuenta.setCodigo(dto.codigo());
        cuenta.setNombre(dto.nombre());
        cuenta.setTipo(dto.tipo());
        cuenta.setImputable(dto.imputable());

        return CuentaContableResponse.fromEntity(cuenta);
    }

    // --- Helpers privados ---

    private CuentaContable obtenerCuentaActiva(Long id, String mensaje) {
        return cuentaContableRepository.findByIdAndActivoTrue(id)
                .orElseThrow(() -> new EntityNotFoundException(mensaje));
    }

    private CuentaContable resolverYValidarPadre(Long cuentaId, Long padreId, TipoCuentaContable tipoHijo) {
        if (padreId == null) {
            return null;
        }
        if (padreId.equals(cuentaId)) {
            throw new IllegalArgumentException("Una cuenta contable no puede ser padre de sí misma");
        }

        CuentaContable padre = obtenerCuentaActiva(padreId, "No existe un padre contable con ese ID");
        if (padre.getTipo() != tipoHijo) {
            throw new IllegalArgumentException(
                    "El tipo de la cuenta (" + tipoHijo + ") debe coincidir con el de la cuenta padre (" + padre.getTipo() + ")"
            );
        }
        return padre;
    }

    private void validarImpactoEnSubcuentas(CuentaContable cuenta, CrearCuentaContableDTO dto) {
        boolean cambiaTipo = cuenta.getTipo() != dto.tipo();
        boolean marcaImputable = dto.imputable();

        if (!cambiaTipo && !marcaImputable) {
            return;
        }

        boolean tieneHijos = cuentaContableRepository.existsByPadreIdAndActivoTrue(cuenta.getId());
        if (!tieneHijos) {
            return;
        }

        if (cambiaTipo) {
            throw new IllegalStateException("No se puede cambiar el tipo de una cuenta que tiene subcuentas activas");
        }
        if (marcaImputable) {
            throw new IllegalStateException("Una cuenta con subcuentas no puede ser imputable");
        }
    }
}