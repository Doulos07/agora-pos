package com.doulos.agora_pos.proveedores.service;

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

@Service
@RequiredArgsConstructor
public class ProveedorService {

    private final ProveedorRepository proveedorRepository;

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

        return ProveedorResponse.fromEntity(proveedorRepository.save(proveedor));
    }

    @Transactional
    public ProveedorResponse editar(Long id, ProveedorRequest dto) {
        Proveedor proveedor = obtenerPorId(id);
        String cuit = normalizar(dto.cuit());
        if (cuit != null && proveedorRepository.existsByCuitAndIdNot(cuit, id)) {
            throw BusinessException.conflict("Ya existe otro proveedor con CUIT: " + cuit);
        }

        proveedor.setRazonSocial(dto.razonSocial().trim());
        proveedor.setNombreFantasia(normalizar(dto.nombreFantasia()));
        proveedor.setCuit(cuit);
        proveedor.setTelefono(dto.telefono().trim());
        proveedor.setTelefonoOpcional(normalizar(dto.telefonoOpcional()));

        return ProveedorResponse.fromEntity(proveedor);
    }

    @Transactional
    public void activar(Long id) {
        obtenerPorId(id).activar();
    }

    @Transactional
    public void desactivar(Long id) {
        obtenerPorId(id).desactivar();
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
}