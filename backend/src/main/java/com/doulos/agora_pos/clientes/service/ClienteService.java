package com.doulos.agora_pos.clientes.service;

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
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ClienteService {

    private final ClienteRepository clienteRepository;
    private final ConfiguracionLocalService configuracionLocalService;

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
                ? dto.limiteCredito().setScale(2, RoundingMode.HALF_UP)
                : configuracionLocalService.obtenerLimiteCreditoDefault();

        Cliente cliente = Cliente.builder()
                .dni(dni)
                .nombreCompleto(dto.nombreCompleto().trim())
                .telefono(normalizar(dto.telefono()))
                .telefonoOpcional(normalizar(dto.telefonoOpcional()))
                .limiteCredito(limite)
                .build();

        return ClienteResponse.fromEntity(clienteRepository.save(cliente));
    }

    @Transactional
    public ClienteResponse editar(Long id, ActualizarClienteRequest dto) {
        Cliente cliente = obtenerPorId(id);
        String dni = dto.dni().trim();
        if (clienteRepository.existsByDniAndIdNot(dni, id)) {
            throw BusinessException.conflict("Ya existe otro cliente con DNI: " + dni);
        }

        cliente.setDni(dni);
        cliente.setNombreCompleto(dto.nombreCompleto().trim());
        cliente.setTelefono(normalizar(dto.telefono()));
        cliente.setTelefonoOpcional(normalizar(dto.telefonoOpcional()));
        cliente.actualizarLimiteCredito(dto.limiteCredito());

        return ClienteResponse.fromEntity(cliente);
    }

    @Transactional
    public void activar(Long id) {
        obtenerPorId(id).activar();
    }

    @Transactional
    public void desactivar(Long id) {
        obtenerPorId(id).desactivar();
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
}