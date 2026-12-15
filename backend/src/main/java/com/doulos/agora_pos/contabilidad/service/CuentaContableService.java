package com.doulos.agora_pos.contabilidad.service;

import com.doulos.agora_pos.contabilidad.dto.cuentaContable.CrearCuentaContableRequest;
import com.doulos.agora_pos.contabilidad.dto.cuentaContable.CuentaContableResponse;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import com.doulos.agora_pos.contabilidad.repository.CuentaContableRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CuentaContableService {

    private final CuentaContableRepository cuentaContableRepository;


    @Transactional(readOnly = true)
    public List<CuentaContableResponse> obtenerCuentas(){
        return cuentaContableRepository.findAll().stream()
                .map(CuentaContableResponse::fromEntity).toList();
    }

    @Transactional(readOnly = true)
    public CuentaContableResponse obtenerCuenta (Long cuentaId){
        CuentaContable cuenta = cuentaContableRepository.findById(cuentaId)
                .orElseThrow(() -> new EntityNotFoundException("La cuenta con ID " + cuentaId + " no existe"));
        return CuentaContableResponse.fromEntity(cuenta);
    }

    @Transactional
    public CuentaContableResponse crearCuentaContable(CrearCuentaContableRequest dto) {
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
    public CuentaContableResponse editarCuenta(Long cuentaId, CrearCuentaContableRequest dto) {
        CuentaContable cuenta = obtenerCuentaActiva(cuentaId, "No existe la cuenta contable con ID: " + cuentaId);

        // Si el código enviado es distinto al que ya tiene esta cuenta, recién ahí verificas si otro lo usa
        if (!cuenta.getCodigo().equals(dto.codigo()) && cuentaContableRepository.existsByCodigo(dto.codigo())) {
            throw new IllegalArgumentException(
                    "El código '" + dto.codigo() + "' ya pertenece a otra cuenta contable (actual: '" + cuenta.getCodigo() + "')"
            );
        }

        CuentaContable nuevoPadre = resolverYValidarPadre(cuentaId, dto.padreId(), dto.tipo());
        validarImpactoEnSubcuentas(cuenta, dto);
        validarImpactoEnMovimientos(cuenta, dto);

        cuenta.setPadre(nuevoPadre);
        cuenta.setCodigo(dto.codigo());
        cuenta.setNombre(dto.nombre());
        cuenta.setTipo(dto.tipo());
        cuenta.setImputable(dto.imputable());

        return CuentaContableResponse.fromEntity(cuenta);
    }

    @Transactional
    public void desactivarCuenta(Long cuentaId) {
        CuentaContable cuenta = obtenerCuentaActiva(cuentaId, "No existe la cuenta contable activa con ID: " + cuentaId);

        if (cuentaContableRepository.existsByPadreIdAndActivoTrue(cuentaId)) {
            throw new IllegalStateException("No se puede desactivar una cuenta contable que tiene subcuentas activas");
        }

        // Si tiene movimientos históricos, se permite desactivar (activo = false):
        // deja de usarse en nuevos asientos, pero conserva su historial para balances.
        cuenta.setActivo(false);
    }

    @Transactional
    public CuentaContableResponse activarCuenta(Long cuentaId) {
        CuentaContable cuenta = cuentaContableRepository.findById(cuentaId)
                .orElseThrow(() -> new EntityNotFoundException("No existe la cuenta contable con ID: " + cuentaId));

        if (cuenta.isActivo()) {
            return CuentaContableResponse.fromEntity(cuenta); // Idempotente: si ya está activa, devuelve la cuenta
        }

        // Si tiene padre, debe estar activo para no dejar ramas huérfanas
        if (cuenta.getPadre() != null && !cuenta.getPadre().isActivo()) {
            throw new IllegalStateException(
                    "No se puede activar la cuenta porque su cuenta padre ('" + cuenta.getPadre().getNombre() + "') está inactiva"
            );
        }

        cuenta.setActivo(true);
        return CuentaContableResponse.fromEntity(cuenta);
    }

    // Metodo de dominio interno (sin @Transactional propio o propagando el existente)
    public CuentaContable obtenerEntidadActivaEImputable(Long cuentaContableId) {
        CuentaContable cuenta = obtenerCuentaActiva(
                cuentaContableId,
                "No existe la cuenta contable activa con ID: " + cuentaContableId
        );

        if (!cuenta.isImputable()) {
            throw new IllegalStateException(
                    "La cuenta contable '" + cuenta.getNombre() + "' no es imputable y no puede asociarse a una cuenta de fondo"
            );
        }

        return cuenta;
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

        if (padre.isImputable()) padre.setImputable(false);

        return padre;
    }

    private void validarImpactoEnSubcuentas(CuentaContable cuenta, CrearCuentaContableRequest dto) {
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

    private void validarImpactoEnMovimientos(CuentaContable cuenta, CrearCuentaContableRequest dto) {
        boolean cambiaTipo = cuenta.getTipo() != dto.tipo();
        boolean desmarcaImputable = cuenta.isImputable() && !dto.imputable();

        if (!cambiaTipo && !desmarcaImputable) {
            return;
        }

        // TODO: descomentar cuando exista el repositorio de ítems de asiento
        // boolean tieneMovimientos = asientoItemRepository.existsByCuentaContableId(cuenta.getId());
        // if (!tieneMovimientos) {
        //     return;
        // }
        //
        // if (cambiaTipo) {
        //     throw new IllegalStateException("No se puede cambiar el tipo de una cuenta que ya tiene movimientos contables");
        // }
        // if (desmarcaImputable) {
        //     throw new IllegalStateException("No se puede marcar como no imputable una cuenta que ya tiene movimientos contables");
        // }
    }
}