package com.doulos.agora_pos.contabilidad.service;

import com.doulos.agora_pos.contabilidad.dto.cuentaContable.CuentaContableRequest;
import com.doulos.agora_pos.contabilidad.dto.cuentaContable.CuentaContableResponse;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import com.doulos.agora_pos.contabilidad.repository.CuentaAutomaticaRepository;
import com.doulos.agora_pos.contabilidad.repository.CuentaContableRepository;
import com.doulos.agora_pos.contabilidad.repository.CuentaFondoRepository;
import com.doulos.agora_pos.contabilidad.repository.LineaAsientoRepository;
import com.doulos.agora_pos.contabilidad.specification.CuentaContableSpecs;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CuentaContableService {

    private final CuentaContableRepository cuentaContableRepository;
    private final LineaAsientoRepository lineaAsientoRepository;
    private final CuentaAutomaticaRepository cuentaAutomaticaRepository;
    private final CuentaFondoRepository cuentaFondoRepository;

    @Transactional(readOnly = true)
    public List<CuentaContableResponse> obtenerCuentas(
            TipoCuentaContable filtroTipo,
            Boolean filtroImputabilidad,
            Boolean filtroActivo) {

        Specification<CuentaContable> spec = CuentaContableSpecs.tieneTipo(filtroTipo)
                .and(CuentaContableSpecs.esImputable(filtroImputabilidad))
                .and(CuentaContableSpecs.estaActiva(filtroActivo));

        return cuentaContableRepository.findAll(spec, Sort.by("codigo").ascending()).stream()
                .map(CuentaContableResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public CuentaContableResponse obtenerCuenta(Long cuentaId) {
        CuentaContable cuenta = cuentaContableRepository.findById(cuentaId)
                .orElseThrow(() -> new EntityNotFoundException("La cuenta con ID " + cuentaId + " no existe"));
        return CuentaContableResponse.fromEntity(cuenta);
    }

    @Transactional
    public CuentaContableResponse crearCuentaContable(CuentaContableRequest dto) {
        String codigo = dto.codigo();
        String nombre = dto.nombre();

        if (cuentaContableRepository.existsByCodigo(codigo)) {
            throw com.doulos.agora_pos.shared.exception.BusinessException.conflict("Ya existe una cuenta contable con el código: " + codigo);
        }

        if (cuentaContableRepository.existsByNombre(nombre)) {
            throw com.doulos.agora_pos.shared.exception.BusinessException.conflict("Ya existe una cuenta contable con el nombre: " + nombre);
        }

        CuentaContable padreContable = resolverYValidarPadre(null, dto.padreId(), dto.tipo());

        CuentaContable cuentaContable = CuentaContable.builder()
                .padre(padreContable)
                .codigo(codigo)
                .nombre(nombre)
                .tipo(dto.tipo())
                .imputable(dto.imputable())
                .build();

        return CuentaContableResponse.fromEntity(cuentaContableRepository.save(cuentaContable));
    }

    @Transactional
    public CuentaContableResponse editarCuenta(Long cuentaId, CuentaContableRequest dto) {
        CuentaContable cuenta = obtenerCuentaActiva(cuentaId, "No existe la cuenta contable con ID: " + cuentaId);
        String codigo = dto.codigo();
        String nombre = dto.nombre();

        if (cuentaContableRepository.existsByCodigoAndIdNot(codigo, cuentaId)) {
            throw com.doulos.agora_pos.shared.exception.BusinessException.conflict("El código '" + codigo + "' ya pertenece a otra cuenta contable");
        }

        if (cuentaContableRepository.existsByNombreAndIdNot(nombre, cuentaId)) {
            throw com.doulos.agora_pos.shared.exception.BusinessException.conflict("El nombre '" + nombre + "' ya pertenece a otra cuenta contable");
        }

        CuentaContable nuevoPadre = resolverYValidarPadre(cuentaId, dto.padreId(), dto.tipo());
        validarImpactoEnSubcuentas(cuenta, dto);
        validarImpactoEnMovimientos(cuenta, dto);
        validarImpactoEnReferencias(cuenta, dto);

        cuenta.setPadre(nuevoPadre);
        cuenta.setCodigo(codigo);
        cuenta.setNombre(nombre);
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

        if (cuentaAutomaticaRepository.existsByCuentaContableId(cuentaId)) {
            throw new IllegalStateException("No se puede desactivar una cuenta asignada en cuentas automáticas");
        }

        if (cuentaFondoRepository.existsByCuentaContableIdAndActivoTrue(cuentaId)) {
            throw new IllegalStateException("No se puede desactivar una cuenta vinculada a una cuenta de fondo activa");
        }

        // Baja lógica para conservar historial contable
        cuenta.setActivo(false);
    }

    @Transactional
    public CuentaContableResponse activarCuenta(Long cuentaId) {
        CuentaContable cuenta = cuentaContableRepository.findById(cuentaId)
                .orElseThrow(() -> new EntityNotFoundException("No existe la cuenta contable con ID: " + cuentaId));

        if (cuenta.isActivo()) {
            return CuentaContableResponse.fromEntity(cuenta);
        }

        if (cuenta.getPadre() != null && !cuenta.getPadre().isActivo()) {
            throw new IllegalStateException(
                    "No se puede activar la cuenta porque su cuenta padre ('" + cuenta.getPadre().getNombre() + "') está inactiva"
            );
        }

        cuenta.setActivo(true);
        return CuentaContableResponse.fromEntity(cuenta);
    }

    // Uso interno de otros services del dominio
    public CuentaContable obtenerEntidadActivaEImputable(Long cuentaContableId) {
        CuentaContable cuenta = cuentaContableRepository.findById(cuentaContableId)
                .orElseThrow(() -> new EntityNotFoundException("No existe la cuenta contable con ID: " + cuentaContableId));
        cuenta.validarOperable();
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

        CuentaContable padre = obtenerCuentaActiva(padreId, "No existe un padre contable activo con ese ID");

        if (padre.isImputable()) {
            throw new IllegalStateException(
                    "La cuenta padre '" + padre.getNombre() + "' debe ser agrupadora (imputable = false)"
            );
        }

        if (padre.getTipo() != tipoHijo) {
            throw new IllegalArgumentException(
                    "El tipo de la cuenta (" + tipoHijo + ") debe coincidir con el de la cuenta padre (" + padre.getTipo() + ")"
            );
        }

        // Evita ciclos indirectos (ej: A -> B -> A) al reasignar padre
        if (cuentaId != null) {
            CuentaContable ancestro = padre.getPadre();
            while (ancestro != null) {
                if (ancestro.getId().equals(cuentaId)) {
                    throw new IllegalArgumentException("Jerarquía inválida: se detectó un ciclo en las cuentas padre");
                }
                ancestro = ancestro.getPadre();
            }
        }

        return padre;
    }

    private void validarImpactoEnSubcuentas(CuentaContable cuenta, CuentaContableRequest dto) {
        boolean cambiaTipo = cuenta.getTipo() != dto.tipo();
        boolean marcaImputable = dto.imputable();

        if (!cambiaTipo && !marcaImputable) {
            return;
        }

        // Considera hijas activas e inactivas para no corromper la jerarquía al reactivarlas
        if (!cuentaContableRepository.existsByPadreId(cuenta.getId())) {
            return;
        }

        if (cambiaTipo) {
            throw new IllegalStateException("No se puede cambiar el tipo de una cuenta que tiene subcuentas asociadas");
        }
        if (marcaImputable) {
            throw new IllegalStateException("Una cuenta con subcuentas asociadas no puede ser imputable");
        }
    }

    private void validarImpactoEnMovimientos(CuentaContable cuenta, CuentaContableRequest dto) {
        boolean cambiaTipo = cuenta.getTipo() != dto.tipo();
        boolean desmarcaImputable = cuenta.isImputable() && !dto.imputable();

        if (!cambiaTipo && !desmarcaImputable) {
            return;
        }

        if (!lineaAsientoRepository.existsByCuentaContableId(cuenta.getId())) {
            return;
        }

        if (cambiaTipo) {
            throw new IllegalStateException("No se puede cambiar el tipo de una cuenta que ya tiene movimientos contables");
        }
        if (desmarcaImputable) {
            throw new IllegalStateException("No se puede marcar como no imputable una cuenta que ya tiene movimientos contables");
        }
    }

    private void validarImpactoEnReferencias(CuentaContable cuenta, CuentaContableRequest dto) {
        boolean cambiaTipo = cuenta.getTipo() != dto.tipo();
        boolean desmarcaImputable = cuenta.isImputable() && !dto.imputable();
        if (!cambiaTipo && !desmarcaImputable) {
            return;
        }

        if (desmarcaImputable && cuentaAutomaticaRepository.existsByCuentaContableId(cuenta.getId())) {
            throw new IllegalStateException("No se puede marcar como no imputable una cuenta asignada en cuentas automáticas");
        }

        // RN-CON-08: una cuenta vinculada a un fondo debe mantenerse ACTIVO e imputable
        if (cuentaFondoRepository.existsByCuentaContableId(cuenta.getId())) {
            if (desmarcaImputable) {
                throw new IllegalStateException("No se puede marcar como no imputable una cuenta vinculada a una cuenta de fondo");
            }
            if (cambiaTipo && dto.tipo() != TipoCuentaContable.ACTIVO) {
                throw new IllegalStateException("No se puede cambiar el tipo de una cuenta vinculada a una cuenta de fondo");
            }
        }
    }
}