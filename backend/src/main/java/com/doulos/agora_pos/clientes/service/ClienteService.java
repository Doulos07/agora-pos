package com.doulos.agora_pos.clientes.service;

import com.doulos.agora_pos.auditoria.entity.enums.AccionAuditoria;
import com.doulos.agora_pos.auditoria.entity.enums.EntidadAuditada;
import com.doulos.agora_pos.auditoria.service.AuditoriaService;
import com.doulos.agora_pos.clientes.dto.cliente.ActualizarClienteRequest;
import com.doulos.agora_pos.clientes.dto.cliente.ClienteResponse;
import com.doulos.agora_pos.clientes.dto.cliente.CrearClienteRequest;
import com.doulos.agora_pos.clientes.entity.Cliente;
import com.doulos.agora_pos.clientes.repository.ClienteRepository;
import com.doulos.agora_pos.configuracion.service.ConfiguracionLocalService;
import com.doulos.agora_pos.shared.exception.BusinessException;
import com.doulos.agora_pos.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ClienteService {

    private final ClienteRepository clienteRepository;
    private final ConfiguracionLocalService configuracionLocalService;
    private final AuditoriaService auditoriaService;

    @Transactional(readOnly = true)
    public List<ClienteResponse> buscar(String texto, boolean soloActivos, boolean soloConDeuda) {
        String filtro = (texto != null && !texto.isBlank()) ? texto.trim() : null;
        return clienteRepository.buscar(filtro, soloActivos, soloConDeuda).stream()
                .map(ClienteResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public ClienteResponse obtener(Long id) {
        return ClienteResponse.fromEntity(obtenerPorId(id));
    }

    @Transactional
    public ClienteResponse crear(CrearClienteRequest dto) {
        String dni = dto.dni().trim();
        if (clienteRepository.existsByDni(dni)) {
            throw BusinessException.conflict("Ya existe un cliente registrado con DNI: " + dni);
        }

        // RN-FIA-05: usa limite_credito_default si no se informa un valor específico
        BigDecimal limite = (dto.limiteCredito() != null)
                ? dto.limiteCredito()
                : configuracionLocalService.obtenerLimiteCreditoDefault();

        Cliente cliente = new Cliente(
                dni,
                dto.nombreCompleto().trim(),
                normalizar(dto.telefono()),
                normalizar(dto.telefonoOpcional()),
                limite
        );

        cliente = clienteRepository.save(cliente);

        auditoriaService.registrar(
                EntidadAuditada.CLIENTE,
                cliente.getId(),
                AccionAuditoria.CREAR,
                null,
                snapshot(cliente)
        );

        return ClienteResponse.fromEntity(cliente);
    }

    @Transactional
    public ClienteResponse editar(Long id, ActualizarClienteRequest dto) {
        Cliente cliente = obtenerPorId(id);

        String dni = dto.dni().trim();
        if (clienteRepository.existsByDniAndIdNot(dni, id)) {
            throw BusinessException.conflict("Ya existe otro cliente con DNI: " + dni);
        }

        Map<String, Object> datosViejos = snapshot(cliente);

        cliente.setDni(dni);
        cliente.setNombreCompleto(dto.nombreCompleto().trim());
        cliente.setTelefono(normalizar(dto.telefono()));
        cliente.setTelefonoOpcional(normalizar(dto.telefonoOpcional()));
        cliente.actualizarLimiteCredito(dto.limiteCredito());


        auditoriaService.registrar(
                EntidadAuditada.CLIENTE,
                cliente.getId(),
                AccionAuditoria.ACTUALIZAR,
                datosViejos,
                snapshot(cliente)
        );

        return ClienteResponse.fromEntity(cliente);
    }


    @Transactional
    public void desactivar(Long id) {
        // Bloquea la fila para evitar deuda concurrente al validar RN-FIA-06
        Cliente cliente = obtenerYBloquear(id);
        if (!cliente.isActivo()) {
            return;
        }
        if (cliente.getSaldo().compareTo(BigDecimal.ZERO) != 0) {
            throw BusinessException.conflict("No se puede desactivar un cliente con saldo pendiente");
        }

        Map<String, Object> antes = snapshot(cliente);
        cliente.desactivar();

        auditoriaService.registrar(
                EntidadAuditada.CLIENTE,
                cliente.getId(),
                AccionAuditoria.DESACTIVAR,
                antes,
                snapshot(cliente)
        );
    }

    @Transactional
    public void activar(Long id) {
        Cliente cliente = obtenerPorId(id);
        if (cliente.isActivo()) {
            return;
        }

        Map<String, Object> antes = snapshot(cliente);
        cliente.activar();

        auditoriaService.registrar(
                EntidadAuditada.CLIENTE,
                cliente.getId(),
                AccionAuditoria.ACTIVAR,
                antes,
                snapshot(cliente)
        );
    }

    // Uso interno de ventas, devoluciones y cobros
    @Transactional(propagation = Propagation.MANDATORY)
    public Cliente obtenerYBloquear(Long id) {
        return clienteRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado con id: " + id));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Cliente cargarDeudaVenta(Long clienteId, BigDecimal monto) {
        Cliente cliente = obtenerYBloquear(clienteId);
        cliente.cargarDeuda(monto);
        return cliente;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Cliente acreditarSaldo(Long clienteId, BigDecimal monto) {
        Cliente cliente = obtenerYBloquear(clienteId);
        cliente.acreditarSaldo(monto);
        return cliente;
    }

    private Cliente obtenerPorId(Long id) {
        return clienteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado con id: " + id));
    }

    private String normalizar(String valor) {
        return (valor == null || valor.isBlank()) ? null : valor.trim();
    }

    private Map<String, Object> snapshot(Cliente c) {
        return AuditoriaService.snapshot(
                "dni", c.getDni(),
                "nombreCompleto", c.getNombreCompleto(),
                "telefono", c.getTelefono(),
                "telefonoOpcional", c.getTelefonoOpcional(),
                "limiteCredito", c.getLimiteCredito(),
                "activo", c.isActivo()
        );
    }
}