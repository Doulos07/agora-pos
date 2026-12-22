package com.doulos.agora_pos.proveedores.service;

import com.doulos.agora_pos.auditoria.entity.enums.AccionAuditoria;
import com.doulos.agora_pos.auditoria.entity.enums.EntidadAuditada;
import com.doulos.agora_pos.auditoria.service.AuditoriaService;
import com.doulos.agora_pos.proveedores.dto.ProveedorRequest;
import com.doulos.agora_pos.proveedores.dto.ProveedorResponse;
import com.doulos.agora_pos.proveedores.entity.Proveedor;
import com.doulos.agora_pos.proveedores.repository.ProveedorRepository;
import com.doulos.agora_pos.shared.exception.BusinessException;
import com.doulos.agora_pos.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ProveedorService {

    private final ProveedorRepository proveedorRepository;
    private final AuditoriaService auditoriaService;

    @Transactional(readOnly = true)
    public List<ProveedorResponse> buscar(String texto, boolean soloActivos, boolean soloConDeuda) {
        String filtro = (texto != null && !texto.isBlank()) ? texto.trim() : null;
        return proveedorRepository.buscar(filtro, soloActivos, soloConDeuda).stream()
                .map(ProveedorResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProveedorResponse obtener(Long id) {
        return ProveedorResponse.fromEntity(obtenerPorId(id));
    }

    @Transactional
    public ProveedorResponse crear(ProveedorRequest dto) {
        String cuit = normalizar(dto.cuit());
        if (cuit != null && proveedorRepository.existsByCuit(cuit)) {
            throw BusinessException.conflict("Ya existe un proveedor con CUIT: " + cuit);
        }

        Proveedor proveedor = Proveedor.builder()
                .razonSocial(dto.razonSocial().trim())
                .nombreFantasia(normalizar(dto.nombreFantasia()))
                .cuit(cuit)
                .telefono(dto.telefono().trim())
                .telefonoOpcional(normalizar(dto.telefonoOpcional()))
                .build();

        proveedor = proveedorRepository.save(proveedor);

        auditoriaService.registrar(
                EntidadAuditada.PROVEEDOR,
                proveedor.getId(),
                AccionAuditoria.CREAR,
                null,
                snapshot(proveedor)
        );

        return ProveedorResponse.fromEntity(proveedor);
    }

    @Transactional
    public ProveedorResponse editar(Long id, ProveedorRequest dto) {
        Proveedor proveedor = obtenerPorId(id);
        String cuit = normalizar(dto.cuit());
        if (cuit != null && proveedorRepository.existsByCuitAndIdNot(cuit, id)) {
            throw BusinessException.conflict("Ya existe otro proveedor con CUIT: " + cuit);
        }

        Map<String, Object> datosViejos = snapshot(proveedor);

        proveedor.setRazonSocial(dto.razonSocial().trim());
        proveedor.setNombreFantasia(normalizar(dto.nombreFantasia()));
        proveedor.setCuit(cuit);
        proveedor.setTelefono(dto.telefono().trim());
        proveedor.setTelefonoOpcional(normalizar(dto.telefonoOpcional()));

        auditoriaService.registrar(
                EntidadAuditada.PROVEEDOR,
                proveedor.getId(),
                AccionAuditoria.ACTUALIZAR,
                datosViejos,
                snapshot(proveedor)
        );

        return ProveedorResponse.fromEntity(proveedor);
    }

    @Transactional
    public void activar(Long id) {
        Proveedor proveedor = obtenerPorId(id);
        if (proveedor.isActivo()) {
            return;
        }

        Map<String, Object> antes = snapshot(proveedor);
        proveedor.activar();

        auditoriaService.registrar(
                EntidadAuditada.PROVEEDOR,
                proveedor.getId(),
                AccionAuditoria.ACTIVAR,
                antes,
                snapshot(proveedor)
        );
    }

    @Transactional
    public void desactivar(Long id) {
        // Bloquea la fila para evitar compras o pagos concurrentes al validar RN-COM-07
        Proveedor proveedor = obtenerYBloquear(id);
        if (!proveedor.isActivo()) {
            return;
        }

        Map<String, Object> antes = snapshot(proveedor);
        proveedor.desactivar();

        auditoriaService.registrar(
                EntidadAuditada.PROVEEDOR,
                proveedor.getId(),
                AccionAuditoria.DESACTIVAR,
                antes,
                snapshot(proveedor)
        );
    }

    // Uso interno del módulo compras (Nivel 3)
    @Transactional(propagation = Propagation.MANDATORY)
    public Proveedor obtenerYBloquear(Long id) {
        return proveedorRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Proveedor no encontrado con id: " + id));
    }

    private Proveedor obtenerPorId(Long id) {
        return proveedorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Proveedor no encontrado con id: " + id));
    }

    private String normalizar(String valor) {
        return (valor == null || valor.isBlank()) ? null : valor.trim();
    }

    private Map<String, Object> snapshot(Proveedor p) {
        return AuditoriaService.snapshot(
                "razonSocial", p.getRazonSocial(),
                "nombreFantasia", p.getNombreFantasia(),
                "cuit", p.getCuit(),
                "telefono", p.getTelefono(),
                "telefonoOpcional", p.getTelefonoOpcional(),
                "activo", p.isActivo()
        );
    }
}